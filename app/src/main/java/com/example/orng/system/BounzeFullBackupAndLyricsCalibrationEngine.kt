package com.example.orng.system

import android.content.Context
import android.os.Environment
import com.example.orng.audio.BounzeAudiophileDspAndDsdSuite
import com.example.orng.online.BounzeWebDavNasLibraryEngine
import com.example.orng.ui.studio.BounzeAdvancedSettingsPrefs
import com.example.orng.ui.studio.BounzeSmartMascotMoodEngine
import org.json.JSONObject
import java.io.File

/**
 * Full `.bounze` JSON Backup/Restore Archive & Per-Track Millisecond Lyrics Sync Calibration Store.
 *
 * Persists and restores user settings, mascot wardrobe, Discord RPC templates, audiophile DAC/DSD
 * preferences, WebDAV NAS profile (password omitted by default for safety), and per-track lyric
 * sync millisecond offsets & chorus jump timestamps.
 */
object BounzeFullBackupAndLyricsCalibrationEngine {

    private const val PREF_OFFSETS = "bounze_lyrics_sync_offsets"
    private const val PREF_CHORUS = "bounze_chorus_bookmarks"

    // =========================================================================
    // 1. PER-TRACK LYRICS MILLISECOND SYNC OFFSET & CHORUS BOOKMARKS
    // =========================================================================
    fun getLyricsOffsetMs(context: Context, trackKey: String): Long {
        if (trackKey.isBlank()) return 0L
        return context.getSharedPreferences(PREF_OFFSETS, Context.MODE_PRIVATE)
            .getLong(trackKey, 0L)
            .coerceIn(-15_000L, 15_000L)
    }

    fun setLyricsOffsetMs(context: Context, trackKey: String, offsetMs: Long) {
        if (trackKey.isBlank()) return
        context.getSharedPreferences(PREF_OFFSETS, Context.MODE_PRIVATE).edit()
            .putLong(trackKey, offsetMs.coerceIn(-15_000L, 15_000L))
            .apply()
    }

    fun nudgeLyricsOffsetMs(context: Context, trackKey: String, deltaMs: Long): Long {
        val next = (getLyricsOffsetMs(context, trackKey) + deltaMs).coerceIn(-15_000L, 15_000L)
        setLyricsOffsetMs(context, trackKey, next)
        return next
    }

    fun saveChorusBookmarkMs(context: Context, trackKey: String, chorusMs: Long) {
        if (trackKey.isBlank() || chorusMs < 0L) return
        context.getSharedPreferences(PREF_CHORUS, Context.MODE_PRIVATE).edit()
            .putLong(trackKey, chorusMs)
            .apply()
    }

    fun getChorusBookmarkMs(context: Context, trackKey: String): Long? {
        if (trackKey.isBlank()) return null
        val sp = context.getSharedPreferences(PREF_CHORUS, Context.MODE_PRIVATE)
        return if (sp.contains(trackKey)) sp.getLong(trackKey, 0L) else null
    }

