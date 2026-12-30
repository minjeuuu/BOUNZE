package com.example.orng.system

import android.app.UiModeManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.ZipFile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Describes a single downloadable APK asset attached to a GitHub Release for BOUNZE!.
 */
data class BounzeReleaseAssetInfo(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val updatedAtIso: String,
    val downloadCount: Int,
    val isTvBuild: Boolean,
    val abiTag: String
)

/**
 * Structured changelog section extracted from GitHub Release announcement Markdown.
 */
data class BounzeParsedAnnouncementSection(
    val heading: String,
    val bullets: List<String>,
    val badge: String
)

/**
 * Full evaluated GitHub Release update payload compared against the currently installed BOUNZE! build.
 */
data class BounzeUpdateReleasePayload(
    val releaseId: Long,
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val publishedAtIso: String,
    val assetUpdatedAtIso: String,
    val rawBodyMarkdown: String,
    val sections: List<BounzeParsedAnnouncementSection>,
    val htmlUrl: String,
    val selectedApk: BounzeReleaseAssetInfo?,
    val allApkAssets: List<BounzeReleaseAssetInfo>,
    val sha256AssetUrl: String?,
    val isNewerVersion: Boolean,
    val isNewerAssetBuild: Boolean,
    val installedVersionName: String,
    val installedVersionCode: Long,
    val updateFingerprint: String
)

/**
 * Live state machine for streaming APK download, cryptographic verification, and native installation.
 */
sealed class BounzeUpdateDownloadState {
    data object Idle : BounzeUpdateDownloadState()
    data object Connecting : BounzeUpdateDownloadState()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
        val progressFraction: Float
    ) : BounzeUpdateDownloadState()

    data class Verifying(val sha256Hex: String) : BounzeUpdateDownloadState()
    data class ReadyToInstall(val apkFile: File, val sha256Hex: String) : BounzeUpdateDownloadState()
    data class Error(val message: String) : BounzeUpdateDownloadState()
}

/**
 * Snapshot of the currently installed BOUNZE! package and runtime hardware capabilities.
 */
data class BounzeInstalledRuntimeSnapshot(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val isTelevisionDevice: Boolean,
    val supportedAbis: List<String>,
    val primaryAbi: String,
    val sdkInt: Int
)

/**
 * Diagnostics snapshot for settings / telemetry inspection of the automatic updater.
 */
data class BounzeUpdaterDiagnostics(
    val lastCheckedEpochMs: Long,
    val lastCheckedResult: String,
    val snoozedUntilEpochMs: Long,
    val skippedFingerprint: String?,
    val cachedEtag: String?,
    val cachedApkCount: Int,
    val cachedApkTotalBytes: Long,
    val canRequestInstalls: Boolean
)

/**
 * Structured semantic version representation supporting 3-4 numeric segments plus prerelease tags.
 */
data class BounzeSemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val revision: Int,
    val preReleaseChannel: String,
    val preReleaseNumber: Int,
    val buildMetadata: Long?
) : Comparable<BounzeSemanticVersion> {

    val isPreRelease: Boolean
        get() = preReleaseChannel.isNotEmpty()

    override fun compareTo(other: BounzeSemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        if (revision != other.revision) return revision.compareTo(other.revision)

        if (!isPreRelease && other.isPreRelease) return 1
        if (isPreRelease && !other.isPreRelease) return -1
        if (isPreRelease && other.isPreRelease) {
            val channelOrder = preReleaseRank(preReleaseChannel).compareTo(preReleaseRank(other.preReleaseChannel))
            if (channelOrder != 0) return channelOrder
            val lexOrder = preReleaseChannel.compareTo(other.preReleaseChannel, ignoreCase = true)
            if (lexOrder != 0) return lexOrder
            if (preReleaseNumber != other.preReleaseNumber) {
                return preReleaseNumber.compareTo(other.preReleaseNumber)
            }
        }
        return 0
    }

    fun toDisplayString(): String {
        val base = if (revision > 0) {
            "$major.$minor.$patch.$revision"
        } else {
            "$major.$minor.$patch"
        }
        return if (isPreRelease) {
            if (preReleaseNumber > 0) "$base-$preReleaseChannel.$preReleaseNumber" else "$base-$preReleaseChannel"
        } else {
            base
        }
    }

    companion object {
        private fun preReleaseRank(channel: String): Int {
            return when (channel.lowercase(Locale.US)) {
                "dev", "nightly", "snapshot", "canary" -> 1
                "alpha", "a" -> 2
                "beta", "b" -> 3
                "rc", "pre", "preview" -> 4
                "" -> 10
                else -> 5
            }
        }
    }
}

/**
 * Flagship Automatic GitHub Release Update Checker, Announcement Parser,
 * Streaming APK Downloader & 1-Tap Installer for BOUNZE!.
 *
 * Monitors `https://api.github.com/repos/minjeuuu/BOUNZE/releases/latest` (with graceful
 * fallback to `/releases?per_page=3`), evaluates semantic version bumps, embedded build code
 * increments, and freshly rebuilt APK asset timestamps against the installed build, parses
 * release notes into structured editorial sections, streams APKs with real-time throughput
 * telemetry and SHA-256 verification, validates ZIP/APK structure, and hands off seamlessly
 * to Android's native PackageInstaller via FileProvider.
 */
object BounzeReleaseAutoUpdaterEngine {

    private const val REPO_OWNER = "minjeuuu"
    private const val REPO_NAME = "BOUNZE"
    private const val GITHUB_API_BASE = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME"
    private const val LATEST_RELEASE_URL = "$GITHUB_API_BASE/releases/latest"
    private const val RECENT_RELEASES_URL = "$GITHUB_API_BASE/releases?per_page=3"
    private const val DEFAULT_RELEASE_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    private const val USER_AGENT = "BOUNZE-Android"
    private const val GITHUB_ACCEPT_HEADER = "application/vnd.github+json"
    private const val GITHUB_API_VERSION_HEADER = "2022-11-28"

    private const val PREFS_NAME = "bounze_release_auto_updater_prefs"
    private const val KEY_SKIPPED_FINGERPRINT = "skipped_update_fingerprint"
    private const val KEY_SNOOZE_UNTIL_MS = "snooze_until_epoch_ms"
    private const val KEY_LAST_CHECK_MS = "last_check_epoch_ms"
    private const val KEY_LAST_CHECK_MSG = "last_check_message"
    private const val KEY_LAST_ETAG = "last_release_etag"
    private const val KEY_LAST_RELEASE_JSON = "last_release_json_cache"
    private const val KEY_LAST_VERIFIED_APK_PATH = "last_verified_apk_path"
    private const val KEY_LAST_VERIFIED_APK_SHA256 = "last_verified_apk_sha256"
    private const val KEY_LAST_VERIFIED_FINGERPRINT = "last_verified_fingerprint"
    private const val KEY_MIN_AUTO_CHECK_INTERVAL_MS = "min_auto_check_interval_ms"

