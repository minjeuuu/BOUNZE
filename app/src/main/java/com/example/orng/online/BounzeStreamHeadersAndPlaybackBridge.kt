package com.example.orng.online

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class RegisteredStreamMetadata(
    val headers: Map<String, String>,
    val providerName: String,
    val registeredAtMs: Long = System.currentTimeMillis()
)

object BounzeStreamHeaderRegistry {

    private const val MAX_ENTRIES = 320
    private val byFullUrl = ConcurrentHashMap<String, RegisteredStreamMetadata>()
    private val byHostPath = ConcurrentHashMap<String, RegisteredStreamMetadata>()

    private const val DEFAULT_BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun register(url: String?, headers: Map<String, String>, providerName: String = "") {
        if (url.isNullOrBlank()) return
        val cleanUrl = url.trim()
        val entry = RegisteredStreamMetadata(
            headers = headers.filterKeys { it.isNotBlank() }.filterValues { it.isNotBlank() },
            providerName = providerName
        )
        byFullUrl[cleanUrl] = entry
        val hp = extractHostPathKey(cleanUrl)
        if (hp.isNotBlank()) {
            byHostPath[hp] = entry
        }
        if (byFullUrl.size > MAX_ENTRIES) {
            val oldest = byFullUrl.entries.sortedBy { it.value.registeredAtMs }.take(80)
            oldest.forEach { byFullUrl.remove(it.key) }
        }
        if (byHostPath.size > MAX_ENTRIES) {
            val oldest = byHostPath.entries.sortedBy { it.value.registeredAtMs }.take(80)
            oldest.forEach { byHostPath.remove(it.key) }
        }
    }

    fun headersForUrl(url: String?): Map<String, String> {
        if (url.isNullOrBlank()) return emptyMap()
        val cleanUrl = url.trim()
        byFullUrl[cleanUrl]?.let { if (it.headers.isNotEmpty()) return it.headers }
        val hp = extractHostPathKey(cleanUrl)
        if (hp.isNotBlank()) {
            byHostPath[hp]?.let { if (it.headers.isNotEmpty()) return it.headers }
        }
        return inferDefaultHeadersForHost(cleanUrl)
    }

    fun providerForUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val cleanUrl = url.trim()
        byFullUrl[cleanUrl]?.providerName?.takeIf { it.isNotBlank() }?.let { return it }
        val hp = extractHostPathKey(cleanUrl)
        if (hp.isNotBlank()) {
            byHostPath[hp]?.providerName?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    fun enrichOkHttpRequest(request: Request): Request {
        val extra = headersForUrl(request.url.toString())
        if (extra.isEmpty()) return request
        val builder = request.newBuilder()
        extra.forEach { (k, v) -> builder.header(k, v) }
        return builder.build()
    }

    @OptIn(UnstableApi::class)
    fun applyHeadersToDataSpec(dataSpec: DataSpec): DataSpec {
        val url = dataSpec.uri.toString()
        val extra = headersForUrl(url)
        if (extra.isEmpty()) return dataSpec
        val merged = LinkedHashMap<String, String>(extra.size + dataSpec.httpRequestHeaders.size)
        merged.putAll(dataSpec.httpRequestHeaders)
        merged.putAll(extra)
        return dataSpec.buildUpon()
            .setHttpRequestHeaders(merged)
            .build()
    }

    private fun extractHostPathKey(url: String): String {
        return runCatching {
            val parsed = Uri.parse(url)
            val host = parsed.host?.lowercase(Locale.ROOT).orEmpty()
            val path = parsed.path.orEmpty()
            if (host.isBlank()) "" else "$host$path"
        }.getOrDefault("")
    }

    private fun inferDefaultHeadersForHost(url: String): Map<String, String> {
        val lower = url.lowercase(Locale.ROOT)
        return when {
            lower.contains("bilivideo.") || lower.contains("bilibili.com") || lower.contains("hdslb.com") -> mapOf(
                "User-Agent" to DEFAULT_BROWSER_UA,
                "Referer" to "https://www.bilibili.com/",
                "Origin" to "https://www.bilibili.com"
            )
            lower.contains("kugou.com") -> mapOf(
                "User-Agent" to DEFAULT_BROWSER_UA,
                "Referer" to "https://www.kugou.com/"
            )
            lower.contains("music.126.net") || lower.contains("music.163.com") -> mapOf(
                "User-Agent" to DEFAULT_BROWSER_UA,
                "Referer" to "https://music.163.com/"
            )
            lower.contains("kuwo.cn") || lower.contains("sycdn.kuwo.cn") -> mapOf(
                "User-Agent" to DEFAULT_BROWSER_UA,
                "Referer" to "https://www.kuwo.cn/"
            )
            else -> emptyMap()
        }
    }
}

@OptIn(UnstableApi::class)
class BounzeHeaderAwareDataSource(
    private val upstream: DataSource
) : DataSource {

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val enriched = BounzeStreamHeaderRegistry.applyHeadersToDataSpec(dataSpec)
        return upstream.open(enriched)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return upstream.read(buffer, offset, length)
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        upstream.close()
    }
}

@OptIn(UnstableApi::class)
class BounzeHeaderAwareDataSourceFactory(
    private val upstreamFactory: DataSource.Factory
) : DataSource.Factory {
    override fun createDataSource(): DataSource =
        BounzeHeaderAwareDataSource(upstreamFactory.createDataSource())
}

