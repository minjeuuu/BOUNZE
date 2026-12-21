package com.music.bitchord.data.sources

import com.music.bitchord.data.Http
import com.music.bitchord.data.TrackLog
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

private const val TAG = "BOUNZE"

/**
 * Native NhacCuaTui music source for BOUNZE!.
 *
 * Searches NhacCuaTui's public catalog endpoints (JSON search + HTML fallback)
 * and resolves direct 320kbps / lossless audio stream URLs via the public
 * NhacCuaTui stream key & XML descriptor APIs.
 */
class NhacCuaTuiSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {

    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.NHACCUATUI
    override val displayName: String get() = config.label.ifBlank { SourceKind.NHACCUATUI.label }

    override suspend fun health(): SourceHealth = SourceHealth.Ok("NhacCuaTui Ready")

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        TrackLog.d(TAG, "NhacCuaTui search query=\"$trimmed\" limit=$limit")

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val songs = runCatching { searchViaPublicApi(encoded, limit) }
            .getOrDefault(emptyList())
            .ifEmpty {
                runCatching { searchViaSuggestEndpoint(encoded, limit) }.getOrDefault(emptyList())
            }

        TrackLog.d(TAG, "NhacCuaTui returned ${songs.size} tracks for \"$trimmed\"")
        songs.take(limit)
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? =
        withContext(Dispatchers.IO) {
            if (trackId.isBlank()) return@withContext null
            TrackLog.d(TAG, "NhacCuaTui stream lookup trackId=$trackId")

            val fromGraph = runCatching { resolveViaGraphApi(trackId) }.getOrNull()
            if (fromGraph != null) return@withContext fromGraph

            val fromXml = runCatching { resolveViaLegacyXml(trackId) }.getOrNull()
            if (fromXml != null) return@withContext fromXml

            TrackLog.w(TAG, "NhacCuaTui could not resolve stream for $trackId")
            null
        }

    private fun searchViaPublicApi(encodedQuery: String, limit: Int): List<Song> {
        val url = "https://graph.nhaccuatui.com/v1/search/song?keyword=$encodedQuery&pageindex=1&pagesize=$limit"
        val body = fetchText(url) ?: return emptyList()
        val root = JSONObject(body)
        val data = root.optJSONObject("data") ?: root
        val list = data.optJSONArray("song")
            ?: data.optJSONArray("songs")
            ?: data.optJSONArray("items")
            ?: return emptyList()
        return parseSongArray(list)
    }

    private fun searchViaSuggestEndpoint(encodedQuery: String, limit: Int): List<Song> {
        val url = "https://www.nhaccuatui.com/ajax/search?q=$encodedQuery"
        val body = fetchText(url) ?: return emptyList()
        val root = JSONObject(body)
        val data = root.optJSONObject("data") ?: return emptyList()
        val list = data.optJSONArray("song") ?: return emptyList()
        return parseSongArray(list).take(limit)
    }

