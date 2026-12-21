package com.example.bounze.core.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BounzeRegressionSelfCheck {

    @Test
    fun cravityStarNeverMatchesWishUponAStar() {
        val request = TrackIdentityRequest(
            title = "Star",
            artist = "CRAVITY",
            expectedDurationMs = 195_000L
        )
        val wrong = TrackMatchCandidate(
            id = "wrong_1",
            title = "Wish Upon a Star",
            artist = "CRAVITY",
            durationMs = 195_000L
        )
        val exact = TrackMatchCandidate(
            id = "exact_1",
            title = "Star",
            artist = "CRAVITY",
            durationMs = 195_500L
        )
        assertFalse(BounzeTrackIdentityVerifier.verifyCandidate(request, wrong).accepted)
        assertTrue(BounzeTrackIdentityVerifier.verifyCandidate(request, exact).accepted)
    }

    @Test
    fun chosenEditionCoverLockProtectsStandaloneSingleArt() {
        val singleCover = "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/aa/bb/cc/cover.jpg/100x100bb.jpg"
        val eurovisionCover = "https://example.com/eurovision_compilation.jpg"
        val request = TrackIdentityRequest(
            title = "Liekinheitin",
            artist = "Artist",
            chosenCoverUrl = singleCover,
            chosenEdition = ReleaseEditionType.SINGLE
        )
        val candidate = TrackMatchCandidate(
            id = "cand_1",
            title = "Liekinheitin",
            artist = "Artist",
            coverUrl = eurovisionCover,
            edition = ReleaseEditionType.COMPILATION
        )
        val result = BounzeTrackIdentityVerifier.verifyCandidate(request, candidate)
        assertTrue(result.accepted)
        assertEquals("https://a1.mzstatic.com/us/r1000/063/Music221/v4/aa/bb/cc/cover.jpg", result.resolvedCoverUrl)
    }

    @Test
    fun originalFirstReleaseChronologyKeepsDebutOldest() {
        val releases = listOf(
            ReleaseChronologyEntry("Pagtatag!", "2023-06-09"),
            ReleaseChronologyEntry("Tilaluha", "2018-10-26", "2024-01-01"),
            ReleaseChronologyEntry("Pagsibol", "2021-07-22")
        )
        val sorted = BounzeTrackIdentityVerifier.sortDiscographyNewestToOldest(releases)
        assertEquals("Pagtatag!", sorted.first().title)
        assertEquals("Tilaluha", sorted.last().title)
    }

    @Test
    fun sanitizerStripsCreditsSectionsAndAddsInterludes() {
        val raw = """
            [00:00.00]Lyrics by: Writer Name
            [00:01.00][Intro]
            [00:02.00]First real sung line
            [00:12.00]Second real sung line after break
        """.trimIndent()
        val parsed = BounzeLyricsSanitizerAndDecoders.parseLrc(raw, "LRCLIB")
        assertEquals(3, parsed.lines.size)
        assertEquals("First real sung line", parsed.lines[0].text)
        assertTrue(parsed.lines[1].isInterlude)
        assertEquals("Second real sung line after break", parsed.lines[2].text)
    }

    @Test
    fun contrastGuardAndFlacBitrateFixWorkAccurately() {
        val darkBg = 0xFF111114.toInt()
        val poorFg = 0xFF222226.toInt()
        val safeFg = BounzeContrastAndFidelityEngine.enforceWcagContrast(poorFg, darkBg, 4.5)
        assertTrue(BounzeContrastAndFidelityEngine.contrastRatio(safeFg, darkBg) >= 4.5)
        assertTrue(BounzeContrastAndFidelityEngine.requiresDarkModeMascotOutline(darkBg))

        val trueBitrate = BounzeContrastAndFidelityEngine.resolveAccurateBitrateKbps(
            reportedBitrateBps = 97_000L,
            fileSizeBytes = 32_000_000L,
            durationMs = 180_000L,
            codec = "FLAC"
        )
        assertTrue(trueBitrate > 1000)
    }

    @Test
    fun liveTvRecoveryLadderEscalatesCleanly() {
        val start = BounzeLiveTvRecoveryEngine.getInitialProfile("ch_1")
        val step1 = BounzeLiveTvRecoveryEngine.nextRecoveryStep(start, TvErrorKind.HTTP_403_401, 2, 0)
        assertEquals(TvHeaderProfile.DESKTOP_CHROME, step1.nextProfile.headerProfile)
        val step2 = BounzeLiveTvRecoveryEngine.nextRecoveryStep(start, TvErrorKind.DECODER_INIT_ERROR, 2, 0)
        assertTrue(step2.nextProfile.useSoftwareFfmpegDecoder)
        assertNotNull(BounzeProviderCatalog.allProviders.find { it.id == "better_lyrics_portato" })
    }
}