    private const val UPDATES_CACHE_DIR = "updates"
    private const val DOWNLOAD_BUFFER_BYTES = 16 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 65L
    private const val ASSET_NEWER_THRESHOLD_MS = 20L * 60L * 1000L
    private const val MIN_VALID_APK_SIZE_BYTES = 128L * 1024L
    private const val MAX_JSON_RESPONSE_BYTES = 2 * 1024 * 1024
    private const val MAX_SHA_SIDECAR_BYTES = 64 * 1024
    private const val DEFAULT_SNOOZE_HOURS = 12
    private const val MAX_DOWNLOAD_RETRIES = 2
    private const val REQUIRED_FREE_STORAGE_MARGIN_BYTES = 24L * 1024L * 1024L

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val apiHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(35, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val downloadHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _availableUpdate = MutableStateFlow<BounzeUpdateReleasePayload?>(null)
    val availableUpdate: StateFlow<BounzeUpdateReleasePayload?> = _availableUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _downloadState = MutableStateFlow<BounzeUpdateDownloadState>(BounzeUpdateDownloadState.Idle)
    val downloadState: StateFlow<BounzeUpdateDownloadState> = _downloadState.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _lastCheckMessage = MutableStateFlow("")
    val lastCheckMessage: StateFlow<String> = _lastCheckMessage.asStateFlow()

    private val _requiresInstallPermissionPrompt = MutableStateFlow(false)
    val requiresInstallPermissionPrompt: StateFlow<Boolean> = _requiresInstallPermissionPrompt.asStateFlow()

    private val _selectedAssetOverride = MutableStateFlow<BounzeReleaseAssetInfo?>(null)
    val selectedAssetOverride: StateFlow<BounzeReleaseAssetInfo?> = _selectedAssetOverride.asStateFlow()

    private val activeDownloadCall = AtomicReference<Call?>(null)
    private val activeDownloadJob = AtomicReference<Job?>(null)
    private val downloadCancelledFlag = AtomicBoolean(false)
    private val checkInProgressGuard = AtomicBoolean(false)

    // =========================================================================
    // PUBLIC API: UPDATE CHECKING
    // =========================================================================

    /**
     * Returns true when enough time has passed since the last background check to poll GitHub again.
     */
    fun shouldRunBackgroundAutoCheck(
        context: Context,
        defaultIntervalMinutes: Long = 90L
    ): Boolean {
        val prefs = getPrefs(context.applicationContext)
        val lastCheckMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        if (lastCheckMs <= 0L) return true
        val configuredIntervalMs = prefs.getLong(
            KEY_MIN_AUTO_CHECK_INTERVAL_MS,
            defaultIntervalMinutes.coerceAtLeast(15L) * 60_000L
        )
        return (System.currentTimeMillis() - lastCheckMs) >= configuredIntervalMs
    }

    /**
     * Configures minimum cooldown between automatic background update checks.
     */
    fun setAutoCheckIntervalMinutes(context: Context, minutes: Long) {
        val clampedMs = minutes.coerceIn(15L, 24L * 60L) * 60_000L
        getPrefs(context.applicationContext)
            .edit()
            .putLong(KEY_MIN_AUTO_CHECK_INTERVAL_MS, clampedMs)
            .apply()
    }

    /**
     * Fire-and-forget convenience launcher for automatic startup checks.
     */
    fun checkForUpdateAsync(
        context: Context,
        forceShowEvenIfSkipped: Boolean = false
    ): Job {
        val appContext = context.applicationContext
        return engineScope.launch {
            checkForUpdate(appContext, forceShowEvenIfSkipped = forceShowEvenIfSkipped)
        }
    }

    /**
     * Queries GitHub Releases for the latest BOUNZE! build and compares version, build code,
     * and APK asset rebuild timestamp against the installed package.
     *
     * Respects snooze and skip preferences when [forceShowEvenIfSkipped] is `false`.
     * Immediately sets [showUpdateDialog] to `true` when an actionable unskipped update is found.
     */
    suspend fun checkForUpdate(
        context: Context,
        forceShowEvenIfSkipped: Boolean = false
    ): BounzeUpdateReleasePayload? = withContext(Dispatchers.IO) {
        if (!checkInProgressGuard.compareAndSet(false, true)) {
            return@withContext _availableUpdate.value
        }

        val appContext = context.applicationContext
        val prefs = getPrefs(appContext)
        _isChecking.value = true
        _lastCheckMessage.value = "Checking GitHub Releases..."

        try {
            val runtime = getInstalledAppSnapshot(appContext)
            val fetchOutcome = fetchLatestReleaseJson(prefs, allowConditionalCache = !forceShowEvenIfSkipped)

            if (fetchOutcome.releaseJson == null) {
                val message = fetchOutcome.errorMessage ?: "Unable to reach GitHub Releases"
                updateLastCheckRecord(prefs, message)
                return@withContext _availableUpdate.value
            }

            val payload = evaluateReleasePayload(
                releaseJson = fetchOutcome.releaseJson,
                runtime = runtime
            )

            if (payload == null) {
                val message = "Release metadata contained no usable details"
                updateLastCheckRecord(prefs, message)
                return@withContext null
            }

            _availableUpdate.value = payload
            restoreReadyApkIfStillValid(appContext, prefs, payload)

            val hasActionableUpdate = payload.isNewerVersion || payload.isNewerAssetBuild
            val skippedFingerprint = prefs.getString(KEY_SKIPPED_FINGERPRINT, null)
            val snoozedUntilMs = prefs.getLong(KEY_SNOOZE_UNTIL_MS, 0L)
            val nowMs = System.currentTimeMillis()

            val isSkipped = !forceShowEvenIfSkipped &&
                !skippedFingerprint.isNullOrBlank() &&
                skippedFingerprint == payload.updateFingerprint
            val isSnoozed = !forceShowEvenIfSkipped && snoozedUntilMs > nowMs

            if (hasActionableUpdate) {
                val statusSummary = buildUpdateSummaryMessage(payload)
                updateLastCheckRecord(prefs, statusSummary)
                if (forceShowEvenIfSkipped || (!isSkipped && !isSnoozed)) {
                    _showUpdateDialog.value = true
                }
            } else {
                val remoteBuild = extractBuildNumberFromPayload(payload)
                val upToDateMessage = if (remoteBuild != null) {
                    "Up to date · v${runtime.versionName} (b${runtime.versionCode}) · latest b$remoteBuild"
                } else {
                    "Up to date · v${runtime.versionName} (b${runtime.versionCode})"
                }
                updateLastCheckRecord(prefs, upToDateMessage)
                if (forceShowEvenIfSkipped) {
                    _showUpdateDialog.value = false
                }
            }

            payload
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val message = "Update check failed: ${sanitizeNetworkError(e)}"
            updateLastCheckRecord(prefs, message)
            _availableUpdate.value
        } finally {
            _isChecking.value = false
            checkInProgressGuard.set(false)
        }
    }

    /**
     * Re-opens the update modal if a valid update payload is already loaded in memory.
     */
    fun reopenUpdateDialogIfAvailable(): Boolean {
        val payload = _availableUpdate.value ?: return false
        if (payload.isNewerVersion || payload.isNewerAssetBuild) {
            _showUpdateDialog.value = true
            return true
        }
        return false
    }

    /**
     * Closes the update dialog and snoozes automatic popups for [snoozeHours] hours.
     */
    fun dismissUpdateNotice(context: Context, snoozeHours: Int = DEFAULT_SNOOZE_HOURS) {
        val safeHours = snoozeHours.coerceIn(1, 168)
        val snoozeUntil = System.currentTimeMillis() + safeHours * 60L * 60L * 1000L
        getPrefs(context.applicationContext)
            .edit()
            .putLong(KEY_SNOOZE_UNTIL_MS, snoozeUntil)
            .apply()
        _showUpdateDialog.value = false
    }

    /**
     * Permanently skips automatic popups for the specific [fingerprint] until a newer build
     * or asset timestamp is published.
     */
    fun skipThisUpdate(context: Context, fingerprint: String) {
        if (fingerprint.isNotBlank()) {
            getPrefs(context.applicationContext)
                .edit()
                .putString(KEY_SKIPPED_FINGERPRINT, fingerprint)
                .remove(KEY_SNOOZE_UNTIL_MS)
                .apply()
        }
        _showUpdateDialog.value = false
    }

    /**
     * Clears any saved skip fingerprint and snooze window (useful from Settings).
     */
    fun clearSkippedAndSnooze(context: Context) {
        getPrefs(context.applicationContext)
            .edit()
            .remove(KEY_SKIPPED_FINGERPRINT)
            .remove(KEY_SNOOZE_UNTIL_MS)
            .apply()
    }

    /**
     * Cancels any active APK download immediately and returns download state to Idle.
     */
    fun cancelDownload() {
        downloadCancelledFlag.set(true)
        activeDownloadCall.getAndSet(null)?.cancel()
        activeDownloadJob.getAndSet(null)?.cancel()
        if (_downloadState.value is BounzeUpdateDownloadState.Connecting ||
            _downloadState.value is BounzeUpdateDownloadState.Downloading ||
            _downloadState.value is BounzeUpdateDownloadState.Verifying
        ) {
            _downloadState.value = BounzeUpdateDownloadState.Idle
        }
    }

    /**
     * Resets an error or finished state back to Idle without dismissing the dialog.
     */
    fun resetDownloadState() {
        cancelDownload()
        _requiresInstallPermissionPrompt.value = false
        _downloadState.value = BounzeUpdateDownloadState.Idle
    }

    /**
     * Tracks user-selected APK variant for download and display continuity.
     */
    fun selectAssetVariant(asset: BounzeReleaseAssetInfo?) {
        _selectedAssetOverride.value = asset
    }

    // =========================================================================
    // PUBLIC API: STREAMING DOWNLOADER, VERIFICATION & 1-TAP INSTALLER
    // =========================================================================

    /**
     * Streams the selected (or recommended) APK into `cacheDir/updates/`, computes live
     * SHA-256 and smoothed MB/s telemetry, verifies ZIP/APK structure and optional `.sha256`
     * sidecar digest, transitions to [BounzeUpdateDownloadState.ReadyToInstall], and launches
     * Android's package installer automatically.
     */
    suspend fun startDownloadAndInstall(
        context: Context,
        payload: BounzeUpdateReleasePayload,
        chosenAsset: BounzeReleaseAssetInfo? = null
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val targetAsset = chosenAsset ?: _selectedAssetOverride.value ?: payload.selectedApk
        if (targetAsset == null || targetAsset.downloadUrl.isBlank()) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "No compatible APK file was attached to ${payload.tagName}."
            )
            return@withContext
        }

        // Cancel any prior in-flight download cleanly before starting a new transfer
        downloadCancelledFlag.set(false)
        activeDownloadCall.getAndSet(null)?.cancel()
        _requiresInstallPermissionPrompt.value = false

