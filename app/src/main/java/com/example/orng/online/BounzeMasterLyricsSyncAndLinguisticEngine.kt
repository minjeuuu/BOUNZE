package com.example.orng.online

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class PrecisionWordSpan(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class PrecisionLyricLine(
    val timeMs: Long,
    val endTimeMs: Long,
    val text: String,
    val romanization: String = "",
    val translation: String = "",
    val detectedLang: String = "en",
    val words: List<PrecisionWordSpan> = emptyList()
)

data class PrecisionLyricsBundle(
    val lines: List<PrecisionLyricLine>,
    val isSynced: Boolean,
    val hasWordTiming: Boolean,
    val dominantLang: String,
    val sourceName: String,
    val sourceDurationSec: Long,
    val embeddedOffsetMs: Long,
    val recommendedVideoIntroOffsetMs: Long = 0L,
    val rawSyncedLrc: String = ""
)

object BounzeTrackLanguageResolver {

    private val simplifiedOnlyMarkers = setOf(
        '\u8FD9', '\u4EEC', '\u4E3A', '\u8BF4', '\u4E2A', '\u6CA1', '\u7740', '\u4E48',
        '\u5417', '\u8FD8', '\u4F1A', '\u8BA9', '\u7ED9', '\u4ECE', '\u5BF9', '\u8FC7',
        '\u6765', '\u7231', '\u68A6', '\u98CE', '\u4E91', '\u8C01', '\u522B', '\u65E0',
        '\u58F0', '\u54CD', '\u52A8', '\u53D8', '\u7ECF', '\u5B9E', '\u73B0', '\u6837',
        '\u8FB9', '\u5934', '\u5F20', '\u5F00', '\u5173', '\u603B', '\u53EA', '\u600E',
        '\u5565', '\u4F60', '\u4ED6', '\u5979', '\u5B83', '\u548C', '\u5C31', '\u628A',
        '\u4E0E', '\u65F6', '\u95F4', '\u4E50', '\u542C', '\u8BB0', '\u5FC6', '\u5199',
        '\u753B', '\u8F6C', '\u56FD', '\u754C', '\u8F86', '\u5760', '\u6447', '\u70B9',
        '\u7EC8', '\u6CEA', '\u6B22', '\u5E94', '\u8BE5', '\u8FDC', '\u9009', '\u6653',
        '\u521B', '\u95EA', '\u7535', '\u8363', '\u6218', '\u573A', '\u8FF9', '\u8BED'
    )

    private val japanesePunctMarkers = setOf('\u3005', '\u30FC', '\u30FB', '\u300C', '\u300D', '\u300E', '\u300F')

    private val knownJapaneseArtists = setOf(
        "yoasobi", "ado", "radwimps", "official hige dandism", "kenshi yonezu", "vaundy",
        "mrs green apple", "king gnu", "fujii kaze", "aimyon", "lisa", "aimer", "utada hikaru",
        "hikaru utada", "naniwa danshi", "snowman", "sixtones", "king & prince", "arashi",
        "hikaru genji", "jo1", "ini", "me:i", "dxteen", "is:sue", "&team", "xg", "be:first",
        "imase", "yuuri", "tuki", "creepy nuts", "eve", "yorushika", "zutomayo", "back number",
        "one ok rock", "perfume", "babymetal", "atatarashii gakko", "atarashii gakko", "kaze fujii"
    )

    private val knownChineseArtists = setOf(
        "r1se", "unine", "into1", "the9", "ixform", "bonbon girls", "rocket girls", "nine percent",
        "tfboys", "tnt", "jay chou", "jj lin", "g.e.m", "gem", "eason chan", "jolin tsai",
        "mayday", "eric chou", "zhou shen", "hua chenyu", "jackson wang", "lay", "luhan",
        "wayv", "x-nine", "wang yibo", "xiao zhan", "kun", "cai xukun", "zhou zhennan"
    )

    private val knownKoreanArtists = setOf(
        "seventeen", "riize", "cravity", "newjeans", "iz*one", "izone", "bts", "blackpink",
        "twice", "stray kids", "enhypen", "txt", "tomorrow x together", "nct", "exo", "aespa",
        "ive", "le sserafim", "illit", "babymonster", "zerobaseone", "zb1", "boynextdoor",
        "tws", "kickflip", "cortis", "close your eyes", "wei", "cix", "e'last", "mcnd", "lucy",
        "iu", "taeyeon", "jungkook", "jimin", "v", "ateez", "the boyz", "treasure", "red velvet",
        "itzy", "nmixx", "(g)i-dle", "gidle", "kiss of life", "day6", "plave"
    )

    fun detectTrackDominantLanguage(
        allLines: List<String>,
        title: String = "",
        artist: String = ""
    ): String {
        val fullText = (allLines + listOf(title, artist)).joinToString("\n")
        var kanaCount = 0
        var hangulCount = 0
        var cjkCount = 0
        var simpOnlyCount = 0
        var jpPunctCount = 0
        var thaiCount = 0
        var cyrillicCount = 0
        var greekCount = 0
        var georgianCount = 0
        var armenianCount = 0
        var arabicCount = 0
        var hebrewCount = 0
        var devanagariCount = 0

        for (ch in fullText) {
            val code = ch.code
            when {
                code in 0x3040..0x309F || code in 0x30A0..0x30FF || code in 0xFF65..0xFF9F -> kanaCount++
                code in 0xAC00..0xD7AF || code in 0x1100..0x11FF || code in 0x3130..0x318F -> hangulCount++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> {
                    cjkCount++
                    if (ch in simplifiedOnlyMarkers) simpOnlyCount++
                }
                ch in japanesePunctMarkers -> jpPunctCount++
                code in 0x0E00..0x0E7F -> thaiCount++
                code in 0x0400..0x04FF -> cyrillicCount++
                code in 0x0370..0x03FF -> greekCount++
                code in 0x10A0..0x10FF -> georgianCount++
                code in 0x0530..0x058F -> armenianCount++
                code in 0x0600..0x06FF -> arabicCount++
                code in 0x0590..0x05FF -> hebrewCount++
                code in 0x0900..0x097F -> devanagariCount++
            }
        }

        val lowerArtist = artist.lowercase(Locale.ROOT)
        val lowerTitle = title.lowercase(Locale.ROOT)
        val isKnownJp = knownJapaneseArtists.any { lowerArtist.contains(it) } ||
            lowerTitle.contains("japanese ver") || lowerTitle.contains("jp ver") || lowerTitle.contains("jpn ver")
        val isKnownZh = knownChineseArtists.any { lowerArtist.contains(it) } ||
            lowerTitle.contains("chinese ver") || lowerTitle.contains("mandarin ver")
        val isKnownKo = knownKoreanArtists.any { lowerArtist.contains(it) } && !isKnownJp

        return when {
            kanaCount >= 2 && kanaCount >= hangulCount -> "ja"
            hangulCount >= 4 && hangulCount > kanaCount -> "ko"
            kanaCount >= 1 && cjkCount > 0 -> "ja"
            cjkCount >= 2 && isKnownJp && simpOnlyCount == 0 -> "ja"
            cjkCount >= 2 && jpPunctCount >= 2 && simpOnlyCount == 0 -> "ja"
            cjkCount >= 2 -> if (isKnownZh || simpOnlyCount > 0) "zh-CN" else "zh-CN"
            thaiCount >= 4 -> "th"
            cyrillicCount >= 4 -> "ru"
            greekCount >= 4 -> "el"
            georgianCount >= 4 -> "ka"
            armenianCount >= 4 -> "hy"
            arabicCount >= 4 -> "ar"
            hebrewCount >= 4 -> "he"
            devanagariCount >= 4 -> "hi"
            isKnownJp && cjkCount > 0 -> "ja"
            isKnownKo && hangulCount > 0 -> "ko"
            else -> detectLatinLanguage(fullText)
        }
    }

    fun detectLineLanguage(line: String, trackDominantLang: String): String {
        if (line.isBlank()) return trackDominantLang
        var kana = 0
        var hangul = 0
        var cjk = 0
        var simpOnly = 0
        var thai = 0
        var cyrillic = 0
        var greek = 0
        var georgian = 0
        var armenian = 0
        var arabic = 0
        var latin = 0

        for (ch in line) {
            val code = ch.code
            when {
                code in 0x3040..0x309F || code in 0x30A0..0x30FF || code in 0xFF65..0xFF9F -> kana++
                code in 0xAC00..0xD7AF || code in 0x3130..0x318F -> hangul++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> {
                    cjk++
                    if (ch in simplifiedOnlyMarkers) simpOnly++
                }
                code in 0x0E00..0x0E7F -> thai++
                code in 0x0400..0x04FF -> cyrillic++
                code in 0x0370..0x03FF -> greek++
                code in 0x10A0..0x10FF -> georgian++
                code in 0x0530..0x058F -> armenian++
                code in 0x0600..0x06FF -> arabic++
                ch in 'A'..'Z' || ch in 'a'..'z' || code in 0x00C0..0x024F -> latin++
            }
        }

        return when {
            kana > 0 -> "ja"
            hangul > 0 -> "ko"
            cjk > 0 -> {
                if (trackDominantLang == "ja") "ja"
                else if (trackDominantLang == "zh-CN" || trackDominantLang == "zh-TW") trackDominantLang
                else if (simpOnly > 0) "zh-CN"
                else "zh-CN"
            }
            thai > 0 -> "th"
            cyrillic > 0 -> "ru"
            greek > 0 -> "el"
            georgian > 0 -> "ka"
            armenian > 0 -> "hy"
            arabic > 0 -> "ar"
            latin > 0 -> if (trackDominantLang in setOf("es", "fr", "it", "pt", "de", "pl", "nl", "sv", "tr", "tl", "id", "vi", "en")) trackDominantLang else "en"
            else -> trackDominantLang
        }
    }

    fun needsRomanization(text: String): Boolean {
        for (ch in text) {
            val c = ch.code
            if (c > 0x024F && ch.isLetter()) return true
        }
        return false
    }

    private fun detectLatinLanguage(text: String): String {
        val lower = " ${text.lowercase(Locale.ROOT)} "
        return when {
            lower.contains("\u00F1") || lower.contains("\u00BF") || lower.contains(" que ") && lower.contains(" por ") -> "es"
            lower.contains(" c'est ") || lower.contains(" je ") && lower.contains(" vous ") -> "fr"
            lower.contains(" che ") && (lower.contains(" amore") || lower.contains(" sono ")) -> "it"
            lower.contains("\u00E3") || lower.contains("\u00F5") || lower.contains(" voc\u00EA ") -> "pt"
            lower.contains("\u00DF") || (lower.contains(" ich ") && lower.contains(" nicht ")) -> "de"
            lower.contains(" ako ") && lower.contains(" ikaw ") -> "tl"
            else -> "en"
        }
    }
}

object BounzeLyricsSyncStore {

    private const val PREF_NAME = "bounze_precision_lyric_sync_v1"
    private const val MIN_OFFSET_MS = -30_000L
    private const val MAX_OFFSET_MS = 30_000L

    private fun makeKey(trackId: String, title: String, artist: String, isVideoMode: Boolean): String {
        val mode = if (isVideoMode) "vid" else "aud"
        val cleanId = trackId.trim().takeIf { it.isNotBlank() }
            ?: "${artist.trim().lowercase(Locale.ROOT)}|${title.trim().lowercase(Locale.ROOT)}".hashCode().toString()
        return "${mode}_offset_$cleanId"
    }

    fun getSavedOffsetMs(context: Context, trackId: String, title: String, artist: String, isVideoMode: Boolean): Long {
        return runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val key = makeKey(trackId, title, artist, isVideoMode)
            if (prefs.contains(key)) prefs.getLong(key, 0L) else 0L
        }.getOrDefault(0L)
    }

    fun hasSavedOffset(context: Context, trackId: String, title: String, artist: String, isVideoMode: Boolean): Boolean {
        return runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.contains(makeKey(trackId, title, artist, isVideoMode))
        }.getOrDefault(false)
    }

    fun saveOffsetMs(context: Context, trackId: String, title: String, artist: String, isVideoMode: Boolean, offsetMs: Long) {
        runCatching {
            val clamped = offsetMs.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(makeKey(trackId, title, artist, isVideoMode), clamped)
                .apply()
        }
    }
}

