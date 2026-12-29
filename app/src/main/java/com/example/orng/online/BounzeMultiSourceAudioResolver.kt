package com.example.orng.online

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CopyOnWriteArrayList
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class AudioResolutionQuery(
    val title: String,
    val artist: String,
    val artistAliases: Set<String> = emptySet(),
    val albumTitle: String? = null,
    val expectedDurationSec: Long = 0L,
    val isrc: String? = null,
    val allowCoversOrLive: Boolean = false
)

data class ResolvedAudioStream(
    val streamUrl: String,
    val providerName: String,
    val matchedTitle: String,
    val matchedArtist: String,
    val durationSec: Long,
    val bitrateKbps: Int = 0,
    val mimeType: String = "audio/mpeg",
    val headers: Map<String, String> = emptyMap(),
    val matchScore: Int = 90,
    val sampleRateHz: Int = 48000,
    val bitDepth: Int = 16,
    val channels: Int = 2,
    val codecLabel: String = "",
    val isDolbyAtmos: Boolean = false
)

private data class CachedAudioStreamEntry(
    val stream: ResolvedAudioStream?,
    val expiresAtMs: Long
)

object BounzeMultiSourceAudioResolver {

    private const val CACHE_TTL_MS = 45L * 60L * 1000L
    private const val NEGATIVE_TTL_MS = 4L * 60L * 1000L
    private const val BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val streamCache = ConcurrentHashMap<String, CachedAudioStreamEntry>()
    private val sessionBuvid3: String by lazy {
        "${UUID.randomUUID().toString().uppercase(Locale.US)}infoc"
    }
    private val sessionKgMid: String by lazy {
        UUID.randomUUID().toString().replace("-", "")
    }