        val updatesDir = ensureUpdatesDirectory(appContext)
        if (updatesDir == null) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "Unable to create cache directory for update package."
            )
            return@withContext
        }

        val safeFileName = buildSafeApkFileName(payload, targetAsset)
        val finalApkFile = File(updatesDir, safeFileName)
        val partApkFile = File(updatesDir, "$safeFileName.part")

        // Check if an already verified APK for this exact asset & payload is cached locally
        val cachedValidSha = checkExistingVerifiedApk(
            prefs = getPrefs(appContext),
            candidateFile = finalApkFile,
            expectedSizeBytes = targetAsset.sizeBytes,
            expectedFingerprint = "${payload.updateFingerprint}|${targetAsset.name}"
        )
        if (cachedValidSha != null) {
            _downloadState.value = BounzeUpdateDownloadState.ReadyToInstall(
                apkFile = finalApkFile,
                sha256Hex = cachedValidSha
            )
            withContext(Dispatchers.Main) {
                launchApkInstaller(appContext, finalApkFile)
            }
            return@withContext
        }

        // Prune stale APK files from older update runs before checking free space
        pruneOldUpdateCaches(appContext, keepFileName = safeFileName)

        // Ensure device has enough free storage in cache partition
        val requiredBytes = max(targetAsset.sizeBytes, MIN_VALID_APK_SIZE_BYTES) + REQUIRED_FREE_STORAGE_MARGIN_BYTES
        val availableBytes = queryAvailableBytes(updatesDir)
        if (availableBytes in 1 until requiredBytes) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "Not enough free storage (${formatBytes(availableBytes)} free, need ${formatBytes(requiredBytes)})."
            )
            return@withContext
        }

        _downloadState.value = BounzeUpdateDownloadState.Connecting

        var lastFailureMessage = "Download failed"
        var downloadSucceeded = false
        var computedSha256Hex = ""

        for (attempt in 0..MAX_DOWNLOAD_RETRIES) {
            if (downloadCancelledFlag.get()) {
                safeDeleteFile(partApkFile)
                _downloadState.value = BounzeUpdateDownloadState.Idle
                return@withContext
            }

            if (attempt > 0) {
                _downloadState.value = BounzeUpdateDownloadState.Connecting
                delay(attempt * 900L)
            }

            try {
                computedSha256Hex = streamAssetToPartFile(
                    asset = targetAsset,
                    partFile = partApkFile
                )
                downloadSucceeded = true
                break
            } catch (ce: CancellationException) {
                safeDeleteFile(partApkFile)
                _downloadState.value = BounzeUpdateDownloadState.Idle
                throw ce
            } catch (cancelled: DownloadCancelledByUserException) {
                safeDeleteFile(partApkFile)
                _downloadState.value = BounzeUpdateDownloadState.Idle
                return@withContext
            } catch (ioe: Exception) {
                safeDeleteFile(partApkFile)
                lastFailureMessage = sanitizeNetworkError(ioe)
                if (attempt >= MAX_DOWNLOAD_RETRIES || !isRetryableNetworkError(ioe)) {
                    break
                }
            }
        }

        if (!downloadSucceeded) {
            safeDeleteFile(partApkFile)
            _downloadState.value = BounzeUpdateDownloadState.Error(lastFailureMessage)
            return@withContext
        }

        // Verification stage: ZIP header + Android APK structural validation + optional SHA-256 sidecar
        _downloadState.value = BounzeUpdateDownloadState.Verifying(computedSha256Hex)

        val structureError = validateDownloadedApkIntegrity(
            context = appContext,
            apkFile = partApkFile,
            expectedMinBytes = MIN_VALID_APK_SIZE_BYTES
        )
        if (structureError != null) {
            safeDeleteFile(partApkFile)
            _downloadState.value = BounzeUpdateDownloadState.Error(structureError)
            return@withContext
        }

        // Optional remote SHA-256 sidecar verification
        if (!payload.sha256AssetUrl.isNullOrBlank()) {
            val expectedRemoteSha = fetchExpectedSha256FromSidecar(
                sha256Url = payload.sha256AssetUrl,
                targetAssetName = targetAsset.name
            )
            if (!expectedRemoteSha.isNullOrBlank() &&
                !expectedRemoteSha.equals(computedSha256Hex, ignoreCase = true)
            ) {
                safeDeleteFile(partApkFile)
                _downloadState.value = BounzeUpdateDownloadState.Error(
                    "SHA-256 checksum mismatch! Expected ${expectedRemoteSha.take(12)}..., got ${computedSha256Hex.take(12)}...."
                )
                return@withContext
            }
        }

        // Atomically promote verified `.part` file into final `.apk`
        if (finalApkFile.exists()) {
            safeDeleteFile(finalApkFile)
        }
        val promoted = partApkFile.renameTo(finalApkFile) || copyAndDeleteFallback(partApkFile, finalApkFile)
        if (!promoted || !finalApkFile.exists()) {
            safeDeleteFile(partApkFile)
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "Could not finalize verified APK in local cache."
            )
            return@withContext
        }

        // Persist verified cache coordinates so tapping Install again is instant
        getPrefs(appContext)
            .edit()
            .putString(KEY_LAST_VERIFIED_APK_PATH, finalApkFile.absolutePath)
            .putString(KEY_LAST_VERIFIED_APK_SHA256, computedSha256Hex)
            .putString(KEY_LAST_VERIFIED_FINGERPRINT, "${payload.updateFingerprint}|${targetAsset.name}")
            .apply()

        _downloadState.value = BounzeUpdateDownloadState.ReadyToInstall(
            apkFile = finalApkFile,
            sha256Hex = computedSha256Hex
        )

        withContext(Dispatchers.Main) {
            launchApkInstaller(appContext, finalApkFile)
        }
    }

    /**
     * Launches Android's native PackageInstaller for [apkFile] via FileProvider.
     *
     * On API 26+, verifies [PackageManager.canRequestPackageInstalls]; if not yet granted,
     * opens the system "Install unknown apps" screen for BOUNZE! and returns `false` so the UI
     * can display a clear prompt to tap Install again once enabled.
     */
    /**
     * Computes the SHA-256 hex digest of the primary signing certificate for either the
     * currently installed BOUNZE! package or an un-installed APK archive on disk.
     */
    private fun extractSigningCertSha256(context: Context, apkFile: File?): String? {
        return try {
            val pm = context.packageManager
            val pkgInfo: PackageInfo? = if (apkFile == null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(
                        apkFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
                }
            }
            val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pkgInfo?.signingInfo
                val sigs = if (info?.hasMultipleSigners() == true) info.apkContentsSigners else info?.signingCertificateHistory
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo?.signatures?.firstOrNull()?.toByteArray()
            }
            sigBytes?.let { bytes ->
                MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Checks whether [apkFile] is signed with the same certificate as the installed BOUNZE! app.
     * Returns true when both match or when verification cannot be determined; false on a proven mismatch.
     */
    fun isSigningCertificateCompatible(context: Context, apkFile: File): Boolean {
        val installedCert = extractSigningCertSha256(context, null) ?: return true
        val archiveCert = extractSigningCertSha256(context, apkFile) ?: return true
        return installedCert.equals(archiveCert, ignoreCase = true)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() < MIN_VALID_APK_SIZE_BYTES) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "Downloaded APK file is missing or incomplete. Please download again."
            )
            return false
        }

        if (!canInstallPackages(context)) {
            _requiresInstallPermissionPrompt.value = true
            openUnknownSourcesSettings(context)
            return false
        }

        if (!isSigningCertificateCompatible(context, apkFile)) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "This release uses BOUNZE!'s permanent release signing key. Uninstall your previous build once and install the downloaded APK — all future updates will install in 1 tap."
            )
            return false
        }

        _requiresInstallPermissionPrompt.value = false

        return try {
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("BOUNZE Update", contentUri)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, false)
            }
            context.startActivity(installIntent)
            true
        } catch (e: Exception) {
            _downloadState.value = BounzeUpdateDownloadState.Error(
                "Could not launch Android installer: ${e.message ?: "FileProvider error"}"
            )
            false
        }
    }

    /**
     * Returns true if Android permits BOUNZE! to request package installations.
     */
    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                context.packageManager.canRequestPackageInstalls()
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    /**
     * Opens the system "Install unknown apps" settings page directly scoped to BOUNZE!.
     */
    fun openUnknownSourcesSettings(context: Context): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Opens the GitHub Release page in the system browser.
     */
    fun openReleaseWebPage(context: Context, htmlUrl: String? = null): Boolean {
        val targetUrl = htmlUrl?.takeIf { it.startsWith("http") }
            ?: _availableUpdate.value?.htmlUrl
            ?: DEFAULT_RELEASE_WEB_URL
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    // =========================================================================
    // PUBLIC API: RUNTIME SNAPSHOT, PARSERS & UTILITIES
    // =========================================================================

    /**
     * Reads installed package metadata and device form-factor / ABI profile across API 24–36.
     */
    fun getInstalledAppSnapshot(context: Context): BounzeInstalledRuntimeSnapshot {
        val pm = context.packageManager
        val pkgName = context.packageName
        val pkgInfo = queryPackageInfoCompat(pm, pkgName)

        val versionName = pkgInfo?.versionName?.trim().orEmpty().ifBlank { "1.0.0" }
        val versionCode = extractLongVersionCodeCompat(pkgInfo)
        val firstInstallMs = pkgInfo?.firstInstallTime ?: 0L
        val lastUpdateMs = pkgInfo?.lastUpdateTime ?: firstInstallMs
        val isTv = detectAndroidTelevisionDevice(context)
        val abis = Build.SUPPORTED_ABIS?.filter { it.isNotBlank() }?.toList().orEmpty()
        val primaryAbi = abis.firstOrNull() ?: "universal"

        return BounzeInstalledRuntimeSnapshot(
            packageName = pkgName,
            versionName = versionName,
            versionCode = versionCode,
            firstInstallTimeMs = firstInstallMs,
            lastUpdateTimeMs = lastUpdateMs,
            isTelevisionDevice = isTv,
            supportedAbis = abis,
            primaryAbi = primaryAbi,
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    /**
     * Collects diagnostic status for display inside Settings or support tools.
     */
    fun getDiagnostics(context: Context): BounzeUpdaterDiagnostics {
        val appContext = context.applicationContext
        val prefs = getPrefs(appContext)
        val updatesDir = File(appContext.cacheDir, UPDATES_CACHE_DIR)
        val apkFiles = updatesDir.listFiles()?.filter { it.isFile } ?: emptyList()
        val totalBytes = apkFiles.sumOf { it.length() }

        return BounzeUpdaterDiagnostics(
            lastCheckedEpochMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L),
            lastCheckedResult = prefs.getString(KEY_LAST_CHECK_MSG, "Never checked") ?: "Never checked",
            snoozedUntilEpochMs = prefs.getLong(KEY_SNOOZE_UNTIL_MS, 0L),
            skippedFingerprint = prefs.getString(KEY_SKIPPED_FINGERPRINT, null),
            cachedEtag = prefs.getString(KEY_LAST_ETAG, null),
            cachedApkCount = apkFiles.size,
            cachedApkTotalBytes = totalBytes,
            canRequestInstalls = canInstallPackages(appContext)
        )
    }

    /**
     * Deletes old cached APK and `.part` files inside `cacheDir/updates/`, preserving [keepFileName].
     */
    fun pruneOldUpdateCaches(context: Context, keepFileName: String? = null): Int {
        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_CACHE_DIR)
        if (!updatesDir.exists() || !updatesDir.isDirectory) return 0
        var removedCount = 0
        val children = updatesDir.listFiles() ?: return 0
        for (child in children) {
            if (!child.isFile) continue
            if (keepFileName != null && child.name == keepFileName) continue
            if (child.delete()) {
                removedCount++
            }
        }
        return removedCount
    }

    /**
     * Parses GitHub Release Markdown into clean, structured [BounzeParsedAnnouncementSection] blocks
     * with stripped inline Markdown syntax and automatic category badges (`NEW`, `FIXED`, `AUDIO`,
     * `UI`, `CLOUD`, `TV`, `PERF`, `SECURITY`, `UPDATE`).
     */
    fun parseAnnouncementMarkdown(markdown: String): List<BounzeParsedAnnouncementSection> {
        val normalized = markdown
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()

        if (normalized.isBlank()) {
            return listOf(
                BounzeParsedAnnouncementSection(
                    heading = "Release Highlights",
                    bullets = listOf("Fresh BOUNZE! build is ready with quality and stability improvements."),
                    badge = "UPDATE"
                )
            )
        }

        val sections = mutableListOf<BounzeParsedAnnouncementSection>()
        var currentHeading = "Release Highlights"
        var currentBullets = mutableListOf<String>()
        var inCodeFence = false
        val codeFenceLines = mutableListOf<String>()

        fun flushCurrentSection() {
            val cleaned = currentBullets
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            if (cleaned.isNotEmpty()) {
                sections.add(
                    BounzeParsedAnnouncementSection(
                        heading = cleanHeadingText(currentHeading),
                        bullets = cleaned,
                        badge = classifySectionBadge(currentHeading, cleaned)
                    )
                )
            }
            currentBullets = mutableListOf()
        }

        val lines = normalized.lines()
        var idx = 0
        while (idx < lines.size) {
            val rawLine = lines[idx]
            val trimmed = rawLine.trim()
            idx++

            // Handle fenced code blocks gracefully (e.g., SHA-256 blocks or install snippets)
            if (trimmed.startsWith("```")) {
                if (!inCodeFence) {
                    inCodeFence = true
                    codeFenceLines.clear()
                } else {
                    inCodeFence = false
                    if (codeFenceLines.isNotEmpty() && codeFenceLines.size <= 4) {
                        val compactSnippet = codeFenceLines.joinToString(" · ") { it.trim() }
                        if (compactSnippet.isNotBlank() && !isNoiseMetadataLine(compactSnippet)) {
                            currentBullets.add(compactSnippet)
                        }
                    }
                    codeFenceLines.clear()
                }
                continue
            }

            if (inCodeFence) {
                if (trimmed.isNotBlank()) {
                    codeFenceLines.add(trimmed)
                }
                continue
            }

            // Skip blank lines, horizontal rules, HTML comments, or markdown table dividers
            if (trimmed.isBlank() ||
                isHorizontalRule(trimmed) ||
                isHtmlComment(trimmed) ||
                isMarkdownTableDivider(trimmed)
            ) {
                continue
            }

            // Detect Markdown ATX headings (# / ## / ### / ####)
            val atxMatch = ATX_HEADING_REGEX.find(trimmed)
            if (atxMatch != null) {
                val headingCandidate = cleanHeadingText(atxMatch.groupValues[1])
                if (headingCandidate.isNotBlank() && !isBoilerplateHeading(headingCandidate)) {
                    flushCurrentSection()
                    currentHeading = headingCandidate
                }
                continue
            }

            // Detect Setext-style underlined headings
            if (idx < lines.size && isSetextUnderline(lines[idx].trim()) && trimmed.length <= 90) {
                val headingCandidate = cleanHeadingText(trimmed)
                idx++ // consume underline
                if (headingCandidate.isNotBlank() && !isBoilerplateHeading(headingCandidate)) {
                    flushCurrentSection()
                    currentHeading = headingCandidate
                }
                continue
            }

            // Detect bold-only standalone section headers like **Audio Engine Upgrades**
            val boldHeaderMatch = STANDALONE_BOLD_HEADER_REGEX.find(trimmed)
            if (boldHeaderMatch != null && trimmed.length <= 72 && !trimmed.contains(": ")) {
                val headingCandidate = cleanHeadingText(boldHeaderMatch.groupValues[1])
                if (headingCandidate.isNotBlank() && !isBoilerplateHeading(headingCandidate)) {
                    flushCurrentSection()
                    currentHeading = headingCandidate
                    continue
                }
            }

            // Skip GitHub auto-generated "Full Changelog: https://..." noise lines
            if (isFullChangelogFooter(trimmed)) {
                continue
            }

            // Parse markdown bullet items (-, *, +, •, numbered 1.)
            val bulletMatch = BULLET_LINE_REGEX.find(rawLine)
            if (bulletMatch != null) {
                val stripped = stripInlineMarkdown(bulletMatch.groupValues[1])
                if (stripped.isNotBlank() && !isNoiseMetadataLine(stripped)) {
                    currentBullets.add(stripped)
                }
                continue
            }

            // Parse markdown table rows into clean key: value bullets
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                val cells = trimmed
                    .trim('|')
                    .split('|')
                    .map { stripInlineMarkdown(it.trim()) }
                    .filter { it.isNotBlank() }
                if (cells.size >= 2 && !isTableHeaderRow(cells)) {
                    val rowText = "${cells[0]}: ${cells.drop(1).joinToString(" · ")}"
                    if (!isNoiseMetadataLine(rowText)) {
                        currentBullets.add(rowText)
                    }
                }
                continue
            }

            // Parse blockquotes (> highlight)
            if (trimmed.startsWith(">")) {
                val quoteText = stripInlineMarkdown(trimmed.removePrefix(">").trim())
                if (quoteText.isNotBlank() && !isNoiseMetadataLine(quoteText)) {
                    currentBullets.add(quoteText)
                }
                continue
            }

            // Regular paragraph text (append as concise bullet or merge continuation)
            val paragraphText = stripInlineMarkdown(trimmed)
            if (paragraphText.isNotBlank() && !isNoiseMetadataLine(paragraphText)) {
                val isContinuation = rawLine.startsWith("  ") && currentBullets.isNotEmpty()
                if (isContinuation) {
                    val lastIdx = currentBullets.lastIndex
                    currentBullets[lastIdx] = "${currentBullets[lastIdx]} $paragraphText"
                } else {
                    currentBullets.add(paragraphText)
                }
            }
        }

        flushCurrentSection()

        if (sections.isEmpty()) {
            val fallbackSummary = stripInlineMarkdown(normalized).take(260)
            return listOf(
                BounzeParsedAnnouncementSection(
                    heading = "Release Notes",
                    bullets = listOf(fallbackSummary.ifBlank { "New BOUNZE! release available." }),
                    badge = "UPDATE"
                )
            )
        }

        return mergeTinyDuplicateSections(sections)
    }

    /**
     * Parses semantic version strings such as `v1.3.0`, `1.3.1-beta.2`, `v2.0.0+420`, or `release-1.4.2`.
     */
    fun parseSemanticVersion(raw: String): BounzeSemanticVersion? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        val match = SEMVER_EXTRACT_REGEX.find(trimmed) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        val revision = match.groupValues[4].toIntOrNull() ?: 0
        val preReleaseRaw = match.groupValues[5].trim()
        val buildRaw = match.groupValues[6].trim()

        var channel = ""
        var preNum = 0
        if (preReleaseRaw.isNotEmpty()) {
            val preMatch = PRERELEASE_PARTS_REGEX.find(preReleaseRaw)
            if (preMatch != null) {
                channel = preMatch.groupValues[1].lowercase(Locale.US)
                preNum = preMatch.groupValues[2].toIntOrNull() ?: 0
            } else {
                channel = preReleaseRaw.lowercase(Locale.US)
            }
        }

        val buildMeta = buildRaw.filter { it.isDigit() }.toLongOrNull()

        return BounzeSemanticVersion(
            major = major,
            minor = minor,
            patch = patch,
            revision = revision,
            preReleaseChannel = channel,
            preReleaseNumber = preNum,
            buildMetadata = buildMeta
        )
    }

    /**
     * Compares two version strings (`remote` vs `installed`).
     * Returns positive if [remoteVersion] is newer than [installedVersion], negative if older, 0 if equal.
     */
    fun compareSemanticVersions(remoteVersion: String, installedVersion: String): Int {
        val remoteSem = parseSemanticVersion(remoteVersion)
        val installedSem = parseSemanticVersion(installedVersion)
        if (remoteSem != null && installedSem != null) {
            return remoteSem.compareTo(installedSem)
        }
        return normalizeVersionString(remoteVersion).compareTo(normalizeVersionString(installedVersion))
    }

    /**
     * Extracts an explicit Android build number / versionCode from release text such as:
     * `b419`, `(b419)`, `build 419`, `build #419`, `versionCode 419`, `version_code: 419`, or `+419`.
     */
    fun extractBuildNumberFromText(vararg sources: String): Long? {
        var highestFound: Long? = null
        for (source in sources) {
            if (source.isBlank()) continue
            for (pattern in BUILD_NUMBER_PATTERNS) {
                val matches = pattern.findAll(source)
                for (match in matches) {
                    val value = match.groupValues.getOrNull(1)?.toLongOrNull() ?: continue
                    if (value in 1L..999_999_999L) {
                        if (highestFound == null || value > highestFound) {
                            highestFound = value
                        }
                    }
                }
            }
        }
        return highestFound
    }

    /**
     * Extracts build number from any field inside a [BounzeUpdateReleasePayload].
     */
    fun extractBuildNumberFromPayload(payload: BounzeUpdateReleasePayload): Long? {
        return extractBuildNumberFromText(
            payload.releaseTitle,
            payload.tagName,
            payload.selectedApk?.name.orEmpty(),
            payload.rawBodyMarkdown
        )
    }

    /**
     * Parses ISO-8601 UTC timestamps (`2026-12-29T14:35:02Z` or with millis/offset) safely on API 24+.
     */
    fun parseIso8601ToEpochMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val clean = iso.trim()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed: Date? = sdf.parse(clean)
                if (parsed != null) return parsed.time
            } catch (_: ParseException) {
                // try next pattern
            } catch (_: IllegalArgumentException) {
                // XXX may not be supported on older Android runtimes; ignore and fallback
            }
        }
        // Fallback for numeric offset without colon or stripped fractional seconds
        val stripped = clean.replace(Regex("\\.\\d+"), "").replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(stripped)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Formats byte size into crisp human-readable units (e.g. `42.8 MB`, `940 KB`).
     */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    /**
     * Formats transfer throughput into clean telemetry notation (e.g. `6.4 MB/s`, `780 KB/s`).
     */
    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "--"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytesPerSec >= mb -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / mb)
            bytesPerSec >= kb -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / kb)
            else -> "$bytesPerSec B/s"
        }
    }

    /**
     * Estimates remaining download time in seconds from current byte counts and smoothed speed.
     */
    fun estimateRemainingSeconds(
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long
    ): Long {
        if (totalBytes <= 0L || speedBytesPerSec <= 0L) return -1L
        val remaining = (totalBytes - downloadedBytes).coerceAtLeast(0L)
        if (remaining == 0L) return 0L
        return ((remaining + speedBytesPerSec - 1L) / speedBytesPerSec).coerceAtLeast(1L)
    }

    /**
     * Formats an ETA in seconds into compact telemetry text (`~4s left`, `~1m 18s left`).
     */
    fun formatEta(seconds: Long): String {
        if (seconds < 0L) return "Estimating..."
        if (seconds == 0L) return "Finishing..."
        val mins = seconds / 60L
        val secs = seconds % 60L
        return when {
            mins <= 0L -> "~${secs}s left"
            mins < 60L -> "~${mins}m ${secs}s left"
            else -> "~${mins / 60L}h ${mins % 60L}m left"
        }
    }

    /**
     * Formats an ISO-8601 release timestamp into a concise date string (e.g., `Dec 29, 2026`).
     */
    fun formatReleaseDateShort(iso: String?): String {
        val epochMs = parseIso8601ToEpochMs(iso)
        if (epochMs <= 0L) return "Latest"
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return sdf.format(Date(epochMs))
    }

    /**
     * Formats an ISO-8601 release timestamp into a relative human label (e.g., `2h ago`, `3d ago`).
     */
    fun formatRelativeReleaseDate(iso: String?): String {
        val epochMs = parseIso8601ToEpochMs(iso)
        if (epochMs <= 0L) return "Just released"
        val diffMs = max(0L, System.currentTimeMillis() - epochMs)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> formatReleaseDateShort(iso)
        }
    }

    /**
     * Computes SHA-256 hex digest of any local file.
     */
    fun computeFileSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return bytesToHexLower(digest.digest())
    }

    // =========================================================================
    // INTERNAL: GITHUB RELEASE FETCHING & EVALUATION
    // =========================================================================

    private data class ReleaseFetchOutcome(
        val releaseJson: JSONObject?,
        val fromCache: Boolean,
        val errorMessage: String?
    )

    private fun fetchLatestReleaseJson(
        prefs: SharedPreferences,
        allowConditionalCache: Boolean
    ): ReleaseFetchOutcome {
        val cachedEtag = if (allowConditionalCache) prefs.getString(KEY_LAST_ETAG, null) else null
        val cachedJsonText = prefs.getString(KEY_LAST_RELEASE_JSON, null)

        // Primary attempt: /releases/latest
        val latestAttempt = executeReleaseEndpointRequest(
            url = LATEST_RELEASE_URL,
            ifNoneMatch = cachedEtag
        )

        when (latestAttempt.statusCode) {
            200 -> {
                val parsed = parseJsonObjectSafely(latestAttempt.bodyText)
                if (parsed != null) {
                    saveReleaseCache(prefs, latestAttempt.etag, latestAttempt.bodyText)
                    return ReleaseFetchOutcome(parsed, fromCache = false, errorMessage = null)
                }
            }

            304 -> {
                val cachedObj = parseJsonObjectSafely(cachedJsonText)
                if (cachedObj != null) {
                    return ReleaseFetchOutcome(cachedObj, fromCache = true, errorMessage = null)
                }
                // Cache missing despite 304: re-fetch unconditionally
                val fresh = executeReleaseEndpointRequest(url = LATEST_RELEASE_URL, ifNoneMatch = null)
                if (fresh.statusCode == 200) {
                    val parsed = parseJsonObjectSafely(fresh.bodyText)
                    if (parsed != null) {
                        saveReleaseCache(prefs, fresh.etag, fresh.bodyText)
                        return ReleaseFetchOutcome(parsed, fromCache = false, errorMessage = null)
                    }
                }
            }
        }

        // Fallback attempt: /releases?per_page=3 (handles prerelease-only repos or transient /latest 404)
        val listAttempt = executeReleaseEndpointRequest(
            url = RECENT_RELEASES_URL,
            ifNoneMatch = null
        )

        if (listAttempt.statusCode == 200 && !listAttempt.bodyText.isNullOrBlank()) {
            val selectedFromList = selectBestReleaseFromArray(listAttempt.bodyText)
            if (selectedFromList != null) {
                saveReleaseCache(prefs, listAttempt.etag, selectedFromList.toString())
                return ReleaseFetchOutcome(selectedFromList, fromCache = false, errorMessage = null)
            }
        }

        // Last-resort offline resilience: return cached release if rate-limited (403/429) or transient error
        val errorSummary = buildHttpErrorMessage(latestAttempt, listAttempt)
        val fallbackCached = parseJsonObjectSafely(cachedJsonText)
        if (fallbackCached != null && (latestAttempt.statusCode == 403 || latestAttempt.statusCode == 429)) {
            return ReleaseFetchOutcome(fallbackCached, fromCache = true, errorMessage = errorSummary)
        }

        return ReleaseFetchOutcome(
            releaseJson = null,
            fromCache = false,
            errorMessage = errorSummary
        )
    }

    private data class EndpointResponse(
        val statusCode: Int,
        val bodyText: String?,
        val etag: String?,
        val rateLimitRemaining: Int?,
        val exception: Exception?
    )

    private fun executeReleaseEndpointRequest(
        url: String,
        ifNoneMatch: String?
    ): EndpointResponse {
        val requestBuilder = Request.Builder()
            .url(url)
            .header("Accept", GITHUB_ACCEPT_HEADER)
            .header("User-Agent", USER_AGENT)
            .header("X-GitHub-Api-Version", GITHUB_API_VERSION_HEADER)
            .get()

        if (!ifNoneMatch.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", ifNoneMatch)
        }

        return try {
            apiHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                val etag = response.header("ETag")
                val rateRemaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
                val body = if (response.code == 304) {
                    null
                } else {
                    readBoundedBodyString(response, MAX_JSON_RESPONSE_BYTES)
                }
                EndpointResponse(
                    statusCode = response.code,
                    bodyText = body,
                    etag = etag,
                    rateLimitRemaining = rateRemaining,
                    exception = null
                )
            }
        } catch (e: Exception) {
            EndpointResponse(
                statusCode = -1,
                bodyText = null,
                etag = null,
                rateLimitRemaining = null,
                exception = e
            )
        }
    }

    private fun selectBestReleaseFromArray(jsonArrayText: String): JSONObject? {
        return try {
            val array = JSONArray(jsonArrayText)
            var bestFallback: JSONObject? = null
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val hasApk = releaseHasApkAsset(obj)
                if (!obj.optBoolean("prerelease", false) && hasApk) {
                    return obj
                }
                if (bestFallback == null && hasApk) {
                    bestFallback = obj
                } else if (bestFallback == null) {
                    bestFallback = obj
                }
            }
            bestFallback
        } catch (_: Exception) {
            null
        }
    }

    private fun releaseHasApkAsset(releaseJson: JSONObject): Boolean {
        val assets = releaseJson.optJSONArray("assets") ?: return false
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").lowercase(Locale.US)
            if (name.endsWith(".apk")) return true
        }
        return false
    }

    private fun evaluateReleasePayload(
        releaseJson: JSONObject,
        runtime: BounzeInstalledRuntimeSnapshot
    ): BounzeUpdateReleasePayload? {
        val releaseId = releaseJson.optLong("id", 0L)
        val tagName = releaseJson.optString("tag_name", "").trim()
        if (tagName.isBlank() && releaseId == 0L) return null

        val releaseTitle = releaseJson.optString("name", "").trim().ifBlank {
            "BOUNZE! ${tagName.ifBlank { "Update" }}"
        }
        val publishedAtIso = releaseJson.optString("published_at", "").trim()
            .ifBlank { releaseJson.optString("created_at", "").trim() }
        val rawBodyMarkdown = releaseJson.optString("body", "").trim()
        val htmlUrl = releaseJson.optString("html_url", "").trim()
            .ifBlank { DEFAULT_RELEASE_WEB_URL }

        val parsedVersionName = normalizeVersionString(tagName.ifBlank { releaseTitle })
        val assetsResult = parseReleaseAssets(releaseJson.optJSONArray("assets"))
        val selectedApk = pickBestAssetForDevice(
            apkAssets = assetsResult.apkAssets,
            runtime = runtime
        )

        val assetUpdatedAtIso = selectedApk?.updatedAtIso?.takeIf { it.isNotBlank() }
            ?: assetsResult.latestAssetUpdatedAtIso
            ?: publishedAtIso

        val sections = parseAnnouncementMarkdown(rawBodyMarkdown)

        // Criterion (a): Semantic version comparison (remote > installed)
        val isSemverNewer = compareSemanticVersions(parsedVersionName, runtime.versionName) > 0

        // Criterion (b): Embedded build number comparison (`b419` / `build 419` / `versionCode 419`)
        val remoteBuildNumber = extractBuildNumberFromText(
            releaseTitle,
            tagName,
            selectedApk?.name.orEmpty(),
            rawBodyMarkdown
        )
        val isBuildCodeNewer = remoteBuildNumber != null &&
            runtime.versionCode > 0L &&
            remoteBuildNumber > runtime.versionCode

        // Criterion (c): Freshly rebuilt APK asset timestamp > installed PackageInfo.lastUpdateTime + 20 minutes
        val remoteAssetEpochMs = parseIso8601ToEpochMs(assetUpdatedAtIso)
        val installedRefTimeMs = max(runtime.lastUpdateTimeMs, runtime.firstInstallTimeMs)
        val isAssetTimestampNewer = remoteAssetEpochMs > 0L &&
            installedRefTimeMs > 0L &&
            (remoteAssetEpochMs - installedRefTimeMs) > ASSET_NEWER_THRESHOLD_MS

        val isNewerVersion = isSemverNewer || isBuildCodeNewer
        val isNewerAssetBuild = isAssetTimestampNewer || isBuildCodeNewer

        val updateFingerprint = buildUpdateFingerprint(
            releaseId = releaseId,
            tagName = tagName,
            selectedApkName = selectedApk?.name.orEmpty(),
            assetUpdatedAtIso = assetUpdatedAtIso,
            remoteBuildNumber = remoteBuildNumber
        )

        return BounzeUpdateReleasePayload(
            releaseId = releaseId,
            tagName = tagName.ifBlank { "v$parsedVersionName" },
            versionName = parsedVersionName,
            releaseTitle = releaseTitle,
            publishedAtIso = publishedAtIso,
            assetUpdatedAtIso = assetUpdatedAtIso,
            rawBodyMarkdown = rawBodyMarkdown,
            sections = sections,
            htmlUrl = htmlUrl,
            selectedApk = selectedApk,
            allApkAssets = assetsResult.apkAssets,
            sha256AssetUrl = assetsResult.sha256AssetUrl,
            isNewerVersion = isNewerVersion,
            isNewerAssetBuild = isNewerAssetBuild,
            installedVersionName = runtime.versionName,
            installedVersionCode = runtime.versionCode,
            updateFingerprint = updateFingerprint
        )
    }

    private data class ParsedAssetsBundle(
        val apkAssets: List<BounzeReleaseAssetInfo>,
        val sha256AssetUrl: String?,
        val latestAssetUpdatedAtIso: String?
    )

    private fun parseReleaseAssets(assetsArray: JSONArray?): ParsedAssetsBundle {
        if (assetsArray == null || assetsArray.length() == 0) {
            return ParsedAssetsBundle(emptyList(), null, null)
        }

        val apkList = mutableListOf<BounzeReleaseAssetInfo>()
        var sha256Url: String? = null
        var latestEpochMs = 0L
        var latestIso: String? = null

        for (i in 0 until assetsArray.length()) {
            val obj = assetsArray.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            val downloadUrl = obj.optString("browser_download_url", "").trim()
            if (name.isBlank() || downloadUrl.isBlank()) continue

            val lowerName = name.lowercase(Locale.US)
            val updatedAt = obj.optString("updated_at", "").trim()
                .ifBlank { obj.optString("created_at", "").trim() }

            if (isSha256SidecarName(lowerName)) {
                if (sha256Url == null || lowerName.contains("apk") || lowerName.contains("sha256")) {
                    sha256Url = downloadUrl
                }
                continue
            }

            if (!lowerName.endsWith(".apk")) continue

            val sizeBytes = obj.optLong("size", 0L).coerceAtLeast(0L)
            val downloadCount = obj.optInt("download_count", 0).coerceAtLeast(0)
            val isTvBuild = detectTvApkName(lowerName)
            val abiTag = detectAbiTagFromAssetName(lowerName)

            val updatedMs = parseIso8601ToEpochMs(updatedAt)
            if (updatedMs > latestEpochMs) {
                latestEpochMs = updatedMs
                latestIso = updatedAt
            }

            apkList.add(
                BounzeReleaseAssetInfo(
                    name = name,
                    downloadUrl = downloadUrl,
                    sizeBytes = sizeBytes,
                    updatedAtIso = updatedAt,
                    downloadCount = downloadCount,
                    isTvBuild = isTvBuild,
                    abiTag = abiTag
                )
            )
        }

        // Keep assets ordered predictably: non-TV standard release APKs first, then ABI splits, then TV
        val sortedApks = apkList.sortedWith(
            compareBy<BounzeReleaseAssetInfo>(
                { it.isTvBuild },
                { it.name.lowercase(Locale.US).contains("debug") },
                { if (it.abiTag == "universal") 0 else 1 },
                { it.name.lowercase(Locale.US) }
            )
        )

        return ParsedAssetsBundle(
            apkAssets = sortedApks,
            sha256AssetUrl = sha256Url,
            latestAssetUpdatedAtIso = latestIso
        )
    }

    /**
     * Intelligent hardware-aware APK asset picker:
     * 1. Strongly prefers Android TV builds when running on TV (`UI_MODE_TYPE_TELEVISION` / Leanback),
     *    and strongly prefers Phone/Tablet builds on handheld devices.
     * 2. Matches exact device ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) when ABI-split APKs exist.
     * 3. Falls back cleanly to universal `BOUNZE-release.apk` / `BOUNZE!-release.apk`.
     * 4. Penalizes debug builds when a signed release build is present.
     */
    private fun pickBestAssetForDevice(
        apkAssets: List<BounzeReleaseAssetInfo>,
        runtime: BounzeInstalledRuntimeSnapshot
    ): BounzeReleaseAssetInfo? {
        if (apkAssets.isEmpty()) return null
        if (apkAssets.size == 1) return apkAssets.first()

        return apkAssets.maxByOrNull { asset ->
            scoreAssetForRuntime(asset, runtime)
        }
    }

    private fun scoreAssetForRuntime(
        asset: BounzeReleaseAssetInfo,
        runtime: BounzeInstalledRuntimeSnapshot
    ): Int {
        var score = 0
        val lowerName = asset.name.lowercase(Locale.US)

        // Form-factor match (TV vs mobile/tablet)
        if (runtime.isTelevisionDevice) {
            score += if (asset.isTvBuild) 1000 else -200
        } else {
            score += if (!asset.isTvBuild) 1000 else -400
        }

        // Release vs debug build preference
        if (lowerName.contains("release")) score += 160
        if (lowerName.contains("debug")) score -= 350

        // ABI matching against Build.SUPPORTED_ABIS priority order
        if (asset.abiTag == "universal") {
            score += 240
        } else {
            val abiIndex = runtime.supportedAbis.indexOfFirst {
                it.equals(asset.abiTag, ignoreCase = true)
            }
            if (abiIndex >= 0) {
                // Exact primary ABI gets highest score (above universal split)
                score += 360 - (abiIndex * 45)
            } else {
                // Incompatible ABI split must be heavily penalized
                score -= 900
            }
        }

        // Prefer canonical BOUNZE release naming
        if (lowerName.startsWith("bounze")) score += 45
        if (lowerName == "bounze-release.apk" || lowerName == "bounze!-release.apk") score += 65

        // Prefer non-empty valid APK size
        if (asset.sizeBytes >= MIN_VALID_APK_SIZE_BYTES) score += 20

        return score
    }

    // =========================================================================
    // INTERNAL: STREAMING DOWNLOADER & INTEGRITY VERIFICATION
    // =========================================================================

    private class DownloadCancelledByUserException : IOException("Download cancelled by user")

    private fun streamAssetToPartFile(
        asset: BounzeReleaseAssetInfo,
        partFile: File
    ): String {
        val request = Request.Builder()
            .url(asset.downloadUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
            .get()
            .build()

        val call = downloadHttpClient.newCall(request)
        activeDownloadCall.set(call)

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Server returned HTTP ${response.code} while downloading APK")
                }

                val body = response.body ?: throw IOException("Empty download stream from GitHub Releases")
                val headerLength = body.contentLength()
                val totalBytes = when {
                    headerLength > 0L -> headerLength
                    asset.sizeBytes > 0L -> asset.sizeBytes
                    else -> -1L
                }

                val sha256Digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                var downloadedBytes = 0L
                val startTimeMs = System.currentTimeMillis()
                var lastEmitTimeMs = startTimeMs
                var lastSampleTimeMs = startTimeMs
                var lastSampleBytes = 0L
                var smoothedSpeedBps = 0.0

                _downloadState.value = BounzeUpdateDownloadState.Downloading(
                    downloadedBytes = 0L,
                    totalBytes = max(0L, totalBytes),
                    speedBytesPerSec = 0L,
                    progressFraction = 0f
                )

                BufferedInputStream(body.byteStream(), DOWNLOAD_BUFFER_BYTES * 2).use { input ->
                    FileOutputStream(partFile, false).use { output ->
                        while (true) {
                            if (downloadCancelledFlag.get()) {
                                throw DownloadCancelledByUserException()
                            }

                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break
                            if (bytesRead == 0) continue

                            output.write(buffer, 0, bytesRead)
                            sha256Digest.update(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead

                            val nowMs = System.currentTimeMillis()
                            val sampleDeltaMs = nowMs - lastSampleTimeMs
                            if (sampleDeltaMs >= 220L) {
                                val deltaBytes = downloadedBytes - lastSampleBytes
                                val instantSpeed = (deltaBytes * 1000.0) / max(1L, sampleDeltaMs)
                                smoothedSpeedBps = if (smoothedSpeedBps <= 0.0) {
                                    instantSpeed
                                } else {
                                    (smoothedSpeedBps * 0.68) + (instantSpeed * 0.32)
                                }
                                lastSampleTimeMs = nowMs
                                lastSampleBytes = downloadedBytes
                            }

                            if (nowMs - lastEmitTimeMs >= PROGRESS_EMIT_INTERVAL_MS) {
                                lastEmitTimeMs = nowMs
                                val progress = computeProgressFraction(downloadedBytes, totalBytes)
                                val elapsedSec = max(0.25, (nowMs - startTimeMs) / 1000.0)
                                val effectiveSpeed = if (smoothedSpeedBps > 0.0) {
                                    smoothedSpeedBps.toLong()
                                } else {
                                    (downloadedBytes / elapsedSec).toLong()
                                }
                                _downloadState.value = BounzeUpdateDownloadState.Downloading(
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = max(downloadedBytes, totalBytes),
                                    speedBytesPerSec = effectiveSpeed.coerceAtLeast(0L),
                                    progressFraction = progress
                                )
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (downloadCancelledFlag.get()) {
                    throw DownloadCancelledByUserException()
                }

                if (totalBytes > 0L && downloadedBytes < totalBytes) {
                    throw IOException(
                        "Incomplete download (${formatBytes(downloadedBytes)} of ${formatBytes(totalBytes)})."
                    )
                }

                val totalElapsedSec = max(0.1, (System.currentTimeMillis() - startTimeMs) / 1000.0)
                val finalSpeed = if (smoothedSpeedBps > 0.0) {
                    smoothedSpeedBps.toLong()
                } else {
                    (downloadedBytes / totalElapsedSec).toLong()
                }
                _downloadState.value = BounzeUpdateDownloadState.Downloading(
                    downloadedBytes = downloadedBytes,
                    totalBytes = max(downloadedBytes, totalBytes),
                    speedBytesPerSec = finalSpeed.coerceAtLeast(0L),
                    progressFraction = 1f
                )

                return bytesToHexLower(sha256Digest.digest())
            }
        } catch (ioe: IOException) {
            if (downloadCancelledFlag.get()) {
                throw DownloadCancelledByUserException()
            }
            throw ioe
        } finally {
            activeDownloadCall.compareAndSet(call, null)
        }
    }

    /**
     * Validates that the downloaded file is a real Android APK package:
     * 1. Minimum file size sanity check
     * 2. Exact ZIP local file header magic bytes (`PK\u0003\u0004`)
     * 3. Valid ZIP central directory containing `AndroidManifest.xml`
     * 4. When [context] is provided, inspects parsed APK manifest via PackageManager to confirm
     *    package identity compatibility with the installed BOUNZE! app.
     */
    private fun validateDownloadedApkIntegrity(
        context: Context?,
        apkFile: File,
        expectedMinBytes: Long
    ): String? {
        if (!apkFile.exists() || !apkFile.isFile) {
            return "Downloaded APK file could not be read from cache."
        }
        val fileLen = apkFile.length()
        if (fileLen < expectedMinBytes) {
            return "Downloaded file is too small (${formatBytes(fileLen)}) to be a valid APK."
        }

        // Verify ZIP local file header magic bytes: 0x50 0x4B 0x03 0x04 ("PK\u0003\u0004")
        val magic = ByteArray(4)
        val bytesRead = try {
            FileInputStream(apkFile).use { it.read(magic) }
        } catch (_: Exception) {
            -1
        }
        val hasZipMagic = bytesRead == 4 &&
            magic[0] == 0x50.toByte() &&
            magic[1] == 0x4B.toByte() &&
            magic[2] == 0x03.toByte() &&
            magic[3] == 0x04.toByte()

        if (!hasZipMagic) {
            return "Downloaded file failed APK ZIP header verification (corrupt or HTML redirect)."
        }

        // Open ZIP archive and confirm AndroidManifest.xml exists inside the package
        val zipError = try {
            ZipFile(apkFile).use { zip ->
                val manifestEntry = zip.getEntry("AndroidManifest.xml")
                if (manifestEntry == null) {
                    "Archive is missing AndroidManifest.xml and cannot be installed."
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            "APK archive structure is corrupted: ${e.message ?: "invalid ZIP directory"}"
        }
        if (zipError != null) return zipError

        if (context != null) {
            val archiveInfo = queryArchivePackageInfoCompat(context.packageManager, apkFile.absolutePath)
            if (archiveInfo != null) {
                val archivePkg = archiveInfo.packageName.orEmpty()
                if (archivePkg.isNotBlank() && archivePkg != context.packageName) {
                    return "Downloaded APK package ($archivePkg) does not match ${context.packageName}."
                }
            }
        }

        return null
    }

    private fun queryArchivePackageInfoCompat(pm: PackageManager, apkPath: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Downloads and parses an optional `.sha256` sidecar file from the GitHub release.
     * Supports both single-hash files and `sha256sum` multi-line manifests (`<hex>  <filename>`).
     */
    private fun fetchExpectedSha256FromSidecar(
        sha256Url: String,
        targetAssetName: String
    ): String? {
        return try {
            val request = Request.Builder()
                .url(sha256Url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/plain, */*")
                .get()
                .build()

            apiHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val content = readBoundedBodyString(response, MAX_SHA_SIDECAR_BYTES) ?: return null
                extractSha256ForAsset(content, targetAssetName)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSha256ForAsset(sidecarContent: String, targetAssetName: String): String? {
        val lines = sidecarContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        val lowerTarget = targetAssetName.lowercase(Locale.US)
        var firstStandaloneHash: String? = null

        for (line in lines) {
            val hashMatch = SHA256_HEX_REGEX.find(line) ?: continue
            val candidateHash = hashMatch.value.lowercase(Locale.US)
            if (line.lowercase(Locale.US).contains(lowerTarget)) {
                return candidateHash
            }
            if (firstStandaloneHash == null) {
                firstStandaloneHash = candidateHash
            }
        }

        // Only use standalone hash if the sidecar contains a single hash line
        val hashLineCount = lines.count { SHA256_HEX_REGEX.containsMatchIn(it) }
        return if (hashLineCount == 1) firstStandaloneHash else null
    }

    private fun checkExistingVerifiedApk(
        prefs: SharedPreferences,
        candidateFile: File,
        expectedSizeBytes: Long,
        expectedFingerprint: String
    ): String? {
        if (!candidateFile.exists() || !candidateFile.isFile) return null
        if (expectedSizeBytes > 0L && candidateFile.length() != expectedSizeBytes) return null
        val savedPath = prefs.getString(KEY_LAST_VERIFIED_APK_PATH, null) ?: return null
        val savedSha = prefs.getString(KEY_LAST_VERIFIED_APK_SHA256, null) ?: return null
        val savedFp = prefs.getString(KEY_LAST_VERIFIED_FINGERPRINT, null) ?: return null
        if (savedPath != candidateFile.absolutePath || savedFp != expectedFingerprint) return null
        val structureError = validateDownloadedApkIntegrity(
            context = null,
            apkFile = candidateFile,
            expectedMinBytes = MIN_VALID_APK_SIZE_BYTES
        )
        if (structureError != null) return null
        return savedSha
    }

    private fun restoreReadyApkIfStillValid(
        context: Context,
        prefs: SharedPreferences,
        payload: BounzeUpdateReleasePayload
    ) {
        val currentDownloadState = _downloadState.value
        if (currentDownloadState is BounzeUpdateDownloadState.Downloading ||
            currentDownloadState is BounzeUpdateDownloadState.Connecting ||
            currentDownloadState is BounzeUpdateDownloadState.Verifying
        ) {
            return
        }

        val targetAsset = payload.selectedApk ?: return
        val updatesDir = File(context.cacheDir, UPDATES_CACHE_DIR)
        val expectedFile = File(updatesDir, buildSafeApkFileName(payload, targetAsset))
        val validSha = checkExistingVerifiedApk(
            prefs = prefs,
            candidateFile = expectedFile,
            expectedSizeBytes = targetAsset.sizeBytes,
            expectedFingerprint = "${payload.updateFingerprint}|${targetAsset.name}"
        )
        if (validSha != null) {
            _downloadState.value = BounzeUpdateDownloadState.ReadyToInstall(
                apkFile = expectedFile,
                sha256Hex = validSha
            )
        } else if (currentDownloadState is BounzeUpdateDownloadState.ReadyToInstall) {
            _downloadState.value = BounzeUpdateDownloadState.Idle
        }
    }

    // =========================================================================
    // INTERNAL: MARKDOWN ANNOUNCEMENT PARSER HELPERS
    // =========================================================================

    private fun cleanHeadingText(raw: String): String {
        val stripped = stripInlineMarkdown(raw)
            .replace(Regex("^[#\\-*•:>\\s]+"), "")
            .replace(Regex("[#\\s:]+$"), "")
            .trim()
        return stripped.ifBlank { "Release Highlights" }
    }

    private fun stripInlineMarkdown(text: String): String {
        var result = text.trim()
        // Remove HTML tags like <br>, <b>, <details>, <summary>
        result = result.replace(HTML_TAG_REGEX, " ")
        // Remove Markdown images ![alt](url)
        result = result.replace(MD_IMAGE_REGEX, "")
        // Convert Markdown links [label](url) -> label
        result = result.replace(MD_LINK_REGEX, "$1")
        // Remove GitHub commit SHA suffixes like (`a1b2c3d`) or in https://github.com/.../commit/...
        result = result.replace(GITHUB_PR_LINK_REGEX, "#$1")
        // Strip inline bold/italic/strikethrough/code delimiters cleanly
        result = result.replace(MD_BOLD_ITALIC_REGEX, "$1")
        result = result.replace(MD_BOLD_REGEX, "$1")
        result = result.replace(MD_UNDERSCORE_BOLD_REGEX, "$1")
        result = result.replace(MD_ITALIC_STAR_REGEX, "$1")
        result = result.replace(MD_STRIKE_REGEX, "$1")
        result = result.replace(MD_INLINE_CODE_REGEX, "$1")
        // Remove task checkbox markers
        result = result.replace(Regex("^\\[[xX\\s]\\]\\s*"), "")
        // Normalize multiple spaces
        result = result.replace(MULTI_SPACE_REGEX, " ").trim()
        return result
    }

    private fun classifySectionBadge(heading: String, bullets: List<String>): String {
        val sample = (heading + " " + bullets.take(3).joinToString(" ")).lowercase(Locale.US)
        val headLower = heading.lowercase(Locale.US)

        return when {
            containsAny(headLower, "fix", "bug", "patch", "hotfix", "crash", "repair", "resolved") -> "FIXED"
            containsAny(headLower, "audio", "dsp", "eq", "equalizer", "sound", "flac", "dac", "playback", "karaoke", "lyric") -> "AUDIO"
            containsAny(headLower, "ui", "ux", "design", "theme", "visual", "studio", "widget", "canvas", "animation", "layout") -> "UI"
            containsAny(headLower, "tv", "leanback", "chromecast", "cast", "dlna", "auto", "wear", "watch") -> "TV"
            containsAny(headLower, "cloud", "sync", "backup", "radio", "stream", "network", "social", "party", "ricochet") -> "CLOUD"
            containsAny(headLower, "perf", "speed", "optimiz", "memory", "battery", "fast", "smooth") -> "PERF"
            containsAny(headLower, "secur", "privac", "sha", "checksum", "verify", "permission") -> "SECURITY"
            containsAny(headLower, "new", "feature", "add", "highlight", "introduc", "whats new", "what's new", "launch") -> "NEW"
            containsAny(headLower, "improv", "enhance", "polish", "refin", "upgrade", "change") -> "IMPROVED"
            containsAny(sample, "fixed", "crash", "bug") && !containsAny(sample, "added", "new ") -> "FIXED"
            containsAny(sample, "dsp", "equalizer", "audio", "lyrics", "playback") -> "AUDIO"
            containsAny(sample, "theme", "widget", "canvas", "modal", "dialog") -> "UI"
            else -> "UPDATE"
        }
    }

    private fun mergeTinyDuplicateSections(
        sections: List<BounzeParsedAnnouncementSection>
    ): List<BounzeParsedAnnouncementSection> {
        val merged = linkedMapOf<String, Pair<String, MutableList<String>>>()
        for (section in sections) {
            val key = section.heading.lowercase(Locale.US)
            val existing = merged[key]
            if (existing == null) {
                merged[key] = section.heading to section.bullets.toMutableList()
            } else {
                for (bullet in section.bullets) {
                    if (bullet !in existing.second) {
                        existing.second.add(bullet)
                    }
                }
            }
        }
        return merged.values.map { (heading, bullets) ->
            BounzeParsedAnnouncementSection(
                heading = heading,
                bullets = bullets,
                badge = classifySectionBadge(heading, bullets)
            )
        }
    }

    private fun isHorizontalRule(line: String): Boolean {
        val compact = line.replace(" ", "")
        return compact.length >= 3 && (
            compact.all { it == '-' } ||
                compact.all { it == '*' } ||
                compact.all { it == '_' }
            )
    }

    private fun isSetextUnderline(line: String): Boolean {
        return line.length >= 3 && (line.all { it == '=' } || line.all { it == '-' })
    }

    private fun isHtmlComment(line: String): Boolean {
        return line.startsWith("<!--") && line.endsWith("-->")
    }

    private fun isMarkdownTableDivider(line: String): Boolean {
        if (!line.contains("-")) return false
        val stripped = line.replace("|", "").replace(":", "").replace("-", "").replace(" ", "")
        return stripped.isEmpty()
    }

    private fun isTableHeaderRow(cells: List<String>): Boolean {
        val joined = cells.joinToString(" ").lowercase(Locale.US)
        return joined == "file sha256" || joined == "asset size" || joined == "item description"
    }

    private fun isBoilerplateHeading(heading: String): Boolean {
        val lower = heading.lowercase(Locale.US)
        return lower == "downloads" || lower == "assets" || lower == "checksums"
    }

    private fun isFullChangelogFooter(line: String): Boolean {
        val lower = line.lowercase(Locale.US)
        return lower.startsWith("**full changelog**") ||
            lower.startsWith("full changelog:") ||
            lower.startsWith("compare:")
    }

    private fun isNoiseMetadataLine(line: String): Boolean {
        val lower = line.lowercase(Locale.US)
        return lower.startsWith("sha256:") && line.length > 72
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        for (needle in needles) {
            if (haystack.contains(needle)) return true
        }
        return false
    }

    // =========================================================================
    // INTERNAL: DEVICE, PACKAGE, STORAGE & NETWORK HELPERS
    // =========================================================================

    private fun queryPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractLongVersionCodeCompat(pkgInfo: PackageInfo?): Long {
        if (pkgInfo == null) return 0L
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
    }

    private fun detectAndroidTelevisionDevice(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true
        }
        val configUiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        if (configUiMode == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true
        }
        return try {
            val pm = context.packageManager
            val hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            val hasTouch = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
            hasLeanback && !hasTouch
        } catch (_: Exception) {
            false
        }
    }

    private fun detectTvApkName(lowerName: String): Boolean {
        return TV_ASSET_REGEX.containsMatchIn(lowerName)
    }

    private fun detectAbiTagFromAssetName(lowerName: String): String {
        return when {
            lowerName.contains("arm64-v8a") || lowerName.contains("arm64") || lowerName.contains("aarch64") -> "arm64-v8a"
            lowerName.contains("armeabi-v7a") || lowerName.contains("armv7") || lowerName.contains("armeabi") -> "armeabi-v7a"
            lowerName.contains("x86_64") || lowerName.contains("amd64") -> "x86_64"
            lowerName.contains("x86") || lowerName.contains("i686") -> "x86"
            else -> "universal"
        }
    }

    private fun isSha256SidecarName(lowerName: String): Boolean {
        return lowerName.endsWith(".sha256") ||
            lowerName.endsWith(".sha256sum") ||
            lowerName.endsWith(".sha256.txt") ||
            (lowerName.contains("sha256") && lowerName.endsWith(".txt")) ||
            (lowerName.contains("checksum") && lowerName.endsWith(".txt"))
    }

    private fun normalizeVersionString(raw: String): String {
        val semver = parseSemanticVersion(raw)
        if (semver != null) return semver.toDisplayString()
        return raw.trim().removePrefix("v").removePrefix("V").ifBlank { "1.0.0" }
    }

    private fun buildUpdateFingerprint(
        releaseId: Long,
        tagName: String,
        selectedApkName: String,
        assetUpdatedAtIso: String,
        remoteBuildNumber: Long?
    ): String {
        val rawKey = listOf(
            releaseId.toString(),
            tagName.trim(),
            selectedApkName.trim(),
            assetUpdatedAtIso.trim(),
            remoteBuildNumber?.toString().orEmpty()
        ).joinToString("|")
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(rawKey.toByteArray(Charsets.UTF_8))
            bytesToHexLower(digest).take(24)
        } catch (_: Exception) {
            abs(rawKey.hashCode()).toString(16)
        }
    }

    private fun buildSafeApkFileName(
        payload: BounzeUpdateReleasePayload,
        asset: BounzeReleaseAssetInfo
    ): String {
        val sanitizedBase = asset.name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "BOUNZE-update.apk" }
        val ensuredApk = if (sanitizedBase.lowercase(Locale.US).endsWith(".apk")) {
            sanitizedBase
        } else {
            "$sanitizedBase.apk"
        }
        val shortFp = payload.updateFingerprint.take(8).ifBlank { payload.releaseId.toString() }
        val stem = ensuredApk.removeSuffix(".apk").take(48)
        return "${stem}_${shortFp}.apk"
    }

    private fun ensureUpdatesDirectory(context: Context): File? {
        val dir = File(context.cacheDir, UPDATES_CACHE_DIR)
        if (dir.exists()) {
            return if (dir.isDirectory) dir else null
        }
        return if (dir.mkdirs()) dir else null
    }

    private fun queryAvailableBytes(directory: File): Long {
        return try {
            val statFs = StatFs(directory.absolutePath)
            statFs.availableBytes
        } catch (_: Exception) {
            -1L
        }
    }

    private fun safeDeleteFile(file: File) {
        try {
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // ignore cleanup errors
        }
    }

    private fun copyAndDeleteFallback(source: File, dest: File): Boolean {
        return try {
            FileInputStream(source).use { input ->
                FileOutputStream(dest, false).use { output ->
                    val buf = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                    }
                    output.fd.sync()
                }
            }
            safeDeleteFile(source)
            true
        } catch (_: Exception) {
            safeDeleteFile(dest)
            false
        }
    }

    private fun computeProgressFraction(downloadedBytes: Long, totalBytes: Long): Float {
        if (totalBytes <= 0L) return 0f
        return (downloadedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    private fun readBoundedBodyString(response: Response, maxBytes: Int): String? {
        val body = response.body ?: return null
        val bytes = body.byteStream().use { input ->
            val chunk = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (total < maxBytes) {
                val read = input.read(chunk, 0, min(chunk.size, maxBytes - total))
                if (read <= 0) break
                out.write(chunk, 0, read)
                total += read
            }
            out.toByteArray()
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun parseJsonObjectSafely(jsonText: String?): JSONObject? {
        if (jsonText.isNullOrBlank()) return null
        return try {
            JSONObject(jsonText)
        } catch (_: Exception) {
            null
        }
    }

    private fun saveReleaseCache(prefs: SharedPreferences, etag: String?, bodyText: String?) {
        if (bodyText.isNullOrBlank()) return
        val editor = prefs.edit().putString(KEY_LAST_RELEASE_JSON, bodyText)
        if (!etag.isNullOrBlank()) {
            editor.putString(KEY_LAST_ETAG, etag)
        }
        editor.apply()
    }

    private fun updateLastCheckRecord(prefs: SharedPreferences, message: String) {
        _lastCheckMessage.value = message
        prefs.edit()
            .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
            .putString(KEY_LAST_CHECK_MSG, message)
            .apply()
    }

    private fun buildUpdateSummaryMessage(payload: BounzeUpdateReleasePayload): String {
        val remoteBuild = extractBuildNumberFromPayload(payload)
        val buildSuffix = if (remoteBuild != null) " (b$remoteBuild)" else ""
        return if (payload.isNewerVersion) {
            "Update available: ${payload.tagName}$buildSuffix"
        } else {
            "Fresh build available for ${payload.tagName}$buildSuffix"
        }
    }

    private fun buildHttpErrorMessage(primary: EndpointResponse, fallback: EndpointResponse): String {
        val status = if (primary.statusCode > 0) primary.statusCode else fallback.statusCode
        return when {
            status == 403 || status == 429 -> "GitHub API rate limit reached. Try again shortly."
            status == 404 -> "No published GitHub release found yet."
            status >= 500 -> "GitHub Releases temporarily unavailable (HTTP $status)."
            primary.exception != null -> sanitizeNetworkError(primary.exception)
            fallback.exception != null -> sanitizeNetworkError(fallback.exception)
            else -> "Could not reach GitHub Releases (HTTP $status)."
        }
    }

    private fun sanitizeNetworkError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            error is java.net.UnknownHostException -> "No internet connection"
            error is java.net.SocketTimeoutException -> "Connection timed out"
            error is javax.net.ssl.SSLException -> "Secure TLS connection interrupted"
            msg.isNotBlank() -> msg.take(140)
            else -> "Network transfer interrupted"
        }
    }

    private fun isRetryableNetworkError(error: Throwable): Boolean {
        return error is java.net.SocketTimeoutException ||
            error is java.io.EOFException ||
            (error is IOException && error !is DownloadCancelledByUserException)
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun bytesToHexLower(bytes: ByteArray): String {
        val hexChars = CharArray(bytes.size * 2)
        val alphabet = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = alphabet[v ushr 4]
            hexChars[i * 2 + 1] = alphabet[v and 0x0F]
        }
        return String(hexChars)
    }

    // =========================================================================
    // REGEX PATTERNS (PRECOMPILED FOR ZERO ALLOCATION OVERHEAD)
    // =========================================================================

    private val SEMVER_EXTRACT_REGEX = Regex(
        pattern = """(?i)(?:^|[^0-9])v?(\d+)\.(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?(?:\+([0-9A-Za-z.-]+))?"""
    )

    private val PRERELEASE_PARTS_REGEX = Regex(
        pattern = """^([A-Za-z]+)[._-]?(\d+)?"""
    )

    private val BUILD_NUMBER_PATTERNS = listOf(
        Regex("""(?i)\bversion\s*code\s*[:=#-]?\s*(\d{2,9})\b"""),
        Regex("""(?i)\bbuild\s*(?:number|code)?\s*[:=#-]?\s*(\d{2,9})\b"""),
        Regex("""(?i)(?:\(|\[|\s|^)b(\d{2,9})(?:\)|\]|\s|$|[,.;:-])"""),
        Regex("""(?i)\+(\d{2,9})\b""")
    )

    private val TV_ASSET_REGEX = Regex(
        pattern = """(?:^|[-_.\s])(tv|androidtv|leanback|googletv)(?:[-_.\s]|$)"""
    )

    private val SHA256_HEX_REGEX = Regex("""\b[a-fA-F0-9]{64}\b""")

    private val ATX_HEADING_REGEX = Regex("""^#{1,6}\s+(.+?)\s*#*$""")
    private val STANDALONE_BOLD_HEADER_REGEX = Regex("""^\*\*([^*]{2,68})\*\*:?$""")
    private val BULLET_LINE_REGEX = Regex("""^\s*(?:[-*+•▪▸►]|(?:\d{1,3}[.)]))\s+(.+)$""")

    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val MD_IMAGE_REGEX = Regex("""!\[[^\]]*\]\([^)]*\)""")
    private val MD_LINK_REGEX = Regex("""\[([^\]]+)\]\([^)]+\)""")
    private val GITHUB_PR_LINK_REGEX = Regex("""https?://github\.com/[^/\s]+/[^/\s]+/(?:pull|issues)/(\d+)""")
    private val MD_BOLD_ITALIC_REGEX = Regex("""\*\*\*([^*]+)\*\*\*""")
    private val MD_BOLD_REGEX = Regex("""\*\*([^*]+)\*\*""")
    private val MD_UNDERSCORE_BOLD_REGEX = Regex("""__([^_]+)__""")
    private val MD_ITALIC_STAR_REGEX = Regex("""\*([^*\n]+)\*""")
    private val MD_STRIKE_REGEX = Regex("""~~([^~]+)~~""")
    private val MD_INLINE_CODE_REGEX = Regex("""`([^`]+)`""")
    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")
}