    // =========================================================================
    // 2. COMPLETE `.bounze` BACKUP EXPORT & RESTORE
    // =========================================================================
    fun exportFullBackupArchive(context: Context, includeWebDavPassword: Boolean = false): File? = runCatching {
        val rpc = BounzeAdvancedSettingsPrefs.loadDiscordRpc(context)
        val audio = BounzeAdvancedSettingsPrefs.loadAudiophilePrefs(context)
        val dav = BounzeWebDavNasLibraryEngine.loadConfig(context)
        val mascot = BounzeSmartMascotMoodEngine.loadWardrobe(context)
        val offsetsMap = context.getSharedPreferences(PREF_OFFSETS, Context.MODE_PRIVATE).all
        val chorusMap = context.getSharedPreferences(PREF_CHORUS, Context.MODE_PRIVATE).all

        val root = JSONObject().apply {
            put("app", "BOUNZE!")
            put("schemaVersion", 2)
            put("exportedAtMs", System.currentTimeMillis())
            put("cacheCeilingMb", BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.getMaxCeilingMb(context))
            put(
                "discordRpc",
                JSONObject().apply {
                    put("templateId", rpc.templateId)
                    put("showAlbumArt", rpc.showAlbumArt)
                    put("showTimestamps", rpc.showTimestamps)
                    put("showCodecSpec", rpc.showCodecSpec)
                    put("showBounzeButton", rpc.showBounzeButton)
                    put("customStatusPrefix", rpc.customStatusPrefix)
                    put("scrobbleThresholdPct", rpc.scrobbleThresholdPct)
                },
            )
            put(
                "audiophile",
                JSONObject().apply {
                    put("dsdPlaybackMode", audio.dsdPlaybackMode)
                    put("crossfadeCurve", audio.crossfadeCurve)
                    put("dolbySpatializerEnabled", audio.dolbySpatializerEnabled)
                    put("usbDirectExclusive", audio.usbDirectExclusive)
                    put("replayGainPreampDb", audio.replayGainPreampDb.toDouble())
                },
            )
            put(
                "webdav",
                JSONObject().apply {
                    put("serverUrl", dav.serverUrl)
                    put("username", dav.username)
                    if (includeWebDavPassword) put("password", dav.password)
                    put("rootPath", dav.rootPath)
                    put("displayName", dav.displayName)
                },
            )
            put(
                "mascotWardrobe",
                JSONObject().apply {
                    put("bodyHex", mascot.first.value.toLong())
                    put("accentHex", mascot.second.value.toLong())
                    put("propId", mascot.third.id)
                },
            )
            put("lyricsOffsetsMs", JSONObject().apply { offsetsMap.forEach { (k, v) -> if (v is Number) put(k, v.toLong()) } })
            put("chorusBookmarksMs", JSONObject().apply { chorusMap.forEach { (k, v) -> if (v is Number) put(k, v.toLong()) } })
        }

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val outDir = File(dir, "BOUNZE_Backups").apply { mkdirs() }
        val outFile = File(outDir, "bounze_backup_${System.currentTimeMillis()}.bounze.json")
        outFile.writeText(root.toString(2))
        outFile
    }.getOrNull()

    fun restoreFromBackupJson(context: Context, jsonText: String): Boolean = runCatching {
        val root = JSONObject(jsonText)
        if (!root.optString("app").startsWith("BOUNZE")) return@runCatching false

        val ceiling = root.optInt("cacheCeilingMb", -1)
        if (ceiling >= 128) {
            BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.setMaxCeilingMb(context, ceiling)
        }

        root.optJSONObject("discordRpc")?.let { j ->
            BounzeAdvancedSettingsPrefs.saveDiscordRpc(
                context,
                BounzeAdvancedSettingsPrefs.DiscordRpcTemplateConfig(
                    templateId = j.optString("templateId", "editorial"),
                    showAlbumArt = j.optBoolean("showAlbumArt", true),
                    showTimestamps = j.optBoolean("showTimestamps", true),
                    showCodecSpec = j.optBoolean("showCodecSpec", true),
                    showBounzeButton = j.optBoolean("showBounzeButton", true),
                    customStatusPrefix = j.optString("customStatusPrefix", "Listening on BOUNZE!"),
                    scrobbleThresholdPct = j.optInt("scrobbleThresholdPct", 50),
                ),
            )
        }

        root.optJSONObject("audiophile")?.let { j ->
            BounzeAdvancedSettingsPrefs.saveAudiophilePrefs(
                context,
                BounzeAdvancedSettingsPrefs.AudiophileSignalPrefs(
                    dsdPlaybackMode = j.optString("dsdPlaybackMode", "FIR_PCM_176K"),
                    crossfadeCurve = j.optString("crossfadeCurve", "EQUAL_POWER"),
                    dolbySpatializerEnabled = j.optBoolean("dolbySpatializerEnabled", true),
                    usbDirectExclusive = j.optBoolean("usbDirectExclusive", false),
                    replayGainPreampDb = j.optDouble("replayGainPreampDb", 0.0).toFloat(),
                ),
            )
        }

        root.optJSONObject("lyricsOffsetsMs")?.let { j ->
            val ed = context.getSharedPreferences(PREF_OFFSETS, Context.MODE_PRIVATE).edit()
            val keys = j.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ed.putLong(k, j.optLong(k, 0L))
            }
            ed.apply()
        }

        root.optJSONObject("chorusBookmarksMs")?.let { j ->
            val ed = context.getSharedPreferences(PREF_CHORUS, Context.MODE_PRIVATE).edit()
            val keys = j.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ed.putLong(k, j.optLong(k, 0L))
            }
            ed.apply()
        }
        true
    }.getOrDefault(false)
}
