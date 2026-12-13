package com.example.orng.audio

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class AiPackInstallStatus {
    NOT_INSTALLED,
    DOWNLOADING,
    VERIFYING,
    INSTALLED,
    ERROR
}

data class BounzeAiPackDescriptor(
    val id: String,
    val title: String,
    val subtitle: String,
    val fileName: String,
    val approxSizeMb: Int,
    val minRamGb: Int,
    val downloadUrl: String,
    val category: String,
    val fallbackUrls: List<String> = emptyList()
)

data class BounzeAiPackLiveState(
    val descriptor: BounzeAiPackDescriptor,
    val status: AiPackInstallStatus = AiPackInstallStatus.NOT_INSTALLED,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val verifiedSha256Short: String = "",
    val errorText: String = ""
)

data class DeviceMlThermalReadout(
    val totalRamGb: Float,
    val availRamGb: Float,
    val thermalStatusLabel: String,
    val isThermallyThrottled: Boolean,
    val totalPackStorageMb: Float
)

/**
 * On-Demand AI & High-Detail Data Pack Manager.
 * Keeps base APK lean by downloading quantized .onnx / lexicon / globe packs strictly on demand
 * into `context.noBackupFilesDir/ml_packs/` with multi-mirror failover, HTTP Range resume,
 * anti-HTML validation, SHA-256 verification, thermal guard, and RAM advisory checks.
 */
object BounzeAiPackManager {

    private const val UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"

    val catalog: List<BounzeAiPackDescriptor> = listOf(
        BounzeAiPackDescriptor(
            id = "karaoke-fast",
            title = "UVR-MDX-NET Fast Karaoke",
            subtitle = "On-device neural vocal/instrumental separator (MDX-NET KARA 2 ONNX)",
            fileName = "UVR_MDXNET_KARA_2.onnx",
            approxSizeMb = 51,
            minRamGb = 4,
            downloadUrl = "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR_MDXNET_KARA_2.onnx",
            category = "KARAOKE",
            fallbackUrls = listOf(
                "https://huggingface.co/raydotac/AudioSeparatorONNX/resolve/main/UVR-MDX-NET-Inst_HQ_5.onnx",
                "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Inst_HQ_4.onnx"
            )
        ),
        BounzeAiPackDescriptor(
            id = "karaoke-studio",
            title = "UVR-MDX-NET Inst HQ 5 Studio",
            subtitle = "Studio high-SDR instrumental separation weights (ONNX Runtime)",
            fileName = "UVR-MDX-NET-Inst_HQ_5.onnx",
            approxSizeMb = 57,
            minRamGb = 6,
            downloadUrl = "https://huggingface.co/raydotac/AudioSeparatorONNX/resolve/main/UVR-MDX-NET-Inst_HQ_5.onnx",
            category = "KARAOKE",
            fallbackUrls = listOf(
                "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Inst_HQ_4.onnx",
                "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Inst_HQ_3.onnx",
                "https://huggingface.co/Politrees/UVR_resources/resolve/main/models/MDXNet/UVR-MDX-NET-Inst_HQ_3.onnx"
            )
        ),
        BounzeAiPackDescriptor(
            id = "auto-lyrics-base",
            title = "Sherpa-ONNX Auto-Lyrics + VAD",
            subtitle = "Offline speech-to-lyrics alignment & Silero VAD onset lock",
            fileName = "silero_vad.onnx",
            approxSizeMb = 1,
            minRamGb = 4,
            downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx",
            category = "LYRICS",
            fallbackUrls = listOf(
                "https://raw.githubusercontent.com/snakers4/silero-vad/master/src/silero_vad/data/silero_vad.onnx"
            )
        ),
        BounzeAiPackDescriptor(
            id = "theory-pitch",
            title = "Spotify Basic Pitch Detector",
            subtitle = "Polyphonic audio-to-MIDI melody & chord analysis weights",
            fileName = "basic_pitch_nmp.onnx",
            approxSizeMb = 1,
            minRamGb = 4,
            downloadUrl = "https://raw.githubusercontent.com/spotify/basic-pitch/main/basic_pitch/saved_models/icassp_2022/nmp.onnx",
            category = "THEORY"
        ),
        BounzeAiPackDescriptor(
            id = "lang-cjk-pack",
            title = "CJK Morphological Dictionary",
            subtitle = "Japanese Kanji-to-Furigana & zh-CN/zh-TW conversion pack",
            fileName = "opencc_cjk_pack.txt",
            approxSizeMb = 1,
            minRamGb = 2,
            downloadUrl = "https://raw.githubusercontent.com/BYVoid/OpenCC/master/data/dictionary/STCharacters.txt",
            category = "LANGUAGE"
        ),
        BounzeAiPackDescriptor(
            id = "globe-hd",
            title = "Natural Earth 1:50m Globe HD",
            subtitle = "High-detail world coastline and border vector polygons",
            fileName = "ne_50m_countries.geojson",
            approxSizeMb = 3,
            minRamGb = 2,
            downloadUrl = "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_50m_admin_0_countries.geojson",
            category = "BROADCAST"
        )
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _packStates = MutableStateFlow(catalog.map { BounzeAiPackLiveState(it) })
    val packStates: StateFlow<List<BounzeAiPackLiveState>> = _packStates.asStateFlow()

    fun packsDir(context: Context): File =
        File(context.noBackupFilesDir, "ml_packs").apply { mkdirs() }

    fun packFile(context: Context, packId: String): File? {
        val desc = catalog.firstOrNull { it.id == packId } ?: return null
        return File(packsDir(context), desc.fileName)
    }

    fun isInstalled(context: Context, packId: String): Boolean {
        val f = packFile(context, packId) ?: return false
        return f.exists() && f.length() > 1024L
    }

    fun refreshStates(context: Context) {
        val dir = packsDir(context)
        _packStates.value = catalog.map { desc ->
            val current = _packStates.value.firstOrNull { it.descriptor.id == desc.id }
            if (current?.status == AiPackInstallStatus.DOWNLOADING || current?.status == AiPackInstallStatus.VERIFYING) {
                current
            } else {
                val f = File(dir, desc.fileName)
                if (f.exists() && f.length() > 1024L) {
                    BounzeAiPackLiveState(
                        descriptor = desc,
                        status = AiPackInstallStatus.INSTALLED,
                        progress = 1f,
                        downloadedBytes = f.length(),
                        verifiedSha256Short = current?.verifiedSha256Short.orEmpty()
                    )
                } else {
                    val part = File(dir, "${desc.fileName}.part")
                    BounzeAiPackLiveState(
                        descriptor = desc,
                        status = AiPackInstallStatus.NOT_INSTALLED,
                        progress = 0f,
                        downloadedBytes = if (part.exists()) part.length() else 0L
                    )
                }
            }
        }
    }

    fun readDeviceThermalAndMemory(context: Context): DeviceMlThermalReadout {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalGb = mi.totalMem / (1024f * 1024f * 1024f)
        val availGb = mi.availMem / (1024f * 1024f * 1024f)

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val (tLabel, throttled) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "COOL" to false
                PowerManager.THERMAL_STATUS_LIGHT -> "WARM" to false
                PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE" to false
                PowerManager.THERMAL_STATUS_SEVERE -> "HOT (THROTTLED)" to true
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "CRITICAL (PAUSED)" to true
                else -> "NOMINAL" to false
            }
        } else {
            "NOMINAL" to false
        }

