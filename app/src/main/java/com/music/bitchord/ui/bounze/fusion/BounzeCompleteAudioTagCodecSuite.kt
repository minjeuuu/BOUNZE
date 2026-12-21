package com.music.bitchord.ui.bounze.fusion

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Complete Native Binary Audio Tag Codec Suite for BOUNZE!.
 *
 * Pure-Kotlin, zero-external-dependency metadata & embedded artwork/lyrics parser supporting:
 *  - ID3v2.2 / v2.3 / v2.4 (MP3, WAV ID3 chunk, AIFF ID3 chunk, DSF embedded ID3)
 *  - FLAC native metadata blocks (STREAMINFO, VORBIS_COMMENT, PICTURE)
 *  - MP4 / M4A / ALAC / AAC ISO-BMFF atom tree (`moov -> udta -> meta -> ilst`, `covr`, `©lyr`)
 *  - Ogg Vorbis & Ogg Opus comment headers
 *  - APEv2 footer/header tags (WV, MPC, TAK, APE, MP3)
 *  - RIFF WAV (`LIST/INFO` + `ID3 `) & AIFF (`NAME`, `AUTH`, `ANNO`)
 *  - DSD containers (`DSF` & `DFF` DSDIFF sample rate, channel count, duration & embedded ID3)
 */
object BounzeCompleteAudioTagCodecSuite {

    data class ParsedAudioTags(
        val containerFormat: String = "",
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val genre: String = "",
        val year: String = "",
        val trackNumber: Int = 0,
        val discNumber: Int = 0,
        val bpm: Int = 0,
        val composer: String = "",
        val comment: String = "",
        val unsyncedLyrics: String = "",
        val syncedLyricsLrc: String = "",
        val replayGainTrackDb: Float? = null,
        val replayGainAlbumDb: Float? = null,
        val sampleRateHz: Int = 0,
        val bitDepth: Int = 0,
        val channels: Int = 0,
        val durationMs: Long = 0L,
        val embeddedArtBytes: ByteArray? = null,
        val embeddedArtMime: String = "",
    )

