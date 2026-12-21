package com.example.bounze.core.integration

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater

enum class SyncGranularity {
    SYLLABLE,
    WORD,
    LINE,
    PLAIN
}

enum class DetectedScript {
    LATIN,
    JAPANESE,
    CHINESE_SIMPLIFIED_CN,
    CHINESE_TRADITIONAL_TW,
    KOREAN_HANGUL,
    CYRILLIC,
    GREEK,
    ARABIC,
    OTHER
}

data class BounzeLyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class BounzeLyricLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<BounzeLyricWord> = emptyList(),
    val backgroundVocals: List<BounzeLyricLine> = emptyList(),
    val agent: String? = null,
    val translation: String? = null,
    val romanization: String? = null,
    val isInterlude: Boolean = false
)

data class BounzeSyncedLyrics(
    val lines: List<BounzeLyricLine>,
    val syncType: SyncGranularity,
    val sourceProvider: String,
    val attributionUrl: String? = null,
    val instrumental: Boolean = false,
    val detectedScript: DetectedScript = DetectedScript.LATIN
)

object BounzeLyricsSanitizerAndDecoders {

    private val krcXorKey = byteArrayOf(
        64, 71, 97, 119, 94, 50, 116, 71,
        81, 54, 49, 45, -50, -46, 110, 105
    )

    private val noiseSuffixRegex = Regex(
        """\s*(\(|\[)\s*(official(\s+music|\s+lyric|\s+audio)?\s*(video|audio|mv|visualizer)?|remaster(ed)?(\s+\d{4})?|flac|hi-?res|audio|lyric\s*video|lyrics|hd|4k|feat\.?[^\)\]]+|ft\.?[^\)\]]+)(\)|\])""",
        RegexOption.IGNORE_CASE
    )

    private val creditLineRegex = Regex(
        """^(lyrics\s*by|composed\s*by|arranged\s*by|written\s*by|produced\s*by|mixed\s*by|mastered\s*by|vocals\s*by|guitar|bass|drums|licensed\s*by|provided\s*to\s*youtube|synced\s*by|romanization|english\s*translation|\u4f5c\u8bcd|\u4f5c\u66f2|\u7f16\u66f2|\u5236\u4f5c\u4eba|\u6df7\u97f3|\u6bcd\u5e26|\u4f5c\u8a5e|\u7de8\u66f2|\u88fd\u4f5c\u4eba|\uc791\uc0ac|\uc791\uace1|\ud3b8\uace1|\u6f14\u5531|\u539f\u5531|\u8bcd|\u66f2)\s*[:\uff1a]""",
        RegexOption.IGNORE_CASE
    )

    private val sectionHeaderRegex = Regex(
        """^(\[|\()\s*(intro|verse(\s*\d+)?|pre-?chorus(\s*\d+)?|chorus(\s*\d+)?|post-?chorus(\s*\d+)?|bridge(\s*\d+)?|outro|instrumental(\s*break)?|guitar\s*solo|dance\s*break|hook|refrain|interlude|spoken|romaji|kanji|hangul)\s*(\]|\))$""",
        RegexOption.IGNORE_CASE
    )

    private val watermarkRegex = Regex(
        """(lrc\.red|musixmatch\.com|megalobiz|lyricsify|rentanadviser|https?://\S+|www\.\S+|\[ti:|\[ar:|\[al:|\[by:|\[offset:|\[re:|\[ve:)""",
        RegexOption.IGNORE_CASE
    )

    private val pureDecorativeRegex = Regex(
        """^[\s\*\-\~\_\.\,\!\?\/\\\|\+\=\u2022\u25AA\u25CF\u25A0\u2606\u00B0\u2661\u25C7\u00A4\u266A\u266B\u266C\u2669]+$"""
    )

    private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")
    private val yrcLineRegex = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val yrcWordRegex = Regex("""\((\d+),(\d+),\d+\)([^\(]*)""")
    private val krcLineRegex = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val krcWordRegex = Regex("""<(\d+),(\d+),\d+>([^<]*)""")

    fun normalizeQueryText(input: String): String {
        var cleaned = input.trim()
        cleaned = noiseSuffixRegex.replace(cleaned, "")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        return cleaned
    }

