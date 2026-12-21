package com.example.orng.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale

/**
 * Pure-Kotlin High-Speed Binary Audio Tag Reader, Universal Playlist File Parser/Exporter
 * (`M3U` / `M3U8` / `PLS` / `XSPF` / `JSPF`), and Smart Multi-Artist Collaboration Splitter.
 */
object BounzeFastTagAndPlaylistIoEngine {

    data class FastAudioTagSnapshot(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val year: String = "",
        val genre: String = "",
        val trackNumber: Int = 0,
        val embeddedLyrics: String = "",
        val sampleRateHz: Int = 0,
        val bitDepth: Int = 0,
        val formatLabel: String = "",
    )

    data class PlaylistEntry(
        val title: String,
        val artist: String = "",
        val durationSec: Int = -1,
        val location: String,
    )

    // =========================================================================
    // 1. PURE-KOTLIN FAST BINARY TAG READER (FLAC VORBIS + ID3v2.3/2.4)
    // =========================================================================

    fun readFastBinaryTags(file: File): FastAudioTagSnapshot {
        if (!file.exists() || !file.canRead() || file.length() < 16L) return FastAudioTagSnapshot()
        return runCatching {
            val ext = file.extension.lowercase(Locale.US)
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(4)
                raf.readFully(magic)
                val head = String(magic, Charsets.ISO_8859_1)
                when {
                    head == "fLaC" -> parseFlacMetadataBlocks(raf)
                    head.startsWith("ID3") -> parseId3v2Frames(raf, ext.uppercase(Locale.US))
                    else -> FastAudioTagSnapshot(formatLabel = ext.uppercase(Locale.US))
                }
            }
        }.getOrDefault(FastAudioTagSnapshot(formatLabel = file.extension.uppercase(Locale.US)))
    }

    private fun parseFlacMetadataBlocks(raf: RandomAccessFile): FastAudioTagSnapshot {
        var sampleRate = 0
        var bitDepth = 0
        val comments = linkedMapOf<String, String>()
        var isLast = false
        while (!isLast && raf.filePointer + 4 <= raf.length()) {
            val header = raf.readUnsignedByte()
            isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val len = (raf.readUnsignedByte() shl 16) or (raf.readUnsignedByte() shl 8) or raf.readUnsignedByte()
            val nextPos = raf.filePointer + len
            if (len <= 0 || nextPos > raf.length()) break

            if (blockType == 0 && len >= 18) { // STREAMINFO
                raf.skipBytes(10)
                val b0 = raf.readUnsignedByte()
                val b1 = raf.readUnsignedByte()
                val b2 = raf.readUnsignedByte()
                val b3 = raf.readUnsignedByte()
                sampleRate = (b0 shl 12) or (b1 shl 4) or (b2 ushr 4)
                bitDepth = (((b2 and 0x01) shl 4) or (b3 ushr 4)) + 1
            } else if (blockType == 4 && len < 1_500_000) { // VORBIS_COMMENT
                val buf = ByteArray(len)
                raf.readFully(buf)
                var pos = 0
                fun readLe32(): Int {
                    if (pos + 4 > buf.size) return 0
                    val v = (buf[pos].toInt() and 0xFF) or
                        ((buf[pos + 1].toInt() and 0xFF) shl 8) or
                        ((buf[pos + 2].toInt() and 0xFF) shl 16) or
                        ((buf[pos + 3].toInt() and 0xFF) shl 24)
                    pos += 4
                    return v
                }
                val vendorLen = readLe32()
                pos += vendorLen.coerceAtLeast(0)
                val count = readLe32().coerceIn(0, 500)
                repeat(count) {
                    val cLen = readLe32()
                    if (cLen in 1..(buf.size - pos)) {
                        val entry = String(buf, pos, cLen, Charsets.UTF_8)
                        pos += cLen
                        val eq = entry.indexOf('=')
                        if (eq > 0) {
                            val k = entry.substring(0, eq).uppercase(Locale.US)
                            val v = entry.substring(eq + 1).trim()
                            if (v.isNotBlank() && !comments.containsKey(k)) comments[k] = v
                        }
                    }
                }
            }
            raf.seek(nextPos)
        }
        return FastAudioTagSnapshot(
            title = comments["TITLE"].orEmpty(),
            artist = comments["ARTIST"].orEmpty(),
            album = comments["ALBUM"].orEmpty(),
            albumArtist = comments["ALBUMARTIST"].orEmpty(),
            year = (comments["DATE"] ?: comments["YEAR"]).orEmpty().take(4),
            genre = comments["GENRE"].orEmpty(),
            trackNumber = comments["TRACKNUMBER"]?.substringBefore('/')?.toIntOrNull() ?: 0,
            embeddedLyrics = (comments["SYNCEDLYRICS"] ?: comments["LYRICS"] ?: comments["UNSYNCEDLYRICS"]).orEmpty(),
            sampleRateHz = sampleRate,
            bitDepth = bitDepth,
            formatLabel = "FLAC",
        )
    }

    private fun parseId3v2Frames(raf: RandomAccessFile, format: String): FastAudioTagSnapshot {
        raf.seek(3)
        val versionMajor = raf.readUnsignedByte()
        raf.skipBytes(2) // minor + flags
        val tagSize = ((raf.readUnsignedByte() and 0x7F) shl 21) or
            ((raf.readUnsignedByte() and 0x7F) shl 14) or
            ((raf.readUnsignedByte() and 0x7F) shl 7) or
            (raf.readUnsignedByte() and 0x7F)
        val endOffset = minOf(raf.length(), 10L + tagSize.toLong())
        val frames = linkedMapOf<String, String>()
        val idBuf = ByteArray(4)

        while (raf.filePointer + 10 < endOffset) {
            raf.readFully(idBuf)
            val id = String(idBuf, Charsets.ISO_8859_1)
            if (id.all { it == '\u0000' }) break
            val frameSize = if (versionMajor == 4) {
                ((raf.readUnsignedByte() and 0x7F) shl 21) or
                    ((raf.readUnsignedByte() and 0x7F) shl 14) or
                    ((raf.readUnsignedByte() and 0x7F) shl 7) or
                    (raf.readUnsignedByte() and 0x7F)
            } else {
                (raf.readUnsignedByte() shl 24) or
                    (raf.readUnsignedByte() shl 16) or
                    (raf.readUnsignedByte() shl 8) or
                    raf.readUnsignedByte()
            }
            raf.skipBytes(2) // flags
            if (frameSize <= 0 || raf.filePointer + frameSize > endOffset) break
            if (id in setOf("TIT2", "TPE1", "TALB", "TPE2", "TDRC", "TYER", "TCON", "TRCK", "USLT") && frameSize < 262_144) {
                val payload = ByteArray(frameSize)
                raf.readFully(payload)
                val decoded = decodeId3TextPayload(id, payload)
                if (decoded.isNotBlank() && !frames.containsKey(id)) frames[id] = decoded
            } else {
                raf.skipBytes(frameSize)
            }
        }
        return FastAudioTagSnapshot(
            title = frames["TIT2"].orEmpty(),
            artist = frames["TPE1"].orEmpty(),
            album = frames["TALB"].orEmpty(),
            albumArtist = frames["TPE2"].orEmpty(),
            year = (frames["TDRC"] ?: frames["TYER"]).orEmpty().take(4),
            genre = frames["TCON"].orEmpty(),
            trackNumber = frames["TRCK"]?.substringBefore('/')?.toIntOrNull() ?: 0,
            embeddedLyrics = frames["USLT"].orEmpty(),
            formatLabel = format.ifBlank { "MP3" },
        )
    }

    private fun decodeId3TextPayload(frameId: String, bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val enc = bytes[0].toInt() and 0xFF
        val startOffset = if (frameId == "USLT") 4 else 1
        if (startOffset >= bytes.size) return ""
        val slice = bytes.copyOfRange(startOffset, bytes.size)
        val raw = when (enc) {
            1 -> String(slice, Charsets.UTF_16)
            2 -> String(slice, Charsets.UTF_16BE)
            3 -> String(slice, Charsets.UTF_8)
            else -> String(slice, Charsets.ISO_8859_1)
        }
        return raw.replace("\u0000", "").trim()
    }

    // =========================================================================
    // 2. UNIVERSAL PLAYLIST PARSER & EXPORTER (M3U8, PLS, XSPF, JSPF)
    // =========================================================================

    fun parsePlaylistContent(rawText: String): List<PlaylistEntry> {
        val text = rawText.trim()
        if (text.isBlank()) return emptyList()
        return when {
            text.startsWith("{") -> parseJspf(text)
            text.contains("<playlist", ignoreCase = true) -> parseXspf(text)
            text.contains("[playlist]", ignoreCase = true) -> parsePls(text)
            else -> parseM3u(text)
        }
    }

    private fun parseM3u(text: String): List<PlaylistEntry> {
        val out = mutableListOf<PlaylistEntry>()
        var pendingTitle = ""
        var pendingArtist = ""
        var pendingDur = -1
        text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val body = line.substringAfter(":")
                    pendingDur = body.substringBefore(",").trim().toIntOrNull() ?: -1
                    val label = body.substringAfter(",", "").trim()
                    if (label.contains(" - ")) {
                        pendingArtist = label.substringBefore(" - ").trim()
                        pendingTitle = label.substringAfter(" - ").trim()
                    } else {
                        pendingTitle = label
                    }
                }
                !line.startsWith("#") -> {
                    out.add(
                        PlaylistEntry(
                            title = pendingTitle.ifBlank { line.substringAfterLast('/').substringBeforeLast('.') },
                            artist = pendingArtist,
                            durationSec = pendingDur,
                            location = line,
                        ),
                    )
                    pendingTitle = ""
                    pendingArtist = ""
                    pendingDur = -1
                }
            }
        }
        return out
    }

    private fun parsePls(text: String): List<PlaylistEntry> {
        val files = linkedMapOf<Int, String>()
        val titles = linkedMapOf<Int, String>()
        val lens = linkedMapOf<Int, Int>()
        text.lineSequence().forEach { line ->
            Regex("""(?i)^File(\d+)=(.+)$""").find(line.trim())?.let {
                files[it.groupValues[1].toInt()] = it.groupValues[2].trim()
            }
            Regex("""(?i)^Title(\d+)=(.+)$""").find(line.trim())?.let {
                titles[it.groupValues[1].toInt()] = it.groupValues[2].trim()
            }
            Regex("""(?i)^Length(\d+)=(-?\d+)$""").find(line.trim())?.let {
                lens[it.groupValues[1].toInt()] = it.groupValues[2].toInt()
            }
        }
        return files.entries.sortedBy { it.key }.map { (idx, loc) ->
            PlaylistEntry(
                title = titles[idx].orEmpty().ifBlank { loc.substringAfterLast('/') },
                durationSec = lens[idx] ?: -1,
                location = loc,
            )
        }
    }

    private fun parseXspf(xml: String): List<PlaylistEntry> {
        val out = mutableListOf<PlaylistEntry>()
        Regex("""<track>(.*?)</track>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).forEach { m ->
            val block = m.groupValues[1]
            val loc = Regex("""<location>(.*?)</location>""").find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val title = Regex("""<title>(.*?)</title>""").find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val creator = Regex("""<creator>(.*?)</creator>""").find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val durMs = Regex("""<duration>(\d+)</duration>""").find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
            if (loc.isNotBlank() || title.isNotBlank()) {
                out.add(PlaylistEntry(title = title.ifBlank { loc }, artist = creator, durationSec = if (durMs > 0) durMs / 1000 else -1, location = loc))
            }
        }
        return out
    }

    private fun parseJspf(json: String): List<PlaylistEntry> = runCatching {
        val tracks = JSONObject(json).optJSONObject("playlist")?.optJSONArray("track") ?: return emptyList()
        List(tracks.length()) { i ->
            val t = tracks.optJSONObject(i) ?: return@List null
            val loc = t.optJSONArray("location")?.optString(0).orEmpty().ifBlank { t.optString("identifier") }
            PlaylistEntry(
                title = t.optString("title"),
                artist = t.optString("creator"),
                durationSec = t.optInt("duration", -1000) / 1000,
                location = loc,
            )
        }.filterNotNull()
    }.getOrDefault(emptyList())

    fun exportM3u8(playlistName: String, entries: List<PlaylistEntry>): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:$playlistName")
        entries.forEach { e ->
            val label = if (e.artist.isNotBlank()) "${e.artist} - ${e.title}" else e.title
            appendLine("#EXTINF:${e.durationSec},$label")
            appendLine(e.location)
        }
    }

    fun exportJspf(playlistName: String, entries: List<PlaylistEntry>): String = JSONObject().apply {
        put(
            "playlist",
            JSONObject().apply {
                put("title", playlistName)
                put("creator", "BOUNZE!")
                put(
                    "track",
                    JSONArray().apply {
                        entries.forEach { e ->
                            put(
                                JSONObject().apply {
                                    put("title", e.title)
                                    if (e.artist.isNotBlank()) put("creator", e.artist)
                                    if (e.durationSec > 0) put("duration", e.durationSec * 1000)
                                    if (e.location.isNotBlank()) put("location", JSONArray().put(e.location))
                                },
                            )
                        }
                    },
                )
            },
        )
    }.toString(2)

    // =========================================================================
    // 3. SMART MULTI-ARTIST COLLABORATION SPLITTER (PRESERVES BAND NAMES!)
    // =========================================================================

    private val PRESERVED_AMPERSAND_GROUPS = setOf(
        "simon & garfunkel", "hall & oates", "florence + the machine", "above & beyond",
        "tegan and sara", "earth, wind & fire", "crosby, stills & nash", "of monsters and men",
        "mumford & sons", "chase & status", "bell biv devoe", "brooks & dunn", "dan + shay",
        "macklemore & ryan lewis", "tom petty and the heartbreakers", "bob marley & the wailers",
    )

    fun splitArtistsSmart(rawArtist: String): List<String> {
        val clean = rawArtist.trim()
        if (clean.isBlank()) return emptyList()
        if (PRESERVED_AMPERSAND_GROUPS.contains(clean.lowercase(Locale.US))) return listOf(clean)
        return clean
            .split(Regex("""(?i)\s*(?:feat\.|ft\.|featuring|with|x|×|;|/|、|，|,)\s*"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
}