    private fun parseSongArray(array: JSONArray): List<Song> {
        val out = ArrayList<Song>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val key = item.optString("key")
                .ifBlank { item.optString("songKey") }
                .ifBlank { item.optString("id") }
                .trim()
            val title = item.optString("title")
                .ifBlank { item.optString("name") }
                .trim()
            if (key.isEmpty() || title.isEmpty()) continue

            val artists = extractArtists(item)
            val thumb = item.optString("thumbnail")
                .ifBlank { item.optString("avatar") }
                .ifBlank { item.optString("image") }
                .replace("http://", "https://")
                .ifBlank { null }
            val durationSec = item.optInt("duration", 0).takeIf { it > 0 }
                ?: parseDurationTextToSec(item.optString("duration"))
            val durationText = durationSec?.let { sec ->
                String.format("%d:%02d", sec / 60, sec % 60)
            }

            out.add(
                Song(
                    videoId = SourceRegistry.trackKey(config.id, key),
                    title = title,
                    artist = artists.ifBlank { "Unknown Artist" },
                    thumbnailUrl = thumb,
                    durationText = durationText,
                    sourceQuality = "HIGH",
                ),
            )
        }
        return out
    }

    private fun extractArtists(item: JSONObject): String {
        item.optJSONArray("artists")?.let { arr ->
            val names = (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.optString("name")?.trim()?.takeIf { it.isNotEmpty() }
            }
            if (names.isNotEmpty()) return names.joinToString(", ")
        }
        return item.optString("artist")
            .ifBlank { item.optString("singer") }
            .ifBlank { item.optString("artists_names") }
            .trim()
    }

    private fun resolveViaGraphApi(trackId: String): SourceStream? {
        val url = "https://graph.nhaccuatui.com/v1/songs/$trackId"
        val body = fetchText(url) ?: return null
        val root = JSONObject(body)
        val data = root.optJSONObject("data") ?: root
        val streamUrls = data.optJSONArray("streamUrls") ?: data.optJSONArray("stream_urls")
        var bestUrl: String? = null
        var bestKbps = 128
        var bestCodec = "mp3"

        if (streamUrls != null) {
            for (i in 0 until streamUrls.length()) {
                val entry = streamUrls.optJSONObject(i) ?: continue
                val streamUrl = entry.optString("streamUrl")
                    .ifBlank { entry.optString("stream") }
                    .ifBlank { entry.optString("url") }
                    .trim()
                if (!streamUrl.startsWith("http")) continue
                val type = entry.optString("type").lowercase()
                val kbps = when {
                    type.contains("lossless") || type.contains("flac") -> 1411
                    type.contains("320") -> 320
                    else -> 128
                }
                if (bestUrl == null || kbps > bestKbps) {
                    bestUrl = streamUrl
                    bestKbps = kbps
                    bestCodec = if (kbps >= 1000) "flac" else "mp3"
                }
            }
        }

        if (bestUrl == null) {
            val direct = data.optString("location")
                .ifBlank { data.optString("streamUrl") }
                .trim()
            if (direct.startsWith("http")) {
                bestUrl = direct
                bestKbps = 320
                bestCodec = "mp3"
            }
        }

        val resolved = bestUrl ?: return null
        return SourceStream(
            url = resolved,
            format = StreamFormat(codec = bestCodec, kbps = bestKbps),
        )
    }

    private fun resolveViaLegacyXml(trackId: String): SourceStream? {
        val pageUrl = "https://www.nhaccuatui.com/bai-hat/$trackId.html"
        val html = fetchText(pageUrl) ?: return null
        val xmlMatch = XML_URL_REGEX.find(html)?.groupValues?.getOrNull(1) ?: return null
        val xml = fetchText(xmlMatch) ?: return null
        val hq = CDATA_LOCATION_HQ.find(xml)?.groupValues?.getOrNull(1)?.trim()
        val std = CDATA_LOCATION.find(xml)?.groupValues?.getOrNull(1)?.trim()
        val streamUrl = hq?.takeIf { it.startsWith("http") }
            ?: std?.takeIf { it.startsWith("http") }
            ?: return null
        val kbps = if (streamUrl == hq) 320 else 128
        return SourceStream(
            url = streamUrl,
            format = StreamFormat(codec = "mp3", kbps = kbps),
        )
    }

    private fun fetchText(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", "https://www.nhaccuatui.com/")
            .get()
            .build()
        return Http.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }

    private fun parseDurationTextToSec(raw: String): Int? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val m = parts[0].toIntOrNull() ?: return null
        val s = parts[1].toIntOrNull() ?: return null
        return (m * 60 + s).takeIf { it > 0 }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        val XML_URL_REGEX = Regex("""player\.peConfig\.xmlURL\s*=\s*"([^"]+)"""")
        val CDATA_LOCATION_HQ = Regex("""<locationHQ>\s*<!\[CDATA\[(.*?)\]\]>\s*</locationHQ>""")
        val CDATA_LOCATION = Regex("""<location>\s*<!\[CDATA\[(.*?)\]\]>\s*</location>""")
    }
}
