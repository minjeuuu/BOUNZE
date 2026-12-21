package com.example.orng.online

import android.graphics.Bitmap
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Unified Multi-Source Animated Canvas, Video Cover & Artist Signature Engine for BOUNZE!.
 *
 * Combines four zero-login studio media resolvers with LRU caching and GIMP-style white-to-alpha
 * scanned ink extraction:
 *  1. Apple Music Editorial Motion Covers (HLS moving album covers & artist portraits)
 *  2. Tidal Public Embed Video Covers (square 1280x1280 MP4 looping album covers)
 *  3. Community Canvas Manifest (back-catalog curated motion canvas clips)
 *  4. Artist Signature API (`https://artistsignature.velixir.run/v1/signatures?artist=`)
 *     with server-matching license, SVG/PNG format, verification, and panoramic aspect ranking.
 */
object BounzeUnifiedCanvasAndSignatureEngine {

    private const val SIGNATURE_BASE = "https://artistsignature.velixir.run"
    private const val TIDAL_SEARCH = "https://api.tidal.com/v1/search"
    private const val TIDAL_EMBED_TOKEN = "vNVdglQOjFJJGG2U"
    private const val COMMUNITY_MANIFEST = "https://vivimusicanvas.mkmdevilmi.workers.dev/canvas.json"
    private const val CANVAS_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val SIG_CACHE_SIZE = 96
    private const val CANVAS_CACHE_SIZE = 128
    private const val COMMUNITY_TTL_MS = 30L * 60 * 1000

    data class CanvasArtworkResult(
        val url: String,
        val source: String,
        val title: String? = null,
        val artist: String? = null,
        val album: String? = null,
        val isSquareVideo: Boolean = false,
        val isHlsStream: Boolean = false,
    )

    data class ArtistSignatureAsset(
        val imageUrl: String,
        val aspect: Float,
        val format: String = "",
        val verification: String = "",
    )

    private class NullableBox<T>(val value: T?)