    fun detectScript(text: String): DetectedScript {
        var hasHiraganaOrKatakana = false
        var hasHangul = false
        var hasCjkIdeograph = false
        var hasCyrillic = false
        var hasGreek = false
        var hasArabic = false
        var traditionalHint = false

        val tradChars = "\u7e41\u9ad4\u611b\u5922\u570b\u8a9e\u6642\u9593\u6a02\u6b4c\u807d\u9019\u5011\u70ba\u8aaa\u9084\u6703\u9ede"
        for (ch in text) {
            val code = ch.code
            when {
                code in 0x3040..0x30FF || code in 0x31F0..0x31FF -> hasHiraganaOrKatakana = true
                code in 0xAC00..0xD7AF || code in 0x1100..0x11FF -> hasHangul = true
                code in 0x4E00..0x9FFF -> {
                    hasCjkIdeograph = true
                    if (ch in tradChars) traditionalHint = true
                }
                code in 0x0400..0x04FF -> hasCyrillic = true
                code in 0x0370..0x03FF -> hasGreek = true
                code in 0x0600..0x06FF -> hasArabic = true
            }
        }
        return when {
            hasHiraganaOrKatakana -> DetectedScript.JAPANESE
            hasHangul -> DetectedScript.KOREAN_HANGUL
            hasCjkIdeograph && traditionalHint -> DetectedScript.CHINESE_TRADITIONAL_TW
            hasCjkIdeograph -> DetectedScript.CHINESE_SIMPLIFIED_CN
            hasCyrillic -> DetectedScript.CYRILLIC
            hasGreek -> DetectedScript.GREEK
            hasArabic -> DetectedScript.ARABIC
            else -> DetectedScript.LATIN
        }
    }

    fun isNonLyricNoise(lineText: String, trackTitle: String = "", artistName: String = "", startMs: Long = Long.MAX_VALUE): Boolean {
        val trimmed = lineText.trim()
        if (trimmed.isEmpty()) return true
        if (pureDecorativeRegex.matches(trimmed)) return true
        if (creditLineRegex.containsMatchIn(trimmed)) return true
        if (sectionHeaderRegex.matches(trimmed)) return true
        if (watermarkRegex.containsMatchIn(trimmed)) return true
        if (startMs <= 2500L && trackTitle.isNotBlank() && artistName.isNotBlank()) {
            val lower = trimmed.lowercase()
            val tLower = normalizeQueryText(trackTitle).lowercase()
            val aLower = normalizeQueryText(artistName).lowercase()
            if (tLower.isNotBlank() && aLower.isNotBlank() && lower.contains(tLower) && lower.contains(aLower) && lower.length <= tLower.length + aLower.length + 12) {
                return true
            }
        }
        return false
    }

    fun sanitizeAndInsertInterludes(
        rawLines: List<BounzeLyricLine>,
        trackTitle: String = "",
        artistName: String = "",
        interludeThresholdMs: Long = 5000L
    ): List<BounzeLyricLine> {
        val filtered = rawLines
            .filterNot { isNonLyricNoise(it.text, trackTitle, artistName, it.startMs) }
            .sortedBy { it.startMs }
            .map { line ->
                val cleanBg = line.backgroundVocals.filterNot { isNonLyricNoise(it.text, trackTitle, artistName, it.startMs) }
                line.copy(text = line.text.trim(), backgroundVocals = cleanBg)
            }

        if (filtered.isEmpty()) return emptyList()

        val result = ArrayList<BounzeLyricLine>(filtered.size + 4)
        for (i in filtered.indices) {
            val current = filtered[i]
            val nextStart = if (i + 1 < filtered.size) filtered[i + 1].startMs else current.endMs.coerceAtLeast(current.startMs + 3000L)
            val resolvedEnd = if (current.endMs > current.startMs) current.endMs.coerceAtMost(nextStart) else nextStart
            result.add(current.copy(endMs = resolvedEnd))

            if (i + 1 < filtered.size) {
                val gap = filtered[i + 1].startMs - resolvedEnd
                if (gap >= interludeThresholdMs) {
                    result.add(
                        BounzeLyricLine(
                            startMs = resolvedEnd + 400L,
                            endMs = filtered[i + 1].startMs - 400L,
                            text = "",
                            isInterlude = true
                        )
                    )
                }
            }
        }
        return result
    }

