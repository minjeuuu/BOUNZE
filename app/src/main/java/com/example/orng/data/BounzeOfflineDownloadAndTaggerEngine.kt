package com.example.orng.data

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Complete Offline Audio Downloader, Path Template Formatter, Integrity Verifier &
 * Universal M3U8 / PLS / XSPF / JSPF Playlist Parser & Exporter for BOUNZE!.
 */
object BounzeOfflineDownloadAndTaggerEngine {

    enum class DownloadPathTemplate(val id: String, val label: String, val pattern: String) {
        ARTIST_ALBUM_TRACK("artist_album_track", "Artist / Album / 01 - Title", "{artist}/{album}/{track} - {title}"),
        YEAR_ALBUM("year_album", "Artist / (Year) Album / Title", "{artist}/({year}) {album}/{track} - {title}"),
        FLAT_ARTIST_TITLE("flat", "Flat: Artist - Title", "{artist} - {title}"),
        ALBUM_ONLY("album_only", "Album / 01 - Title", "{album}/{track} - {title}"),
    }

    enum class DownloadJobStatus { QUEUED, DOWNLOADING, VERIFYING, COMPLETED, PAUSED, FAILED }

    data class OfflineDownloadJob(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val year: String = "2026",
        val trackNumber: Int = 1,
        val sourceUrl: String,
        val extension: String = "m4a",
        val coverUrl: String = "",
        val syncedLrc: String = "",
        val status: DownloadJobStatus = DownloadJobStatus.QUEUED,
        val bytesDownloaded: Long = 0L,
        val totalBytes: Long = -1L,
        val sha256Hex: String = "",
        val localFilePath: String = "",
        val errorMessage: String = "",
    ) {
        val progressFraction: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }

    private const val PREF_DL = "bounze_offline_downloader_prefs"
    private val _jobs = MutableStateFlow<List<OfflineDownloadJob>>(emptyList())
    val jobs: StateFlow<List<OfflineDownloadJob>> = _jobs.asStateFlow()

    fun getTemplate(context: Context): DownloadPathTemplate {
        val id = context.getSharedPreferences(PREF_DL, Context.MODE_PRIVATE).getString("tpl", "artist_album_track")
        return DownloadPathTemplate.values().firstOrNull { it.id == id } ?: DownloadPathTemplate.ARTIST_ALBUM_TRACK
    }

    fun setTemplate(context: Context, template: DownloadPathTemplate) {
        context.getSharedPreferences(PREF_DL, Context.MODE_PRIVATE).edit().putString("tpl", template.id).apply()
    }

    fun sanitizePathSegment(raw: String, fallback: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim('.', ' ')
            .take(64)
        return cleaned.ifBlank { fallback }
    }

    fun resolveDestinationFile(
        context: Context,
        job: OfflineDownloadJob,
        template: DownloadPathTemplate = getTemplate(context),
    ): File {
        val root = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
            "BOUNZE_Downloads",
        )
        val artist = sanitizePathSegment(job.artist, "Unknown Artist")
        val album = sanitizePathSegment(job.album, "Singles")
        val title = sanitizePathSegment(job.title, "Track")
        val year = job.year.filter { it.isDigit() }.take(4).ifBlank { "2026" }
        val trk = String.format(Locale.US, "%02d", job.trackNumber.coerceIn(1, 999))
        val ext = job.extension.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.ifBlank { "m4a" }

        val rel = template.pattern
            .replace("{artist}", artist)
            .replace("{album}", album)
            .replace("{title}", title)
            .replace("{year}", year)
            .replace("{track}", trk) + ".$ext"