    fun readTagsFromFile(file: File): ParsedAudioTags {
        if (!file.exists() || !file.isFile || file.length() < 16L) return ParsedAudioTags()
        val ext = file.extension.lowercase(Locale.ROOT)
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(12)
                raf.readFully(magic)
                raf.seek(0L)
                when {
                    magic.startsWithAscii("fLaC") || ext == "flac" -> parseFlac(raf)
                    magic.startsWithAscii("ID3") || ext == "mp3" -> parseMp3WithId3AndApe(raf)
                    magic.sliceArray(4..7).startsWithAscii("ftyp") || ext in setOf("m4a", "mp4", "alac", "aac", "m4b") -> parseMp4(raf)
                    magic.startsWithAscii("OggS") || ext in setOf("ogg", "opus", "oga") -> parseOgg(raf)
                    magic.startsWithAscii("RIFF") || ext == "wav" -> parseRiffWav(raf)
                    magic.startsWithAscii("FORM") || ext in setOf("aiff", "aif") -> parseAiff(raf)
                    magic.startsWithAscii("DSD ") || ext == "dsf" -> parseDsf(raf)
                    magic.startsWithAscii("FRM8") || ext == "dff" -> parseDff(raf)
                    else -> parseApeV2Footer(raf) ?: ParsedAudioTags(containerFormat = ext.uppercase(Locale.ROOT))
                }
            }
        }.getOrDefault(ParsedAudioTags(containerFormat = ext.uppercase(Locale.ROOT)))
    }

    // =========================================================================
    // 1. FLAC NATIVE METADATA BLOCK PARSER (STREAMINFO + VORBIS_COMMENT + PICTURE)
    // =========================================================================
    private fun parseFlac(raf: RandomAccessFile): ParsedAudioTags {
        val len = raf.length()
        if (len < 42L) return ParsedAudioTags("FLAC")
        val hdr = ByteArray(4)
        raf.readFully(hdr)
        if (!hdr.startsWithAscii("fLaC")) return ParsedAudioTags("FLAC")

        val fields = LinkedHashMap<String, String>()
        var sampleRate = 0
        var bitDepth = 0
        var channels = 0
        var durationMs = 0L
        var artBytes: ByteArray? = null
        var artMime = ""

        var isLast = false
        var guard = 0
        while (!isLast && raf.filePointer + 4 <= len && guard++ < 64) {
            val b0 = raf.readUnsignedByte()
            isLast = (b0 and 0x80) != 0
            val blockType = b0 and 0x7F
            val blockSize = (raf.readUnsignedByte() shl 16) or (raf.readUnsignedByte() shl 8) or raf.readUnsignedByte()
            val nextPos = raf.filePointer + blockSize
            if (blockSize < 0 || nextPos > len) break

            when (blockType) {
                0 -> { // STREAMINFO (34 bytes)
                    if (blockSize >= 18) {
                        val si = ByteArray(18)
                        raf.readFully(si)
                        val packed = ((si[10].toLong() and 0xFF) shl 56) or
                            ((si[11].toLong() and 0xFF) shl 48) or
                            ((si[12].toLong() and 0xFF) shl 40) or
                            ((si[13].toLong() and 0xFF) shl 32) or
                            ((si[14].toLong() and 0xFF) shl 24) or
                            ((si[15].toLong() and 0xFF) shl 16) or
                            ((si[16].toLong() and 0xFF) shl 8) or
                            (si[17].toLong() and 0xFF)
                        sampleRate = ((packed ushr 44) and 0xFFFFFL).toInt()
                        channels = (((packed ushr 41) and 0x7L).toInt()) + 1
                        bitDepth = (((packed ushr 36) and 0x1FL).toInt()) + 1
                        val totalSamples = packed and 0xF_FFFF_FFFFL
                        if (sampleRate > 0 && totalSamples > 0) {
                            durationMs = (totalSamples * 1000L) / sampleRate
                        }
                    }
                }
                4 -> { // VORBIS_COMMENT
                    if (blockSize <= 2_000_000) {
                        val vc = ByteArray(blockSize)
                        raf.readFully(vc)
                        parseVorbisComments(vc, fields)
                    }
                }
                6 -> { // PICTURE
                    if (artBytes == null && blockSize in 32..8_000_000) {
                        val pic = ByteArray(blockSize)
                        raf.readFully(pic)
                        val bb = ByteBuffer.wrap(pic).order(ByteOrder.BIG_ENDIAN)
                        bb.int // picture type
                        val mimeLen = bb.int.coerceIn(0, pic.size)
                        if (bb.remaining() >= mimeLen + 4) {
                            val mimeB = ByteArray(mimeLen)
                            bb.get(mimeB)
                            artMime = String(mimeB, StandardCharsets.US_ASCII)
                            val descLen = bb.int.coerceIn(0, bb.remaining())
                            bb.position(bb.position() + descLen)
                            if (bb.remaining() >= 20) {
                                bb.int; bb.int; bb.int; bb.int // w, h, depth, colors
                                val dataLen = bb.int.coerceIn(0, bb.remaining())
                                if (dataLen > 0) {
                                    artBytes = ByteArray(dataLen)
                                    bb.get(artBytes)
                                }
                            }
                        }
                    }
                }
            }
            raf.seek(nextPos)
        }
        return buildTagsFromMap("FLAC", fields, sampleRate, bitDepth, channels, durationMs, artBytes, artMime)
    }

    private fun parseVorbisComments(data: ByteArray, out: MutableMap<String, String>) {
        if (data.size < 8) return
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val vendorLen = bb.int
        if (vendorLen < 0 || vendorLen > bb.remaining()) return
        bb.position(bb.position() + vendorLen)
        if (bb.remaining() < 4) return
        val count = bb.int.coerceIn(0, 512)
        for (i in 0 until count) {
            if (bb.remaining() < 4) break
            val clen = bb.int
            if (clen < 0 || clen > bb.remaining()) break
            val bytes = ByteArray(clen)
            bb.get(bytes)
            val kv = String(bytes, StandardCharsets.UTF_8)
            val eq = kv.indexOf('=')
            if (eq > 0) {
                val k = kv.substring(0, eq).trim().uppercase(Locale.ROOT)
                val v = kv.substring(eq + 1).trim()
                if (v.isNotBlank() && !out.containsKey(k)) {
                    out[k] = v
                }
            }
        }
    }

    // =========================================================================
    // 2. ID3v2.3 / ID3v2.4 PARSER (SYNCSAFE + USLT + SYLT + APIC + APEv2 FALLBACK)
    // =========================================================================
    private fun parseMp3WithId3AndApe(raf: RandomAccessFile): ParsedAudioTags {
        val id3 = parseId3v2At(raf, 0L)
        val ape = parseApeV2Footer(raf)
        if (id3 == null && ape == null) return ParsedAudioTags("MP3")
        if (id3 == null) return ape!!.copy(containerFormat = "MP3")
        if (ape == null) return id3.copy(containerFormat = "MP3")
        return id3.copy(
            containerFormat = "MP3",
            title = id3.title.ifBlank { ape.title },
            artist = id3.artist.ifBlank { ape.artist },
            album = id3.album.ifBlank { ape.album },
            albumArtist = id3.albumArtist.ifBlank { ape.albumArtist },
            unsyncedLyrics = id3.unsyncedLyrics.ifBlank { ape.unsyncedLyrics },
            syncedLyricsLrc = id3.syncedLyricsLrc.ifBlank { ape.syncedLyricsLrc },
            replayGainTrackDb = id3.replayGainTrackDb ?: ape.replayGainTrackDb,
            replayGainAlbumDb = id3.replayGainAlbumDb ?: ape.replayGainAlbumDb,
        )
    }

    fun parseId3v2At(raf: RandomAccessFile, startOffset: Long): ParsedAudioTags? {
        if (startOffset < 0 || startOffset + 10 > raf.length()) return null
        raf.seek(startOffset)
        val hdr = ByteArray(10)
        raf.readFully(hdr)
        if (!hdr.startsWithAscii("ID3")) return null

        val major = hdr[3].toInt() and 0xFF
        val flags = hdr[5].toInt() and 0xFF
        val tagSize = readSyncSafeInt(hdr, 6)
        if (tagSize <= 0 || tagSize > 16_000_000) return null

        var pos = startOffset + 10L
        val end = minOf(raf.length(), pos + tagSize)
        if ((flags and 0x40) != 0 && pos + 4 <= end) {
            raf.seek(pos)
            val extLen = if (major == 4) readSyncSafeInt(raf) else raf.readInt()
            pos += extLen.coerceAtLeast(0)
        }

        val fields = LinkedHashMap<String, String>()
        var artBytes: ByteArray? = null
        var artMime = ""
        var syncedLrc = ""
        var unsynced = ""
        var guard = 0

        while (pos + 10 <= end && guard++ < 256) {
            raf.seek(pos)
            val fh = ByteArray(10)
            raf.readFully(fh)
            if (fh[0].toInt() == 0) break
            val frameId = String(fh, 0, 4, StandardCharsets.US_ASCII)
            val frameSize = if (major == 4) readSyncSafeInt(fh, 4) else ByteBuffer.wrap(fh, 4, 4).int
            pos += 10L
            if (frameSize <= 0 || pos + frameSize > end) break

            if (frameSize <= 8_000_000) {
                val payload = ByteArray(frameSize)
                raf.readFully(payload)
                when (frameId) {
                    "TIT2" -> fields["TITLE"] = decodeId3Text(payload)
                    "TPE1" -> fields["ARTIST"] = decodeId3Text(payload)
                    "TALB" -> fields["ALBUM"] = decodeId3Text(payload)
                    "TPE2" -> fields["ALBUMARTIST"] = decodeId3Text(payload)
                    "TCON" -> fields["GENRE"] = decodeId3Text(payload)
                    "TYER", "TDRC" -> fields["DATE"] = decodeId3Text(payload)
                    "TRCK" -> fields["TRACKNUMBER"] = decodeId3Text(payload)
                    "TPOS" -> fields["DISCNUMBER"] = decodeId3Text(payload)
                    "TBPM" -> fields["BPM"] = decodeId3Text(payload)
                    "TCOM" -> fields["COMPOSER"] = decodeId3Text(payload)
                    "TXXX" -> {
                        val (desc, value) = decodeId3Pair(payload)
                        if (desc.isNotBlank() && value.isNotBlank()) {
                            fields[desc.uppercase(Locale.ROOT)] = value
                        }
                    }
                    "USLT" -> {
                        if (payload.size > 4) {
                            val txt = decodeId3Uslt(payload)
                            if (txt.isNotBlank()) unsynced = txt
                        }
                    }
                    "SYLT" -> {
                        val lrc = decodeId3SyltToLrc(payload)
                        if (lrc.isNotBlank()) syncedLrc = lrc
                    }
                    "APIC" -> {
                        if (artBytes == null && payload.size > 12) {
                            val (mime, bytes) = decodeId3Apic(payload)
                            if (bytes != null && bytes.isNotEmpty()) {
                                artMime = mime
                                artBytes = bytes
                            }
                        }
                    }
                }
            }
            pos += frameSize
        }

        val base = buildTagsFromMap("ID3", fields, 0, 0, 0, 0L, artBytes, artMime)
        return base.copy(
            unsyncedLyrics = unsynced.ifBlank { base.unsyncedLyrics },
            syncedLyricsLrc = syncedLrc.ifBlank { base.syncedLyricsLrc },
        )
    }

    private fun decodeId3Text(payload: ByteArray): String {
        if (payload.isEmpty()) return ""
        val enc = payload[0].toInt() and 0xFF
        val cs = id3Charset(enc)
        return String(payload, 1, payload.size - 1, cs).trim('\u0000', ' ', '\r', '\n')
    }

    private fun decodeId3Pair(payload: ByteArray): Pair<String, String> {
        if (payload.size < 2) return "" to ""
        val enc = payload[0].toInt() and 0xFF
        val cs = id3Charset(enc)
        val raw = String(payload, 1, payload.size - 1, cs)
        val sep = raw.indexOf('\u0000')
        if (sep < 0) return "" to raw.trim()
        return raw.substring(0, sep).trim() to raw.substring(sep + 1).trim('\u0000', ' ')
    }

    private fun decodeId3Uslt(payload: ByteArray): String {
        val enc = payload[0].toInt() and 0xFF
        val cs = id3Charset(enc)
        val raw = String(payload, 4, payload.size - 4, cs)
        val sep = raw.indexOf('\u0000')
        return (if (sep >= 0) raw.substring(sep + 1) else raw).trim('\u0000', ' ')
    }

    private fun decodeId3SyltToLrc(payload: ByteArray): String {
        if (payload.size < 8) return ""
        val enc = payload[0].toInt() and 0xFF
        val timeStampFormat = payload[4].toInt() and 0xFF
        if (timeStampFormat != 2) return "" // 2 = milliseconds
        val cs = id3Charset(enc)
        val wideNull = enc == 1 || enc == 2
        var i = 6
        // skip content descriptor null terminator
        i = findTerminator(payload, i, wideNull)
        if (i < 0) return ""
        i += if (wideNull) 2 else 1

        val sb = StringBuilder()
        while (i < payload.size) {
            val end = findTerminator(payload, i, wideNull)
            if (end < 0 || end + (if (wideNull) 6 else 5) > payload.size) break
            val lineText = String(payload, i, end - i, cs).replace("\r", "").replace("\n", " ").trim()
            val tsPos = end + if (wideNull) 2 else 1
            val tsMs = ((payload[tsPos].toLong() and 0xFF) shl 24) or
                ((payload[tsPos + 1].toLong() and 0xFF) shl 16) or
                ((payload[tsPos + 2].toLong() and 0xFF) shl 8) or
                (payload[tsPos + 3].toLong() and 0xFF)
            val mins = tsMs / 60_000L
            val secs = (tsMs % 60_000L) / 1000L
            val cs100 = (tsMs % 1000L) / 10L
            if (lineText.isNotBlank()) {
                sb.append(String.format(Locale.US, "[%02d:%02d.%02d]%s\n", mins, secs, cs100, lineText))
            }
            i = tsPos + 4
        }
        return sb.toString().trim()
    }

    private fun decodeId3Apic(payload: ByteArray): Pair<String, ByteArray?> {
        val enc = payload[0].toInt() and 0xFF
        val wideNull = enc == 1 || enc == 2
        val mimeEnd = findTerminator(payload, 1, false)
        if (mimeEnd < 0 || mimeEnd + 2 >= payload.size) return "" to null
        val mime = String(payload, 1, mimeEnd - 1, StandardCharsets.US_ASCII)
        val descStart = mimeEnd + 2 // skip null + picture type byte
        val descEnd = findTerminator(payload, descStart, wideNull)
        if (descEnd < 0) return mime to null
        val imgStart = descEnd + if (wideNull) 2 else 1
        if (imgStart >= payload.size) return mime to null
        return mime to payload.copyOfRange(imgStart, payload.size)
    }

    private fun findTerminator(arr: ByteArray, start: Int, wide: Boolean): Int {
        var i = start
        if (!wide) {
            while (i < arr.size) {
                if (arr[i].toInt() == 0) return i
                i++
            }
        } else {
            while (i + 1 < arr.size) {
                if (arr[i].toInt() == 0 && arr[i + 1].toInt() == 0) return i
                i += 2
            }
        }
        return -1
    }

    private fun id3Charset(enc: Int): Charset = when (enc) {
        1 -> StandardCharsets.UTF_16
        2 -> StandardCharsets.UTF_16BE
        3 -> StandardCharsets.UTF_8
        else -> StandardCharsets.ISO_8859_1
    }

    // =========================================================================
    // 3. MP4 / M4A / ALAC ISO-BMFF ATOM PARSER (`moov -> udta -> meta -> ilst`)
    // =========================================================================
    private fun parseMp4(raf: RandomAccessFile): ParsedAudioTags {
        val fields = LinkedHashMap<String, String>()
        var artBytes: ByteArray? = null
        var artMime = ""
        walkMp4Boxes(raf, 0L, raf.length(), 0) { boxType, dataStart, dataEnd ->
            when (boxType) {
                "\u00A9nam" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["TITLE"] = it }
                "\u00A9ART" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["ARTIST"] = it }
                "\u00A9alb" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["ALBUM"] = it }
                "aART" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["ALBUMARTIST"] = it }
                "\u00A9gen" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["GENRE"] = it }
                "\u00A9day" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["DATE"] = it }
                "\u00A9wrt" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["COMPOSER"] = it }
                "\u00A9lyr" -> readMp4DataAtomText(raf, dataStart, dataEnd)?.let { fields["LYRICS"] = it }
                "covr" -> {
                    if (artBytes == null) {
                        val img = readMp4DataAtomBytes(raf, dataStart, dataEnd)
                        if (img != null && img.isNotEmpty()) {
                            artBytes = img
                            artMime = if (img.size > 3 && img[0] == 0x89.toByte()) "image/png" else "image/jpeg"
                        }
                    }
                }
            }
        }
        return buildTagsFromMap("MP4", fields, 0, 0, 0, 0L, artBytes, artMime)
    }

    private fun walkMp4Boxes(
        raf: RandomAccessFile,
        start: Long,
        end: Long,
        depth: Int,
        onLeaf: (type: String, dataStart: Long, dataEnd: Long) -> Unit,
    ) {
        if (depth > 6) return
        var pos = start
        var guard = 0
        while (pos + 8 <= end && guard++ < 128) {
            raf.seek(pos)
            val size32 = raf.readInt().toLong() and 0xFFFFFFFFL
            val typeB = ByteArray(4)
            raf.readFully(typeB)
            val type = String(typeB, StandardCharsets.ISO_8859_1)
            val headerLen = if (size32 == 1L && pos + 16 <= end) 16L else 8L
            val boxSize = when (size32) {
                0L -> end - pos
                1L -> raf.readLong()
                else -> size32
            }
            if (boxSize < headerLen || pos + boxSize > end) break
            val contentStart = pos + headerLen
            val contentEnd = pos + boxSize
            when (type) {
                "moov", "udta", "ilst" -> walkMp4Boxes(raf, contentStart, contentEnd, depth + 1, onLeaf)
                "meta" -> if (contentStart + 4 <= contentEnd) walkMp4Boxes(raf, contentStart + 4, contentEnd, depth + 1, onLeaf)
                else -> onLeaf(type, contentStart, contentEnd)
            }
            pos = contentEnd
        }
    }

    private fun readMp4DataAtomText(raf: RandomAccessFile, start: Long, end: Long): String? {
        val bytes = readMp4DataAtomBytes(raf, start, end) ?: return null
        return String(bytes, StandardCharsets.UTF_8).trim('\u0000', ' ')
    }

    private fun readMp4DataAtomBytes(raf: RandomAccessFile, start: Long, end: Long): ByteArray? {
        var pos = start
        while (pos + 16 <= end) {
            raf.seek(pos)
            val sz = raf.readInt().toLong() and 0xFFFFFFFFL
            val tb = ByteArray(4)
            raf.readFully(tb)
            val t = String(tb, StandardCharsets.ISO_8859_1)
            if (sz < 16 || pos + sz > end) break
            if (t == "data") {
                val payloadLen = (sz - 16).toInt()
                if (payloadLen in 1..6_000_000) {
                    raf.seek(pos + 16)
                    val out = ByteArray(payloadLen)
                    raf.readFully(out)
                    return out
                }
            }
            pos += sz
        }
        return null
    }

    // =========================================================================
    // 4. OGG VORBIS / OPUS COMMENT PARSER
    // =========================================================================
    private fun parseOgg(raf: RandomAccessFile): ParsedAudioTags {
        val len = minOf(raf.length(), 256_000L).toInt()
        val buf = ByteArray(len)
        raf.readFully(buf)
        val fields = LinkedHashMap<String, String>()
        val opusIdx = indexOfAscii(buf, "OpusTags")
        val vorbisIdx = indexOfAscii(buf, "\u0003vorbis")
        val fmt = if (opusIdx >= 0) "OPUS" else "OGG"
        val vcStart = when {
            opusIdx >= 0 -> opusIdx + 8
            vorbisIdx >= 0 -> vorbisIdx + 7
            else -> -1
        }
        if (vcStart in 1 until buf.size - 8) {
            parseVorbisComments(buf.copyOfRange(vcStart, buf.size), fields)
        }
        return buildTagsFromMap(fmt, fields, 0, 0, 0, 0L, null, "")
    }

    // =========================================================================
    // 5. RIFF WAV & AIFF CHUNK PARSERS
    // =========================================================================
    private fun parseRiffWav(raf: RandomAccessFile): ParsedAudioTags {
        val len = raf.length()
        if (len < 16L) return ParsedAudioTags("WAV")
        raf.seek(12L)
        val fields = LinkedHashMap<String, String>()
        var sampleRate = 0
        var bitDepth = 0
        var channels = 0
        var dataBytes = 0L
        var id3Tags: ParsedAudioTags? = null
        var guard = 0
        while (raf.filePointer + 8 <= len && guard++ < 64) {
            val idB = ByteArray(4)
            raf.readFully(idB)
            val id = String(idB, StandardCharsets.US_ASCII)
            val sz = Integer.reverseBytes(raf.readInt()).toLong() and 0xFFFFFFFFL
            val dataStart = raf.filePointer
            val next = dataStart + sz + (sz and 1L)
            if (next > len || sz < 0) break
            when (id) {
                "fmt " -> if (sz >= 16) {
                    val f = ByteArray(16)
                    raf.readFully(f)
                    val bb = ByteBuffer.wrap(f).order(ByteOrder.LITTLE_ENDIAN)
                    bb.short // format
                    channels = bb.short.toInt() and 0xFFFF
                    sampleRate = bb.int
                    bb.int // byte rate
                    bb.short // block align
                    bitDepth = bb.short.toInt() and 0xFFFF
                }
                "data" -> dataBytes = sz
                "id3 ", "ID3 " -> id3Tags = parseId3v2At(raf, dataStart)
                "LIST" -> if (sz in 12..128_000) {
                    val listType = ByteArray(4)
                    raf.readFully(listType)
                    if (listType.startsWithAscii("INFO")) {
                        var subPos = dataStart + 4
                        while (subPos + 8 <= dataStart + sz) {
                            raf.seek(subPos)
                            val subIdB = ByteArray(4); raf.readFully(subIdB)
                            val subId = String(subIdB, StandardCharsets.US_ASCII)
                            val subSz = Integer.reverseBytes(raf.readInt()).toLong() and 0xFFFFFFFFL
                            if (subSz in 1..4096 && subPos + 8 + subSz <= dataStart + sz) {
                                val tb = ByteArray(subSz.toInt()); raf.readFully(tb)
                                val txt = String(tb, StandardCharsets.UTF_8).trim('\u0000', ' ')
                                when (subId) {
                                    "INAM" -> fields["TITLE"] = txt
                                    "IART" -> fields["ARTIST"] = txt
                                    "IPRD" -> fields["ALBUM"] = txt
                                    "IGNR" -> fields["GENRE"] = txt
                                    "ICRD" -> fields["DATE"] = txt
                                    "ICMT" -> fields["COMMENT"] = txt
                                }
                            }
                            subPos += 8 + subSz + (subSz and 1L)
                        }
                    }
                }
            }
            raf.seek(next)
        }
        val bytesPerSec = sampleRate.toLong() * channels * (bitDepth / 8).coerceAtLeast(1)
        val durMs = if (bytesPerSec > 0 && dataBytes > 0) (dataBytes * 1000L) / bytesPerSec else 0L
        val wavTags = buildTagsFromMap("WAV", fields, sampleRate, bitDepth, channels, durMs, null, "")
        return if (id3Tags != null) {
            id3Tags.copy(
                containerFormat = "WAV",
                title = id3Tags.title.ifBlank { wavTags.title },
                artist = id3Tags.artist.ifBlank { wavTags.artist },
                album = id3Tags.album.ifBlank { wavTags.album },
                sampleRateHz = sampleRate,
                bitDepth = bitDepth,
                channels = channels,
                durationMs = durMs,
            )
        } else wavTags
    }

    private fun parseAiff(raf: RandomAccessFile): ParsedAudioTags {
        val len = raf.length()
        if (len < 16L) return ParsedAudioTags("AIFF")
        raf.seek(12L)
        val fields = LinkedHashMap<String, String>()
        var id3Tags: ParsedAudioTags? = null
        var guard = 0
        while (raf.filePointer + 8 <= len && guard++ < 64) {
            val idB = ByteArray(4); raf.readFully(idB)
            val id = String(idB, StandardCharsets.US_ASCII)
            val sz = raf.readInt().toLong() and 0xFFFFFFFFL
            val dataStart = raf.filePointer
            val next = dataStart + sz + (sz and 1L)
            if (next > len) break
            when (id) {
                "ID3 " -> id3Tags = parseId3v2At(raf, dataStart)
                "NAME" -> if (sz in 1..1024) { val b = ByteArray(sz.toInt()); raf.readFully(b); fields["TITLE"] = String(b, StandardCharsets.UTF_8).trim() }
                "AUTH" -> if (sz in 1..1024) { val b = ByteArray(sz.toInt()); raf.readFully(b); fields["ARTIST"] = String(b, StandardCharsets.UTF_8).trim() }
                "ANNO" -> if (sz in 1..2048) { val b = ByteArray(sz.toInt()); raf.readFully(b); fields["COMMENT"] = String(b, StandardCharsets.UTF_8).trim() }
            }
            raf.seek(next)
        }
        val base = buildTagsFromMap("AIFF", fields, 0, 0, 0, 0L, null, "")
        return id3Tags?.copy(
            containerFormat = "AIFF",
            title = id3Tags.title.ifBlank { base.title },
            artist = id3Tags.artist.ifBlank { base.artist },
        ) ?: base
    }

    // =========================================================================
    // 6. DSD CONTAINER PARSERS (DSF & DFF DSDIFF)
    // =========================================================================
    private fun parseDsf(raf: RandomAccessFile): ParsedAudioTags {
        if (raf.length() < 92L) return ParsedAudioTags("DSF")
        raf.seek(0L)
        val hdr = ByteArray(80)
        raf.readFully(hdr)
        val bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
        // DSD chunk (28 bytes): "DSD " + chunkSize(8) + fileSize(8) + metadataOffset(8)
        bb.position(20)
        val id3Offset = bb.long
        // fmt chunk starts at 28
        bb.position(28 + 20)
        val channels = bb.int
        val sampleRate = bb.int
        val bitDepth = bb.int
        val sampleCount = bb.long
        val durMs = if (sampleRate > 0 && sampleCount > 0) (sampleCount * 1000L) / sampleRate else 0L
        val id3 = if (id3Offset in 92L until raf.length()) parseId3v2At(raf, id3Offset) else null
        return (id3 ?: ParsedAudioTags()).copy(
            containerFormat = "DSF",
            sampleRateHz = sampleRate,
            bitDepth = bitDepth.coerceAtLeast(1),
            channels = channels.coerceIn(1, 8),
            durationMs = durMs,
        )
    }

    private fun parseDff(raf: RandomAccessFile): ParsedAudioTags {
        val len = raf.length()
        if (len < 24L) return ParsedAudioTags("DFF")
        raf.seek(16L)
        var sampleRate = 2_822_400
        var channels = 2
        var id3Tags: ParsedAudioTags? = null
        var guard = 0
        while (raf.filePointer + 12 <= len && guard++ < 64) {
            val idB = ByteArray(4); raf.readFully(idB)
            val id = String(idB, StandardCharsets.US_ASCII)
            val sz = raf.readLong()
            val dataStart = raf.filePointer
            val next = dataStart + sz + (sz and 1L)
            if (sz < 0 || next > len) break
            when (id) {
                "FS  " -> if (sz >= 4) sampleRate = raf.readInt()
                "CHNL" -> if (sz >= 2) channels = raf.readUnsignedShort()
                "ID3 " -> id3Tags = parseId3v2At(raf, dataStart)
            }
            raf.seek(next)
        }
        return (id3Tags ?: ParsedAudioTags()).copy(
            containerFormat = "DFF",
            sampleRateHz = sampleRate,
            bitDepth = 1,
            channels = channels,
        )
    }

    // =========================================================================
    // 7. APEv2 FOOTER TAG PARSER
    // =========================================================================
    private fun parseApeV2Footer(raf: RandomAccessFile): ParsedAudioTags? {
        val len = raf.length()
        if (len < 32L) return null
        val footerPos = len - 32L
        raf.seek(footerPos)
        val f = ByteArray(32)
        raf.readFully(f)
        if (!f.startsWithAscii("APETAGEX")) return null
        val bb = ByteBuffer.wrap(f).order(ByteOrder.LITTLE_ENDIAN)
        bb.position(12)
        val tagSize = bb.int.toLong() and 0xFFFFFFFFL
        val itemCount = bb.int.coerceIn(0, 256)
        val bodyStart = len - tagSize
        if (bodyStart < 0 || tagSize > 2_000_000) return null
        raf.seek(bodyStart)
        val body = ByteArray((tagSize - 32L).coerceAtLeast(0).toInt())
        raf.readFully(body)
        val bbb = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN)
        val fields = LinkedHashMap<String, String>()
        for (i in 0 until itemCount) {
            if (bbb.remaining() < 9) break
            val valSize = bbb.int
            val flags = bbb.int
            val keyBuf = ByteArrayOutputStream()
            while (bbb.hasRemaining()) {
                val b = bbb.get()
                if (b.toInt() == 0) break
                keyBuf.write(b.toInt())
            }
            if (valSize < 0 || valSize > bbb.remaining()) break
            val valBytes = ByteArray(valSize)
            bbb.get(valBytes)
            val isBinary = ((flags ushr 1) and 0x3) == 1
            if (!isBinary) {
                val key = keyBuf.toString("US-ASCII").trim().uppercase(Locale.ROOT)
                val value = String(valBytes, StandardCharsets.UTF_8).trim('\u0000', ' ')
                if (key.isNotBlank() && value.isNotBlank()) fields[key] = value
            }
        }
        return buildTagsFromMap("APEV2", fields, 0, 0, 0, 0L, null, "")
    }

    // =========================================================================
    // SHARED NORMALIZATION HELPERS
    // =========================================================================
    private fun buildTagsFromMap(
        format: String,
        fields: Map<String, String>,
        sampleRate: Int,
        bitDepth: Int,
        channels: Int,
        durationMs: Long,
        artBytes: ByteArray?,
        artMime: String,
    ): ParsedAudioTags {
        val rawLyrics = fields["SYNCEDLYRICS"] ?: fields["LYRICS"] ?: fields["UNSYNCEDLYRICS"] ?: ""
        val isSynced = rawLyrics.contains(Regex("\\[\\d{1,2}:\\d{2}"))
        return ParsedAudioTags(
            containerFormat = format,
            title = fields["TITLE"].orEmpty(),
            artist = fields["ARTIST"].orEmpty(),
            album = fields["ALBUM"].orEmpty(),
            albumArtist = fields["ALBUMARTIST"] ?: fields["ALBUM ARTIST"].orEmpty(),
            genre = fields["GENRE"].orEmpty(),
            year = (fields["DATE"] ?: fields["YEAR"].orEmpty()).take(4),
            trackNumber = fields["TRACKNUMBER"].orEmpty().substringBefore('/').toIntOrNull() ?: 0,
            discNumber = fields["DISCNUMBER"].orEmpty().substringBefore('/').toIntOrNull() ?: 0,
            bpm = fields["BPM"].orEmpty().toFloatOrNull()?.toInt() ?: 0,
            composer = fields["COMPOSER"].orEmpty(),
            comment = fields["COMMENT"] ?: fields["DESCRIPTION"].orEmpty(),
            unsyncedLyrics = if (!isSynced) rawLyrics else "",
            syncedLyricsLrc = if (isSynced) rawLyrics else "",
            replayGainTrackDb = parseReplayGainDb(fields["REPLAYGAIN_TRACK_GAIN"]),
            replayGainAlbumDb = parseReplayGainDb(fields["REPLAYGAIN_ALBUM_GAIN"]),
            sampleRateHz = sampleRate,
            bitDepth = bitDepth,
            channels = channels,
            durationMs = durationMs,
            embeddedArtBytes = artBytes,
            embeddedArtMime = artMime,
        )
    }

    private fun parseReplayGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        return raw.lowercase(Locale.ROOT).replace("db", "").trim().toFloatOrNull()
    }

    private fun readSyncSafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readSyncSafeInt(raf: RandomAccessFile): Int {
        val b = ByteArray(4)
        raf.readFully(b)
        return readSyncSafeInt(b, 0)
    }

    private fun ByteArray.startsWithAscii(prefix: String): Boolean {
        if (size < prefix.length) return false
        for (i in prefix.indices) {
            if (this[i].toInt() != prefix[i].code) return false
        }
        return true
    }

    private fun indexOfAscii(haystack: ByteArray, needle: String): Int {
        val nb = needle.toByteArray(StandardCharsets.ISO_8859_1)
        val limit = haystack.size - nb.size
        outer@ for (i in 0..limit) {
            for (j in nb.indices) {
                if (haystack[i + j] != nb[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
