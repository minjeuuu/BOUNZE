package com.music.bitchord.data.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.abs

/**
 * High-resolution fallback artist logo finder + automatic clean background remover.
 *
 * Priority chain when Apple Music has no transparent `artistLogo`:
 * 1. TheAudioDB official transparent PNG logo (`strArtistLogo`)
 * 2. Wikidata P154 / Wikimedia Commons official artist wordmark (strictly filtered for music entities)
 * 3. Fandom / Kpop Wiki / Kprofiles latest official group/artist logo (ATEEZ, CRAVITY, R1SE, UNINE, etc.)
 * 4. Automatic corner-floodfill + soft-alpha matte background remover whenever a fetched logo
 *    is opaque (solid white, black, or flat studio backdrop), saving a crisp transparent PNG to cache.
 */
object BounzeArtistLogoFallback {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val API_UA = "BOUNZE/1.2.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    @Volatile
    private var appCacheDir: File? = null

    fun init(context: Context) {
        appCacheDir = File(context.cacheDir, "bounze_artist_logos").apply { mkdirs() }
    }

    data class FallbackLogo(
        val url: String,
        val aspect: Float,
    )

    suspend fun findFallbackLogo(artistName: String): FallbackLogo? = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.length < 2) return@withContext null

        val candidateUrl = searchFanartClearLogo(clean)
            ?: searchAudioDbLogo(clean)
            ?: searchWikimediaLogo(clean)
            ?: searchFandomKpopLogo(clean)
            ?: return@withContext null

        if (isBlockedSiteLogo(candidateUrl)) return@withContext null
        processLogoForTransparency(candidateUrl)
    }

    private fun isBlockedSiteLogo(url: String): Boolean {
        val low = url.lowercase(Locale.ROOT)
        return listOf(
            "kprofiles", "site-logo", "sitelogo", "header-logo", "header_logo",
            "wordpress", "wp-content/themes", "gravatar", "favicon",
            "fandom_logo", "wikia_logo", "wiki-wordmark", "site-wordmark",
            "university", "college",
        ).any { low.contains(it) }
    }

    private fun searchFanartClearLogo(artistName: String): String? {
        val mbBody = httpGet(
            "https://musicbrainz.org/ws/2/artist/?query=artist:%22${enc(artistName)}%22&fmt=json&limit=3",
        ) ?: return null
        val artists = runCatching { JSONObject(mbBody).optJSONArray("artists") }.getOrNull() ?: return null
        val targetNorm = norm(artistName)
        var mbid: String? = null
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val name = a.optString("name")
            val score = a.optInt("score", 0)
            if (norm(name) == targetNorm || score >= 95) {
                mbid = a.optString("id").takeIf { it.length >= 32 }
                if (mbid != null) break
            }
        }
        val id = mbid ?: return null
        // Query Fanart.tv v3.2 music endpoint for HD transparent ClearLOGO
        val fanartBody = httpGet("https://webservice.fanart.tv/v3.2/music/$id") ?: return null
        val root = runCatching { JSONObject(fanartBody) }.getOrNull() ?: return null
        val hdLogos = root.optJSONArray("hdmusiclogo") ?: root.optJSONArray("musiclogo") ?: return null
        for (i in 0 until hdLogos.length()) {
            val url = hdLogos.optJSONObject(i)?.optString("url")?.takeIf { it.startsWith("http") }
            if (url != null) return url
        }
        return null
    }

    private fun searchAudioDbLogo(artistName: String): String? {
        val body = httpGet("https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(artistName)}") ?: return null
        val artists = runCatching { JSONObject(body).optJSONArray("artists") }.getOrNull() ?: return null
        val targetNorm = norm(artistName)
        for (i in 0 until artists.length()) {
            val obj = artists.optJSONObject(i) ?: continue
            val name = obj.optString("strArtist")
            if (norm(name) != targetNorm) continue
            val logo = obj.optString("strArtistLogo").takeIf { it.startsWith("http") }
            if (logo != null) return logo
        }
        return null
    }

    private fun searchWikimediaLogo(artistName: String): String? {
        val searchBody = httpGet(
            "https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${enc(artistName)}" +
                "&language=en&format=json&limit=5",
        ) ?: return null
        val results = runCatching { JSONObject(searchBody).optJSONArray("search") }.getOrNull() ?: return null
        val musicKeywords = listOf(
            "singer", "band", "group", "musician", "rapper", "songwriter",
            "boy band", "girl group", "pop", "k-pop", "c-pop", "j-pop", "duo", "vocalist", "artist", "dj",
        )
        val badKeywords = listOf("university", "college", "company", "municipality", "football", "bank", "airline")
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val desc = item.optString("description").lowercase(Locale.ROOT)
            if (badKeywords.any { desc.contains(it) }) continue
            if (desc.isNotBlank() && musicKeywords.none { desc.contains(it) }) continue
            val qid = item.optString("id").takeIf { it.startsWith("Q") } ?: continue
            val entityBody = httpGet("https://www.wikidata.org/wiki/Special:EntityData/$qid.json") ?: continue
            val fileName = runCatching {
                val claims = JSONObject(entityBody)
                    .optJSONObject("entities")
                    ?.optJSONObject(qid)
                    ?.optJSONObject("claims")
                claims?.optJSONArray("P154")
                    ?.optJSONObject(0)
                    ?.optJSONObject("mainsnak")
                    ?.optJSONObject("datavalue")
                    ?.optString("value")
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: continue

            val resolved = resolveCommonsFileUrl(fileName)
            if (resolved != null && !resolved.lowercase(Locale.ROOT).contains("university")) {
                return resolved
            }
        }
        return null
    }

    private fun resolveCommonsFileUrl(fileName: String): String? {
        val normalized = if (fileName.startsWith("File:", ignoreCase = true)) fileName else "File:$fileName"
        val body = httpGet(
            "https://commons.wikimedia.org/w/api.php?action=query&titles=${enc(normalized)}" +
                "&prop=imageinfo&iiprop=url&iiurlwidth=1000&format=json",
        ) ?: return null
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
            val key = pages.keys().next()
            val info = pages.optJSONObject(key)?.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@runCatching null
            info.optString("thumburl").takeIf { it.startsWith("http") }
                ?: info.optString("url").takeIf { it.startsWith("http") }
        }.getOrNull()
    }

    private fun searchFandomKpopLogo(artistName: String): String? {
        val wikis = listOf(
            "https://kpop.fandom.com",
            "https://cpop.fandom.com",
            "https://jpop.fandom.com",
        )
        for (wiki in wikis) {
            val apiUrl = "$wiki/api.php?action=query&list=allimages&aifrom=${enc(artistName)}&ailimit=12&format=json"
            val body = httpGet(apiUrl) ?: continue
            val images = runCatching { JSONObject(body).optJSONObject("query")?.optJSONArray("allimages") }.getOrNull()
                ?: continue
            val target = norm(artistName)
            var bestUrl: String? = null
            var bestScore = -1
            for (i in 0 until images.length()) {
                val img = images.optJSONObject(i) ?: continue
                val name = img.optString("name")
                val url = img.optString("url")
                if (!url.startsWith("http") || isBlockedSiteLogo(url)) continue
                val low = name.lowercase(Locale.ROOT)
                if (!low.contains("logo")) continue
                if (!norm(name).startsWith(target) && !norm(name).contains("${target}logo")) continue
                var score = 10
                if (low.endsWith(".png") || low.endsWith(".svg") || low.endsWith(".webp")) score += 20
                if (low.contains("transparent") || low.contains("wordmark") || low.contains("official")) score += 15
                if (low.contains("2024") || low.contains("2025") || low.contains("2026")) score += 25
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = url
                }
            }
            if (bestUrl != null) return bestUrl
        }
        return null
    }

    /**
     * Downloads [url], inspects its corners for opacity, and when opaque runs
     * an automatic corner-floodfill + soft-alpha matte removal, writing a clean
     * transparent PNG to cache so Coil renders it cleanly over artist hero art.
     */
    private fun processLogoForTransparency(url: String): FallbackLogo {
        if (url.substringBefore('?').endsWith(".svg", ignoreCase = true)) {
            return FallbackLogo(url = url, aspect = 2.6f)
        }
        val cacheDir = appCacheDir
        val hash = sha256(url).take(20)
        val cachedFile = cacheDir?.let { File(it, "logo_$hash.png") }
        if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 128L) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(cachedFile.absolutePath, opts)
            val aspect = if (opts.outWidth > 0 && opts.outHeight > 0) {
                opts.outWidth.toFloat() / opts.outHeight.toFloat()
            } else {
                2.4f
            }
            return FallbackLogo(url = cachedFile.toURI().toString(), aspect = aspect)
        }

        val bytes = httpGetBytes(url) ?: return FallbackLogo(url = url, aspect = 2.4f)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return FallbackLogo(url = url, aspect = 2.4f)
        val w = decoded.width
        val h = decoded.height
        if (w <= 4 || h <= 4) {
            decoded.recycle()
            return FallbackLogo(url = url, aspect = 2.4f)
        }

        val aspect = (w.toFloat() / h.toFloat()).coerceIn(0.6f, 6.0f)
        val cleaned = removeSolidBackgroundIfNeeded(decoded)
        if (cleaned !== decoded) decoded.recycle()

        if (cachedFile != null) {
            runCatching {
                FileOutputStream(cachedFile).use { fos ->
                    cleaned.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
            }
            cleaned.recycle()
            if (cachedFile.exists() && cachedFile.length() > 128L) {
                return FallbackLogo(url = cachedFile.toURI().toString(), aspect = aspect)
            }
        } else {
            cleaned.recycle()
        }
        return FallbackLogo(url = url, aspect = aspect)
    }

    /**
     * Checks whether the image's four corners are already transparent.
     * If all corners are opaque and uniform, performs edge-seeded BFS floodfill
     * with soft edge feathering to remove solid white/black/flat studio backdrops
     * without punching holes inside enclosed letters like O, A, B, or P.
     */
    internal fun removeSolidBackgroundIfNeeded(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val corners = intArrayOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[(h - 1) * w + (w - 1)],
        )
        val transparentCorners = corners.count { Color.alpha(it) < 40 }
        if (transparentCorners >= 2) {
            // Already has genuine alpha transparency
            return src
        }

        // Compute average corner background color
        var rSum = 0
        var gSum = 0
        var bSum = 0
        for (c in corners) {
            rSum += Color.red(c)
            gSum += Color.green(c)
            bSum += Color.blue(c)
        }
        val bgR = rSum / 4
        val bgG = gSum / 4
        val bgB = bSum / 4

        // Confirm corners share a cohesive solid backdrop before floodfilling
        val maxCornerSpread = corners.maxOf { colorDist(it, bgR, bgG, bgB) }
        if (maxCornerSpread > 55) return src

        val visited = BooleanArray(w * h)
        val isBg = BooleanArray(w * h)
        val queue = ArrayDeque<Int>(w * 2 + h * 2)

        fun trySeed(idx: Int) {
            if (!visited[idx] && colorDist(pixels[idx], bgR, bgG, bgB) <= 44) {
                visited[idx] = true
                isBg[idx] = true
                queue.add(idx)
            }
        }

        for (x in 0 until w) {
            trySeed(x)
            trySeed((h - 1) * w + x)
        }
        for (y in 0 until h) {
            trySeed(y * w)
            trySeed(y * w + (w - 1))
        }

        val hardThreshold = 38
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val x = idx % w
            val y = idx / w
            if (x > 0) {
                val n = idx - 1
                if (!visited[n] && colorDist(pixels[n], bgR, bgG, bgB) <= hardThreshold) {
                    visited[n] = true; isBg[n] = true; queue.add(n)
                }
            }
            if (x + 1 < w) {
                val n = idx + 1
                if (!visited[n] && colorDist(pixels[n], bgR, bgG, bgB) <= hardThreshold) {
                    visited[n] = true; isBg[n] = true; queue.add(n)
                }
            }
            if (y > 0) {
                val n = idx - w
                if (!visited[n] && colorDist(pixels[n], bgR, bgG, bgB) <= hardThreshold) {
                    visited[n] = true; isBg[n] = true; queue.add(n)
                }
            }
            if (y + 1 < h) {
                val n = idx + w
                if (!visited[n] && colorDist(pixels[n], bgR, bgG, bgB) <= hardThreshold) {
                    visited[n] = true; isBg[n] = true; queue.add(n)
                }
            }
        }

        // Clear background pixels and smoothly feather 1px anti-aliased edge ring
        for (i in pixels.indices) {
            if (isBg[i]) {
                pixels[i] = Color.TRANSPARENT
            } else {
                val x = i % w
                val y = i / w
                val touchesBg = (x > 0 && isBg[i - 1]) ||
                    (x + 1 < w && isBg[i + 1]) ||
                    (y > 0 && isBg[i - w]) ||
                    (y + 1 < h && isBg[i + w])
                if (touchesBg) {
                    val d = colorDist(pixels[i], bgR, bgG, bgB)
                    if (d < 88) {
                        val alpha = (((d - hardThreshold).coerceAtLeast(0)) / 50f * 255f).toInt().coerceIn(0, 255)
                        val c = pixels[i]
                        pixels[i] = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
                    }
                }
            }
        }

        // If the original background was pure white and the foreground is dark ink,
        // invert dark ink strokes cleanly to crisp white so they pop over dark artist hero banners.
        val bgIsLight = (bgR + bgG + bgB) / 3 > 200
        if (bgIsLight) {
            var fgCount = 0
            var darkFgCount = 0
            for (c in pixels) {
                if (Color.alpha(c) > 120) {
                    fgCount++
                    val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                    if (lum < 75) darkFgCount++
                }
            }
            if (fgCount > 0 && darkFgCount.toFloat() / fgCount.toFloat() > 0.72f) {
                for (i in pixels.indices) {
                    val a = Color.alpha(pixels[i])
                    if (a > 0) {
                        pixels[i] = Color.argb(a, 255, 255, 255)
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun colorDist(pixel: Int, r: Int, g: Int, b: Int): Int {
        return abs(Color.red(pixel) - r) + abs(Color.green(pixel) - g) + abs(Color.blue(pixel) - b)
    }

    private fun httpGet(url: String, browserUa: Boolean = false): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", if (browserUa) BROWSER_UA else API_UA)
            .get()
            .build()
        return runCatching {
            Http.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    private fun httpGetBytes(url: String): ByteArray? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .get()
            .build()
        return runCatching {
            Http.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.bytes()
            }
        }.getOrNull()
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun norm(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .filter { it.isLetterOrDigit() }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray())
            .joinToString("") { "%02x".format(Locale.ROOT, it) }

    private val KPROFILES_LOGO_REGEX = Regex(
        """<img[^>]+src=["'](https?://[^"']+logo[^"']+\.(?:png|webp|jpg|jpeg))["']""",
        RegexOption.IGNORE_CASE,
    )
}
