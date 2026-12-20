package com.example.orng.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.orng.data.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class GitHubReleaseUpdateInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val sha256AssetUrl: String,
    val htmlUrl: String,
    val isNewerThanInstalled: Boolean,
    val obtainiumInstalled: Boolean
)

data class BounzeAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val date: String,
    val badge: String = "UPDATE",
    val linkUrl: String = ""
)

data class PhysicalReleaseVaultItem(
    val id: String,
    val albumTitle: String,
    val artistName: String,
    val format: String, // VINYL, CD, CASSETTE, PHOTOBOOK
    val editionName: String = "Standard Edition",
    val catalogNumber: String = "",
    val nfcUri: String = "",
    val photocardsOwned: List<String> = emptyList(),
    val photocardsWanted: List<String> = emptyList(),
    val notes: String = ""
)

data class SmartPlaylistRule(
    val name: String,
    val genreContains: String = "",
    val minYear: Int = 0,
    val maxYear: Int = 9999,
    val minRating: Int = 0,
    val favoritesOnly: Boolean = false,
    val losslessOnly: Boolean = false,
    val minBpm: Int = 0,
    val maxBpm: Int = 300
)

data class DuplicateTrackGroup(
    val normalizedKey: String,
    val tracks: List<TrackEntity>,
    val recommendedKeepId: String
)