    fun parseLrc(rawLrc: String, provider: String, trackTitle: String = "", artistName: String = ""): BounzeSyncedLyrics {
        val parsed = mutableListOf<BounzeLyricLine>()
        for (raw in rawLrc.lines()) {
            val match = lrcLineRegex.find(raw.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val fracMs = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> (fracStr.take(3).toLongOrNull() ?: 0L)
            }
            val startMs = min * 60_000L + sec * 1000L + fracMs
            val text = match.groupValues[4].trim()
            parsed.add(BounzeLyricLine(startMs = startMs, endMs = startMs, text = text))
        }
        val clean = sanitizeAndInsertInterludes(parsed, trackTitle, artistName)
        val combinedText = clean.joinToString(" ") { it.text }
        return BounzeSyncedLyrics(
            lines = clean,
            syncType = if (clean.isNotEmpty()) SyncGranularity.LINE else SyncGranularity.PLAIN,
            sourceProvider = provider,
            detectedScript = detectScript(combinedText)
        )
    }

    fun parseNetEaseYrc(rawYrc: String, trackTitle: String = "", artistName: String = ""): BounzeSyncedLyrics {
        val parsed = mutableListOf<BounzeLyricLine>()
        for (raw in rawYrc.lines()) {
            val match = yrcLineRegex.find(raw.trim()) ?: continue
            val lineStart = match.groupValues[1].toLongOrNull() ?: continue
            val lineDur = match.groupValues[2].toLongOrNull() ?: 0L
            val body = match.groupValues[3]
            val words = mutableListOf<BounzeLyricWord>()
            val sb = StringBuilder()
            for (wm in yrcWordRegex.findAll(body)) {
                val wStart = wm.groupValues[1].toLongOrNull() ?: continue
                val wDur = wm.groupValues[2].toLongOrNull() ?: 0L
                val wText = wm.groupValues[3]
                words.add(BounzeLyricWord(wStart, wStart + wDur, wText))
                sb.append(wText)
            }
            parsed.add(BounzeLyricLine(lineStart, lineStart + lineDur, sb.toString().trim(), words))
        }
        val clean = sanitizeAndInsertInterludes(parsed, trackTitle, artistName)
        val combinedText = clean.joinToString(" ") { it.text }
        return BounzeSyncedLyrics(
            lines = clean,
            syncType = if (clean.any { it.words.isNotEmpty() }) SyncGranularity.SYLLABLE else SyncGranularity.LINE,
            sourceProvider = "NetEase Cloud Music",
            detectedScript = detectScript(combinedText)
        )
    }

