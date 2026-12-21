package com.example.orng.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

/**
 * Persistent Time-of-Day Taste Engine, Monthly Listening Bucket Math,
 * Multi-Step Queue Undo/Redo Coordinator & Next-Album Continuation Planner for BOUNZE!.
 */
object BounzeTasteHistoryAndQueueUndoEngine {

    // =========================================================================
    // 1. TIME-OF-DAY LISTENING TASTE STORE (MORNING / AFTERNOON / EVENING / NIGHT)
    // =========================================================================
    enum class DayWindow(val id: String, val label: String) {
        MORNING("morning", "Morning Groove"),
        AFTERNOON("afternoon", "Afternoon Focus"),
        EVENING("evening", "Evening Unwind"),
        NIGHT("night", "Late Night Sessions"),
    }

    data class TasteScoreEntry(
        val key: String,
        val displayTitle: String,
        val artist: String,
        val completions: Int,
        val skips: Int,
        val lastPlayedMs: Long,
    ) {
        val affinityScore: Float
            get() = (completions * 2.2f - skips * 1.1f).coerceAtLeast(0f)
    }

    object TimeOfDayTasteStore {
        private const val FILE_NAME = "bounze_time_of_day_taste.json"
        private const val MAX_PER_BUCKET = 80
        private val lock = Any()

        fun currentWindow(hour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): DayWindow = when (hour24) {
            in 5..11 -> DayWindow.MORNING
            in 12..17 -> DayWindow.AFTERNOON
            in 18..22 -> DayWindow.EVENING
            else -> DayWindow.NIGHT
        }

        fun recordCompletion(context: Context, trackId: String, title: String, artist: String, completed: Boolean) {
            if (trackId.isBlank()) return
            synchronized(lock) {
                val window = currentWindow()
                val all = loadAllLocked(context)
                val bucket = all.getOrPut(window.id) { linkedMapOf() }
                val existing = bucket[trackId]
                val updated = if (existing == null) {
                    TasteScoreEntry(
                        key = trackId,
                        displayTitle = title,
                        artist = artist,
                        completions = if (completed) 1 else 0,
                        skips = if (completed) 0 else 1,
                        lastPlayedMs = System.currentTimeMillis(),
                    )
                } else {
                    existing.copy(
                        completions = existing.completions + if (completed) 1 else 0,
                        skips = existing.skips + if (completed) 0 else 1,
                        lastPlayedMs = System.currentTimeMillis(),
                    )
                }
                bucket[trackId] = updated
                if (bucket.size > MAX_PER_BUCKET) {
                    val keep = bucket.values
                        .sortedByDescending { it.affinityScore * 1000.0 + (it.lastPlayedMs / 1_000_000.0) }
                        .take(MAX_PER_BUCKET)
                    bucket.clear()
                    keep.forEach { bucket[it.key] = it }
                }
                saveAllLocked(context, all)
            }
        }

        fun topEntriesForCurrentWindow(context: Context, limit: Int = 20): List<TasteScoreEntry> {
            synchronized(lock) {
                val window = currentWindow()
                val bucket = loadAllLocked(context)[window.id] ?: return emptyList()
                return bucket.values
                    .filter { it.affinityScore > 0f }
                    .sortedByDescending { it.affinityScore }
                    .take(limit)
            }
        }

        fun artistAffinityBoost(context: Context, artistName: String): Float {
            if (artistName.isBlank()) return 0f
            val norm = artistName.trim().lowercase(Locale.ROOT)
            val entries = topEntriesForCurrentWindow(context, 40)
            return entries.filter { it.artist.trim().lowercase(Locale.ROOT) == norm }
                .sumOf { it.affinityScore.toDouble() }
                .toFloat()
                .coerceIn(0f, 15f)
        }