object BounzeLinguisticEngine {

    private const val BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private val lineCache = ConcurrentHashMap<String, Pair<String, String>>()

    suspend fun enrichLinesWithRomanizationAndTranslation(
        lines: List<PrecisionLyricLine>,
        dominantLang: String,
        targetTranslationLang: String = "en"
    ): List<PrecisionLyricLine> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext lines
        val normTarget = targetTranslationLang.trim().lowercase(Locale.ROOT).ifBlank { "en" }

        val taggedLines = lines.map { line ->
            val lang = BounzeTrackLanguageResolver.detectLineLanguage(line.text, dominantLang)
            line.copy(detectedLang = lang)
        }

        val indicesByLang = LinkedHashMap<String, MutableList<Int>>()
        taggedLines.forEachIndexed { idx, line ->
            val needRoma = line.romanization.isBlank() && BounzeTrackLanguageResolver.needsRomanization(line.text)
            val needTrans = line.translation.isBlank() &&
                line.text.isNotBlank() &&
                !line.detectedLang.equals(normTarget, ignoreCase = true)
            if (needRoma || needTrans) {
                indicesByLang.getOrPut(line.detectedLang) { mutableListOf() }.add(idx)
            }
        }

        val mutableOut = taggedLines.toMutableList()

        for ((lang, indices) in indicesByLang) {
            val uncachedIndices = mutableListOf<Int>()
            for (idx in indices) {
                val line = mutableOut[idx]
                val cKey = "$lang|$normTarget|${line.text}"
                val cached = lineCache[cKey]
                if (cached != null) {
                    val roma = line.romanization.ifBlank { cached.first }
                    val trans = line.translation.ifBlank { cached.second }
                    mutableOut[idx] = line.copy(romanization = roma, translation = trans)
                } else {
                    uncachedIndices.add(idx)
                }
            }

            if (uncachedIndices.isEmpty()) continue

            val chunks = uncachedIndices.chunked(14)
            for (chunk in chunks) {
                val texts = chunk.map { mutableOut[it].text }
                val batchResults = fetchBatchRomanizationAndTranslation(texts, lang, normTarget)
                for (k in chunk.indices) {
                    val idx = chunk[k]
                    val line = mutableOut[idx]
                    val (fetchedRoma, fetchedTrans) = batchResults.getOrNull(k) ?: ("" to "")
                    val finalRoma = when {
                        line.romanization.isNotBlank() -> line.romanization
                        fetchedRoma.isNotBlank() && !isSameUnromanizedNonLatin(line.text, fetchedRoma) -> cleanRoma(fetchedRoma)
                        BounzeTrackLanguageResolver.needsRomanization(line.text) -> offlineFallbackRomanize(line.text, lang)
                        else -> ""
                    }
                    val finalTrans = when {
                        line.translation.isNotBlank() -> line.translation
                        fetchedTrans.isNotBlank() && !fetchedTrans.equals(line.text, ignoreCase = true) -> fetchedTrans.trim()
                        else -> ""
                    }
                    if (finalRoma.isNotBlank() || finalTrans.isNotBlank()) {
                        if (lineCache.size > 2400) {
                            lineCache.keys.take(400).forEach { lineCache.remove(it) }
                        }
                        lineCache["$lang|$normTarget|${line.text}"] = finalRoma to finalTrans
                    }
                    mutableOut[idx] = line.copy(
                        romanization = finalRoma,
                        translation = finalTrans
                    )
                }
            }
        }

