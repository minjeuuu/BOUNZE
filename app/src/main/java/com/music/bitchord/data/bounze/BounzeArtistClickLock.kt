package com.music.bitchord.data.bounze

import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class LockedArtistSelection(
    val browseId: String,
    val displayName: String,
    val thumbnailUrl: String? = null,
    val selectedAtMs: Long = System.currentTimeMillis()
)

object BounzeArtistClickLock {

    private const val SELECTION_TTL_MS = 10L * 60L * 1000L
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}]+")
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val validChannelIdRegex = Regex("^(UC[A-Za-z0-9_-]{20,}|MPAD[A-Za-z0-9_-]{10,}|FEmusic_library_privately_owned_artist_detail[A-Za-z0-9_-]*)$")

    private val lockedByName = ConcurrentHashMap<String, LockedArtistSelection>()
    private val lockedById = ConcurrentHashMap<String, LockedArtistSelection>()

    @Volatile
    private var lastTappedSelection: LockedArtistSelection? = null

    fun normalizeStrict(name: String): String {
        val decomposed = Normalizer.normalize(name.trim(), Normalizer.Form.NFKD)
        val stripped = diacriticsRegex.replace(decomposed, "")
        return nonWordRegex.replace(stripped.lowercase(Locale.US), " ").trim()
    }

    fun compactStrict(name: String): String =
        normalizeStrict(name).replace(" ", "")

    fun isValidArtistBrowseId(browseId: String?): Boolean {
        if (browseId.isNullOrBlank()) return false
        return validChannelIdRegex.matches(browseId.trim())
    }

    fun recordArtistTap(displayName: String, browseId: String?, thumbnailUrl: String? = null) {
        val cleanName = displayName.trim()
        val cleanId = browseId?.trim().orEmpty()
        if (cleanName.isEmpty() || !isValidArtistBrowseId(cleanId)) return
        val entry = LockedArtistSelection(
            browseId = cleanId,
            displayName = cleanName,
            thumbnailUrl = thumbnailUrl?.takeIf { it.isNotBlank() }
        )
        lockedById[cleanId] = entry
        lockedByName[compactStrict(cleanName)] = entry
        lastTappedSelection = entry
    }

    fun resolveLockedBrowseId(artistName: String, passedBrowseId: String?): String? {
        if (isValidArtistBrowseId(passedBrowseId)) {
            return passedBrowseId!!.trim()
        }
        val now = System.currentTimeMillis()
        val targetCompact = compactStrict(artistName)
        lockedByName[targetCompact]?.let { cached ->
            if (now - cached.selectedAtMs <= SELECTION_TTL_MS) {
                return cached.browseId
            }
        }
        lastTappedSelection?.let { recent ->
            if (now - recent.selectedAtMs <= 30_000L && compactStrict(recent.displayName) == targetCompact) {
                return recent.browseId
            }
        }
        return null
    }

    fun isExactArtistNameMatch(requestedName: String, candidateName: String): Boolean {
        val reqNorm = normalizeStrict(requestedName)
        val candNorm = normalizeStrict(candidateName)
        if (reqNorm.isEmpty() || candNorm.isEmpty()) return false
        if (reqNorm == candNorm) return true
        val reqCompact = reqNorm.replace(" ", "")
        val candCompact = candNorm.replace(" ", "")
        if (reqCompact == candCompact) return true
        val candStrippedTopic = normalizeStrict(
            candidateName.replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
        )
        return reqNorm == candStrippedTopic || reqCompact == candStrippedTopic.replace(" ", "")
    }

    fun <T> pickStrictArtistCandidate(
        requestedName: String,
        preferredBrowseId: String?,
        candidates: List<T>,
        idSelector: (T) -> String?,
        nameSelector: (T) -> String
    ): T? {
        if (candidates.isEmpty()) return null
        val lockedId = resolveLockedBrowseId(requestedName, preferredBrowseId)
        if (!lockedId.isNullOrBlank()) {
            candidates.firstOrNull { idSelector(it)?.trim() == lockedId }?.let { return it }
        }
        candidates.firstOrNull {
            isValidArtistBrowseId(idSelector(it)) && isExactArtistNameMatch(requestedName, nameSelector(it))
        }?.let { return it }
        candidates.firstOrNull {
            isExactArtistNameMatch(requestedName, nameSelector(it))
        }?.let { return it }
        return null
    }
}