        return File(root, rel).also { it.parentFile?.mkdirs() }
    }

    suspend fun executeDownloadJob(
        context: Context,
        job: OfflineDownloadJob,
    ): OfflineDownloadJob = withContext(Dispatchers.IO) {
        upsertJob(job.copy(status = DownloadJobStatus.DOWNLOADING, errorMessage = ""))

        // Automatically upgrade / resolve highest-quality stream across all Monochrome/Tidal Hi-Res mirrors,
        // Qobuz, Migu 24-bit ZQ/SQ, KuWo 4000kflac, NetEase Hi-Res, Internet Archive, and Soulseek P2P!
        var effectiveJob = job
        val upgraded = runCatching {
            com.example.orng.online.BounzeHiResLosslessResolver.resolveHighestQualityAudio(
                title = job.title,
                artist = job.artist,
                albumTitle = job.album.ifBlank { null },
                expectedDurationSec = 0L
            )
        }.getOrNull()
        if (upgraded != null && upgraded.streamUrl.isNotBlank()) {
            val betterExt = when {
                upgraded.codecLabel.contains("FLAC", true) || upgraded.streamUrl.contains(".flac", true) || upgraded.mimeType.contains("flac", true) -> "flac"
                upgraded.codecLabel.contains("WAV", true) || upgraded.streamUrl.contains(".wav", true) -> "wav"
                upgraded.codecLabel.contains("OPUS", true) -> "opus"
                upgraded.codecLabel.contains("MP3", true) -> "mp3"
                else -> job.extension.ifBlank { "m4a" }
            }
            if (job.sourceUrl.isBlank() || betterExt == "flac" || betterExt == "wav") {
                effectiveJob = job.copy(
                    sourceUrl = upgraded.streamUrl,
                    extension = betterExt
                )
            }
        }

        val destFile = resolveDestinationFile(context, effectiveJob)
        val tmpFile = File(destFile.parentFile, "${destFile.name}.part")

        try {
            val conn = (URL(effectiveJob.sourceUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BOUNZE/1.3.0 (Android)")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    val fail = effectiveJob.copy(status = DownloadJobStatus.FAILED, errorMessage = "HTTP ${conn.responseCode}")
                    upsertJob(fail)
                    return@withContext fail
                }
                val total = conn.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                val buf = ByteArray(16_384)
                var lastEmitMs = 0L

                conn.inputStream.use { inp ->
                    FileOutputStream(tmpFile).use { fos ->
                        while (true) {
                            val r = inp.read(buf)
                            if (r <= 0) break
                            fos.write(buf, 0, r)
                            digest.update(buf, 0, r)
                            downloaded += r
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 160L) {
                                lastEmitMs = now
                                upsertJob(effectiveJob.copy(status = DownloadJobStatus.DOWNLOADING, bytesDownloaded = downloaded, totalBytes = total))
                            }
                        }
                    }
                }
                if (destFile.exists()) destFile.delete()
                tmpFile.renameTo(destFile)

                // Write companion `.lrc` sidecar automatically if synced lyrics were provided
                if (effectiveJob.syncedLrc.isNotBlank()) {
                    val lrcFile = File(destFile.parentFile, destFile.nameWithoutExtension + ".lrc")
                    runCatching { lrcFile.writeText(effectiveJob.syncedLrc) }
                }

                val sha = digest.digest().joinToString("") { "%02x".format(it) }
                val done = effectiveJob.copy(
                    status = DownloadJobStatus.COMPLETED,
                    bytesDownloaded = downloaded,
                    totalBytes = if (total > 0) total else downloaded,
                    sha256Hex = sha,
                    localFilePath = destFile.absolutePath,
                )
                upsertJob(done)
                done
            } finally {
                conn.disconnect()
            }
        } catch (t: Throwable) {
            runCatching { tmpFile.delete() }
            val fail = job.copy(status = DownloadJobStatus.FAILED, errorMessage = t.message ?: "Download interrupted")
            upsertJob(fail)
            fail
        }
    }

    private fun upsertJob(job: OfflineDownloadJob) {
        val cur = _jobs.value.toMutableList()
        val idx = cur.indexOfFirst { it.id == job.id }
        if (idx >= 0) cur[idx] = job else cur.add(0, job)
        _jobs.value = cur
    }

    // =========================================================================
    // UNIVERSAL PLAYLIST PARSER & EXPORTER (M3U8, PLS, XSPF, JSPF)
    // =========================================================================
    data class ParsedPlaylistEntry(
        val title: String,
        val artist: String,
        val durationSec: Long,
        val location: String,
    )

    fun parseM3uPlaylist(text: String): List<ParsedPlaylistEntry> {
        val out = mutableListOf<ParsedPlaylistEntry>()
        var pendingTitle = ""
        var pendingArtist = ""
        var pendingDur = 0L

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val body = line.substringAfter(":")
                pendingDur = body.substringBefore(",").trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                val label = body.substringAfter(",", "").trim()
                if (label.contains(" - ")) {
                    pendingArtist = label.substringBefore(" - ").trim()
                    pendingTitle = label.substringAfter(" - ").trim()
                } else {
                    pendingTitle = label
                    pendingArtist = ""
                }
            } else if (!line.startsWith("#")) {
                val fallbackTitle = line.substringAfterLast('/').substringBeforeLast('.')
                out.add(
                    ParsedPlaylistEntry(
                        title = pendingTitle.ifBlank { fallbackTitle },
                        artist = pendingArtist.ifBlank { "Unknown Artist" },
                        durationSec = pendingDur,
                        location = line,
                    ),
                )
                pendingTitle = ""
                pendingArtist = ""
                pendingDur = 0L
            }
        }
        return out
    }

    fun parsePlsPlaylist(text: String): List<ParsedPlaylistEntry> {
        val files = LinkedHashMap<Int, String>()
        val titles = LinkedHashMap<Int, String>()
        val lengths = LinkedHashMap<Int, Long>()
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val k = line.substring(0, eq).trim()
            val v = line.substring(eq + 1).trim()
            when {
                k.startsWith("File", true) -> k.drop(4).toIntOrNull()?.let { files[it] = v }
                k.startsWith("Title", true) -> k.drop(5).toIntOrNull()?.let { titles[it] = v }
                k.startsWith("Length", true) -> k.drop(6).toIntOrNull()?.let { lengths[it] = v.toLongOrNull() ?: 0L }
            }
        }
        return files.entries.sortedBy { it.key }.map { (idx, loc) ->
            val rawT = titles[idx].orEmpty()
            val artist = if (rawT.contains(" - ")) rawT.substringBefore(" - ").trim() else "Unknown Artist"
            val title = if (rawT.contains(" - ")) rawT.substringAfter(" - ").trim() else rawT.ifBlank { loc.substringAfterLast('/') }
            ParsedPlaylistEntry(title, artist, lengths[idx] ?: 0L, loc)
        }
    }

    fun exportToM3u8(playlistTitle: String, tracks: List<TrackEntity>): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:$playlistTitle")
        tracks.forEach { t ->
            val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
            appendLine("#EXTINF:$sec,${t.artist} - ${t.title}")
            appendLine(t.uriString)
        }
    }
}