        mutableOut
    }

    private fun fetchBatchRomanizationAndTranslation(
        texts: List<String>,
        sourceLang: String,
        targetLang: String
    ): List<Pair<String, String>> {
        if (texts.isEmpty()) return emptyList()
        val joined = texts.joinToString("\n") { it.replace("\n", " ").trim() }
        val parsed = requestGoogleTranslateSingle(joined, sourceLang, targetLang)
        if (parsed != null) {
            val transLines = parsed.second.split("\n").map { it.trim() }
            val romaLines = parsed.first.split("\n").map { it.trim() }
            val transOk = transLines.size == texts.size
            val romaOk = romaLines.size == texts.size || parsed.first.isBlank()
            if (transOk && romaOk) {
                return texts.indices.map { i ->
                    val r = romaLines.getOrNull(i).orEmpty()
                    val t = transLines.getOrNull(i).orEmpty()
                    r to t
                }
            }
        }

        return texts.map { single ->
            val res = requestGoogleTranslateSingle(single.trim(), sourceLang, targetLang)
            (res?.first.orEmpty()) to (res?.second.orEmpty())
        }
    }

    private fun requestGoogleTranslateSingle(
        text: String,
        sourceLang: String,
        targetLang: String
    ): Pair<String, String>? {
        if (text.isBlank()) return "" to ""
        val sl = when (sourceLang.lowercase(Locale.ROOT)) {
            "zh", "zh-cn", "zh-hans" -> "zh-CN"
            "zh-tw", "zh-hant" -> "zh-TW"
            "jp" -> "ja"
            "kr" -> "ko"
            else -> sourceLang
        }
        val urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=${enc(sl)}&tl=${enc(targetLang)}&dt=t&dt=rm&q=${enc(text)}"
        val body = httpGet(urlStr) ?: return null
        return runCatching {
            val root = JSONArray(body)
            val segs = root.optJSONArray(0) ?: return@runCatching "" to ""
            val transSb = StringBuilder()
            val romaSb = StringBuilder()
            for (i in 0 until segs.length()) {
                val seg = segs.optJSONArray(i) ?: continue
                if (!seg.isNull(0)) {
                    transSb.append(seg.optString(0))
                }
                if (seg.length() >= 4 && !seg.isNull(3)) {
                    val rPart = seg.optString(3)
                    if (rPart.isNotBlank()) {
                        if (romaSb.isNotEmpty() && !romaSb.endsWith("\n")) romaSb.append("\n")
                        romaSb.append(rPart)
                    }
                }
            }
            romaSb.toString().trim() to transSb.toString().trim()
        }.getOrNull()
    }

    private fun isSameUnromanizedNonLatin(original: String, candidate: String): Boolean {
        if (candidate.trim().equals(original.trim(), ignoreCase = true)) return true
        return BounzeTrackLanguageResolver.needsRomanization(candidate) && !candidate.any { it in 'a'..'z' || it in 'A'..'Z' }
    }

    private fun cleanRoma(raw: String): String {
        return raw
            .replace(Regex("\\s+"), " ")
            .replace(" ,", ",")
            .replace(" .", ".")
            .replace(" ?", "?")
            .replace(" !", "!")
            .trim()
    }

    fun offlineFallbackRomanize(text: String, lang: String): String {
        return when (lang) {
            "ko" -> romanizeHangulOffline(text)
            "ja" -> romanizeKanaOffline(text)
            "ru" -> romanizeCyrillicOffline(text)
            "el" -> romanizeGreekOffline(text)
            else -> ""
        }
    }

    private fun romanizeHangulOffline(input: String): String {
        val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
        val medials = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
        val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "l", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
        val sb = StringBuilder()
        for (ch in input) {
            val code = ch.code
            if (code in 0xAC00..0xD7A3) {
                val s = code - 0xAC00
                val i = s / 588
                val m = (s % 588) / 28
                val f = s % 28
                sb.append(initials[i]).append(medials[m]).append(finals[f])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    private val kanaMap = mapOf(
        "\u3042" to "a", "\u3044" to "i", "\u3046" to "u", "\u3048" to "e", "\u304A" to "o",
        "\u304B" to "ka", "\u304D" to "ki", "\u304F" to "ku", "\u3051" to "ke", "\u3053" to "ko",
        "\u3055" to "sa", "\u3057" to "shi", "\u3059" to "su", "\u305B" to "se", "\u305D" to "so",
        "\u305F" to "ta", "\u3061" to "chi", "\u3064" to "tsu", "\u3066" to "te", "\u3068" to "to",
        "\u306A" to "na", "\u306B" to "ni", "\u306C" to "nu", "\u306D" to "ne", "\u306E" to "no",
        "\u306F" to "ha", "\u3072" to "hi", "\u3075" to "fu", "\u3078" to "he", "\u307B" to "ho",
        "\u307E" to "ma", "\u307F" to "mi", "\u3080" to "mu", "\u3081" to "me", "\u3082" to "mo",
        "\u3084" to "ya", "\u3086" to "yu", "\u3088" to "yo",
        "\u3089" to "ra", "\u308A" to "ri", "\u308B" to "ru", "\u308C" to "re", "\u308D" to "ro",
        "\u308F" to "wa", "\u3092" to "o", "\u3093" to "n",
        "\u304C" to "ga", "\u304E" to "gi", "\u3050" to "gu", "\u3052" to "ge", "\u3054" to "go",
        "\u3056" to "za", "\u3058" to "ji", "\u305A" to "zu", "\u305C" to "ze", "\u305E" to "zo",
        "\u3060" to "da", "\u3062" to "ji", "\u3065" to "zu", "\u3067" to "de", "\u3069" to "do",
        "\u3070" to "ba", "\u3073" to "bi", "\u3076" to "bu", "\u3079" to "be", "\u307C" to "bo",
        "\u3071" to "pa", "\u3074" to "pi", "\u3077" to "pu", "\u307A" to "pe", "\u307D" to "po"
    )

    private fun romanizeKanaOffline(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            val hira = if (ch.code in 0x30A1..0x30F6) (ch.code - 0x60).toChar() else ch
            val mapped = kanaMap[hira.toString()]
            if (mapped != null) sb.append(mapped)
            else if (ch == '\u30FC') { if (sb.isNotEmpty()) sb.append(sb.last()) }
            else sb.append(ch)
        }
        return sb.toString().trim()
    }

    private fun romanizeCyrillicOffline(input: String): String {
        val map = mapOf(
            '\u0430' to "a", '\u0431' to "b", '\u0432' to "v", '\u0433' to "g", '\u0434' to "d",
            '\u0435' to "e", '\u0451' to "yo", '\u0436' to "zh", '\u0437' to "z", '\u0438' to "i",
            '\u0439' to "y", '\u043A' to "k", '\u043B' to "l", '\u043C' to "m", '\u043D' to "n",
            '\u043E' to "o", '\u043F' to "p", '\u0440' to "r", '\u0441' to "s", '\u0442' to "t",
            '\u0443' to "u", '\u0444' to "f", '\u0445' to "kh", '\u0446' to "ts", '\u0447' to "ch",
            '\u0448' to "sh", '\u0449' to "shch", '\u044B' to "y", '\u044D' to "e", '\u044E' to "yu",
            '\u044F' to "ya", '\u044C' to "", '\u044A' to ""
        )
        val sb = StringBuilder()
        for (ch in input) {
            val low = ch.lowercaseChar()
            val mapped = map[low]
            if (mapped != null) sb.append(if (ch.isUpperCase()) mapped.replaceFirstChar { it.uppercaseChar() } else mapped)
            else sb.append(ch)
        }
        return sb.toString().trim()
    }

    private fun romanizeGreekOffline(input: String): String {
        val map = mapOf(
            '\u03B1' to "a", '\u03AC' to "a", '\u03B2' to "v", '\u03B3' to "g", '\u03B4' to "d",
            '\u03B5' to "e", '\u03AD' to "e", '\u03B6' to "z", '\u03B7' to "i", '\u03AE' to "i",
            '\u03B8' to "th", '\u03B9' to "i", '\u03AF' to "i", '\u03BA' to "k", '\u03BB' to "l",
            '\u03BC' to "m", '\u03BD' to "n", '\u03BE' to "x", '\u03BF' to "o", '\u03CC' to "o",
            '\u03C0' to "p", '\u03C1' to "r", '\u03C3' to "s", '\u03C2' to "s", '\u03C4' to "t",
            '\u03C5' to "y", '\u03CD' to "y", '\u03C6' to "f", '\u03C7' to "ch", '\u03C8' to "ps",
            '\u03C9' to "o", '\u03CE' to "o"
        )
        val sb = StringBuilder()
        for (ch in input) {
            val low = ch.lowercaseChar()
            val mapped = map[low]
            if (mapped != null) sb.append(if (ch.isUpperCase()) mapped.replaceFirstChar { it.uppercaseChar() } else mapped)
            else sb.append(ch)
        }
        return sb.toString().trim()
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("User-Agent", BROWSER_UA)
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

private data class RawLyricCandidate(
    val sourceName: String,
    val syncedLrc: String,
    val yrcText: String = "",
    val romaLrc: String = "",
    val transLrc: String = "",
    val durationSec: Long = 0L,
    val matchScore: Int = 0
)

object BounzePrecisionLyricsFetcher {

    private const val BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L

    private val bundleCache = ConcurrentHashMap<String, Pair<Long, PrecisionLyricsBundle>>()

    private val lrcTimeTagRx = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val enhancedWordRx = Regex("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]+)")
    private val offsetTagRx = Regex("\\[offset\\s*:\\s*([+-]?\\d+)\\s*]", RegexOption.IGNORE_CASE)
    private val yrcLineRx = Regex("^\\[(\\d+),(\\d+)](.*)$")
    private val yrcWordRx = Regex("\\((\\d+),(\\d+),\\d+\\)([^\\(]*)")

    private val creditNoiseRx = Regex(
        "^\\s*(\u4F5C\u8BCD|\u4F5C\u66F2|\u7F16\u66F2|\u5236\u4F5C\u4EBA|\u6DF7\u97F3|\u6BCD\u5E26|\u5F55\u97F3|\u5408\u58F0|\u548C\u58F0|\u76D1\u5236|\u51FA\u54C1|\u53D1\u884C|\u7B56\u5212|lyricist|composer|arranger|producer|mixed by|mastered by)\\s*[:\uFF1A]",
        RegexOption.IGNORE_CASE
    )
    private val waterMarkRx = Regex(
        "(qq\u97F3\u4E50|\u7F51\u6613\u4E91\u97F3\u4E50|\u9177\u72D7\u97F3\u4E50|\u7EAF\u97F3\u4E50\uFF0C\u8BF7\u6B23\u8D4F|lrc\\s+by|synced\\s+by|musixmatch)",
        RegexOption.IGNORE_CASE
    )

    suspend fun fetchBestSyncedLyrics(
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 0L,
        targetLang: String = "en",
        isVideoMode: Boolean = false,
        skipLinguisticEnrichment: Boolean = false
    ): PrecisionLyricsBundle? = withContext(Dispatchers.IO) {
        val credit = BounzeArtistChannelNormalizer.normalizeTrack(title, artist)
        val cleanTitle = cleanTrackTitle(credit.title.ifBlank { title })
        val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(artist) }
        if (cleanTitle.isBlank()) return@withContext null

        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        val cacheKey = "${normKey(cleanArtist)}|${normKey(cleanTitle)}|${durSec / 4L}|$targetLang|$isVideoMode|$skipLinguisticEnrichment"
        val now = System.currentTimeMillis()
        bundleCache[cacheKey]?.let { (ts, cached) ->
            if (now - ts < CACHE_TTL_MS && cached.lines.isNotEmpty()) return@withContext cached
        }

        val candidates = coroutineScope {
            val lrclibDef = async { runCatching { fetchFromLrcLib(cleanTitle, cleanArtist, album, durSec) }.getOrDefault(emptyList()) }
            val neteaseDef = async { runCatching { fetchFromNetEase(cleanTitle, cleanArtist, durSec) }.getOrDefault(emptyList()) }
            val kugouDef = async { runCatching { fetchFromKuGou(cleanTitle, cleanArtist, durationMs) }.getOrDefault(emptyList()) }
            lrclibDef.await() + neteaseDef.await() + kugouDef.await()
        }

        val best = candidates
            .filter { it.syncedLrc.isNotBlank() || it.yrcText.isNotBlank() }
            .maxByOrNull { scoreCandidate(it, durSec) }
            ?: return@withContext null

        val parsed = parseCandidate(best, cleanTitle, cleanArtist, durSec, isVideoMode)
            ?: return@withContext null

        val enrichedLines = if (skipLinguisticEnrichment) {
            parsed.lines
        } else {
            BounzeLinguisticEngine.enrichLinesWithRomanizationAndTranslation(
                lines = parsed.lines,
                dominantLang = parsed.dominantLang,
                targetTranslationLang = targetLang
            )
        }

        val finalBundle = parsed.copy(lines = enrichedLines)
        if (bundleCache.size > 120) {
            bundleCache.keys.take(30).forEach { bundleCache.remove(it) }
        }
        bundleCache[cacheKey] = now to finalBundle
        finalBundle
    }

    private fun scoreCandidate(c: RawLyricCandidate, expectedDurSec: Long): Int {
        var score = c.matchScore
        if (c.yrcText.isNotBlank()) score += 26
        if (c.romaLrc.isNotBlank()) score += 14
        if (c.syncedLrc.contains("<") && enhancedWordRx.containsMatchIn(c.syncedLrc)) score += 22
        if (expectedDurSec > 20L && c.durationSec > 20L) {
            val diff = abs(expectedDurSec - c.durationSec)
            score += when {
                diff <= 2L -> 42
                diff <= 5L -> 28
                diff <= 10L -> 12
                diff > 25L -> -30
                else -> 0
            }
        }
        return score
    }

    private fun parseCandidate(
        cand: RawLyricCandidate,
        title: String,
        artist: String,
        playingDurSec: Long,
        isVideoMode: Boolean
    ): PrecisionLyricsBundle? {
        val offsetMatch = offsetTagRx.find(cand.syncedLrc)
        val embeddedOffsetMs = offsetMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

        val baseLines = if (cand.yrcText.isNotBlank()) {
            parseYrcLines(cand.yrcText).ifEmpty { parseSyncedLrcLines(cand.syncedLrc, embeddedOffsetMs) }
        } else {
            parseSyncedLrcLines(cand.syncedLrc, embeddedOffsetMs)
        }
        if (baseLines.isEmpty()) return null

        val romaMap = if (cand.romaLrc.isNotBlank()) parseSyncedLrcLines(cand.romaLrc, embeddedOffsetMs) else emptyList()
        val transMap = if (cand.transLrc.isNotBlank()) parseSyncedLrcLines(cand.transLrc, embeddedOffsetMs) else emptyList()

        val dominantLang = BounzeTrackLanguageResolver.detectTrackDominantLanguage(
            allLines = baseLines.map { it.text },
            title = title,
            artist = artist
        )

        val merged = baseLines.mapIndexed { idx, line ->
            val nextStart = baseLines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4500L)
            val resolvedEnd = if (line.endTimeMs > line.timeMs) line.endTimeMs else nextStart
            val matchedRoma = romaMap.minByOrNull { abs(it.timeMs - line.timeMs) }
                ?.takeIf { abs(it.timeMs - line.timeMs) <= 450L }
                ?.text.orEmpty()
            val matchedTrans = transMap.minByOrNull { abs(it.timeMs - line.timeMs) }
                ?.takeIf { abs(it.timeMs - line.timeMs) <= 450L && !it.text.equals(line.text, ignoreCase = true) }
                ?.text.orEmpty()
            val lineLang = BounzeTrackLanguageResolver.detectLineLanguage(line.text, dominantLang)
            line.copy(
                endTimeMs = resolvedEnd,
                romanization = if (matchedRoma.isNotBlank() && !BounzeTrackLanguageResolver.needsRomanization(matchedRoma)) matchedRoma else "",
                translation = if (matchedTrans.isNotBlank() && isEnglishText(matchedTrans)) matchedTrans else "",
                detectedLang = lineLang
            )
        }

        val recommendedVideoShift = if (isVideoMode && playingDurSec > 30L && cand.durationSec > 30L) {
            val deltaMs = (playingDurSec - cand.durationSec) * 1000L
            if (deltaMs in 4_000L..25_000L) (deltaMs * 0.55f).toLong() else 0L
        } else 0L

        return PrecisionLyricsBundle(
            lines = merged,
            isSynced = true,
            hasWordTiming = merged.any { it.words.isNotEmpty() },
            dominantLang = dominantLang,
            sourceName = cand.sourceName,
            sourceDurationSec = cand.durationSec,
            embeddedOffsetMs = embeddedOffsetMs,
            recommendedVideoIntroOffsetMs = recommendedVideoShift,
            rawSyncedLrc = cand.syncedLrc
        )
    }

    private fun parseYrcLines(yrc: String): List<PrecisionLyricLine> {
        val out = mutableListOf<PrecisionLyricLine>()
        for (rawLine in yrc.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank() || trimmed.startsWith("{")) continue
            val m = yrcLineRx.find(trimmed) ?: continue
            val startMs = m.groupValues[1].toLongOrNull() ?: continue
            val durMs = m.groupValues[2].toLongOrNull() ?: 3500L
            val body = m.groupValues[3]
            val words = mutableListOf<PrecisionWordSpan>()
            val fullText = StringBuilder()
            for (wm in yrcWordRx.findAll(body)) {
                val ws = wm.groupValues[1].toLongOrNull() ?: startMs
                val wd = wm.groupValues[2].toLongOrNull() ?: 220L
                val wt = wm.groupValues[3]
                if (wt.isNotEmpty()) {
                    fullText.append(wt)
                    words.add(PrecisionWordSpan(wt, ws, ws + wd.coerceAtLeast(40L)))
                }
            }
            val text = fullText.toString().trim()
            if (text.isBlank() || isNonLyricSpam(text, startMs)) continue
            out.add(
                PrecisionLyricLine(
                    timeMs = startMs,
                    endTimeMs = startMs + durMs.coerceAtLeast(400L),
                    text = text,
                    words = words
                )
            )
        }
        return out.sortedBy { it.timeMs }
    }

    private fun parseSyncedLrcLines(lrc: String, offsetMs: Long): List<PrecisionLyricLine> {
        val out = mutableListOf<PrecisionLyricLine>()
        for (rawLine in lrc.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank()) continue
            val matches = lrcTimeTagRx.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            val contentRaw = lrcTimeTagRx.replace(trimmed, "").trim()
            if (contentRaw.isBlank()) continue

            val wordMatches = enhancedWordRx.findAll(contentRaw).toList()
            val cleanText = if (wordMatches.isNotEmpty()) {
                wordMatches.joinToString("") { it.groupValues[4] }.trim()
            } else {
                contentRaw
            }
            if (cleanText.isBlank()) continue

            val wordSpans = if (wordMatches.isNotEmpty()) {
                wordMatches.mapIndexed { idx, wm ->
                    val ws = (parseTimestampMs(wm) - offsetMs).coerceAtLeast(0L)
                    val nextWs = wordMatches.getOrNull(idx + 1)?.let { (parseTimestampMs(it) - offsetMs).coerceAtLeast(ws + 60L) }
                        ?: (ws + 420L)
                    PrecisionWordSpan(wm.groupValues[4], ws, nextWs)
                }
            } else emptyList()

            for (tm in matches) {
                val ts = (parseTimestampMs(tm) - offsetMs).coerceAtLeast(0L)
                if (isNonLyricSpam(cleanText, ts)) continue
                out.add(
                    PrecisionLyricLine(
                        timeMs = ts,
                        endTimeMs = ts,
                        text = cleanText,
                        words = wordSpans
                    )
                )
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun parseTimestampMs(m: MatchResult): Long {
        val min = m.groupValues[1].toLongOrNull() ?: 0L
        val sec = m.groupValues[2].toLongOrNull() ?: 0L
        val fracRaw = m.groupValues[3]
        val ms = when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            else -> fracRaw.take(3).toLongOrNull() ?: 0L
        }
        return min * 60_000L + sec * 1000L + ms
    }

    private fun isNonLyricSpam(text: String, timeMs: Long): Boolean {
        if (waterMarkRx.containsMatchIn(text)) return true
        if (timeMs < 20_000L && creditNoiseRx.containsMatchIn(text)) return true
        return false
    }

    private fun isEnglishText(text: String): Boolean {
        var latin = 0
        var nonLatin = 0
        for (ch in text) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') latin++
            else if (ch.code > 0x024F && ch.isLetter()) nonLatin++
        }
        return latin >= 3 && nonLatin == 0
    }

    private fun fetchFromLrcLib(title: String, artist: String, album: String, durSec: Long): List<RawLyricCandidate> {
        val out = mutableListOf<RawLyricCandidate>()
        if (durSec > 10L) {
            val exactUrl = "https://lrclib.net/api/get?track_name=${enc(title)}&artist_name=${enc(artist)}&album_name=${enc(album)}&duration=$durSec"
            httpGet(exactUrl)?.let { body ->
                runCatching {
                    val obj = JSONObject(body)
                    val synced = obj.optString("syncedLyrics").trim()
                    if (synced.isNotBlank()) {
                        out.add(
                            RawLyricCandidate(
                                sourceName = "LRCLIB Exact",
                                syncedLrc = synced,
                                durationSec = obj.optDouble("duration", durSec.toDouble()).toLong(),
                                matchScore = 92
                            )
                        )
                    }
                }
            }
        }

        val searchUrl = "https://lrclib.net/api/search?track_name=${enc(title)}&artist_name=${enc(artist)}"
        httpGet(searchUrl)?.let { body ->
            runCatching {
                val arr = JSONArray(body)
                val targetTitleKey = normKey(title)
                val targetArtistKey = normKey(artist)
                for (i in 0 until minOf(arr.length(), 8)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val synced = obj.optString("syncedLyrics").trim()
                    if (synced.isBlank()) continue
                    val tKey = normKey(obj.optString("trackName"))
                    val aKey = normKey(obj.optString("artistName"))
                    val titleOk = tKey == targetTitleKey || tKey.contains(targetTitleKey) || targetTitleKey.contains(tKey)
                    val artistOk = targetArtistKey.isBlank() || aKey.contains(targetArtistKey) || targetArtistKey.contains(aKey)
                    if (!titleOk || !artistOk) continue
                    val sc = if (tKey == targetTitleKey && aKey == targetArtistKey) 86 else 74
                    out.add(
                        RawLyricCandidate(
                            sourceName = "LRCLIB",
                            syncedLrc = synced,
                            durationSec = obj.optDouble("duration", 0.0).toLong(),
                            matchScore = sc
                        )
                    )
                }
            }
        }
        return out
    }

    private fun fetchFromNetEase(title: String, artist: String, durSec: Long): List<RawLyricCandidate> {
        val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")
        val body = httpGet("https://music.163.com/api/search/get/web?s=${enc("$artist $title".trim())}&type=1&limit=8", headers)
            ?: return emptyList()
        val songs = runCatching { JSONObject(body).optJSONObject("result")?.optJSONArray("songs") }.getOrNull()
            ?: return emptyList()

        val targetTitleKey = normKey(title)
        val targetArtistKey = normKey(artist)
        var bestId = 0L
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until songs.length()) {
            val s = songs.optJSONObject(i) ?: continue
            val id = s.optLong("id", 0L)
            if (id <= 0L) continue
            val sName = s.optString("name")
            val artistsArr = s.optJSONArray("artists")
            val sArtist = if (artistsArr != null) {
                (0 until artistsArr.length()).mapNotNull { artistsArr.optJSONObject(it)?.optString("name") }.joinToString(" ")
            } else ""
            val sDur = s.optLong("duration", 0L) / 1000L

            val tKey = normKey(sName)
            val aKey = normKey(sArtist)
            val titleMatch = tKey == targetTitleKey || tKey.contains(targetTitleKey) || targetTitleKey.contains(tKey)
            val artistMatch = targetArtistKey.isBlank() || aKey.contains(targetArtistKey) || targetArtistKey.contains(aKey)
            if (!titleMatch || !artistMatch) continue

            var sc = if (tKey == targetTitleKey) 82 else 68
            if (durSec > 20L && sDur > 20L && abs(durSec - sDur) <= 4L) sc += 14
            if (sc > bestScore) {
                bestScore = sc
                bestId = id
                bestDur = sDur
            }
        }
        if (bestId <= 0L) return emptyList()

        val lyrBody = httpGet("https://music.163.com/api/song/lyric?id=$bestId&lv=1&kv=1&tv=1&rv=1&yv=1", headers)
            ?: return emptyList()
        return runCatching {
            val obj = JSONObject(lyrBody)
            val lrc = obj.optJSONObject("lrc")?.optString("lyric").orEmpty().trim()
            val yrc = obj.optJSONObject("yrc")?.optString("lyric").orEmpty().trim()
            val roma = obj.optJSONObject("romalrc")?.optString("lyric").orEmpty().trim()
            val trans = obj.optJSONObject("tlyric")?.optString("lyric").orEmpty().trim()
            if (lrc.isBlank() && yrc.isBlank()) emptyList()
            else listOf(
                RawLyricCandidate(
                    sourceName = if (yrc.isNotBlank()) "NetEase YRC" else "NetEase",
                    syncedLrc = lrc,
                    yrcText = yrc,
                    romaLrc = roma,
                    transLrc = trans,
                    durationSec = bestDur,
                    matchScore = bestScore
                )
            )
        }.getOrDefault(emptyList())
    }

    private fun fetchFromKuGou(title: String, artist: String, durationMs: Long): List<RawLyricCandidate> {
        val durParam = if (durationMs > 10_000L) durationMs else 210_000L
        val searchBody = httpGet(
            "https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=${enc("$artist - $title")}&duration=$durParam"
        ) ?: return emptyList()
        val cands = runCatching { JSONObject(searchBody).optJSONArray("candidates") }.getOrNull() ?: return emptyList()
        if (cands.length() == 0) return emptyList()

        val first = cands.optJSONObject(0) ?: return emptyList()
        val id = first.optString("id").trim()
        val key = first.optString("accesskey").trim()
        val durSec = (first.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
        if (id.isBlank() || key.isBlank()) return emptyList()

        val dlBody = httpGet("https://lyrics.kugou.com/download?ver=1&client=pc&id=${enc(id)}&accesskey=${enc(key)}&fmt=lrc&charset=utf8")
            ?: return emptyList()
        return runCatching {
            val b64 = JSONObject(dlBody).optString("content").trim()
            if (b64.isBlank()) return@runCatching emptyList()
            val decoded = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
            if (decoded.isBlank()) emptyList()
            else listOf(
                RawLyricCandidate(
                    sourceName = "KuGou Synced",
                    syncedLrc = decoded,
                    durationSec = durSec,
                    matchScore = 76
                )
            )
        }.getOrDefault(emptyList())
    }

    fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(Regex("\\s*[\\(\\[](official[^\\)\\]]*|mv|m/v|music\\s*video|lyric\\s*video|audio|hd|4k|hq|visualizer)[\\)\\]]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun normKey(raw: String): String {
        val simp = BounzeCjkScriptNormalizer.toSimplified(cleanTrackTitle(raw))
        val decomposed = Normalizer.normalize(simp, Normalizer.Form.NFKD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), "")
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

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
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