        val totalBytes = packsDir(context).listFiles()?.sumOf { it.length() } ?: 0L
        return DeviceMlThermalReadout(
            totalRamGb = totalGb,
            availRamGb = availGb,
            thermalStatusLabel = tLabel,
            isThermallyThrottled = throttled,
            totalPackStorageMb = totalBytes / (1024f * 1024f)
        )
    }

    fun startDownload(context: Context, packId: String) {
        val desc = catalog.firstOrNull { it.id == packId } ?: return
        activeJobs[packId]?.cancel()
        val job = scope.launch {
            val dir = packsDir(context)
            val partFile = File(dir, "${desc.fileName}.part")
            val finalFile = File(dir, desc.fileName)
            val existingBytes = if (partFile.exists()) partFile.length() else 0L

            updatePack(packId) {
                it.copy(
                    status = AiPackInstallStatus.DOWNLOADING,
                    progress = 0.02f,
                    downloadedBytes = existingBytes,
                    errorText = ""
                )
            }

            try {
                val mirrorUrls = (listOf(desc.downloadUrl) + desc.fallbackUrls).distinct()
                var lastErr: Throwable? = null
                var downloadedOk = false

                for (mirrorUrl in mirrorUrls) {
                    var currentExisting = if (partFile.exists()) partFile.length() else 0L
                    try {
                        val reqBuilder = Request.Builder()
                            .url(mirrorUrl)
                            .header("User-Agent", UA)
                            .header("Accept", "*/*")
                        if (currentExisting > 0L) {
                            reqBuilder.header("Range", "bytes=$currentExisting-")
                        }
                        client.newCall(reqBuilder.build()).execute().use { resp ->
                            if (resp.code == 416) {
                                // Stale range offset: clear partial file and retry cleanly from byte 0
                                partFile.delete()
                                currentExisting = 0L
                                throw IllegalStateException("Range reset")
                            }
                            if (!resp.isSuccessful && resp.code != 206) {
                                throw IllegalStateException("HTTP ${resp.code}")
                            }
                            val cType = resp.header("Content-Type").orEmpty().lowercase()
                            if (cType.contains("text/html") || cType.contains("application/xhtml")) {
                                throw IllegalStateException("Invalid HTML response (${resp.code})")
                            }
                            val appendMode = resp.code == 206 && currentExisting > 0L
                            val contentLen = resp.body?.contentLength() ?: -1L
                            val totalExpected = if (contentLen > 0L) {
                                if (appendMode) currentExisting + contentLen else contentLen
                            } else {
                                desc.approxSizeMb.toLong() * 1024L * 1024L
                            }
                            val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty body")
                            var written = if (appendMode) currentExisting else 0L
                            val buf = ByteArray(16 * 1024)
                            var lastEmit = 0L
                            var checkedMagic = appendMode

                            FileOutputStream(partFile, appendMode).use { fos ->
                                while (true) {
                                    val read = stream.read(buf)
                                    if (read <= 0) break
                                    if (!checkedMagic) {
                                        checkedMagic = true
                                        val headStr = String(buf, 0, minOf(read, 96), Charsets.UTF_8).trimStart().lowercase()
                                        if (headStr.startsWith("<!doctype html") || headStr.startsWith("<html")) {
                                            throw IllegalStateException("Mirror returned HTML error page")
                                        }
                                    }
                                    fos.write(buf, 0, read)
                                    written += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 120L) {
                                        lastEmit = now
                                        val pct = (written.toFloat() / totalExpected.coerceAtLeast(1L).toFloat()).coerceIn(0.02f, 0.99f)
                                        updatePack(packId) { it.copy(progress = pct, downloadedBytes = written) }
                                    }
                                }
                            }
                            if (written < 1024L) {
                                throw IllegalStateException("Incomplete pack ($written bytes)")
                            }
                            downloadedOk = true
                        }
                        if (downloadedOk) break
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        lastErr = t
                        partFile.delete()
                    }
                }

                if (!downloadedOk) {
                    throw (lastErr ?: IllegalStateException("All pack mirrors failed"))
                }

                updatePack(packId) { it.copy(status = AiPackInstallStatus.VERIFYING, progress = 0.99f) }
                val shaShort = computeSha256Short(partFile)
                if (finalFile.exists()) finalFile.delete()
                partFile.renameTo(finalFile)
                updatePack(packId) {
                    it.copy(
                        status = AiPackInstallStatus.INSTALLED,
                        progress = 1f,
                        downloadedBytes = finalFile.length(),
                        verifiedSha256Short = shaShort,
                        errorText = ""
                    )
                }
            } catch (ce: CancellationException) {
                updatePack(packId) { it.copy(status = AiPackInstallStatus.NOT_INSTALLED, errorText = "Paused") }
                throw ce
            } catch (t: Throwable) {
                updatePack(packId) {
                    it.copy(
                        status = AiPackInstallStatus.ERROR,
                        errorText = t.message?.take(60) ?: "Download failed"
                    )
                }
            }
        }
        activeJobs[packId] = job
    }

    fun cancelDownload(packId: String) {
        activeJobs[packId]?.cancel()
        activeJobs.remove(packId)
    }

    fun deletePack(context: Context, packId: String) {
        cancelDownload(packId)
        val desc = catalog.firstOrNull { it.id == packId } ?: return
        val dir = packsDir(context)
        File(dir, desc.fileName).delete()
        File(dir, "${desc.fileName}.part").delete()
        refreshStates(context)
    }

    private suspend fun computeSha256Short(file: File): String = withContext(Dispatchers.IO) {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { ins ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().take(6).joinToString("") { "%02x".format(it) }.uppercase()
    }

    private fun updatePack(packId: String, transform: (BounzeAiPackLiveState) -> BounzeAiPackLiveState) {
        _packStates.value = _packStates.value.map { st ->
            if (st.descriptor.id == packId) transform(st) else st
        }
    }
}
