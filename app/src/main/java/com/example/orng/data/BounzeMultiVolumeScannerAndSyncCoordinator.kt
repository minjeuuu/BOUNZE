package com.example.orng.data

import android.content.Context
import android.os.Build
import android.os.StatFs
import android.os.storage.StorageManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Multi-Volume Storage Inspector (Internal / SD Card / USB OTG),
 * Conflict-Free Bidirectional Library Sync Diff Engine, and Offline Playlist Mutation Journal.
 */
object BounzeMultiVolumeScannerAndSyncCoordinator {

    private const val PREFS_NAME = "bounze_library_sync_journal_v1"

    data class StorageVolumeInfo(
        val id: String,
        val label: String,
        val rootPath: String,
        val isRemovable: Boolean,
        val freeBytes: Long,
        val totalBytes: Long,
    ) {
        val freeGbText: String get() = String.format(Locale.US, "%.1f GB free", freeBytes / (1024.0 * 1024.0 * 1024.0))
    }

    data class SyncDiffReport(
        val localOnlyIds: List<String>,
        val remoteOnlyIds: List<String>,
        val sharedIds: List<String>,
        val mergedCanonicalOrder: List<String>,
    )

    data class PlaylistMutationEntry(
        val timestampMs: Long,
        val playlistId: String,
        val action: String, // ADD, REMOVE, REORDER, RENAME
        val trackId: String,
        val payload: String = "",
    )

    /** Enumerates mounted internal storage, microSD cards, and USB OTG audio volumes safely. */
    fun discoverMountedVolumes(context: Context): List<StorageVolumeInfo> {
        val out = mutableListOf<StorageVolumeInfo>()
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (sm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                sm.storageVolumes.forEachIndexed { idx, vol ->
                    val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vol.directory else null
                    val path = dir?.absolutePath ?: if (idx == 0) "/storage/emulated/0" else ""
                    val (freeB, totalB) = if (path.isNotBlank() && File(path).exists()) {
                        runCatching {
                            val sf = StatFs(path)
                            sf.availableBytes to sf.totalBytes
                        }.getOrDefault(0L to 0L)
                    } else 0L to 0L
                    out.add(
                        StorageVolumeInfo(
                            id = vol.uuid ?: "vol_$idx",
                            label = vol.getDescription(context).ifBlank { if (vol.isRemovable) "SD / USB Audio" else "Internal Storage" },
                            rootPath = path,
                            isRemovable = vol.isRemovable,
                            freeBytes = freeB,
                            totalBytes = totalB,
                        ),
                    )
                }
            }
        }
        if (out.isEmpty()) {
            val f = context.filesDir
            val sf = runCatching { StatFs(f.absolutePath) }.getOrNull()
            out.add(
                StorageVolumeInfo(
                    id = "internal",
                    label = "Internal Storage",
                    rootPath = f.absolutePath,
                    isRemovable = false,
                    freeBytes = sf?.availableBytes ?: 0L,
                    totalBytes = sf?.totalBytes ?: 0L,
                ),
            )
        }
        return out
    }

    /** Computes a deterministic conflict-free union & diff between local and remote liked/playlist track IDs. */
    fun computeBidirectionalSyncDiff(
        localOrderedIds: List<String>,
        remoteOrderedIds: List<String>,
    ): SyncDiffReport {
        val localSet = localOrderedIds.toSet()
        val remoteSet = remoteOrderedIds.toSet()
        val localOnly = localOrderedIds.filter { it !in remoteSet }
        val remoteOnly = remoteOrderedIds.filter { it !in localSet }
        val shared = localOrderedIds.filter { it in remoteSet }
        val merged = (localOrderedIds + remoteOnly).distinct()
        return SyncDiffReport(
            localOnlyIds = localOnly,
            remoteOnlyIds = remoteOnly,
            sharedIds = shared,
            mergedCanonicalOrder = merged,
        )
    }

    /** Appends an offline playlist edit so changes replay cleanly once cloud sync reconnects. */
    fun recordOfflineMutation(context: Context, entry: PlaylistMutationEntry) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString("mutations", "[]")) }.getOrDefault(JSONArray())
        arr.put(
            JSONObject().apply {
                put("ts", entry.timestampMs)
                put("pid", entry.playlistId)
                put("act", entry.action)
                put("tid", entry.trackId)
                put("pay", entry.payload)
            },
        )
        // Cap journal at latest 400 mutations
        val trimmed = JSONArray()
        val start = (arr.length() - 400).coerceAtLeast(0)
        for (i in start until arr.length()) trimmed.put(arr.get(i))
        prefs.edit().putString("mutations", trimmed.toString()).apply()
    }

    fun readPendingMutations(context: Context): List<PlaylistMutationEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString("mutations", "[]") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PlaylistMutationEntry(
                    timestampMs = o.optLong("ts"),
                    playlistId = o.optString("pid"),
                    action = o.optString("act"),
                    trackId = o.optString("tid"),
                    payload = o.optString("pay"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clearPendingMutations(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().remove("mutations").apply()
    }
}