    private val noiseBracketRegex = Regex(
        "\\s*(\\(|\\[|\u3010|\u300A)\\s*(official[^)\\]\u3011\u300B]*|mv|music\\s*video|lyric\\s*video|lyrics|audio|hd|4k|hq|flac|hi-?res|remaster[^)\\]\u3011\u300B]*|\u5B8C\u6574\u7248|\u7EAF\u4EAB\u7248|\u9AD8\u6E05|\u65E0\u635F|\u97F3\u8D28|feat\\.?[^)\\]\u3011\u300B]*|ft\\.?[^)\\]\u3011\u300B]*)(\\)|\\]|\u3011|\u300B)",
        RegexOption.IGNORE_CASE
    )
    private val htmlTagRegex = Regex("<[^>]+>")
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}]+")
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val blockedNoiseTerms = listOf(
        "reaction", "reacts", "vlog", "interview", "behind the scenes", "making of",
        "dance practice", "fancam", "teaser", "trailer", "sped up", "slowed", "nightcore",
        "8d audio", "karaoke", "piano cover", "guitar cover", "vocal cover", "mashup",
        "megamix", "medley", "1 hour", "full album", "compilation", "lyric prank", "unboxing",
        "\u7FFB\u5531", "\u7EC3\u4E60\u5BA4", "\u76F4\u62CD", "\u4F34\u594F", "\u6D88\u97F3", "\u9884\u544A", "\u82B1\u7D6E"
    )

    private val asianPriorityKeywords = listOf(
        "r1se", "unine", "into1", "ixform", "the9", "bonbon girls", "rocket girls",
        "naniwa danshi", "hikaru genji", "chuang", "produce camp", "youth with you",
        "wajijiwa", "x-nine", "nine percent", "tfboys", "tnt"
    )

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://api.piped.private.coffee",
        "https://pipedapi.adminforge.de"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be"
    )

    fun cleanTitleForMatch(raw: String): String {
        val simp = BounzeCjkScriptNormalizer.toSimplified(raw)
        val noHtml = htmlTagRegex.replace(simp, "")
        val noNoise = noiseBracketRegex.replace(noHtml, "")
        return noNoise
            .replace("\u300A", " ")
            .replace("\u300B", " ")
            .replace("\u3010", " ")
            .replace("\u3011", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun normalizeTokens(raw: String): List<String> {
        val cleaned = cleanTitleForMatch(raw)
        val decomposed = Normalizer.normalize(cleaned, Normalizer.Form.NFKD)
        val noDiacritics = diacriticsRegex.replace(decomposed, "").lowercase(Locale.ROOT)
        return nonWordRegex.replace(noDiacritics, " ")
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
    }

    fun compactNorm(raw: String): String =
        normalizeTokens(raw).joinToString("")

    fun containsCjkOrAsianScript(text: String): Boolean {
        for (ch in text) {
            val c = ch.code
            if (c in 0x3040..0x30FF || c in 0x4E00..0x9FFF || c in 0xAC00..0xD7AF) {
                return true
            }
        }
        return false
    }

    fun scoreAndVerifyCandidate(
        query: AudioResolutionQuery,
        candidateTitle: String,
        candidateArtist: String,
        candidateDurationSec: Long
    ): Int {
        val reqTitleLower = BounzeCjkScriptNormalizer.toSimplified(query.title).lowercase(Locale.ROOT)
        val candTitleLower = BounzeCjkScriptNormalizer.toSimplified(htmlTagRegex.replace(candidateTitle, "")).lowercase(Locale.ROOT)
        val candCombinedLower = "$candTitleLower ${BounzeCjkScriptNormalizer.toSimplified(candidateArtist).lowercase(Locale.ROOT)}"

        if (!query.allowCoversOrLive) {
            for (bad in blockedNoiseTerms) {
                if (bad !in reqTitleLower && bad in candCombinedLower) {
                    return 0
                }
            }
            if ("cover" !in reqTitleLower && Regex("\\bcover\\b").containsMatchIn(candTitleLower)) return 0
            if ("remix" !in reqTitleLower && Regex("\\bremix\\b").containsMatchIn(candTitleLower)) return 0
            if ("live" !in reqTitleLower && Regex("(\\(|\\[|\\b)live\\s*(ver|version|stage|performance)?(\\)|\\]|\\b)").containsMatchIn(candTitleLower)) return 0
            if ("instrumental" !in reqTitleLower && "instrumental" in candTitleLower) return 0
        }

        if (query.expectedDurationSec > 20L && candidateDurationSec > 0L) {
            val diff = abs(query.expectedDurationSec - candidateDurationSec)
            if (diff > 18L) return 0
        }

        val reqCompact = compactNorm(query.title)
        val candTitleCompact = compactNorm(candidateTitle)
        if (reqCompact.isEmpty() || candTitleCompact.isEmpty()) return 0

        val reqTokens = normalizeTokens(query.title)
        val candTokens = normalizeTokens(candidateTitle)
        val allArtists = (query.artistAliases + query.artist)
            .map { compactNorm(it) }
            .filter { it.isNotBlank() }
        val candArtistCompact = compactNorm(candidateArtist)

        val artistInArtistField = allArtists.any { a ->
            candArtistCompact == a ||
                candArtistCompact.contains(a) ||
                (a.contains(candArtistCompact) && candArtistCompact.length >= 3)
        }
        val artistInTitleField = allArtists.any { a ->
            a.length >= 3 && candTitleCompact.contains(a)
        }
        val artistMatched = allArtists.isEmpty() || artistInArtistField || artistInTitleField
        if (!artistMatched) return 0

        val titleWithoutArtist = allArtists.fold(candTitleCompact) { acc, a ->
            if (a.length >= 3) acc.replace(a, "") else acc
        }.trim()

        val exactTitleMatch = candTitleCompact == reqCompact || titleWithoutArtist == reqCompact
        val isShortSingleWord = reqTokens.size == 1 && reqCompact.length <= 6 && !containsCjkOrAsianScript(reqCompact)

        val titleScore = when {
            exactTitleMatch -> 72
            isShortSingleWord -> {
                val strippedTokens = candTokens.filterNot { tk -> allArtists.any { it == tk } }
                val hasExactWord = strippedTokens.contains(reqCompact)
                val reasonableExtras = (strippedTokens.size - reqTokens.size) <= 2
                if (hasExactWord && reasonableExtras && (artistInArtistField || artistInTitleField)) 66 else return 0
            }
            containsCjkOrAsianScript(reqCompact) && reqCompact.length >= 2 && candTitleCompact.contains(reqCompact) -> {
                val extraLen = abs(titleWithoutArtist.length - reqCompact.length)
                if (extraLen <= 8) 66 else 54
            }
            else -> {
                val reqSet = reqTokens.toSet()
                val candSet = candTokens.toSet()
                val overlap = reqSet.intersect(candSet).size
                val ratio = overlap.toFloat() / reqSet.size.coerceAtLeast(1).toFloat()
                if (ratio < 0.80f) return 0
                val extraTokens = (candSet - reqSet).filterNot { tk -> allArtists.any { it.contains(tk) } }
                if (extraTokens.size > 4) return 0
                (58f * ratio).toInt()
            }
        }

        val durationBonus = when {
            query.expectedDurationSec <= 0L -> 12
            candidateDurationSec <= 0L -> if (exactTitleMatch && artistInArtistField) 10 else 0
            abs(query.expectedDurationSec - candidateDurationSec) <= 4L -> 28
            abs(query.expectedDurationSec - candidateDurationSec) <= 9L -> 20
            else -> 6
        }

        val total = titleScore + durationBonus
        return if (total >= 78) total.coerceAtMost(100) else 0
    }

    fun resolveDirectByCatalogId(
        videoId: String,
        title: String,
        artist: String,
        durationSec: Long
    ): ResolvedAudioStream? {
        if (videoId.startsWith("search_kg_")) {
            val parts = videoId.removePrefix("search_kg_").split("_", limit = 2)
            val albumId = parts.getOrNull(0).orEmpty()
            val hash = parts.getOrNull(1).orEmpty()
            if (hash.length >= 24) {
                val kgHeaders = mapOf(
                    "User-Agent" to BROWSER_UA,
                    "Referer" to "https://www.kugou.com/",
                    "Cookie" to "kg_mid=$sessionKgMid; kg_dfid=123456"
                )
                val infoUrl = "https://wwwapi.kugou.com/yy/index.php?r=play/getdata&hash=${enc(hash)}&album_id=${enc(albumId)}&mid=$sessionKgMid"
                val detailBody = httpGet(infoUrl, kgHeaders)
                var playUrl = detailBody?.let {
                    runCatching {
                        val d = JSONObject(it).optJSONObject("data")
                        val u = d?.optString("play_url").orEmpty()
                        val isTrial = d?.optInt("is_free_part", 0) == 1
                        if (u.startsWith("http") && !isTrial) u else ""
                    }.getOrDefault("")
                }.orEmpty()
                if (!playUrl.startsWith("http")) {
                    val mBody = httpGet("https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=${enc(hash)}", kgHeaders)
                    playUrl = mBody?.let {
                        runCatching {
                            val obj = JSONObject(it)
                            val u = obj.optString("url").orEmpty()
                            val priv = obj.optInt("privilege", 0)
                            if (u.startsWith("http") && priv < 10) u else ""
                        }.getOrDefault("")
                    }.orEmpty()
                }
                if (playUrl.startsWith("http")) {
                    return ResolvedAudioStream(
                        streamUrl = playUrl,
                        providerName = "KuGou Direct",
                        matchedTitle = title,
                        matchedArtist = artist,
                        durationSec = durationSec,
                        bitrateKbps = 128,
                        mimeType = "audio/mpeg",
                        headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.kugou.com/"),
                        matchScore = 100
                    )
                }
            }
        } else if (videoId.startsWith("search_ne_")) {
            val parts = videoId.removePrefix("search_ne_").split("_")
            val songId = parts.lastOrNull()?.toLongOrNull() ?: 0L
            if (songId > 0L) {
                val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")
                val resolvedUrl = resolveValidAudioRedirect("https://music.163.com/song/media/outer/url?id=$songId.mp3", headers)
                if (!resolvedUrl.isNullOrBlank()) {
                    return ResolvedAudioStream(
                        streamUrl = resolvedUrl,
                        providerName = "NetEase Direct",
                        matchedTitle = title,
                        matchedArtist = artist,
                        durationSec = durationSec,
                        bitrateKbps = 128,
                        mimeType = "audio/mpeg",
                        headers = headers,
                        matchScore = 100
                    )
                }
            }
        }
        return null
    }

    suspend fun resolveBestPlayableAudio(query: AudioResolutionQuery): ResolvedAudioStream? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${compactNorm(query.artist)}|${compactNorm(query.title)}|${query.expectedDurationSec / 5L}"
            val now = System.currentTimeMillis()
            streamCache[cacheKey]?.let { entry ->
                if (now < entry.expiresAtMs) return@withContext entry.stream
            }

            val nativeAliases = BounzeExpandedArchivesAndBroadcastCatalog.nativeQueryAliasesFor(query.artist, query.title)
            val effectiveQuery = if (nativeAliases.isNotEmpty() && !containsCjkOrAsianScript(query.title)) {
                query.copy(title = nativeAliases.first())
            } else {
                query
            }

            val hiResHit = runCatching {
                BounzeHiResLosslessResolver.resolveHighestQualityAudio(
                    title = effectiveQuery.title,
                    artist = effectiveQuery.artist,
                    albumTitle = effectiveQuery.albumTitle,
                    expectedDurationSec = effectiveQuery.expectedDurationSec,
                    timeoutMs = 3_600L
                )
            }.getOrNull()
            if (hiResHit != null) {
                streamCache[cacheKey] = CachedAudioStreamEntry(hiResHit, now + CACHE_TTL_MS)
                return@withContext hiResHit
            }

            val combined = "${effectiveQuery.artist} ${effectiveQuery.title} ${effectiveQuery.albumTitle.orEmpty()}".lowercase(Locale.ROOT)
            val isAsianCatalog = containsCjkOrAsianScript(combined) ||
                asianPriorityKeywords.any { it in combined } ||
                nativeAliases.isNotEmpty()
            val isArchivalContest = "jesc" in combined ||
                "eurovision" in combined ||
                "tu primo grande amore" in combined

            val resolvers: List<Pair<String, () -> ResolvedAudioStream?>> = when {
                isAsianCatalog -> listOf(
                    "Bilibili" to { resolveFromBilibili(effectiveQuery) },
                    "KuGou" to { resolveFromKuGou(effectiveQuery) },
                    "KuWo" to { resolveFromKuWo(effectiveQuery) },
                    "NetEase" to { resolveFromNetEase(effectiveQuery) },
                    "Piped" to { resolveFromPiped(query) },
                    "Invidious" to { resolveFromInvidious(query) },
                    "Archive" to { resolveFromInternetArchive(query) },
                    "Audius" to { resolveFromAudius(query) }
                )
                isArchivalContest -> listOf(
                    "Piped" to { resolveFromPiped(query) },
                    "Invidious" to { resolveFromInvidious(query) },
                    "Archive" to { resolveFromInternetArchive(query) },
                    "Bilibili" to { resolveFromBilibili(effectiveQuery) },
                    "NetEase" to { resolveFromNetEase(effectiveQuery) },
                    "KuGou" to { resolveFromKuGou(effectiveQuery) },
                    "Audius" to { resolveFromAudius(query) }
                )
                else -> listOf(
                    "Piped" to { resolveFromPiped(query) },
                    "Invidious" to { resolveFromInvidious(query) },
                    "Audius" to { resolveFromAudius(query) },
                    "Bilibili" to { resolveFromBilibili(effectiveQuery) },
                    "NetEase" to { resolveFromNetEase(effectiveQuery) },
                    "KuGou" to { resolveFromKuGou(effectiveQuery) },
                    "KuWo" to { resolveFromKuWo(effectiveQuery) },
                    "Archive" to { resolveFromInternetArchive(query) }
                )
            }

            // Parallel early-finish highest-quality race across GDStudio, native source addons & top fallback resolvers
            val collected = CopyOnWriteArrayList<ResolvedAudioStream>()
            val raceWinner = CompletableDeferred<ResolvedAudioStream>()
            val firstHighBitrate = CompletableDeferred<Unit>()

            withTimeoutOrNull(3_800L) {
                coroutineScope {
                    val gdJob = async {
                        runCatching { BounzeHiResLosslessResolver.resolveFromGdStudioMaster(query, allow320Fallback = true) }.getOrNull()
                    }
                    val nativeAddonJob = async {
                        val cand = runCatching { BounzeNativeMusicSourceAddonsEngine.resolveFromNativeSources(query) }.getOrNull()
                        if (cand != null && cand.streamUrl.startsWith("http") &&
                            BounzeHiResLosslessResolver.verifyPlayableFullAudio(cand.streamUrl, cand.headers.ifEmpty { mapOf("User-Agent" to BROWSER_UA) })
                        ) {
                            cand
                        } else null
                    }
                    val otherJobs = resolvers.take(5).map { (_, fn) ->
                        async {
                            val cand = runCatching { fn() }.getOrNull()
                            if (cand != null && cand.streamUrl.startsWith("http") &&
                                BounzeHiResLosslessResolver.verifyPlayableFullAudio(cand.streamUrl, cand.headers.ifEmpty { mapOf("User-Agent" to BROWSER_UA) })
                            ) {
                                cand
                            } else null
                        }
                    }

                    val allJobs = listOf(gdJob, nativeAddonJob) + otherJobs
                    val collectors = allJobs.map { j ->
                        launch {
                            val hit = runCatching { j.await() }.getOrNull()
                            if (hit != null) {
                                collected.add(hit)
                                val rank = BounzeHiResLosslessResolver.fidelityRank(hit)
                                if (rank >= 560) {
                                    raceWinner.complete(hit)
                                } else {
                                    firstHighBitrate.complete(Unit)
                                }
                            }
                        }
                    }

                    val graceExit = launch {
                        firstHighBitrate.await()
                        delay(520L)
                        collected.maxByOrNull { BounzeHiResLosslessResolver.fidelityRank(it) }?.let { raceWinner.complete(it) }
                    }
                    val allDone = launch {
                        collectors.forEach { it.join() }
                        collected.maxByOrNull { BounzeHiResLosslessResolver.fidelityRank(it) }?.let { raceWinner.complete(it) }
                            ?: raceWinner.cancel()
                    }

                    runCatching { raceWinner.await() }
                    graceExit.cancel()
                    allDone.cancel()
                    coroutineContext.cancelChildren()
                }
            }

            val resolved: ResolvedAudioStream? = collected.maxByOrNull { BounzeHiResLosslessResolver.fidelityRank(it) }

            val ttl = if (resolved != null) CACHE_TTL_MS else NEGATIVE_TTL_MS
            streamCache[cacheKey] = CachedAudioStreamEntry(resolved, now + ttl)
            resolved
        }

    fun resolveFromBilibili(query: AudioResolutionQuery): ResolvedAudioStream? {
        val headers = mapOf(
            "User-Agent" to BROWSER_UA,
            "Referer" to "https://www.bilibili.com/",
            "Origin" to "https://www.bilibili.com",
            "Cookie" to "buvid3=$sessionBuvid3; CURRENT_FNVAL=4048"
        )
        val simpTitle = BounzeCjkScriptNormalizer.toSimplified(query.title).trim()
        val queries = listOf(
            "${query.artist} $simpTitle \u5B8C\u6574\u7248".trim(),
            "${query.artist} $simpTitle".trim()
        ).distinct()

        var bestBvid: String? = null
        var bestTitle = ""
        var bestAuthor = ""
        var bestDur = 0L
        var bestScore = 0

        for (qStr in queries) {
            val searchBody = httpGet("https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=${enc(qStr)}&page=1", headers)
                ?: continue
            val results = JSONObject(searchBody).optJSONObject("data")?.optJSONArray("result") ?: continue
            for (i in 0 until minOf(results.length(), 12)) {
                val item = results.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid").trim()
                if (bvid.isBlank()) continue
                val rawTitle = htmlTagRegex.replace(item.optString("title"), "").trim()
                val author = item.optString("author").trim()
                val durSec = parseColonDurationSec(item.optString("duration"))
                val score = scoreAndVerifyCandidate(query, rawTitle, author, durSec)
                if (score > bestScore) {
                    bestScore = score
                    bestBvid = bvid
                    bestTitle = rawTitle
                    bestAuthor = author
                    bestDur = durSec
                }
            }
            if (bestScore >= 85) break
        }
        val bvid = bestBvid ?: return null

        val viewBody = httpGet("https://api.bilibili.com/x/web-interface/view?bvid=$bvid", headers) ?: return null
        val cid = JSONObject(viewBody).optJSONObject("data")?.optLong("cid", 0L) ?: 0L
        if (cid <= 0L) return null

        val playBody = httpGet("https://api.bilibili.com/x/player/playurl?bvid=$bvid&cid=$cid&fnval=4048&fourk=1", headers)
            ?: return null
        val dataObj = JSONObject(playBody).optJSONObject("data") ?: return null
        val audioArr = dataObj.optJSONObject("dash")?.optJSONArray("audio")
        if (audioArr != null && audioArr.length() > 0) {
            var bestUrl = ""
            var bestBw = 0
            val rankedAudio = (0 until audioArr.length()).mapNotNull { audioArr.optJSONObject(it) }
                .sortedByDescending { it.optInt("bandwidth", 0) }
            val biliVerifyHdrs = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.bilibili.com/", "Origin" to "https://www.bilibili.com")
            outer@ for (a in rankedAudio) {
                val bw = a.optInt("bandwidth", 0)
                val urls = buildList {
                    a.optString("baseUrl").trim().takeIf { it.startsWith("http") }?.let { add(it) }
                    a.optString("base_url").trim().takeIf { it.startsWith("http") }?.let { add(it) }
                    val bk = a.optJSONArray("backupUrl") ?: a.optJSONArray("backup_url")
                    if (bk != null) {
                        for (j in 0 until bk.length()) bk.optString(j).trim().takeIf { it.startsWith("http") }?.let { add(it) }
                    }
                }.distinct()
                for (u in urls) {
                    if (BounzeHiResLosslessResolver.verifyPlayableFullAudio(u, biliVerifyHdrs)) {
                        bestUrl = u
                        bestBw = bw
                        break@outer
                    }
                }
            }
            if (bestUrl.isNotBlank()) {
                return ResolvedAudioStream(
                    streamUrl = bestUrl,
                    providerName = "Bilibili",
                    matchedTitle = bestTitle,
                    matchedArtist = bestAuthor.ifBlank { query.artist },
                    durationSec = bestDur,
                    bitrateKbps = if (bestBw > 0) bestBw / 1000 else 192,
                    mimeType = "audio/mp4",
                    headers = mapOf(
                        "User-Agent" to BROWSER_UA,
                        "Referer" to "https://www.bilibili.com/",
                        "Origin" to "https://www.bilibili.com"
                    ),
                    matchScore = bestScore
                )
            }
        }
        return null
    }

    fun resolveFromKuGou(query: AudioResolutionQuery): ResolvedAudioStream? {
        val simpTitle = BounzeCjkScriptNormalizer.toSimplified(query.title).trim()
        val kw = enc("${query.artist} $simpTitle".trim())
        val searchBody = httpGet(
            "https://mobilecdn.kugou.com/api/v3/search/song?format=json&keyword=$kw&page=1&pagesize=10&showtype=1",
            mapOf("User-Agent" to BROWSER_UA)
        ) ?: return null
        val info = JSONObject(searchBody).optJSONObject("data")?.optJSONArray("info") ?: return null

        var bestHash = ""
        var bestAlbumId = ""
        var bestTitle = ""
        var bestArtist = ""
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until info.length()) {
            val item = info.optJSONObject(i) ?: continue
            val hash = item.optString("hash").trim()
            if (hash.isBlank()) continue
            val songName = item.optString("songname").ifBlank { item.optString("filename") }
            val singer = item.optString("singername")
            val dur = item.optLong("duration", 0L)
            val score = scoreAndVerifyCandidate(query, songName, singer, dur)
            if (score > bestScore) {
                bestScore = score
                bestHash = hash
                bestAlbumId = item.optString("album_id")
                bestTitle = songName
                bestArtist = singer
                bestDur = dur
            }
        }
        if (bestHash.isBlank()) return null

        val kgHeaders = mapOf(
            "User-Agent" to BROWSER_UA,
            "Referer" to "https://www.kugou.com/",
            "Cookie" to "kg_mid=$sessionKgMid; kg_dfid=123456"
        )
        val infoUrl = "https://wwwapi.kugou.com/yy/index.php?r=play/getdata&hash=$bestHash&album_id=${enc(bestAlbumId)}&mid=$sessionKgMid"
        val detailBody = httpGet(infoUrl, kgHeaders)
        var playUrl = detailBody?.let {
            runCatching {
                val d = JSONObject(it).optJSONObject("data")
                val u = d?.optString("play_url").orEmpty()
                val isFreeTrial = d?.optInt("is_free_part", 0) == 1
                if (u.startsWith("http") && !isFreeTrial) u else ""
            }.getOrDefault("")
        }.orEmpty()

        if (!playUrl.startsWith("http")) {
            val mobileBody = httpGet("https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=$bestHash", kgHeaders)
            playUrl = mobileBody?.let {
                runCatching {
                    val obj = JSONObject(it)
                    val u = obj.optString("url").orEmpty()
                    val priv = obj.optInt("privilege", 0)
                    if (u.startsWith("http") && priv < 10) u else ""
                }.getOrDefault("")
            }.orEmpty()
        }

        if (playUrl.startsWith("http")) {
            return ResolvedAudioStream(
                streamUrl = playUrl,
                providerName = "KuGou Music",
                matchedTitle = bestTitle,
                matchedArtist = bestArtist,
                durationSec = bestDur,
                bitrateKbps = 128,
                mimeType = "audio/mpeg",
                headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.kugou.com/"),
                matchScore = bestScore
            )
        }
        return null
    }

    fun resolveFromNetEase(query: AudioResolutionQuery): ResolvedAudioStream? {
        val simpTitle = BounzeCjkScriptNormalizer.toSimplified(query.title).trim()
        val kw = enc("${query.artist} $simpTitle".trim())
        val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")
        val body = httpGet("https://music.163.com/api/search/get/web?s=$kw&type=1&limit=10", headers)
            ?: return null
        val songs = JSONObject(body).optJSONObject("result")?.optJSONArray("songs") ?: return null

        var bestId = 0L
        var bestTitle = ""
        var bestArtist = ""
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until songs.length()) {
            val s = songs.optJSONObject(i) ?: continue
            val id = s.optLong("id", 0L)
            if (id <= 0L) continue
            val name = s.optString("name")
            val artists = s.optJSONArray("artists")
            val artistStr = if (artists != null && artists.length() > 0) {
                (0 until artists.length()).mapNotNull { artists.optJSONObject(it)?.optString("name") }.joinToString(", ")
            } else ""
            val durSec = s.optLong("duration", 0L) / 1000L
            val score = scoreAndVerifyCandidate(query, name, artistStr, durSec)
            if (score > bestScore) {
                bestScore = score
                bestId = id
                bestTitle = name
                bestArtist = artistStr
                bestDur = durSec
            }
        }
        if (bestId <= 0L) return null

        val outerUrl = "https://music.163.com/song/media/outer/url?id=$bestId.mp3"
        val resolvedUrl = resolveValidAudioRedirect(outerUrl, headers) ?: return null
        return ResolvedAudioStream(
            streamUrl = resolvedUrl,
            providerName = "NetEase Cloud Music",
            matchedTitle = bestTitle,
            matchedArtist = bestArtist,
            durationSec = bestDur,
            bitrateKbps = 128,
            mimeType = "audio/mpeg",
            headers = headers,
            matchScore = bestScore
        )
    }

    fun resolveFromKuWo(query: AudioResolutionQuery): ResolvedAudioStream? {
        val simpTitle = BounzeCjkScriptNormalizer.toSimplified(query.title).trim()
        val kw = enc("${query.artist} $simpTitle".trim())
        val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.kuwo.cn/")
        val raw = httpGet("https://search.kuwo.cn/r.s?all=$kw&ft=music&rformat=json&encoding=utf8&pn=0&rn=10", headers)
            ?: return null
        val jsonSafe = raw.replace("'", "\"")
        val abslist = runCatching { JSONObject(jsonSafe).optJSONArray("abslist") }.getOrNull() ?: return null

        var bestRid = ""
        var bestTitle = ""
        var bestArtist = ""
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until abslist.length()) {
            val item = abslist.optJSONObject(i) ?: continue
            val rid = item.optString("MUSICRID").trim()
            if (rid.isBlank()) continue
            val name = item.optString("SONGNAME")
            val artist = item.optString("ARTIST")
            val dur = item.optString("DURATION").toLongOrNull() ?: 0L
            val score = scoreAndVerifyCandidate(query, name, artist, dur)
            if (score > bestScore) {
                bestScore = score
                bestRid = rid
                bestTitle = name
                bestArtist = artist
                bestDur = dur
            }
        }
        if (bestRid.isBlank()) return null

        var playUrl = httpGet(
            "https://antiserver.kuwo.cn/anti.s?type=convert_url&rid=${enc(bestRid)}&format=mp3|aac&response=url",
            headers
        )?.trim().orEmpty()

        if (!playUrl.startsWith("http")) {
            val numericRid = bestRid.removePrefix("MUSIC_")
            val mobiBody = httpGet(
                "https://mobi.kuwo.cn/mobi.s?f=web&source=kwplayer_ar_5.1.0.0_B_jiakong_vh.apk&type=convert_url_with_sign&rid=${enc(numericRid)}&br=320kmp3",
                headers
            )
            playUrl = mobiBody?.let {
                runCatching { JSONObject(it).optJSONObject("data")?.optString("url").orEmpty() }.getOrDefault("")
            }.orEmpty()
        }

        if (playUrl.startsWith("http")) {
            return ResolvedAudioStream(
                streamUrl = playUrl,
                providerName = "KuWo Music",
                matchedTitle = bestTitle,
                matchedArtist = bestArtist,
                durationSec = bestDur,
                bitrateKbps = 192,
                mimeType = "audio/mpeg",
                headers = headers,
                matchScore = bestScore
            )
        }
        return null
    }

    fun resolveFromPiped(query: AudioResolutionQuery): ResolvedAudioStream? {
        val kw = enc("${query.artist} ${query.title}".trim())
        for (host in pipedInstances) {
            val body = httpGet("$host/search?q=$kw&filter=music_songs") ?: continue
            val items = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: continue

            var bestVideoId = ""
            var bestTitle = ""
            var bestArtist = ""
            var bestDur = 0L
            var bestScore = 0

            for (i in 0 until minOf(items.length(), 10)) {
                val it = items.optJSONObject(i) ?: continue
                val urlPart = it.optString("url")
                val vid = urlPart.substringAfter("v=").substringBefore("&").trim()
                if (vid.length != 11) continue
                val t = it.optString("title")
                val a = it.optString("uploaderName")
                val dur = it.optLong("duration", 0L)
                val score = scoreAndVerifyCandidate(query, t, a, dur)
                if (score > bestScore) {
                    bestScore = score
                    bestVideoId = vid
                    bestTitle = t
                    bestArtist = a
                    bestDur = dur
                }
            }
            if (bestVideoId.isBlank()) continue

            val streamBody = httpGet("$host/streams/$bestVideoId") ?: continue
            val audioStreams = runCatching { JSONObject(streamBody).optJSONArray("audioStreams") }.getOrNull() ?: continue
            var bestStreamUrl = ""
            var bestBitrate = 0
            var bestMime = "audio/mp4"
            for (i in 0 until audioStreams.length()) {
                val s = audioStreams.optJSONObject(i) ?: continue
                val u = s.optString("url")
                val br = s.optInt("bitrate", 0)
                if (u.startsWith("http") && br >= bestBitrate) {
                    bestBitrate = br
                    bestStreamUrl = u
                    bestMime = s.optString("mimeType").ifBlank { "audio/mp4" }
                }
            }
            if (bestStreamUrl.isNotBlank()) {
                return ResolvedAudioStream(
                    streamUrl = bestStreamUrl,
                    providerName = "Piped Audio",
                    matchedTitle = bestTitle,
                    matchedArtist = bestArtist,
                    durationSec = bestDur,
                    bitrateKbps = bestBitrate / 1000,
                    mimeType = bestMime,
                    matchScore = bestScore
                )
            }
        }
        return null
    }

    fun resolveFromInvidious(query: AudioResolutionQuery): ResolvedAudioStream? {
        val kw = enc("${query.artist} ${query.title}".trim())
        for (host in invidiousInstances) {
            val body = httpGet("$host/api/v1/search?q=$kw&type=video") ?: continue
            val arr = runCatching { JSONArray(body) }.getOrNull() ?: continue

            var bestVideoId = ""
            var bestTitle = ""
            var bestArtist = ""
            var bestDur = 0L
            var bestScore = 0

            for (i in 0 until minOf(arr.length(), 10)) {
                val it = arr.optJSONObject(i) ?: continue
                val vid = it.optString("videoId").trim()
                if (vid.length != 11) continue
                val t = it.optString("title")
                val a = it.optString("author")
                val dur = it.optLong("lengthSeconds", 0L)
                val score = scoreAndVerifyCandidate(query, t, a, dur)
                if (score > bestScore) {
                    bestScore = score
                    bestVideoId = vid
                    bestTitle = t
                    bestArtist = a
                    bestDur = dur
                }
            }
            if (bestVideoId.isBlank()) continue

            val vidBody = httpGet("$host/api/v1/videos/$bestVideoId") ?: continue
            val adaptive = runCatching { JSONObject(vidBody).optJSONArray("adaptiveFormats") }.getOrNull() ?: continue
            var bestUrl = ""
            var bestBr = 0
            var bestMime = "audio/mp4"
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val type = f.optString("type")
                if (!type.startsWith("audio/")) continue
                val u = f.optString("url")
                val br = f.optString("bitrate").toIntOrNull() ?: 0
                if (u.startsWith("http") && br >= bestBr) {
                    bestBr = br
                    bestUrl = u
                    bestMime = type.substringBefore(";")
                }
            }
            if (bestUrl.isNotBlank()) {
                return ResolvedAudioStream(
                    streamUrl = bestUrl,
                    providerName = "Invidious Audio",
                    matchedTitle = bestTitle,
                    matchedArtist = bestArtist,
                    durationSec = bestDur,
                    bitrateKbps = bestBr / 1000,
                    mimeType = bestMime,
                    matchScore = bestScore
                )
            }
        }
        return null
    }

    fun resolveFromAudius(query: AudioResolutionQuery): ResolvedAudioStream? {
        val hostsBody = httpGet("https://api.audius.co") ?: return null
        val hosts = runCatching { JSONObject(hostsBody).optJSONArray("data") }.getOrNull() ?: return null
        if (hosts.length() == 0) return null
        val host = hosts.optString(0).trimEnd('/')
        if (!host.startsWith("http")) return null

        val kw = enc("${query.artist} ${query.title}".trim())
        val searchBody = httpGet("$host/v1/tracks/search?query=$kw&app_name=Bounze") ?: return null
        val data = runCatching { JSONObject(searchBody).optJSONArray("data") }.getOrNull() ?: return null

        var bestId = ""
        var bestTitle = ""
        var bestArtist = ""
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until minOf(data.length(), 8)) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id")
            if (id.isBlank()) continue
            val t = item.optString("title")
            val a = item.optJSONObject("user")?.optString("name").orEmpty()
            val dur = item.optLong("duration", 0L)
            val score = scoreAndVerifyCandidate(query, t, a, dur)
            if (score > bestScore) {
                bestScore = score
                bestId = id
                bestTitle = t
                bestArtist = a
                bestDur = dur
            }
        }
        if (bestId.isBlank()) return null

        return ResolvedAudioStream(
            streamUrl = "$host/v1/tracks/$bestId/stream?app_name=Bounze",
            providerName = "Audius",
            matchedTitle = bestTitle,
            matchedArtist = bestArtist,
            durationSec = bestDur,
            bitrateKbps = 320,
            mimeType = "audio/mpeg",
            matchScore = bestScore
        )
    }

    fun resolveFromInternetArchive(query: AudioResolutionQuery): ResolvedAudioStream? {
        val q = enc("mediatype:audio AND (${query.artist} ${query.title})")
        val searchBody = httpGet("https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title&fl[]=creator&rows=5&output=json")
            ?: return null
        val docs = runCatching {
            JSONObject(searchBody).optJSONObject("response")?.optJSONArray("docs")
        }.getOrNull() ?: return null

        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val id = doc.optString("identifier").trim()
            if (id.isBlank()) continue
            val metaBody = httpGet("https://archive.org/metadata/${enc(id)}") ?: continue
            val files = runCatching { JSONObject(metaBody).optJSONArray("files") }.getOrNull() ?: continue
            val creator = doc.optString("creator").ifBlank { query.artist }

            for (j in 0 until files.length()) {
                val f = files.optJSONObject(j) ?: continue
                val name = f.optString("name")
                val lower = name.lowercase(Locale.ROOT)
                val isAudio = lower.endsWith(".flac") || lower.endsWith(".mp3") || lower.endsWith(".ogg") || lower.endsWith(".m4a")
                if (!isAudio) continue
                val fileTitle = f.optString("title").ifBlank { name.substringBeforeLast(".") }
                val dur = f.optString("length").toDoubleOrNull()?.toLong() ?: 0L
                val score = scoreAndVerifyCandidate(query, fileTitle, creator, dur)
                if (score >= 70) {
                    val mime = when {
                        lower.endsWith(".flac") -> "audio/flac"
                        lower.endsWith(".ogg") -> "audio/ogg"
                        lower.endsWith(".m4a") -> "audio/mp4"
                        else -> "audio/mpeg"
                    }
                    return ResolvedAudioStream(
                        streamUrl = "https://archive.org/download/${enc(id)}/${enc(name)}",
                        providerName = "Internet Archive",
                        matchedTitle = fileTitle,
                        matchedArtist = creator,
                        durationSec = dur,
                        bitrateKbps = if (lower.endsWith(".flac")) 900 else 256,
                        mimeType = mime,
                        matchScore = score
                    )
                }
            }
        }
        return null
    }

    private fun parseColonDurationSec(raw: String): Long {
        val parts = raw.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> raw.toLongOrNull() ?: 0L
        }
    }

    private fun resolveValidAudioRedirect(urlStr: String, headers: Map<String, String>): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                connectTimeout = 6000
                readTimeout = 6000
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            val loc = conn.getHeaderField("Location").orEmpty()
            if (code in 300..399 && loc.startsWith("http") && !loc.contains("/404")) {
                loc
            } else if (code in 200..299 && (conn.contentType.orEmpty().startsWith("audio/") || conn.contentLengthLong > 50_000L)) {
                urlStr
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGet(urlStr: String, headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA)): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 9000
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