    fun decryptKuGouKrc(encryptedBytes: ByteArray): String {
        if (encryptedBytes.size <= 4) return ""
        val payload = ByteArray(encryptedBytes.size - 4)
        for (i in payload.indices) {
            payload[i] = (encryptedBytes[i + 4].toInt() xor krcXorKey[i % krcXorKey.size].toInt()).toByte()
        }
        val inflater = Inflater()
        inflater.setInput(payload)
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        try {
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count <= 0) break
                out.write(buffer, 0, count)
            }
        } finally {
            inflater.end()
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    fun parseKuGouKrcText(decryptedKrc: String, trackTitle: String = "", artistName: String = ""): BounzeSyncedLyrics {
        val parsed = mutableListOf<BounzeLyricLine>()
        for (raw in decryptedKrc.lines()) {
            val match = krcLineRegex.find(raw.trim()) ?: continue
            val lineStart = match.groupValues[1].toLongOrNull() ?: continue
            val lineDur = match.groupValues[2].toLongOrNull() ?: 0L
            val body = match.groupValues[3]
            val words = mutableListOf<BounzeLyricWord>()
            val sb = StringBuilder()
            for (wm in krcWordRegex.findAll(body)) {
                val wOffset = wm.groupValues[1].toLongOrNull() ?: continue
                val wDur = wm.groupValues[2].toLongOrNull() ?: 0L
                val wText = wm.groupValues[3]
                val absStart = lineStart + wOffset
                words.add(BounzeLyricWord(absStart, absStart + wDur, wText))
                sb.append(wText)
            }
            parsed.add(BounzeLyricLine(lineStart, lineStart + lineDur, sb.toString().trim(), words))
        }
        val clean = sanitizeAndInsertInterludes(parsed, trackTitle, artistName)
        val combinedText = clean.joinToString(" ") { it.text }
        return BounzeSyncedLyrics(
            lines = clean,
            syncType = if (clean.any { it.words.isNotEmpty() }) SyncGranularity.SYLLABLE else SyncGranularity.LINE,
            sourceProvider = "KuGou Music",
            detectedScript = detectScript(combinedText)
        )
    }

    fun parseBugsPipeLyrics(rawBugs: String, trackTitle: String = "", artistName: String = ""): BounzeSyncedLyrics {
        val parsed = mutableListOf<BounzeLyricLine>()
        for (segment in rawBugs.split("\uFF03", "\n")) {
            val parts = segment.split("|", limit = 2)
            if (parts.size < 2) continue
            val seconds = parts[0].trim().toDoubleOrNull() ?: continue
            val startMs = (seconds * 1000.0).toLong()
            parsed.add(BounzeLyricLine(startMs, startMs, parts[1].trim()))
        }
        val clean = sanitizeAndInsertInterludes(parsed, trackTitle, artistName)
        val combinedText = clean.joinToString(" ") { it.text }
        return BounzeSyncedLyrics(
            lines = clean,
            syncType = SyncGranularity.LINE,
            sourceProvider = "Bugs! Music",
            detectedScript = detectScript(combinedText)
        )
    }

    fun parseYouTubeJson3(rawJson: String, trackTitle: String = "", artistName: String = ""): BounzeSyncedLyrics {
        val parsed = mutableListOf<BounzeLyricLine>()
        val eventRegex = Regex(""""tStartMs"\s*:\s*(\d+)(?:[^\{]*"dDurationMs"\s*:\s*(\d+))?.*?"segs"\s*:\s*\[(.*?)\]""", RegexOption.DOT_MATCHES_ALL)
        val segRegex = Regex(""""utf8"\s*:\s*"((?:\\.|[^"\\])*)"(?:[^}]*"tOffsetMs"\s*:\s*(\d+))?""")
        for (ev in eventRegex.findAll(rawJson)) {
            val startMs = ev.groupValues[1].toLongOrNull() ?: continue
            val durMs = ev.groupValues[2].toLongOrNull() ?: 3000L
            val segsBody = ev.groupValues[3]
            val words = mutableListOf<BounzeLyricWord>()
            val sb = StringBuilder()
            for (seg in segRegex.findAll(segsBody)) {
                val utf8 = seg.groupValues[1].replace("\\n", " ").replace("\\\"", "\"")
                val offset = seg.groupValues[2].toLongOrNull() ?: 0L
                if (utf8.isNotBlank()) {
                    words.add(BounzeLyricWord(startMs + offset, startMs + durMs, utf8))
                    sb.append(utf8)
                }
            }
            val text = sb.toString().trim()
            if (text.isNotEmpty()) {
                parsed.add(BounzeLyricLine(startMs, startMs + durMs, text, words))
            }
        }
        val clean = sanitizeAndInsertInterludes(parsed, trackTitle, artistName)
        val combinedText = clean.joinToString(" ") { it.text }
        return BounzeSyncedLyrics(
            lines = clean,
            syncType = if (clean.any { it.words.size > 1 }) SyncGranularity.WORD else SyncGranularity.LINE,
            sourceProvider = "YouTube TimedText",
            detectedScript = detectScript(combinedText)
        )
    }

    fun applyVideoOffsetMs(lyrics: BounzeSyncedLyrics, offsetMs: Long): BounzeSyncedLyrics {
        if (offsetMs == 0L) return lyrics
        val shifted = lyrics.lines.map { line ->
            line.copy(
                startMs = (line.startMs + offsetMs).coerceAtLeast(0L),
                endMs = (line.endMs + offsetMs).coerceAtLeast(0L),
                words = line.words.map { w ->
                    w.copy(
                        startMs = (w.startMs + offsetMs).coerceAtLeast(0L),
                        endMs = (w.endMs + offsetMs).coerceAtLeast(0L)
                    )
                },
                backgroundVocals = line.backgroundVocals.map { bg ->
                    bg.copy(
                        startMs = (bg.startMs + offsetMs).coerceAtLeast(0L),
                        endMs = (bg.endMs + offsetMs).coerceAtLeast(0L)
                    )
                }
            )
        }
        return lyrics.copy(lines = shifted)
    }
}
