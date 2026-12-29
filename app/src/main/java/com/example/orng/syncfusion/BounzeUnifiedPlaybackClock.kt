package com.example.orng.syncfusion

/**
 * Sample-accurate unified playback & lyrics clock for BOUNZE!.
 * Tracks exactly how much audio written to the output pipeline has been heard by the listener,
 * accounting for buffer latency, tempo changes, pauses, and crossfade handoffs so seekbars,
 * synced lyrics, and notification lyric tickers share one drift-free clock.
 */
class BounzeUnifiedPlaybackClock {

    private class TrackPlace(
        val serial: Long,
        val atHeardMs: Double,
        val trackId: String,
        var positionMs: Double
    )

    private val lock = Any()
    private var totalTakenMs = 0.0
    private val frameMarks = LongArray(MAX_MARKS)
    private val musicMarks = DoubleArray(MAX_MARKS)
    private var head = 0
    private var count = 1
    private val places = ArrayDeque<TrackPlace>()
    private var serial = 0L

    fun takenMs(): Double = synchronized(lock) { totalTakenMs }

    fun recordAudioTaken(durationMs: Double) = synchronized(lock) {
        if (durationMs > 0.0) totalTakenMs += durationMs
    }

    fun recordFramesWritten(totalFrames: Long, upToMusicMs: Double) = synchronized(lock) {
        val last = (head + count - 1) % MAX_MARKS
        if (totalFrames <= frameMarks[last]) return@synchronized
        val clamped = upToMusicMs.coerceIn(musicMarks[last], maxOf(musicMarks[last], totalTakenMs))
        if (count == MAX_MARKS) {
            head = (head + 1) % MAX_MARKS
            count--
        }
        val slot = (head + count) % MAX_MARKS
        frameMarks[slot] = totalFrames
        musicMarks[slot] = clamped
        count++
    }

    fun onBufferFlushed() = synchronized(lock) {
        head = 0
        count = 1
        frameMarks[0] = 0L
        musicMarks[0] = totalTakenMs
    }

    fun heardMusicMs(playedFrames: Long): Double = synchronized(lock) {
        for (k in count - 1 downTo 0) {
            val before = (head + k) % MAX_MARKS
            if (frameMarks[before] > playedFrames) continue
            if (k == count - 1) return@synchronized musicMarks[before]
            val after = (before + 1) % MAX_MARKS
            val span = (frameMarks[after] - frameMarks[before]).coerceAtLeast(1L)
            val frac = (playedFrames - frameMarks[before]).toDouble() / span.toDouble()
            return@synchronized musicMarks[before] + (musicMarks[after] - musicMarks[before]) * frac
        }
        musicMarks[head]
    }

    fun markTrackPosition(trackId: String, positionMs: Double): Long = synchronized(lock) {
        val id = ++serial
        places.addLast(TrackPlace(id, totalTakenMs, trackId, positionMs))
        if (places.size > MAX_PLACES) places.removeFirst()
        id
    }

    fun recordDroppedDuration(droppedMs: Double) = synchronized(lock) {
        if (droppedMs <= 0.0) return@synchronized
        val last = places.lastOrNull() ?: return@synchronized
        if (last.atHeardMs == totalTakenMs) {
            last.positionMs += droppedMs
        } else {
            places.addLast(
                TrackPlace(
                    serial = last.serial,
                    atHeardMs = totalTakenMs,
                    trackId = last.trackId,
                    positionMs = last.positionMs + (totalTakenMs - last.atHeardMs) + droppedMs
                )
            )
            if (places.size > MAX_PLACES) places.removeFirst()
        }
    }

    fun lastMarkSerial(): Long = synchronized(lock) { serial }

    fun positionInTrack(trackId: String, playedFrames: Long, sinceSerial: Long = 0L): Long? = synchronized(lock) {
        val heard = heardMusicMs(playedFrames)
        val matching = places.filter { it.trackId == trackId && it.serial > sinceSerial }
        val active = matching.lastOrNull { it.atHeardMs <= heard } ?: matching.firstOrNull() ?: return@synchronized null
        (active.positionMs + (heard - active.atHeardMs).coerceAtLeast(0.0)).toLong()
    }

    companion object {
        private const val MAX_MARKS = 1024
        private const val MAX_PLACES = 16
    }
}

/**
 * Live synced lyric line selector driven directly by [BounzeUnifiedPlaybackClock],
 * supporting both on-screen highlight timing and live notification subtitle updates.
 */
object BounzeLyricClockTicker {
    data class TimedLine(val timeMs: Long, val text: String)

    fun activeLineIndex(lines: List<TimedLine>, heardPositionMs: Long, offsetMs: Long = 0L): Int {
        if (lines.isEmpty()) return -1
        val target = heardPositionMs + offsetMs
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= target) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    fun nextLineDelayMs(lines: List<TimedLine>, currentIndex: Int, heardPositionMs: Long, tempo: Float = 1f): Long? {
        val next = lines.getOrNull(currentIndex + 1) ?: return null
        val delta = (next.timeMs - heardPositionMs).coerceAtLeast(16L)
        val rate = tempo.coerceIn(0.5f, 2.0f)
        return (delta / rate).toLong().coerceAtLeast(16L)
    }
}