    private val sigCache = object : LinkedHashMap<String, NullableBox<ArtistSignatureAsset>>(SIG_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NullableBox<ArtistSignatureAsset>>) =
            size > SIG_CACHE_SIZE
    }

    private val canvasCache = object : LinkedHashMap<String, NullableBox<CanvasArtworkResult>>(CANVAS_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NullableBox<CanvasArtworkResult>>) =
            size > CANVAS_CACHE_SIZE
    }

    private val _signatureUpdates = MutableStateFlow(0)
    val signatureUpdates: StateFlow<Int> = _signatureUpdates

    private data class CommunityManifestEntry(
        val song: String,
        val artist: String,
        val album: String,
        val url: String,
    )

    @Volatile
    private var communityEntries: List<CommunityManifestEntry> = emptyList()

    @Volatile
    private var communityFetchedAtMs: Long = 0L

    private val tidalCountryCode: String by lazy {
        Locale.getDefault().country.takeIf { it.length == 2 }?.uppercase(Locale.ROOT) ?: "US"
    }

    /**
     * Resolves the best animated canvas or looping video cover for a track across
     * Apple Editorial -> Tidal 1280px Video Cover -> Community Canvas manifest.
     */
    suspend fun resolveTrackCanvas(
        title: String,
        artist: String,
        album: String? = null,
    ): CanvasArtworkResult? = withContext(Dispatchers.IO) {
        if (title.isBlank() || artist.isBlank()) return@withContext null
        val key = "trk|${normalizeForMatch(title)}|${normalizeForMatch(artist)}|${normalizeForMatch(album.orEmpty())}"
        synchronized(canvasCache) { canvasCache[key] }?.let { return@withContext it.value }

        val appleUrl: String? = runCatching {
            val targetAlbum = album?.takeIf { it.isNotBlank() } ?: title
            BounzeAppleEditorialCatalog.album(targetAlbum, artist)?.motionUrl
                ?.takeIf { it.startsWith("http") }
        }.getOrNull()
        val resolved = if (appleUrl != null) {
            CanvasArtworkResult(
                url = appleUrl,
                source = "APPLE_MOTION",
                title = title,
                artist = artist,
                album = album,
                isHlsStream = appleUrl.contains(".m3u8", ignoreCase = true),
            )
        } else {
            searchTidalTrackVideoCover(title, artist, album)
                ?: searchCommunityTrackCanvas(title, artist, album)
        }

        synchronized(canvasCache) { canvasCache[key] = NullableBox(resolved) }
        resolved
    }

    /**
     * Resolves an animated album video cover across Apple Editorial -> Tidal Album Video -> Community Manifest.
     */
    suspend fun resolveAlbumCanvas(
        album: String,
        artist: String,
    ): CanvasArtworkResult? = withContext(Dispatchers.IO) {
        if (album.isBlank() || artist.isBlank()) return@withContext null
        val key = "alb|${normalizeForMatch(album)}|${normalizeForMatch(artist)}"
        synchronized(canvasCache) { canvasCache[key] }?.let { return@withContext it.value }

        val appleUrl = runCatching {
            BounzeAppleEditorialCatalog.album(album, artist)?.motionUrl
                ?.takeIf { it.startsWith("http") }
        }.getOrNull()

        val resolved = if (appleUrl != null) {
            CanvasArtworkResult(
                url = appleUrl,
                source = "APPLE_MOTION",
                title = album,
                artist = artist,
                album = album,
                isHlsStream = appleUrl.contains(".m3u8", ignoreCase = true),
            )
        } else {
            searchTidalAlbumVideoCover(album, artist)
                ?: searchCommunityAlbumCanvas(album, artist)
        }

        synchronized(canvasCache) { canvasCache[key] = NullableBox(resolved) }
        resolved
    }

    /**
     * Exact Artist Signature API lookup (`GET /v1/signatures?artist=<name>`) with license,
     * SVG/PNG format, verification tier, and panoramic aspect ratio scoring.
     */
    suspend fun fetchArtistSignature(
        artistName: String,
        baseUrl: String = SIGNATURE_BASE,
    ): ArtistSignatureAsset? = withContext(Dispatchers.IO) {
        val normName = artistName.trim().lowercase(Locale.ROOT)
        if (normName.isEmpty()) return@withContext null
        val cleanBase = baseUrl.trim().trimEnd('/')
        val key = "$cleanBase\n$normName"
        synchronized(sigCache) { sigCache[key] }?.let { return@withContext it.value }

        val enc = URLEncoder.encode(artistName.trim(), "UTF-8")
        val body = httpGet("$cleanBase/v1/signatures?artist=$enc", mapOf("Accept" to "application/json"), timeoutMs = 4_500)
        val parsed = if (body != null) parseSignatureResponse(body, cleanBase) else null

        synchronized(sigCache) { sigCache[key] = NullableBox(parsed) }
        _signatureUpdates.value = _signatureUpdates.value + 1
        parsed
    }

    suspend fun checkSignatureServiceHealth(baseUrl: String = SIGNATURE_BASE): Boolean = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://") && !cleanBase.startsWith("https://")) return@withContext false
        runCatching {
            val conn = (URL("$cleanBase/v1/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
                setRequestProperty("User-Agent", CANVAS_UA)
            }
            try {
                conn.responseCode in 200..299
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    internal fun parseSignatureResponse(body: String, baseUrl: String): ArtistSignatureAsset? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (!root.has("signatures") && root.has("matches")) return null
        val signatures = root.optJSONArray("signatures") ?: return null
        var best: ArtistSignatureAsset? = null
        var bestScore = Int.MIN_VALUE
        var bestArea = -1L

        for (i in 0 until signatures.length()) {
            val sig = signatures.optJSONObject(i) ?: continue
            val rawUrl = extractSignatureUrl(sig) ?: continue
            val fullUrl = if (rawUrl.startsWith("/")) "$baseUrl$rawUrl" else rawUrl
            val score = rankSignatureCandidate(sig, fullUrl)
            val area = extractSignatureArea(sig)
            if (best == null || score > bestScore || (score == bestScore && area > bestArea)) {
                bestScore = score
                bestArea = area
                best = ArtistSignatureAsset(
                    imageUrl = fullUrl,
                    aspect = extractSignatureAspect(sig),
                    format = extractSignatureFormat(sig, fullUrl),
                    verification = sig.optString("verification").lowercase(Locale.ROOT),
                )
            }
        }
        return best
    }

    private fun extractSignatureUrl(sig: JSONObject): String? {
        sig.optJSONObject("asset")?.optString("url")?.takeIf { it.startsWith("http") || it.startsWith("/") }?.let { return it }
        sig.optString("asset").takeIf { it.startsWith("http") || it.startsWith("/") }?.let { return it }
        sig.optString("url").takeIf { it.startsWith("http") || it.startsWith("/") }?.let { return it }
        sig.optString("original_url").takeIf { it.startsWith("http") }?.let { return it }
        sig.optString("originalUrl").takeIf { it.startsWith("http") }?.let { return it }
        return null
    }

    private fun extractSignatureFormat(sig: JSONObject, url: String): String {
        sig.optJSONObject("asset")?.optString("format")?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }?.let { return it }
        sig.optString("format").lowercase(Locale.ROOT).takeIf { it.isNotBlank() }?.let { return it }
        return url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
    }

    private fun extractSignatureAspect(sig: JSONObject): Float {
        val asset = sig.optJSONObject("asset")
        val w = sig.optInt("width").takeIf { it > 0 } ?: asset?.optInt("width")?.takeIf { it > 0 } ?: return 2.4f
        val h = sig.optInt("height").takeIf { it > 0 } ?: asset?.optInt("height")?.takeIf { it > 0 } ?: return 2.4f
        return (w.toFloat() / h.toFloat()).coerceIn(0.4f, 8.0f)
    }

    private fun extractSignatureArea(sig: JSONObject): Long {
        val asset = sig.optJSONObject("asset")
        val w = sig.optInt("width").takeIf { it > 0 } ?: asset?.optInt("width")?.takeIf { it > 0 } ?: 0
        val h = sig.optInt("height").takeIf { it > 0 } ?: asset?.optInt("height")?.takeIf { it > 0 } ?: 0
        return w.toLong() * h.toLong()
    }

    private fun rankSignatureCandidate(sig: JSONObject, url: String): Int {
        val status = sig.optJSONObject("license")?.optString("status").orEmpty().lowercase(Locale.ROOT)
        val licenseScore = when (status) {
            "known" -> 2
            "requires_review" -> 1
            else -> 0
        }
        val formatScore = when (extractSignatureFormat(sig, url)) {
            "svg" -> 2
            "png" -> 1
            else -> 0
        }
        val verScore = when (sig.optString("verification").lowercase(Locale.ROOT)) {
            "artist_verified" -> 3
            "verified" -> 2
            "unverified" -> 1
            else -> 0
        }
        val panoramicBonus = if (extractSignatureAspect(sig) >= 1.4f) 1 else 0
        return licenseScore * 1000 + formatScore * 100 + verScore * 10 + panoramicBonus
    }

    /**
     * GIMP-style White-to-Alpha Scanned Signature Ink Converter.
     * Converts dark pen strokes on white paper into crisp white-on-transparent strokes for dark headers.
     * Safely copies hardware bitmaps to ARGB_8888 first so Android 8+ never throws on getPixels().
     */
    fun convertScannedSignatureToWhiteInk(input: Bitmap): Bitmap {
        val w = input.width
        val h = input.height
        if (w <= 0 || h <= 0 || w.toLong() * h > 4_000_000L) return input

        val safeInput = if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input.config == Bitmap.Config.HARDWARE) ||
            input.config != Bitmap.Config.ARGB_8888
        ) {
            runCatching { input.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return input
        } else {
            input
        }

        val pixels = IntArray(w * h)
        runCatching { safeInput.getPixels(pixels, 0, w, 0, 0, w, h) }.onFailure { return input }

        var paperCount = 0
        for (px in pixels) {
            if (pixelLuma(px) >= 0.92f) paperCount++
        }
        if (paperCount.toFloat() / pixels.size < 0.55f) return input

        for (i in pixels.indices) {
            val px = pixels[i]
            val inAlpha = (px ushr 24) / 255f
            if (inAlpha <= 0f) continue
            val darkness = 1f - pixelLuma(px)
            if (darkness <= 0f) {
                pixels[i] = 0
                continue
            }
            val outAlpha = (darkness * inAlpha * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (outAlpha shl 24) or 0x00FFFFFF
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun pixelLuma(pixel: Int): Float {
        val r = ((pixel ushr 16) and 0xFF) / 255f
        val g = ((pixel ushr 8) and 0xFF) / 255f
        val b = (pixel and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    private fun searchTidalTrackVideoCover(title: String, artist: String, album: String?): CanvasArtworkResult? {
        val q = if (album.isNullOrBlank()) "$artist $title" else "$album $artist $title"
        val url = "$TIDAL_SEARCH?query=${enc(q)}&limit=10&types=TRACKS&countryCode=$tidalCountryCode"
        val body = httpGet(url, mapOf("X-Tidal-Token" to TIDAL_EMBED_TOKEN, "User-Agent" to CANVAS_UA)) ?: return null
        val items = runCatching {
            JSONObject(body).optJSONObject("tracks")?.optJSONArray("items")
        }.getOrNull() ?: return null

        for (i in 0 until items.length()) {
            val track = items.optJSONObject(i) ?: continue
            val trackTitle = track.optString("title").takeIf { it.isNotBlank() } ?: continue
            val artists = extractTidalArtistNames(track.optJSONArray("artists"))
            if (!isStrictTidalMatch(trackTitle, artists, title, artist)) continue

            val albumObj = track.optJSONObject("album")
            val coverId = albumObj?.optString("videoCover").orEmpty()
            val videoUrl = buildTidalVideoUrl(coverId) ?: continue
            return CanvasArtworkResult(
                url = videoUrl,
                source = "TIDAL_VIDEO_COVER",
                title = trackTitle,
                artist = artists.joinToString(", ").ifBlank { null },
                album = albumObj?.optString("title")?.takeIf { it.isNotBlank() },
                isSquareVideo = true,
            )
        }
        return null
    }

    private fun searchTidalAlbumVideoCover(album: String, artist: String): CanvasArtworkResult? {
        val url = "$TIDAL_SEARCH?query=${enc("$album $artist")}&limit=10&types=ALBUMS&countryCode=$tidalCountryCode"
        val body = httpGet(url, mapOf("X-Tidal-Token" to TIDAL_EMBED_TOKEN, "User-Agent" to CANVAS_UA)) ?: return null
        val items = runCatching {
            JSONObject(body).optJSONObject("albums")?.optJSONArray("items")
        }.getOrNull() ?: return null

        for (i in 0 until items.length()) {
            val rec = items.optJSONObject(i) ?: continue
            val recTitle = rec.optString("title").takeIf { it.isNotBlank() } ?: continue
            val artists = extractTidalArtistNames(rec.optJSONArray("artists"))
            if (!isStrictTidalMatch(recTitle, artists, album, artist)) continue
            val coverId = rec.optString("videoCover").orEmpty()
            val videoUrl = buildTidalVideoUrl(coverId) ?: continue
            return CanvasArtworkResult(
                url = videoUrl,
                source = "TIDAL_VIDEO_COVER",
                title = recTitle,
                artist = artists.joinToString(", ").ifBlank { null },
                album = recTitle,
                isSquareVideo = true,
            )
        }
        return null
    }

    private fun buildTidalVideoUrl(id: String): String? {
        val parts = id.trim().split("-")
        if (parts.size != 5) return null
        return "https://resources.tidal.com/videos/${parts.joinToString("/")}/1280x1280.mp4"
    }

    private fun extractTidalArtistNames(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val n = arr.optJSONObject(i)?.optString("name").orEmpty().trim()
                if (n.isNotBlank()) add(n)
            }
        }
    }

    private fun isStrictTidalMatch(
        gotName: String,
        gotArtists: List<String>,
        wantName: String,
        wantArtist: String,
    ): Boolean {
        if (normalizeForMatch(gotName) != normalizeForMatch(wantName)) return false
        val wanted = splitArtists(wantArtist)
        val credited = gotArtists.map { normalizeForMatch(it) }.filter { it.isNotBlank() }
        if (wanted.isEmpty() || credited.isEmpty()) return false
        return wanted.all { w -> credited.any { it == w } }
    }

    private fun searchCommunityTrackCanvas(title: String, artist: String, album: String?): CanvasArtworkResult? {
        val index = loadCommunityManifest().ifEmpty { return null }
        val wantTitle = normalizeForMatch(title)
        val wantArtist = normalizeForMatch(artist)
        val wantAlbum = album?.let { normalizeForMatch(it) }.orEmpty()

        val hit = index.firstOrNull { entry ->
            val song = normalizeForMatch(entry.song)
            val credited = normalizeForMatch(entry.artist)
            val listed = normalizeForMatch(entry.album)
            val titleOk = song.isNotBlank() && (wantTitle.contains(song) || song.contains(wantTitle))
            val artistOk = credited.isNotBlank() && (wantArtist.contains(credited) || credited.contains(wantArtist))
            val albumOk = listed.isBlank() || wantAlbum.isBlank() || listed == wantAlbum
            titleOk && artistOk && albumOk
        } ?: return null

        return CanvasArtworkResult(
            url = hit.url,
            source = "COMMUNITY_CANVAS",
            title = hit.song,
            artist = hit.artist,
            album = hit.album.takeIf { it.isNotBlank() },
            isHlsStream = hit.url.contains(".m3u8", ignoreCase = true),
        )
    }

    private fun searchCommunityAlbumCanvas(album: String, artist: String): CanvasArtworkResult? {
        val index = loadCommunityManifest().ifEmpty { return null }
        val wantAlbum = normalizeForMatch(album)
        val wantArtist = normalizeForMatch(artist)
        if (wantAlbum.isBlank()) return null

        val hit = index.firstOrNull { entry ->
            val listed = normalizeForMatch(entry.album)
            val credited = normalizeForMatch(entry.artist)
            listed == wantAlbum && credited.isNotBlank() && (wantArtist.contains(credited) || credited.contains(wantArtist))
        } ?: return null

        return CanvasArtworkResult(
            url = hit.url,
            source = "COMMUNITY_CANVAS",
            title = hit.album,
            artist = hit.artist,
            album = hit.album,
            isHlsStream = hit.url.contains(".m3u8", ignoreCase = true),
        )
    }

    @Synchronized
    private fun loadCommunityManifest(): List<CommunityManifestEntry> {
        val now = System.currentTimeMillis()
        if (communityEntries.isNotEmpty() && now - communityFetchedAtMs < COMMUNITY_TTL_MS) {
            return communityEntries
        }
        val body = httpGet(COMMUNITY_MANIFEST, mapOf("User-Agent" to CANVAS_UA), timeoutMs = 4_500)
        if (body == null) {
            communityFetchedAtMs = now
            return communityEntries
        }
        val parsed = runCatching {
            val items = JSONObject(body).optJSONArray("items") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until items.length()) {
                    val o = items.optJSONObject(i) ?: continue
                    val song = o.optString("song").takeIf { it.isNotBlank() } ?: continue
                    val artist = o.optString("artist").takeIf { it.isNotBlank() } ?: continue
                    val url = o.optString("url").takeIf { it.startsWith("http") } ?: continue
                    add(CommunityManifestEntry(song = song, artist = artist, album = o.optString("album"), url = url))
                }
            }
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) communityEntries = parsed
        communityFetchedAtMs = now
        return communityEntries
    }

    private fun normalizeForMatch(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("[^\\p{L}\\p{Nd}]+"), " ")
            .trim()
    }

    private fun splitArtists(raw: String): List<String> {
        return raw.split(Regex("\\s*(?:,|&|feat\\.?|ft\\.?|x|×|\\+)\\s*", RegexOption.IGNORE_CASE))
            .map { normalizeForMatch(it) }
            .filter { it.isNotBlank() }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGet(urlStr: String, headers: Map<String, String>, timeoutMs: Int = 4_000): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
                setRequestProperty("User-Agent", CANVAS_UA)
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
