package com.music.bitchord.ui.bounze.fusion

import android.content.Context
import android.os.Environment
import org.json.JSONObject
import java.io.File

/**
 * Full `.bounze` JSON Backup/Restore Archive & Per-Track Millisecond Lyrics Sync Calibration Store.
 */
object BounzeFullBackupAndLyricsCalibrationEngine {

    private const val PREF_OFFSETS = "bounze_lyrics_sync_offsets"
    private const val PREF_CHORUS = "bounze_chorus_bookmarks"
    private const val PREF_MASCOT = "bounze_mascot_108_vault"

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

    fun exportFullBackupArchive(context: Context, includeWebDavPassword: Boolean = false): File? = runCatching {
        val dav = BounzeWebDavNasLibraryEngine.loadConfig(context)
        val mascotSp = context.getSharedPreferences(PREF_MASCOT, Context.MODE_PRIVATE)
        val offsetsMap = context.getSharedPreferences(PREF_OFFSETS, Context.MODE_PRIVATE).all
        val chorusMap = context.getSharedPreferences(PREF_CHORUS, Context.MODE_PRIVATE).all

        val root = JSONObject().apply {
            put("app", "BOUNZE!")
            put("schemaVersion", 3)
            put("exportedAtMs", System.currentTimeMillis())
            put("cacheCeilingMb", BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.getMaxCeilingMb(context))
            put("equippedMascotId", mascotSp.getString("equipped_id", "bounzy_1"))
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
        val mascotId = root.optString("equippedMascotId", "")
        if (mascotId.isNotBlank()) {
            context.getSharedPreferences(PREF_MASCOT, Context.MODE_PRIVATE).edit().putString("equipped_id", mascotId).apply()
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