data class RememberedPlaybackMeta(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Long = 0L,
    val thumbnailUrl: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

object BounzeMultiSourceMediaBridge {

    private val rememberedItems = ConcurrentHashMap<String, RememberedPlaybackMeta>()

    fun rememberPlaybackItem(
        videoId: String,
        title: String,
        artist: String,
        album: String = "",
        durationSec: Long = 0L,
        thumbnailUrl: String = ""
    ) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isBlank()) return
        val key = videoId.trim().ifBlank { "search_ms_${(cleanArtist + "|" + cleanTitle).hashCode()}" }
        rememberedItems[key] = RememberedPlaybackMeta(
            videoId = key,
            title = cleanTitle,
            artist = cleanArtist,
            album = album.trim(),
            durationSec = durationSec.coerceAtLeast(0L),
            thumbnailUrl = thumbnailUrl.trim()
        )
        if (rememberedItems.size > 200) {
            val oldest = rememberedItems.entries.sortedBy { it.value.savedAtMs }.take(50)
            oldest.forEach { rememberedItems.remove(it.key) }
        }
    }

    fun getRememberedPlaybackItem(videoId: String): RememberedPlaybackMeta? {
        if (videoId.isBlank()) return null
        return rememberedItems[videoId.trim()]
    }

    private val asianOrArchivalCatalogTokens = listOf(
        "r1se", "unine", "into1", "ixform", "the9", "bonbon girls", "rocket girls",
        "naniwa danshi", "hikaru genji", "chuang", "produce camp", "youth with you",
        "wajijiwa", "x-nine", "nine percent", "tfboys", "tnt", "junior eurovision", "jesc"
    )

    fun shouldPreferMultiSourceFirst(
        videoId: String,
        title: String,
        artist: String,
        albumTitle: String? = null
    ): Boolean {
        if (videoId.isBlank() || videoId.startsWith("search_")) return true
        val combined = "$artist $title ${albumTitle.orEmpty()}".lowercase(Locale.ROOT)
        if (BounzeMultiSourceAudioResolver.containsCjkOrAsianScript(combined)) return true
        return asianOrArchivalCatalogTokens.any { it in combined }
    }

    fun isCandidateTitleAndArtistValid(
        requestedTitle: String,
        requestedArtist: String,
        expectedDurationSec: Long,
        candidateTitle: String,
        candidateArtist: String,
        candidateDurationSec: Long
    ): Boolean {
        val query = AudioResolutionQuery(
            title = requestedTitle,
            artist = requestedArtist,
            expectedDurationSec = expectedDurationSec
        )
        return BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
            query = query,
            candidateTitle = candidateTitle,
            candidateArtist = candidateArtist,
            candidateDurationSec = candidateDurationSec
        ) >= 68
    }

    suspend fun resolveVerifiedAudioForItem(
        videoId: String,
        title: String,
        artist: String,
        albumTitle: String? = null,
        expectedDurationSec: Long = 0L,
        isrc: String? = null
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val directHit = runCatching {
            BounzeMultiSourceAudioResolver.resolveDirectByCatalogId(
                videoId = videoId,
                title = title.trim(),
                artist = artist.trim(),
                durationSec = expectedDurationSec.coerceAtLeast(0L)
            )
        }.getOrNull()
        if (directHit != null && probePlayableStream(directHit.streamUrl, directHit.headers)) {
            BounzeStreamHeaderRegistry.register(directHit.streamUrl, directHit.headers, directHit.providerName)
            return@withContext directHit
        }

        val query = AudioResolutionQuery(
            title = title.trim(),
            artist = artist.trim(),
            albumTitle = albumTitle?.trim()?.takeIf { it.isNotBlank() },
            expectedDurationSec = expectedDurationSec.coerceAtLeast(0L),
            isrc = isrc?.trim()?.takeIf { it.isNotBlank() }
        )
        val primary = BounzeMultiSourceAudioResolver.resolveBestPlayableAudio(query)
        if (primary != null && probePlayableStream(primary.streamUrl, primary.headers)) {
            BounzeStreamHeaderRegistry.register(primary.streamUrl, primary.headers, primary.providerName)
            return@withContext primary
        }

        val orderedFallbacks: List<() -> ResolvedAudioStream?> = listOf(
            { BounzeMultiSourceAudioResolver.resolveFromBilibili(query) },
            { BounzeMultiSourceAudioResolver.resolveFromKuGou(query) },
            { BounzeMultiSourceAudioResolver.resolveFromNetEase(query) },
            { BounzeMultiSourceAudioResolver.resolveFromKuWo(query) },
            { BounzeMultiSourceAudioResolver.resolveFromPiped(query) },
            { BounzeMultiSourceAudioResolver.resolveFromInvidious(query) },
            { BounzeMultiSourceAudioResolver.resolveFromInternetArchive(query) },
            { BounzeMultiSourceAudioResolver.resolveFromAudius(query) }
        )

        for (resolver in orderedFallbacks) {
            val candidate = runCatching { resolver() }.getOrNull() ?: continue
            if (primary != null && candidate.streamUrl == primary.streamUrl) continue
            if (probePlayableStream(candidate.streamUrl, candidate.headers)) {
                BounzeStreamHeaderRegistry.register(candidate.streamUrl, candidate.headers, candidate.providerName)
                return@withContext candidate
            }
        }
        null
    }

    fun probePlayableStream(urlStr: String, headers: Map<String, String>): Boolean {
        if (!urlStr.startsWith("http")) return false
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 5500
                readTimeout = 6000
                setRequestProperty("Range", "bytes=0-1023")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            val ct = conn.contentType.orEmpty().lowercase(Locale.ROOT)
            val isHtmlError = ct.contains("text/html") || ct.contains("application/json")
            (code in 200..299 || code == 206) && !isHtmlError
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }
}
