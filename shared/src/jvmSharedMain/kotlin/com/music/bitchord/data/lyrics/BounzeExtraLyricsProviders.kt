package com.music.bitchord.data.lyrics

import com.music.bitchord.data.Http
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URLEncoder

/**
 * Additional BOUNZE! Lyrics Providers integrated directly into the concurrent
 * LyricsRepository race:
 * 1. AMLL TTML DB (CC0 community syllable-synced TTML database)
 * 2. Spicy Lyrics (syllable & word-synced TTML/JSON API)
 * 3. Textyl (fast line-synced LRC JSON endpoint)
 * 4. Vagalume (large international pop/Latin/Eurovision lyrics archive)
 * 5. Lyrics.ovh (fast zero-key plain-text fallback)
 */
object BounzeExtraLyricsProviders {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun enc(s: String): String = URLEncoder.encode(s.trim(), "UTF-8")

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", LYRICS_AGENT)
            .header("Accept", "application/json, application/xml, text/plain, */*")
            .get()
            .build()
        return runCatching {
            Http.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    /**
     * AMLL TTML DB (Apple Music-like Lyrics CC0 database).
     * Queries AMLL search API and parses word/syllable-synced TTML directly through TtmlLyrics.
     */
    fun amllTtml(title: String, artist: String, durationMs: Long): List<LyricLine>? {
        val q = enc("$artist $title")
        val body = httpGet("https://api.amll.dev/api/v1/lyrics/search?q=$q") ?: return null
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return null
        val list = when (root) {
            is JsonArray -> root
            is JsonObject -> root["data"]?.jsonArray ?: root["results"]?.jsonArray ?: root["items"]?.jsonArray
            else -> null
        } ?: return null

        for (item in list.take(4)) {
            val obj = item as? JsonObject ?: continue
            val ttmlInline = obj["ttml"]?.jsonPrimitive?.contentOrNull
                ?: obj["content"]?.jsonPrimitive?.contentOrNull
            val ttmlText = when {
                !ttmlInline.isNullOrBlank() && ttmlInline.contains("<tt") -> ttmlInline
                else -> {
                    val rawUrl = obj["rawUrl"]?.jsonPrimitive?.contentOrNull
                        ?: obj["url"]?.jsonPrimitive?.contentOrNull
                        ?: obj["id"]?.jsonPrimitive?.contentOrNull?.let { id ->
                            "https://raw.githubusercontent.com/amll-dev/amll-ttml-db/main/raw-lyrics/$id"
                        }
                    rawUrl?.let(::httpGet)
                }
            }
            if (!ttmlText.isNullOrBlank()) {
                val parsed = TtmlLyrics.parse(ttmlText)
                if (!parsed.isNullOrEmpty()) return parsed
            }
        }
        return null
    }

    /**
     * Spicy Lyrics API (syllable/word-synced TTML & JSON).
     */
    fun spicyLyrics(title: String, artist: String, durationMs: Long, isrc: String?): List<LyricLine>? {
        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        val url = buildString {
            append("https://api.spicylyrics.org/query?title=")
            append(enc(title))
            append("&artist=")
            append(enc(artist))
            if (durSec > 0L) append("&duration=").append(durSec)
            if (!isrc.isNullOrBlank()) append("&isrc=").append(enc(isrc))
        }
        val body = httpGet(url) ?: return null
        if (body.trimStart().startsWith("<")) {
            return TtmlLyrics.parse(body)?.takeIf { it.isNotEmpty() }
        }
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val ttml = obj["ttml"]?.jsonPrimitive?.contentOrNull
            ?: obj["data"]?.let { (it as? JsonObject)?.get("ttml")?.jsonPrimitive?.contentOrNull }
        if (!ttml.isNullOrBlank()) {
            TtmlLyrics.parse(ttml)?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
            ?: obj["lrc"]?.jsonPrimitive?.contentOrNull
        if (!synced.isNullOrBlank()) {
            val parsed = LrcLib.parseLrc(synced)
            if (parsed.isNotEmpty()) return parsed
        }
        return null
    }

    /**
     * Textyl fast synced LRC JSON API.
     */
    fun textyl(title: String, artist: String): List<LyricLine>? {
        val q = enc("$artist $title")
        val body = httpGet("https://api.textyl.co/api/lyrics?q=$q") ?: return null
        val arr = runCatching { json.parseToJsonElement(body).jsonArray }.getOrNull() ?: return null
        val out = buildList {
            for (el in arr) {
                val o = el as? JsonObject ?: continue
                val sec = o["seconds"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: continue
                val txt = o["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (txt.isNotEmpty()) {
                    add(LyricLine(timeMs = (sec * 1000.0).toLong(), text = txt))
                }
            }
        }
        return out.takeIf { it.size >= 4 }
    }

    /**
     * Vagalume international lyrics database (plain-text fallback).
     */
    fun vagalume(title: String, artist: String): List<LyricLine>? {
        val url = "https://api.vagalume.com.br/search.php?art=${enc(artist)}&mus=${enc(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val mus = root["mus"]?.jsonArray?.firstOrNull() as? JsonObject ?: return null
        val text = mus["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (text.length < 24) return null
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LyricLine(timeMs = 0L, text = it) }
            .takeIf { it.size >= 4 }
    }

    /**
     * Lyrics.ovh universal zero-key plain lyrics fallback.
     */
    fun lyricsOvh(title: String, artist: String): List<LyricLine>? {
        val url = "https://api.lyrics.ovh/v1/${enc(artist)}/${enc(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val text = root["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (text.length < 24) return null
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("Paroles de la chanson", ignoreCase = true) }
            .map { LyricLine(timeMs = 0L, text = it) }
            .takeIf { it.size >= 4 }
    }
}
