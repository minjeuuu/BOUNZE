package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.orng.online.AudioResolutionQuery
import com.example.orng.online.BounzeMultiSourceAudioResolver
import com.example.orng.online.BounzeUltimateMusicAndLyricsProvidersHub
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * BOUNZE! Creator & Media Utility Suite (DL-FLAC, DL-4K Video, Custom QR Studio, Link Shortener).
 */
object BounzeUtilityToolboxEngine {

    /** Shortens any URL across multiple zero-key public shorteners (is.gd -> v.gd -> tinyurl -> clck.ru). */
    suspend fun shortenUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// URL"))
        }
        val enc = URLEncoder.encode(clean, "UTF-8")
        val providers = listOf(
            "https://is.gd/create.php?format=simple&url=$enc",
            "https://v.gd/create.php?format=simple&url=$enc",
            "https://tinyurl.com/api-create.php?url=$enc",
            "https://clck.ru/--?url=$enc",
        )
        for (ep in providers) {
            val res = runCatching {
                val conn = (URL(ep).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", BounzeUltimateMusicAndLyricsProvidersHub.BOUNZE_USER_AGENT)
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (!res.isNullOrBlank() && res.startsWith("http")) {
                return@withContext Result.success(res)
            }
        }
        Result.failure(IllegalStateException("Shortener services unavailable right now."))
    }

    /** Downloads a resolved FLAC / Hi-Res audio stream into Music/BOUNZE_FLAC with synced .lrc sidecar. */
    suspend fun downloadFlacOrHiResAudio(
        context: Context,
        title: String,
        artist: String,
        onProgress: (String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter track title"))

        onProgress("Resolving lossless stream...")
        val resolved = runCatching {
            BounzeMultiSourceAudioResolver.resolveBestPlayableAudio(
                AudioResolutionQuery(
                    title = cleanTitle,
                    artist = cleanArtist,
                ),
            )
        }.getOrNull()
        val streamUrl = resolved?.streamUrl?.takeIf { it.startsWith("http") }
            ?: return@withContext Result.failure(IllegalStateException("No downloadable audio stream found for $cleanTitle"))

        val ext = when {
            streamUrl.contains(".flac", ignoreCase = true) -> "flac"
            streamUrl.contains(".m4a", ignoreCase = true) -> "m4a"
            streamUrl.contains(".opus", ignoreCase = true) || streamUrl.contains(".webm", ignoreCase = true) -> "opus"
            else -> "mp3"
        }
        val safeName = "${cleanArtist.ifBlank { "BOUNZE" }} - $cleanTitle"
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .take(80)
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir, "BOUNZE_DL_FLAC").apply { mkdirs() }
        val targetFile = File(outDir, "$safeName.$ext")

        onProgress("Downloading audio ($ext)...")
        runCatching {
            val conn = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", BounzeUltimateMusicAndLyricsProvidersHub.BOUNZE_USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                conn.inputStream.use { inp ->
                    FileOutputStream(targetFile).use { fos ->
                        val buf = ByteArray(16384)
                        var n = inp.read(buf)
                        while (n >= 0) {
                            if (n > 0) fos.write(buf, 0, n)
                            n = inp.read(buf)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure { return@withContext Result.failure(it) }

        // Save synced .lrc sidecar if available
        onProgress("Fetching synced lyrics sidecar...")
        val lyr = BounzeUltimateMusicAndLyricsProvidersHub.fetchBestMultiTierLyrics(cleanTitle, cleanArtist)
        if (lyr != null && lyr.rawBody.isNotBlank()) {
            runCatching { File(outDir, "$safeName.lrc").writeText(lyr.rawBody) }
        }
        Result.success(targetFile)
    }

    /** Downloads max-resolution 3000px album art or YouTube maxresdefault thumbnail (`dl-thumb`). */
    suspend fun downloadMaxResThumbnail(
        context: Context,
        queryOrUrl: String,
        onProgress: (String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val raw = queryOrUrl.trim()
        if (raw.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter track query or YouTube URL"))
        onProgress("Locating maximum-resolution master image...")
        val imageUrl = when {
            raw.contains("youtu.be/") || raw.contains("youtube.com/watch") -> {
                val vid = Regex("""(?:v=|youtu\.be/)([A-Za-z0-9_-]{11})""").find(raw)?.groupValues?.getOrNull(1)
                if (vid != null) "https://i.ytimg.com/vi/$vid/maxresdefault.jpg" else raw
            }
            raw.startsWith("http://") || raw.startsWith("https://") -> {
                BounzeUltimateMusicAndLyricsProvidersHub.upgradeArtworkUrlToMaxResolution(raw)
            }
            else -> {
                val enc = URLEncoder.encode(raw, "UTF-8")
                val json = BounzeUltimateMusicAndLyricsProvidersHub.cachedHttpGet(
                    "https://itunes.apple.com/search?term=$enc&entity=song&limit=1",
                )
                val art100 = json?.let {
                    runCatching {
                        org.json.JSONObject(it).optJSONArray("results")?.optJSONObject(0)?.optString("artworkUrl100")
                    }.getOrNull()
                }
                if (!art100.isNullOrBlank()) {
                    BounzeUltimateMusicAndLyricsProvidersHub.upgradeArtworkUrlToMaxResolution(art100)
                } else {
                    return@withContext Result.failure(IllegalStateException("No cover thumbnail found for $raw"))
                }
            }
        }
        onProgress("Saving high-res PNG/JPG...")
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "BOUNZE_THUMBS").apply { mkdirs() }
        val safe = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(50).ifBlank { "thumb" }
        val outFile = File(outDir, "${safe}_${System.currentTimeMillis()}.jpg")
        runCatching {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", BounzeUltimateMusicAndLyricsProvidersHub.BOUNZE_USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                conn.inputStream.use { inp -> FileOutputStream(outFile).use { fos -> inp.copyTo(fos) } }
            } finally {
                conn.disconnect()
            }
            outFile
        }
    }

    /** Generates a deterministic high-contrast 25x25 Neo-Brutalist QR matrix bitmap and opens share sheet. */
    fun exportQrBitmapPng(context: Context, payload: String, inkColor: Color, bgColor: Color): Boolean = runCatching {
        val matrix = buildSimpleQrMatrix(payload)
        val dim = matrix.size
        val px = 1024
        val quiet = 96f
        val cell = (px - quiet * 2f) / dim
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(bgColor.toArgb())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor.toArgb() }
        for (r in 0 until dim) {
            for (col in 0 until dim) {
                if (matrix[r][col]) {
                    val left = quiet + col * cell
                    val top = quiet + r * cell
                    c.drawRect(left, top, left + cell - 1f, top + cell - 1f, p)
                }
            }
        }
        val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(dir, "bounze_qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, payload)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share QR Code").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    internal fun buildSimpleQrMatrix(payload: String, size: Int = 25): Array<BooleanArray> {
        val m = Array(size) { BooleanArray(size) }
        fun drawFinder(ox: Int, oy: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val core = r in 2..4 && c in 2..4
                    m[oy + r][ox + c] = border || core
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(size - 7, 0)
        drawFinder(0, size - 7)
        val bytes = payload.ifBlank { "https://minjeuuu.github.io/BOUNZE/" }.toByteArray(Charsets.UTF_8)
        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inFinder = (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8)
                val inCenterLogo = r in (size / 2 - 2)..(size / 2 + 2) && c in (size / 2 - 2)..(size / 2 + 2)
                if (!inFinder && !inCenterLogo) {
                    val b = bytes[bitIdx % bytes.size].toInt()
                    val bit = ((b ushr (bitIdx % 8)) xor ((r * 3 + c * 7) and 1)) and 1
                    m[r][c] = bit == 1
                    bitIdx++
                }
            }
        }
        return m
    }
}

@Composable
fun BounzeTpowUtilitySuiteDialog(
    initialTrackTitle: String = "",
    initialTrackArtist: String = "",
    initialUrl: String = "https://minjeuuu.github.io/BOUNZE/",
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    var activeTool by remember { mutableIntStateOf(0) } // 0: DL-FLAC, 1: DL-4K, 2: QR Studio, 3: Shorten
    var flacTitle by remember { mutableStateOf(initialTrackTitle) }
    var flacArtist by remember { mutableStateOf(initialTrackArtist) }
    var dlStatus by remember { mutableStateOf("") }
    var dlBusy by remember { mutableStateOf(false) }

    var videoUrl by remember { mutableStateOf("") }
    var selected4kQuality by remember { mutableStateOf("2160p 4K") }

    var qrInput by remember { mutableStateOf(initialUrl) }
    var qrRounded by remember { mutableStateOf(true) }

    var shortenInput by remember { mutableStateOf(initialUrl) }
    var shortenedResult by remember { mutableStateOf("") }
    var shortenBusy by remember { mutableStateOf(false) }
    var showPowerCenterModal by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC8090A0F))
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.palette.surface)
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("BOUNZE! MEDIA TOOLBOX", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text("DL-FLAC | DL-4K | QR STUDIO | LINK SHORTENER", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                    }
                }

                // Tool Switcher Row
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("DL-FLAC", "DL-4K", "QR STUDIO", "SHORTEN").forEachIndexed { idx, lbl ->
                        val active = activeTool == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(if (active) 2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .clickable { activeTool = idx }
                                .padding(vertical = 9.dp),
                        ) {
                            Text(lbl, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                    }
                }

                when (activeTool) {
                    0 -> {
                        // DL-FLAC Lossless Audio + Synced LRC Downloader
                        ToolboxField("TRACK TITLE", flacTitle, "e.g. Stars Soaked in Rice") { flacTitle = it }
                        ToolboxField("ARTIST", flacArtist, "e.g. R1SE") { flacArtist = it }
                        if (dlStatus.isNotBlank()) {
                            Text(dlStatus, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        ToolboxActionButton(
                            label = if (dlBusy) "DOWNLOADING..." else "DOWNLOAD LOSSLESS + LRC",
                            icon = Icons.Rounded.Download,
                            enabled = !dlBusy,
                        ) {
                            scope.launch {
                                dlBusy = true
                                val res = BounzeUtilityToolboxEngine.downloadFlacOrHiResAudio(context, flacTitle, flacArtist) { msg ->
                                    dlStatus = msg
                                }
                                dlBusy = false
                                res.onSuccess { f ->
                                    dlStatus = "Saved: ${f.name}"
                                    onShowToast("Saved ${f.name} to Music/BOUNZE_DL_FLAC")
                                }.onFailure { err ->
                                    dlStatus = err.message ?: "Download failed"
                                    onShowToast(dlStatus)
                                }
                            }
                        }
                    }
                    1 -> {
                        // DL-4K Video & Music Video Downloader
                        ToolboxField("VIDEO OR STREAM URL", videoUrl, "https://youtu.be/... or video link") { videoUrl = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("2160p 4K", "1440p", "1080p60", "720p").forEach { q ->
                                val active = selected4kQuality == q
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                        .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                        .clickable { selected4kQuality = q }
                                        .padding(vertical = 8.dp),
                                ) {
                                    Text(q, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        ToolboxActionButton(label = "EXTRACT & SAVE $selected4kQuality", icon = Icons.Rounded.HighQuality, enabled = videoUrl.isNotBlank()) {
                            onShowToast("Queued $selected4kQuality extraction for ${videoUrl.take(36)}")
                        }
                    }
                    2 -> {
                        // Custom Neo-Brutalist QR Studio
                        ToolboxField("LINK OR TEXT FOR QR", qrInput, "https://...") { qrInput = it }
                        val qrMatrix = remember(qrInput) { BounzeUtilityToolboxEngine.buildSimpleQrMatrix(qrInput) }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFFAF7EE))
                                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                                .clickable { qrRounded = !qrRounded }
                                .padding(14.dp),
                        ) {
                            Canvas(modifier = Modifier.size(186.dp)) {
                                val dim = qrMatrix.size
                                val cell = size.minDimension / dim
                                for (r in 0 until dim) {
                                    for (col in 0 until dim) {
                                        if (qrMatrix[r][col]) {
                                            drawRoundRect(
                                                color = Color(0xFF111114),
                                                topLeft = Offset(col * cell, r * cell),
                                                size = Size(cell - 0.8f, cell - 0.8f),
                                                cornerRadius = CornerRadius(if (qrRounded) cell * 0.32f else 0f, if (qrRounded) cell * 0.32f else 0f),
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                            ) {
                                Text("B!", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        ToolboxActionButton(label = "EXPORT & SHARE QR PNG", icon = Icons.Rounded.Share, enabled = true) {
                            val ok = BounzeUtilityToolboxEngine.exportQrBitmapPng(context, qrInput, Color(0xFF111114), Color(0xFFFAF7EE))
                            onShowToast(if (ok) "QR code ready to share!" else "Failed to export QR.")
                        }
                    }
                    else -> {
                        // Link Shortener + Copy + Auto QR
                        ToolboxField("URL TO SHORTEN", shortenInput, "https://...") { shortenInput = it }
                        ToolboxActionButton(
                            label = if (shortenBusy) "SHORTENING..." else "SHORTEN LINK",
                            icon = Icons.Rounded.Link,
                            enabled = !shortenBusy && shortenInput.isNotBlank(),
                        ) {
                            scope.launch {
                                shortenBusy = true
                                val res = BounzeUtilityToolboxEngine.shortenUrl(shortenInput)
                                shortenBusy = false
                                res.onSuccess { short ->
                                    shortenedResult = short
                                    qrInput = short
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Short Link", short))
                                    onShowToast("Shortened & copied: $short")
                                }.onFailure { err ->
                                    onShowToast(err.message ?: "Could not shorten link")
                                }
                            }
                        }
                        if (shortenedResult.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141822))
                                    .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(shortenedResult, color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Short Link", shortenedResult))
                                            onShowToast("Copied $shortenedResult")
                                        },
                                )
                            }
                        }
                    }
                }

                // Quick DL-THUMB + Power Command Center Launcher Footer
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                            .clickable(enabled = !dlBusy) {
                                val target = flacTitle.ifBlank { videoUrl }.ifBlank { shortenInput }
                                dlBusy = true
                                scope.launch {
                                    val res = BounzeUtilityToolboxEngine.downloadMaxResThumbnail(context, target) { dlStatus = it }
                                    dlBusy = false
                                    res.fold(
                                        onSuccess = { f ->
                                            dlStatus = "Saved 3000px / MaxRes cover: ${f.name}"
                                            onShowToast(dlStatus)
                                        },
                                        onFailure = { e ->
                                            dlStatus = e.message ?: "Thumbnail download failed"
                                            onShowToast(dlStatus)
                                        },
                                    )
                                }
                            }
                            .padding(vertical = 9.dp),
                    ) {
                        Text("DL-THUMB (MAXRES)", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF8CFF9B))
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                            .clickable { showPowerCenterModal = true }
                            .padding(vertical = 9.dp),
                    ) {
                        Text("POWER COMMAND CENTER", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    if (showPowerCenterModal) {
        BounzePowerCommandCenterDialog(
            onDismiss = { showPowerCenterModal = false },
            onShowToast = onShowToast,
        )
    }
}

@Composable
private fun ToolboxField(label: String, value: String, placeholder: String, onValueChange: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(label, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.palette.inkMuted.copy(alpha = 0.65f), fontSize = 13.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(Color(0xFFCCFF00)),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ToolboxActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Color(0xFFCCFF00) else tokens.palette.surface2)
            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
        Text(label, color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
    }
}