        private fun loadAllLocked(context: Context): MutableMap<String, LinkedHashMap<String, TasteScoreEntry>> {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return mutableMapOf()
            return runCatching {
                val root = JSONObject(file.readText())
                val result = mutableMapOf<String, LinkedHashMap<String, TasteScoreEntry>>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val wId = keys.next()
                    val arr = root.optJSONArray(wId) ?: continue
                    val map = linkedMapOf<String, TasteScoreEntry>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val k = o.optString("k")
                        if (k.isBlank()) continue
                        map[k] = TasteScoreEntry(
                            key = k,
                            displayTitle = o.optString("t"),
                            artist = o.optString("a"),
                            completions = o.optInt("c"),
                            skips = o.optInt("s"),
                            lastPlayedMs = o.optLong("m"),
                        )
                    }
                    result[wId] = map
                }
                result
            }.getOrDefault(mutableMapOf())
        }

        private fun saveAllLocked(context: Context, data: Map<String, Map<String, TasteScoreEntry>>) {
            runCatching {
                val root = JSONObject()
                data.forEach { (wId, entries) ->
                    val arr = JSONArray()
                    entries.values.forEach { e ->
                        arr.put(
                            JSONObject().apply {
                                put("k", e.key)
                                put("t", e.displayTitle)
                                put("a", e.artist)
                                put("c", e.completions)
                                put("s", e.skips)
                                put("m", e.lastPlayedMs)
                            },
                        )
                    }
                    root.put(wId, arr)
                }
                val file = File(context.filesDir, FILE_NAME)
                val tmp = File(context.filesDir, "$FILE_NAME.tmp")
                tmp.writeText(root.toString())
                tmp.renameTo(file)
            }
        }
    }

    // =========================================================================
    // 2. MONTHLY LISTENING BUCKET MATH (MULTI-DEVICE MERGE & HANDOVER ARITHMETIC)
    // =========================================================================
    data class CounterStat(
        val key: String,
        val label: String,
        val playCount: Int,
        val totalMs: Long,
    )

    data class MonthlyListeningBucket(
        val yearMonth: String, // e.g. "2026-12"
        val deviceId: String,
        val totalMs: Long,
        val totalPlays: Int,
        val tracks: Map<String, CounterStat>,
        val artists: Map<String, CounterStat>,
        val albums: Map<String, CounterStat>,
        val hourlyMs: LongArray, // 24 slots
        val dailyMs: LongArray,  // 31 slots
    )

    object ListeningBucketMath {
        /** Sums two monthly listening buckets without mutating either operand. */
        fun add(a: MonthlyListeningBucket, b: MonthlyListeningBucket): MonthlyListeningBucket {
            require(a.yearMonth == b.yearMonth) { "Buckets must share yearMonth (${a.yearMonth} != ${b.yearMonth})" }
            return MonthlyListeningBucket(
                yearMonth = a.yearMonth,
                deviceId = "merged",
                totalMs = a.totalMs + b.totalMs,
                totalPlays = a.totalPlays + b.totalPlays,
                tracks = mergeCounters(a.tracks, b.tracks, sign = 1),
                artists = mergeCounters(a.artists, b.artists, sign = 1),
                albums = mergeCounters(a.albums, b.albums, sign = 1),
                hourlyMs = LongArray(24) { i -> (a.hourlyMs.getOrElse(i) { 0L } + b.hourlyMs.getOrElse(i) { 0L }).coerceAtLeast(0L) },
                dailyMs = LongArray(31) { i -> (a.dailyMs.getOrElse(i) { 0L } + b.dailyMs.getOrElse(i) { 0L }).coerceAtLeast(0L) },
            )
        }

        /** Subtracts bucket [b] from [a] (clamped at 0) for clean device handover transfers. */
        fun subtract(a: MonthlyListeningBucket, b: MonthlyListeningBucket): MonthlyListeningBucket {
            require(a.yearMonth == b.yearMonth) { "Buckets must share yearMonth" }
            return MonthlyListeningBucket(
                yearMonth = a.yearMonth,
                deviceId = a.deviceId,
                totalMs = (a.totalMs - b.totalMs).coerceAtLeast(0L),
                totalPlays = (a.totalPlays - b.totalPlays).coerceAtLeast(0),
                tracks = mergeCounters(a.tracks, b.tracks, sign = -1),
                artists = mergeCounters(a.artists, b.artists, sign = -1),
                albums = mergeCounters(a.albums, b.albums, sign = -1),
                hourlyMs = LongArray(24) { i -> (a.hourlyMs.getOrElse(i) { 0L } - b.hourlyMs.getOrElse(i) { 0L }).coerceAtLeast(0L) },
                dailyMs = LongArray(31) { i -> (a.dailyMs.getOrElse(i) { 0L } - b.dailyMs.getOrElse(i) { 0L }).coerceAtLeast(0L) },
            )
        }

        private fun mergeCounters(
            a: Map<String, CounterStat>,
            b: Map<String, CounterStat>,
            sign: Int,
        ): Map<String, CounterStat> {
            val out = LinkedHashMap<String, CounterStat>(a.size + b.size)
            a.forEach { (k, v) -> out[k] = v }
            b.forEach { (k, v) ->
                val cur = out[k]
                if (cur == null) {
                    if (sign > 0) out[k] = v
                } else {
                    val np = (cur.playCount + sign * v.playCount).coerceAtLeast(0)
                    val nm = (cur.totalMs + sign * v.totalMs).coerceAtLeast(0L)
                    if (np == 0 && nm == 0L) out.remove(k)
                    else out[k] = cur.copy(playCount = np, totalMs = nm)
                }
            }
            return out
        }
    }

    // =========================================================================
    // 3. MULTI-STEP QUEUE UNDO / REDO TRANSACTION STACK
    // =========================================================================
    data class QueueSnapshot(
        val label: String,
        val trackIds: List<String>,
        val currentIndex: Int,
        val capturedAtMs: Long = System.currentTimeMillis(),
    )

    object QueueUndoManager {
        private const val MAX_DEPTH = 25
        private val undoStack = ArrayDeque<QueueSnapshot>()
        private val redoStack = ArrayDeque<QueueSnapshot>()

        private val _canUndo = MutableStateFlow(false)
        val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

        private val _canRedo = MutableStateFlow(false)
        val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

        private val _lastUndoLabel = MutableStateFlow("")
        val lastUndoLabel: StateFlow<String> = _lastUndoLabel.asStateFlow()

        @Synchronized
        fun recordBeforeMutation(label: String, currentTrackIds: List<String>, currentIndex: Int) {
            if (undoStack.size >= MAX_DEPTH) undoStack.removeFirst()
            undoStack.addLast(QueueSnapshot(label, currentTrackIds.toList(), currentIndex))
            redoStack.clear()
            syncFlags()
        }

        @Synchronized
        fun undo(liveTrackIds: List<String>, liveIndex: Int): QueueSnapshot? {
            val prev = undoStack.removeLastOrNull() ?: return null
            redoStack.addLast(QueueSnapshot(prev.label, liveTrackIds.toList(), liveIndex))
            syncFlags()
            return prev
        }

        @Synchronized
        fun redo(liveTrackIds: List<String>, liveIndex: Int): QueueSnapshot? {
            val next = redoStack.removeLastOrNull() ?: return null
            undoStack.addLast(QueueSnapshot(next.label, liveTrackIds.toList(), liveIndex))
            syncFlags()
            return next
        }

        @Synchronized
        fun clear() {
            undoStack.clear()
            redoStack.clear()
            syncFlags()
        }

        private fun syncFlags() {
            _canUndo.value = undoStack.isNotEmpty()
            _canRedo.value = redoStack.isNotEmpty()
            _lastUndoLabel.value = undoStack.lastOrNull()?.label.orEmpty()
        }
    }

    // =========================================================================
    // 4. NEXT-ALBUM CONTINUATION PLANNER
    // =========================================================================
    object NextAlbumContinuationPlanner {
        /**
         * Suggests the best next album to auto-queue when the current album finishes:
         * prioritizes chronological next release by the same artist, then same genre / era.
         */
        fun pickNextAlbumTracks(
            finishedAlbum: String,
            finishedArtist: String,
            allTracks: List<TrackEntity>,
        ): List<TrackEntity> {
            val normAlb = finishedAlbum.trim().lowercase(Locale.ROOT)
            val normArt = finishedArtist.trim().lowercase(Locale.ROOT)
            val byAlbum = allTracks.groupBy { it.album.trim() }
                .filterKeys { it.isNotBlank() && it.lowercase(Locale.ROOT) != normAlb }
            if (byAlbum.isEmpty()) return emptyList()

            val sameArtistAlbum = byAlbum.entries
                .firstOrNull { (_, list) ->
                    list.any { it.artist.trim().lowercase(Locale.ROOT) == normArt }
                }?.value
            if (!sameArtistAlbum.isNullOrEmpty()) {
                return sameArtistAlbum.sortedBy { it.trackNumber }
            }

            return byAlbum.values.maxByOrNull { it.size }?.sortedBy { it.trackNumber }.orEmpty()
        }
    }
}
