package com.music.bitchord.data.bounze

import java.text.Normalizer
import java.util.Locale

object ArtistIdentityGuard {

    enum class ScriptFamily {
        CJK,
        HANGUL,
        CYRILLIC,
        ARABIC,
        DEVANAGARI,
        THAI,
        LATIN_OR_OTHER
    }

    data class CatalogSignature(
        val dominantScript: ScriptFamily,
        val dominantScriptRatio: Float,
        val knownLabels: Set<String>,
        val totalReleases: Int
    )

    fun normalizeText(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKC)
        return decomposed
            .lowercase(Locale.ROOT)
            .replace(Regex("[\\p{Punct}\\s]+"), " ")
            .trim()
    }

    fun compactAlphaNum(input: String?): String {
        if (input.isNullOrBlank()) return ""
        return Normalizer.normalize(input, Normalizer.Form.NFKC)
            .filter { it.isLetterOrDigit() }
            .lowercase(Locale.ROOT)
    }

    fun detectDominantScript(text: String?): ScriptFamily {
        if (text.isNullOrBlank()) return ScriptFamily.LATIN_OR_OTHER
        var cjk = 0
        var hangul = 0
        var cyrillic = 0
        var arabic = 0
        var devanagari = 0
        var thai = 0
        var latin = 0

        for (ch in text) {
            when (Character.UnicodeBlock.of(ch)) {
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A,
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B,
                Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS,
                Character.UnicodeBlock.HIRAGANA,
                Character.UnicodeBlock.KATAKANA -> cjk++
                Character.UnicodeBlock.HANGUL_SYLLABLES,
                Character.UnicodeBlock.HANGUL_JAMO,
                Character.UnicodeBlock.HANGUL_COMPATIBILITY_JAMO -> hangul++
                Character.UnicodeBlock.CYRILLIC,
                Character.UnicodeBlock.CYRILLIC_SUPPLEMENTARY -> cyrillic++
                Character.UnicodeBlock.ARABIC,
                Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_A,
                Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_B -> arabic++
                Character.UnicodeBlock.DEVANAGARI -> devanagari++
                Character.UnicodeBlock.THAI -> thai++
                else -> if (ch.isLetter()) latin++
            }
        }

        val maxCount = maxOf(cjk, hangul, cyrillic, arabic, devanagari, thai, latin)
        if (maxCount == 0) return ScriptFamily.LATIN_OR_OTHER
        return when (maxCount) {
            cjk -> ScriptFamily.CJK
            hangul -> ScriptFamily.HANGUL
            cyrillic -> ScriptFamily.CYRILLIC
            arabic -> ScriptFamily.ARABIC
            devanagari -> ScriptFamily.DEVANAGARI
            thai -> ScriptFamily.THAI
            else -> ScriptFamily.LATIN_OR_OTHER
        }
    }

    fun matchesCanonicalArtistId(expectedArtistId: String?, candidateArtistId: String?): Boolean {
        val exp = expectedArtistId?.trim().orEmpty()
        val cand = candidateArtistId?.trim().orEmpty()
        if (exp.isEmpty() || cand.isEmpty()) return true
        return exp.equals(cand, ignoreCase = true)
    }

    /**
     * Guards against same-name different-artist catalog bleed (homonym artists
     * across different scripts/regions or unrelated featured credits).
     */
    fun matchesArtistSafely(
        expectedArtist: String,
        candidateArtist: String,
        expectedAliases: Set<String> = emptySet(),
        candidateTitle: String = "",
    ): Boolean {
        val expCompact = compactAlphaNum(expectedArtist)
        val candCompact = compactAlphaNum(candidateArtist)
        if (expCompact.isEmpty() || candCompact.isEmpty()) return true

        val aliasCompacts = (expectedAliases + expectedArtist)
            .map { compactAlphaNum(it) }
            .filter { it.length >= 2 }
            .toSet()

        // Split multi-artist credits (e.g. "Artist A, Artist B" or "Artist A & Artist B")
        val credTokens = candidateArtist
            .split(",", "&", "feat.", "ft.", "featuring", "x", "×", "•", "·", "/")
            .map { compactAlphaNum(it) }
            .filter { it.length >= 2 }

        val directMatch = aliasCompacts.any { a ->
            candCompact == a || credTokens.any { tok -> tok == a || (a.length >= 4 && levenshtein(tok, a) <= 1) }
        }
        if (!directMatch) return false

        // Reject cross-script homonym bleed when a Latin-only artist matches an unrelated
        // non-Latin release that shares zero aliases in that script.
        val expScripts = (expectedAliases + expectedArtist)
            .map { detectDominantScript(it) }
            .toSet()
        val titleScript = detectDominantScript(candidateTitle)
        if (titleScript != ScriptFamily.LATIN_OR_OTHER &&
            ScriptFamily.LATIN_OR_OTHER in expScripts &&
            titleScript !in expScripts &&
            expCompact.length <= 5
        ) {
            return false
        }
        return true
    }

    fun isSelfTitledOrStylizedArtistName(releaseTitle: String?, artistName: String?): Boolean {
        val t = compactAlphaNum(releaseTitle)
        val a = compactAlphaNum(artistName)
        if (t.isEmpty() || a.isEmpty()) return false
        if (t == a || t.startsWith(a) || a.startsWith(t)) return true
        return levenshtein(t, a) <= 1
    }

    fun <T> filterHomonymousReleases(
        releases: List<T>,
        artistName: String,
        canonicalArtistId: String? = null,
        seedTrackTitle: String? = null,
        seedAlbumTitle: String? = null,
        titleOf: (T) -> String,
        typeOf: (T) -> Any? = { null },
        artistIdOf: (T) -> Any? = { null },
        artistNameOf: (T) -> Any? = { null },
        labelOf: (T) -> Any? = { null },
        yearOf: (T) -> Any? = { null }
    ): List<T> {
        if (releases.size <= 1) return releases

        val targetArtistCompact = compactAlphaNum(artistName)
        val seedAlbumNorm = normalizeText(seedAlbumTitle)

        val idFiltered = releases.filter { item ->
            val itemArtistId = artistIdOf(item)?.toString()
            if (!matchesCanonicalArtistId(canonicalArtistId, itemArtistId)) {
                return@filter false
            }
            val itemArtistName = artistNameOf(item)?.toString()
            if (!itemArtistName.isNullOrBlank() && targetArtistCompact.isNotEmpty()) {
                val candCompact = compactAlphaNum(itemArtistName)
                if (candCompact.isNotEmpty() &&
                    !candCompact.contains(targetArtistCompact) &&
                    !targetArtistCompact.contains(candCompact)
                ) {
                    return@filter false
                }
            }
            true
        }

        if (idFiltered.size <= 2) return idFiltered

        val scriptCounts = mutableMapOf<ScriptFamily, Int>()
        val labelCounts = mutableMapOf<String, Int>()

        idFiltered.forEach { item ->
            val script = detectDominantScript(titleOf(item))
            scriptCounts[script] = (scriptCounts[script] ?: 0) + 1
            labelOf(item)?.toString()?.let(::normalizeText)?.takeIf { it.isNotEmpty() }?.let { lbl ->
                labelCounts[lbl] = (labelCounts[lbl] ?: 0) + 1
            }
        }

        listOfNotNull(seedTrackTitle, seedAlbumTitle).forEach { seedText ->
            val s = detectDominantScript(seedText)
            if (s != ScriptFamily.LATIN_OR_OTHER) {
                scriptCounts[s] = (scriptCounts[s] ?: 0) + 2
            }
        }

        val totalWeight = scriptCounts.values.sum().coerceAtLeast(1)
        val dominantEntry = scriptCounts.maxByOrNull { it.value }
        val dominantScript = dominantEntry?.key ?: ScriptFamily.LATIN_OR_OTHER
        val dominantRatio = (dominantEntry?.value ?: 0).toFloat() / totalWeight.toFloat()
        val establishedLabels = labelCounts.filterValues { it >= 2 }.keys

        val signature = CatalogSignature(
            dominantScript = dominantScript,
            dominantScriptRatio = dominantRatio,
            knownLabels = establishedLabels,
            totalReleases = idFiltered.size
        )

        val cleaned = idFiltered.filterNot { item ->
            val title = titleOf(item)
            val normTitle = normalizeText(title)

            if (seedAlbumNorm.isNotEmpty() && normTitle == seedAlbumNorm) {
                return@filterNot false
            }

            if (isSelfTitledOrStylizedArtistName(title, artistName)) {
                return@filterNot false
            }

            val itemLabel = normalizeText(labelOf(item)?.toString())
            if (itemLabel.isNotEmpty() && itemLabel in signature.knownLabels) {
                return@filterNot false
            }

            val itemScript = detectDominantScript(title)
            val typeStr = typeOf(item)?.toString().orEmpty()
            val isSingle = typeStr.isEmpty() || typeStr.contains("single", ignoreCase = true)
            val isStronglyNonLatin =
                signature.totalReleases >= 4 &&
                    signature.dominantScript != ScriptFamily.LATIN_OR_OTHER &&
                    signature.dominantScriptRatio >= 0.65f

            val hasNonLatinSeed =
                detectDominantScript("${seedTrackTitle.orEmpty()} ${seedAlbumTitle.orEmpty()}") == signature.dominantScript &&
                    signature.dominantScript != ScriptFamily.LATIN_OR_OTHER

            val isPureEnglishSingleCollision =
                isStronglyNonLatin &&
                    itemScript == ScriptFamily.LATIN_OR_OTHER &&
                    isSingle &&
                    (
                        (signature.knownLabels.isNotEmpty() && itemLabel.isNotEmpty() && itemLabel !in signature.knownLabels) ||
                            (itemLabel.isEmpty() && (signature.dominantScriptRatio >= 0.70f || hasNonLatinSeed))
                        )

            val isReverseScriptCollision =
                signature.totalReleases >= 4 &&
                    signature.dominantScript == ScriptFamily.LATIN_OR_OTHER &&
                    signature.dominantScriptRatio >= 0.80f &&
                    itemScript != ScriptFamily.LATIN_OR_OTHER &&
                    isSingle &&
                    itemLabel !in signature.knownLabels

            isPureEnglishSingleCollision || isReverseScriptCollision
        }

        return cleaned.distinctBy { normalizeText(titleOf(it)) to yearOf(it)?.toString()?.trim() }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