data class TrackJournalEntry(
    val trackId: String,
    val note: String,
    val ratingStars: Int,
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class MixedTransitionCurve(val id: String, val label: String) {
    LINEAR("linear", "Linear"),
    LOGARITHMIC("log", "Logarithmic"),
    S_CURVE("scurve", "S-Curve Beat Match"),
    FILTER_SWEEP("filter_sweep", "Filter Sweep")
}

data class MixedTrackTransitionCue(
    val fromTrackId: String,
    val toTrackId: String,
    val overlapMs: Long = 4500L,
    val curve: MixedTransitionCurve = MixedTransitionCurve.S_CURVE,
    val beatMatchEnabled: Boolean = true,
    val camelotSyncEnabled: Boolean = true,
    val cueOutMs: Long = -1L,
    val cueInMs: Long = 0L
)

data class MixedPlaylistConfig(
    val playlistId: String,
    val title: String,
    val mixedModeEnabled: Boolean = true,
    val defaultOverlapMs: Long = 4500L,
    val defaultCurve: MixedTransitionCurve = MixedTransitionCurve.S_CURVE,
    val transitions: List<MixedTrackTransitionCue> = emptyList()
)

object BounzeEcosystemAndCollector {

    private const val PREFS = "bounze_ecosystem_v1"
    private const val REPO_API_LATEST = "https://api.github.com/repos/minjeuuu/BOUNZE/releases/latest"
    private const val ANNOUNCEMENTS_URL = "https://minjeuuu.github.io/BOUNZE/announcements.json"
    private const val UA = "BOUNZE/1.1.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    private val _vaultItems = MutableStateFlow<List<PhysicalReleaseVaultItem>>(emptyList())
    val vaultItems: StateFlow<List<PhysicalReleaseVaultItem>> = _vaultItems.asStateFlow()

    private val _announcements = MutableStateFlow<List<BounzeAnnouncement>>(emptyList())
    val announcements: StateFlow<List<BounzeAnnouncement>> = _announcements.asStateFlow()

    private val _privateVaultIds = MutableStateFlow<Set<String>>(emptySet())
    val privateVaultIds: StateFlow<Set<String>> = _privateVaultIds.asStateFlow()

    // --- 1. Direct In-App GitHub Updater + Obtainium Detection ---

    fun isObtainiumInstalled(context: Context): Boolean {
        val pkgs = listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid")
        return pkgs.any { pkg ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
        }
    }

    suspend fun checkLatestGitHubRelease(context: Context, installedVersion: String): GitHubReleaseUpdateInfo? = withContext(Dispatchers.IO) {
        val txt = httpGetText(REPO_API_LATEST, 4500) ?: return@withContext null
        val j = runCatching { JSONObject(txt) }.getOrNull() ?: return@withContext null
        val tag = j.optString("tag_name").trim()
        if (tag.isBlank()) return@withContext null
        val cleanVer = tag.removePrefix("v").removePrefix("V")
        val assets = j.optJSONArray("assets")
        var apkUrl = ""
        var shaUrl = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val n = a.optString("name")
                val dl = a.optString("browser_download_url")
                if (n.endsWith(".apk", true) && apkUrl.isBlank()) apkUrl = dl
                if (n.contains("SHA256", true) && shaUrl.isBlank()) shaUrl = dl
            }
        }
        GitHubReleaseUpdateInfo(
            tagName = tag,
            versionName = cleanVer,
            releaseNotes = j.optString("body"),
            apkDownloadUrl = apkUrl,
            sha256AssetUrl = shaUrl,
            htmlUrl = j.optString("html_url").ifBlank { "https://github.com/minjeuuu/BOUNZE/releases/latest" },
            isNewerThanInstalled = compareSemVer(cleanVer, installedVersion) > 0,
            obtainiumInstalled = isObtainiumInstalled(context)
        )
    }

    private fun compareSemVer(a: String, b: String): Int {
        val pa = a.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    // --- 2. Live In-App Announcements Feed ---

    suspend fun fetchAnnouncements(): List<BounzeAnnouncement> = withContext(Dispatchers.IO) {
        val txt = httpGetText(ANNOUNCEMENTS_URL, 3500) ?: return@withContext _announcements.value
        val arr = runCatching { JSONObject(txt).optJSONArray("announcements") }.getOrNull() ?: return@withContext emptyList()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    BounzeAnnouncement(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        body = o.optString("body"),
                        date = o.optString("date"),
                        badge = o.optString("badge", "NEWS"),
                        linkUrl = o.optString("url")
                    )
                )
            }
        }
        _announcements.value = list
        list
    }

    // --- 3. NFC Tap-to-Play & Physical Collection / Inclusions Vault ---

    fun buildNfcAlbumUri(artist: String, album: String): String =
        "bounze://play?artist=${android.net.Uri.encode(artist)}&album=${android.net.Uri.encode(album)}"

    fun loadPhysicalVault(context: Context): List<PhysicalReleaseVaultItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("physical_vault", "[]").orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    PhysicalReleaseVaultItem(
                        id = o.optString("id"),
                        albumTitle = o.optString("album"),
                        artistName = o.optString("artist"),
                        format = o.optString("format", "CD"),
                        editionName = o.optString("edition", "Standard"),
                        catalogNumber = o.optString("cat"),
                        nfcUri = o.optString("nfc"),
                        photocardsOwned = jsonToList(o.optJSONArray("pcOwned")),
                        photocardsWanted = jsonToList(o.optJSONArray("pcWanted")),
                        notes = o.optString("notes")
                    )
                )
            }
        }
        _vaultItems.value = list
        return list
    }

    fun savePhysicalVaultItem(context: Context, item: PhysicalReleaseVaultItem): List<PhysicalReleaseVaultItem> {
        val cur = loadPhysicalVault(context).filterNot { it.id == item.id } + item
        val arr = JSONArray()
        cur.forEach { it ->
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("album", it.albumTitle)
                    put("artist", it.artistName)
                    put("format", it.format)
                    put("edition", it.editionName)
                    put("cat", it.catalogNumber)
                    put("nfc", it.nfcUri.ifBlank { buildNfcAlbumUri(it.artistName, it.albumTitle) })
                    put("pcOwned", JSONArray().apply { it.photocardsOwned.forEach { p -> put(p) } })
                    put("pcWanted", JSONArray().apply { it.photocardsWanted.forEach { p -> put(p) } })
                    put("notes", it.notes)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("physical_vault", arr.toString()).apply()
        _vaultItems.value = cur
        return cur
    }

    // --- 4. Smart Dynamic Playlist Evaluator, Duplicate Finder & Offline Sonic Path DJ ---

    fun evaluateSmartPlaylist(tracks: List<TrackEntity>, rule: SmartPlaylistRule): List<TrackEntity> {
        return tracks.filter { t ->
            if (rule.favoritesOnly && !t.isFavorite) return@filter false
            if (rule.minRating > 0 && t.rating < rule.minRating) return@filter false
            if (rule.minYear > 0 && t.year < rule.minYear) return@filter false
            if (rule.maxYear < 9999 && t.year > rule.maxYear) return@filter false
            if (rule.genreContains.isNotBlank() && !t.genre.contains(rule.genreContains, ignoreCase = true)) return@filter false
            if (rule.losslessOnly && t.codec.uppercase(Locale.US) !in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD", "WV")) return@filter false
            if (t.bpm > 0 && (t.bpm < rule.minBpm || t.bpm > rule.maxBpm)) return@filter false
            true
        }
    }

    fun findLibraryDuplicates(tracks: List<TrackEntity>): List<DuplicateTrackGroup> {
        val grouped = tracks.groupBy { t ->
            val cleanTitle = t.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
            val cleanArtist = t.artist.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
            "$cleanArtist::$cleanTitle"
        }.filter { it.key.length > 4 && it.value.size > 1 }

        return grouped.map { (k, list) ->
            val best = list.maxByOrNull { t ->
                val losslessBonus = if (t.codec.uppercase(Locale.US) in setOf("FLAC", "WAV", "ALAC", "DSD")) 5000 else 0
                losslessBonus + t.bitrateKbps + (t.sampleRateHz / 100)
            } ?: list.first()
            DuplicateTrackGroup(k, list, best.id)
        }
    }

    fun buildOfflineSonicPath(tracks: List<TrackEntity>, startTrack: TrackEntity, endTrack: TrackEntity, steps: Int = 6): List<TrackEntity> {
        val pool = tracks.filter { it.id != startTrack.id && it.id != endTrack.id }.toMutableList()
        val path = mutableListOf(startTrack)
        val total = steps.coerceIn(2, 12)
        for (i in 1 until total) {
            val frac = i.toFloat() / total.toFloat()
            val targetBpm = startTrack.bpm + ((endTrack.bpm - startTrack.bpm) * frac)
            val next = pool.minByOrNull { cand ->
                val bpmDist = abs(cand.bpm - targetBpm)
                val genreBonus = if (cand.genre.equals(startTrack.genre, true) || cand.genre.equals(endTrack.genre, true)) -12f else 0f
                bpmDist + genreBonus
            } ?: break
            path.add(next)
            pool.remove(next)
        }
        path.add(endTrack)
        return path
    }

    // --- 5. PIN-Protected Private Listening Vault & Track Journal ---

    fun setVaultPin(context: Context, pin: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("vault_pin_hash", sha256("bounze_vault::$pin"))
            .apply()
    }

    fun verifyVaultPin(context: Context, pin: String): Boolean {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("vault_pin_hash", "").orEmpty()
        if (stored.isBlank()) return true
        return stored == sha256("bounze_vault::$pin")
    }

    fun toggleTrackInPrivateVault(context: Context, trackId: String): Set<String> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cur = loadPrivateVaultIds(context).toMutableSet()
        if (!cur.add(trackId)) cur.remove(trackId)
        val arr = JSONArray().apply { cur.forEach { put(it) } }
        sp.edit().putString("vault_track_ids", arr.toString()).apply()
        _privateVaultIds.value = cur
        return cur
    }

    fun loadPrivateVaultIds(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("vault_track_ids", "[]").orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptySet()
        return buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }.also { _privateVaultIds.value = it }
    }

    // --- 6. Offline Diagnostic Report Builder (About -> Save / Send Report) ---

    fun buildDiagnosticReportText(
        context: Context,
        installedVersion: String,
        trackCount: Int,
        activeThemeId: String,
        activeSkinId: String
    ): String = buildString {
        appendLine("BOUNZE! DIAGNOSTIC REPORT")
        appendLine("App Version: $installedVersion")
        appendLine("Android SDK: ${Build.VERSION.SDK_INT} (Android ${Build.VERSION.RELEASE})")
        appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        appendLine("Device Model: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Library Tracks: $trackCount")
        appendLine("Active Theme: $activeThemeId")
        appendLine("Active Stage Skin: $activeSkinId")
        appendLine("Obtainium Installed: ${isObtainiumInstalled(context)}")
        appendLine("Generated At: ${System.currentTimeMillis()}")
    }

    // --- 7. Mixed Playlists (Seamless DJ-Transition Playlists & .bounze / JSPF Bundle Serialization) ---

    fun exportMixedPlaylistToJspf(config: MixedPlaylistConfig, tracks: List<TrackEntity>): String {
        val trackArr = JSONArray()
        tracks.forEach { t ->
            trackArr.put(
                JSONObject().apply {
                    put("identifier", t.id)
                    put("title", t.title)
                    put("creator", t.artist)
                    put("album", t.album)
                    put("duration", t.durationMs)
                    put("bpm", t.bpm)
                }
            )
        }
        val transArr = JSONArray()
        config.transitions.forEach { tr ->
            transArr.put(
                JSONObject().apply {
                    put("from", tr.fromTrackId)
                    put("to", tr.toTrackId)
                    put("overlapMs", tr.overlapMs)
                    put("curve", tr.curve.id)
                    put("beatMatch", tr.beatMatchEnabled)
                    put("camelotSync", tr.camelotSyncEnabled)
                    put("cueOutMs", tr.cueOutMs)
                    put("cueInMs", tr.cueInMs)
                }
            )
        }
        return JSONObject().apply {
            put("playlist", JSONObject().apply {
                put("title", config.title)
                put("creator", "BOUNZE!")
                put("track", trackArr)
                put("extension", JSONObject().apply {
                    put("https://bounze.app/mixed-playlist/v1", JSONObject().apply {
                        put("playlistId", config.playlistId)
                        put("mixedModeEnabled", config.mixedModeEnabled)
                        put("defaultOverlapMs", config.defaultOverlapMs)
                        put("defaultCurve", config.defaultCurve.id)
                        put("transitions", transArr)
                    })
                })
            })
        }.toString(2)
    }

    fun parseMixedPlaylistFromJspf(rawJson: String): MixedPlaylistConfig? = runCatching {
        val root = JSONObject(rawJson).optJSONObject("playlist") ?: return null
        val ext = root.optJSONObject("extension")?.optJSONObject("https://bounze.app/mixed-playlist/v1")
            ?: return null
        val curveId = ext.optString("defaultCurve", "scurve")
        val defaultCurve = MixedTransitionCurve.entries.firstOrNull { it.id == curveId } ?: MixedTransitionCurve.S_CURVE
        val transArr = ext.optJSONArray("transitions") ?: JSONArray()
        val transitions = buildList {
            for (i in 0 until transArr.length()) {
                val o = transArr.optJSONObject(i) ?: continue
                val cId = o.optString("curve", curveId)
                add(
                    MixedTrackTransitionCue(
                        fromTrackId = o.optString("from"),
                        toTrackId = o.optString("to"),
                        overlapMs = o.optLong("overlapMs", 4500L),
                        curve = MixedTransitionCurve.entries.firstOrNull { it.id == cId } ?: defaultCurve,
                        beatMatchEnabled = o.optBoolean("beatMatch", true),
                        camelotSyncEnabled = o.optBoolean("camelotSync", true),
                        cueOutMs = o.optLong("cueOutMs", -1L),
                        cueInMs = o.optLong("cueInMs", 0L)
                    )
                )
            }
        }
        MixedPlaylistConfig(
            playlistId = ext.optString("playlistId"),
            title = root.optString("title"),
            mixedModeEnabled = ext.optBoolean("mixedModeEnabled", true),
            defaultOverlapMs = ext.optLong("defaultOverlapMs", 4500L),
            defaultCurve = defaultCurve,
            transitions = transitions
        )
    }.getOrNull()

    private fun jsonToList(arr: JSONArray?): List<String> = buildList {
        if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
    }

    private fun sha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun httpGetText(urlStr: String, timeoutMs: Int): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", UA)
        }
        try {
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
