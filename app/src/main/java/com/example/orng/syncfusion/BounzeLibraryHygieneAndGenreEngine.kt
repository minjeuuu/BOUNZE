package com.example.orng.syncfusion

import com.example.orng.data.TrackEntity
import java.io.File
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Local Library Hygiene, Multi-Value Genre Splitting, Duplicate Audio Detection,
 * Sidecar LRC Saving, and Human-Readable Playback Error Formatting for BOUNZE!.
 */
object BounzeLibraryHygieneAndGenreEngine {

    private val GENRE_DELIM_REGEX = Regex(
        """(?:\u0000|\s*;\s*|\s*\|\s*|\s*\\\\\s*|\s*,\s*|\s*[\u3001\uFF0C\uFF1B\uFF0F]\s*|\s*(?<!\S)\u2022(?!\S)\s*|\s*//\s*|\s+/\s+)"""
    )

    private val LOSSLESS_CODECS = setOf(
        "flac", "alac", "wav", "wave", "aiff", "aif", "pcm", "dsd", "dsf", "dff", "wv", "ape", "tta", "tak"
    )

    private val UNKNOWN_ARTISTS = setOf("", "unknown", "unknown artist", "<unknown>", "null")

    data class DuplicateTrackGroup(
        val signature: String,
        val title: String,
        val artist: String,
        val recommendedKeep: TrackEntity,
        val duplicates: List<TrackEntity>
    ) {
        val allCopies: List<TrackEntity> get() = listOf(recommendedKeep) + duplicates
    }

    /**
     * Splits multi-value genre tags while preserving tight compound names like "R&B/Soul" or "Hip-Hop/Rap".
     */
    fun splitGenres(raw: String?): List<String> {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        if (',' !in trimmed && ';' !in trimmed && '|' !in trimmed &&
            '/' !in trimmed && '\\' !in trimmed && '\u0000' !in trimmed &&
            '\u3001' !in trimmed && '\uFF0C' !in trimmed && '\uFF1B' !in trimmed &&
            '\uFF0F' !in trimmed && '\u2022' !in trimmed
        ) {
            return listOf(trimmed)
        }
        val parts = GENRE_DELIM_REGEX.split(trimmed)
        val out = ArrayList<String>(parts.size)
        val seen = HashSet<String>(parts.size)
        for (part in parts) {
            val cleaned = part.trim().trim(',', ';', '|', '/', '\u3001', '\uFF0C', '\uFF1B', '\uFF0F').trim()
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase(Locale.ROOT))) {
                out.add(cleaned)
            }
        }
        return out
    }

    private fun normalizeKey(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return nfd.replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun qualityRank(track: TrackEntity): Long {
        val codec = track.codec.trim().lowercase(Locale.ROOT)
        val losslessTier = if (codec in LOSSLESS_CODECS) 2L else 1L
        val bitDepthScore = track.bitDepth.coerceIn(0, 64).toLong()
        val sampleRateScore = track.sampleRateHz.coerceIn(0, 768_000).toLong()
        val bitrateScore = track.bitrateKbps.coerceIn(0, 20_000).toLong()
        return (losslessTier * 1_000_000_000L) +
            (bitDepthScore * 10_000_000L) +
            (sampleRateScore * 10L) +
            bitrateScore
    }

    /**
     * Groups local tracks with matching normalized title, artist, and ±2s duration,
     * ranking the highest-fidelity copy (lossless/hi-res first) as [DuplicateTrackGroup.recommendedKeep].
     */
    fun findDuplicates(tracks: List<TrackEntity>): List<DuplicateTrackGroup> {
        if (tracks.size < 2) return emptyList()
        val buckets = LinkedHashMap<String, MutableList<TrackEntity>>()
        val seenUris = HashSet<String>(tracks.size)

        for (t in tracks) {
            if (t.uriString.startsWith("http", ignoreCase = true)) continue
            if (!seenUris.add(t.uriString)) continue
            val nt = normalizeKey(t.title)
            if (nt.isEmpty()) continue
            val na = normalizeKey(t.artist)
            val key = if (na !in UNKNOWN_ARTISTS) "$nt|$na" else "$nt|album:${normalizeKey(t.album)}"
            buckets.getOrPut(key) { ArrayList(2) }.add(t)
        }

        val groups = ArrayList<DuplicateTrackGroup>()
        for ((bucketKey, items) in buckets) {
            if (items.size < 2) continue
            val sortedByDur = items.sortedBy { it.durationMs }
            val cluster = mutableListOf(sortedByDur.first())
            fun flushCluster() {
                if (cluster.size >= 2) {
                    val ranked = cluster.sortedByDescending { qualityRank(it) }
                    val keep = ranked.first()
                    val sig = ranked.map { it.id }.sorted().joinToString("|")
                    groups.add(
                        DuplicateTrackGroup(
                            signature = "$bucketKey::$sig",
                            title = keep.title.trim(),
                            artist = keep.artist.trim(),
                            recommendedKeep = keep,
                            duplicates = ranked.drop(1)
                        )
                    )
                }
            }
            for (i in 1 until sortedByDur.size) {
                val cur = sortedByDur[i]
                val prev = cluster.last()
                if (abs(cur.durationMs - prev.durationMs) <= 2_500L) {
                    cluster.add(cur)
                } else {
                    flushCluster()
                    cluster.clear()
                    cluster.add(cur)
                }
            }
            flushCluster()
        }
        return groups.sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    /**
     * Saves synced LRC lyrics neatly as a sidecar `.lrc` file beside a local audio file when writable.
     */
    fun saveSidecarLrc(audioFilePath: String, lrcContent: String): Boolean {
        if (audioFilePath.isBlank() || lrcContent.isBlank()) return false
        return runCatching {
            val audioFile = File(audioFilePath)
            val parent = audioFile.parentFile ?: return@runCatching false
            if (!parent.exists() || !parent.canWrite()) return@runCatching false
            val baseName = audioFile.nameWithoutExtension
            val lrcFile = File(parent, "$baseName.lrc")
            lrcFile.writeText(lrcContent, Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    /**
     * Converts raw HTTP / network / decoder exceptions into short, clear, user-friendly messages.
     */
    fun toUserReadableError(throwable: Throwable?): String {
        val msg = throwable?.message.orEmpty().lowercase(Locale.ROOT)
        return when {
            msg.contains("unknownhost") || msg.contains("failed to connect") || msg.contains("network is unreachable") ->
                "No internet connection. Check your network and try again."
            msg.contains("timeout") || msg.contains("timed out") ->
                "The server took too long to respond. Try again in a moment."
            msg.contains("401") || msg.contains("unauthorized") ->
                "Session expired. Sign in again to continue."
            msg.contains("403") || msg.contains("forbidden") ->
                "This stream is unavailable in this region or requires sign-in."
            msg.contains("404") ->
                "Track or server path was not found."
            msg.contains("429") ->
                "Too many requests right now. Wait a few seconds and retry."
            msg.contains("decoder") || msg.contains("codec") || msg.contains("unrecognizedinputformat") ->
                "This audio format could not be decoded on this device."
            msg.contains("enoent") || msg.contains("file not found") ->
                "The local audio file was moved or deleted."
            else -> "Playback hit a snag. Trying an alternate source..."
        }
    }
}
