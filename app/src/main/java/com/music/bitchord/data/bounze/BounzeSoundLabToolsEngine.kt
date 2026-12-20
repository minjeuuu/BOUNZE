package com.music.bitchord.data.bounze

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class CamelotKeySpec(
    val code: String,
    val musicalName: String,
    val number: Int,
    val mode: Char,
    val accentHex: Long,
) {
    fun compatibleNeighbors(): List<Pair<String, String>> {
        val prevNum = if (number == 1) 12 else number - 1
        val nextNum = if (number == 12) 1 else number + 1
        val boostNum = ((number + 1) % 12) + 1
        val relMode = if (mode == 'A') 'B' else 'A'
        return listOf(
            "SAME KEY" to "$number$mode",
            "SMOOTH -1" to "$prevNum$mode",
            "SMOOTH +1" to "$nextNum$mode",
            "RELATIVE" to "$number$relMode",
            "ENERGY +2" to "$boostNum$mode",
        )
    }
}

@Immutable
data class CollectorVaultItem(
    val id: String,
    val title: String,
    val artist: String,
    val format: String,
    val pressingNote: String,
    val catalogCode: String,
    val rating: Int = 5,
    val addedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Backing engine for BOUNZE! Sound Lab:
 * - Rolling real-time BPM tap analyzer with stability scoring
 * - Full 24-key Camelot harmonic wheel catalog for DJ mixing & mashups
 * - Persistent Physical Collector Vault (Vinyl LP, Cassette, CD, MiniDisc)
 */
object BounzeSoundLabToolsEngine {

    private const val PREFS_VAULT = "bounze_collector_vault_v1"
    private const val KEY_ITEMS = "vault_items_json"

    val camelotWheel: List<CamelotKeySpec> = listOf(
        CamelotKeySpec("1A", "Ab Minor", 1, 'A', 0xFFCCFF00),
        CamelotKeySpec("2A", "Eb Minor", 2, 'A', 0xFF8CFF9B),
        CamelotKeySpec("3A", "Bb Minor", 3, 'A', 0xFF5EEAD4),
        CamelotKeySpec("4A", "F Minor", 4, 'A', 0xFF7CD4FF),
        CamelotKeySpec("5A", "C Minor", 5, 'A', 0xFF93C5FD),
        CamelotKeySpec("6A", "G Minor", 6, 'A', 0xFFC7B8FF),
        CamelotKeySpec("7A", "D Minor", 7, 'A', 0xFFF0ABFC),
        CamelotKeySpec("8A", "A Minor", 8, 'A', 0xFFFF9DE2),
        CamelotKeySpec("9A", "E Minor", 9, 'A', 0xFFFF6B6B),
        CamelotKeySpec("10A", "B Minor", 10, 'A', 0xFFFFB58A),
        CamelotKeySpec("11A", "F# Minor", 11, 'A', 0xFFFFD84D),
        CamelotKeySpec("12A", "Db Minor", 12, 'A', 0xFFE2FF66),
        CamelotKeySpec("1B", "B Major", 1, 'B', 0xFFCCFF00),
        CamelotKeySpec("2B", "F# Major", 2, 'B', 0xFF8CFF9B),
        CamelotKeySpec("3B", "Db Major", 3, 'B', 0xFF5EEAD4),
        CamelotKeySpec("4B", "Ab Major", 4, 'B', 0xFF7CD4FF),
        CamelotKeySpec("5B", "Eb Major", 5, 'B', 0xFF93C5FD),
        CamelotKeySpec("6B", "Bb Major", 6, 'B', 0xFFC7B8FF),
        CamelotKeySpec("7B", "F Major", 7, 'B', 0xFFF0ABFC),
        CamelotKeySpec("8B", "C Major", 8, 'B', 0xFFFF9DE2),
        CamelotKeySpec("9B", "G Major", 9, 'B', 0xFFFF6B6B),
        CamelotKeySpec("10B", "D Major", 10, 'B', 0xFFFFB58A),
        CamelotKeySpec("11B", "A Major", 11, 'B', 0xFFFFD84D),
        CamelotKeySpec("12B", "E Major", 12, 'B', 0xFFE2FF66),
    )

    fun computeTapBpm(timestampsMs: List<Long>): Pair<Int, Int> {
        if (timestampsMs.size < 2) return 0 to 0
        val recent = timestampsMs.takeLast(12)
        val diffs = buildList {
            for (i in 1 until recent.size) {
                val d = recent[i] - recent[i - 1]
                if (d in 180L..2200L) add(d)
            }
        }
        if (diffs.isEmpty()) return 0 to 0
        val mean = diffs.average()
        val bpm = (60_000.0 / mean).roundToInt().coerceIn(35, 260)
        val avgDev = diffs.map { abs(it - mean) }.average()
        val stability = (100.0 - (avgDev / mean) * 260.0).roundToInt().coerceIn(25, 100)
        return bpm to stability
    }

    fun loadVault(context: Context): List<CollectorVaultItem> {
        val raw = context.getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null)
            .orEmpty()
        if (raw.isBlank()) return defaultStarterVault()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        CollectorVaultItem(
                            id = o.optString("id", "v_$i"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            format = o.optString("format", "Vinyl LP"),
                            pressingNote = o.optString("note"),
                            catalogCode = o.optString("cat", "BNZ-00${i + 1}"),
                            rating = o.optInt("rating", 5).coerceIn(1, 5),
                            addedAtMs = o.optLong("added", 0L),
                        ),
                    )
                }
            }.ifEmpty { defaultStarterVault() }
        }.getOrDefault(defaultStarterVault())
    }

    fun saveVault(context: Context, items: List<CollectorVaultItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("artist", item.artist)
                    put("format", item.format)
                    put("note", item.pressingNote)
                    put("cat", item.catalogCode)
                    put("rating", item.rating)
                    put("added", item.addedAtMs)
                },
            )
        }
        context.getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
    }

    private fun defaultStarterVault(): List<CollectorVaultItem> = listOf(
        CollectorVaultItem(
            id = "vault_1",
            title = "Midnight Pressing Vol. 1",
            artist = "BOUNZE! Studio",
            format = "Vinyl LP",
            pressingNote = "180g Acid Lime Splatter, Gatefold",
            catalogCode = "BNZ-LP-001",
            rating = 5,
        ),
        CollectorVaultItem(
            id = "vault_2",
            title = "Chrome Bias Sessions",
            artist = "Analog Tape Club",
            format = "Cassette",
            pressingNote = "Type II CrO2 Clear Shell",
            catalogCode = "BNZ-CS-014",
            rating = 5,
        ),
    )
}
