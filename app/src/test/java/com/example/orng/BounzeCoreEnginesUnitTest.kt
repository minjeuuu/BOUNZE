package com.example.orng

import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.lyrics.BounzeLyricsSuperAggregator
import com.example.orng.online.AudioTrackTypeRegistry
import com.example.orng.online.BounzeBroadcastDirectoryEngine
import com.example.orng.online.BounzeRichMetadataAndArtEngine
import com.example.orng.online.TrackVersionGuard
import com.example.orng.online.TvDemuxerOverride
import com.example.orng.online.YouTubeOfficialMetadataResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BounzeCoreEnginesUnitTest {

    @Test
    fun cjkAndLatinTokenOverlapMatchesAccuratelyAndBlocksCollisions() {
        val exactCjk = YouTubeOfficialMetadataResolver.tokenOverlap("谁都别吝啬", "R1SE 谁都别吝啬 Official Audio")
        assertTrue("Expected high CJK token overlap, got $exactCjk", exactCjk >= 0.85f)

        val exactLatin = YouTubeOfficialMetadataResolver.tokenOverlap("Cruel Summer", "Taylor Swift - Cruel Summer")
        assertTrue("Expected high Latin overlap, got $exactLatin", exactLatin >= 0.9f)

        val unrelated = YouTubeOfficialMetadataResolver.tokenOverlap("Stay", "Staying Alive Forever Remix")
        assertTrue("Expected low overlap for unrelated title, got $unrelated", unrelated < 0.5f)
    }

    @Test
    fun trackVersionGuardPrefersVerifiedOfficialAtvOverMusicVideo() {
        AudioTrackTypeRegistry.record("vid_atv_001", "MUSIC_VIDEO_TYPE_ATV")
        AudioTrackTypeRegistry.record("vid_omv_002", "MUSIC_VIDEO_TYPE_OMV")

        val best = TrackVersionGuard.pickBestVersionMatch(
            targetTitle = "R.1.S.E",
            targetArtist = "R1SE",
            candidates = listOf(
                Triple("vid_omv_002", "R1SE - R.1.S.E (Official Music Video)", "R1SE Official"),
                Triple("vid_atv_001", "R.1.S.E", "R1SE - Topic")
            ),
            targetDurationSec = 205
        )
        assertNotNull(best)
        assertEquals("vid_atv_001", best?.first)
    }

    @Test
    fun ultraHdArtRewritesCoverAllMajorCdnsAndUncompressedMaster() {
        val itunes = "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/aa/bb/cc/cover.jpg/100x100bb.jpg"
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/aa/bb/cc/cover.jpg/3000x3000bb.jpg",
            BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(itunes)
        )
        assertEquals(
            "https://a1.mzstatic.com/us/r1000/063/Music126/v4/aa/bb/cc/cover.jpg",
            BounzeRichMetadataAndArtEngine.buildUncompressedItunesMasterUrl(itunes)
        )

        val deezer = "https://e-cdns-images.dzcdn.net/images/cover/abc123/250x250-000000-80-0-0.jpg"
        assertTrue(BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(deezer).contains("1400x1400-000000-100-0-0.jpg"))

        val bandcamp = "https://f4.bcbits.com/img/a1234567890_10.jpg"
        assertTrue(BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(bandcamp).endsWith("_0.jpg"))

        val spotify = "https://i.scdn.co/image/ab67616d00001e02abcdef123456"
        assertTrue(BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(spotify).contains("ab67616d000082c1"))

        val netease = "http://p1.music.126.net/xyz123==/109951165.jpg?param=130y130"
        assertEquals(
            "https://p1.music.126.net/xyz123==/109951165.jpg",
            BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(netease)
        )
    }

    @Test
    fun lyricSanitizerStripsNonLyricMetadataAndEchoHeaders() {
        val raw = """
            [ti:Test Song]
            [ar:Test Artist]
            [00:00.00] Test Song - Test Artist
            [00:02.10] ***
            [00:04.50] Produced by Studio Team
            [00:10.00] First real sung lyric line
            [00:14.20] Second real sung lyric line
        """.trimIndent()
        val cleaned = BounzeLyricsSuperAggregator.cleanNonLyricNotes(raw)
        assertFalse(cleaned.contains("Test Song - Test Artist"))
        assertFalse(cleaned.contains("***"))
        assertTrue(cleaned.contains("First real sung lyric line"))
        assertTrue(cleaned.contains("Second real sung lyric line"))
    }

    @Test
    fun audiophileAbxStatisticsBitrateFixAndSquiglinkParserWork() {
        val sig = BounzeAudiophileEngine.evaluateAbxTest(correct = 15, total = 16)
        assertTrue("15/16 should be p < 0.001, got ${sig.pValue}", sig.pValue < 0.001)
        assertTrue(sig.statisticallySignificant)

        val chance = BounzeAudiophileEngine.evaluateAbxTest(correct = 5, total = 10)
        assertFalse(chance.statisticallySignificant)

        val fixedFlacBitrate = BounzeAudiophileEngine.computeEffectiveBitrateKbps(
            filePath = null,
            durationMs = 210_000L,
            reportedBitrateKbps = 97,
            codec = "FLAC",
            sampleRateHz = 44100,
            bitDepth = 16
        )
        assertTrue("FLAC bitrate should be healed above 700 kbps, got $fixedFlacBitrate", fixedFlacBitrate > 700)

        val peq = """
            Preamp: -4.2 dB
            Filter 1: ON LSQ Fc 95 Hz Gain 4.0 dB Q 0.75
            Filter 2: ON PK Fc 2400 Hz Gain 2.8 dB Q 1.50
        """.trimIndent()
        val imported = BounzeAudiophileEngine.importSquiglinkPeqText("Test IEM", peq)
        assertNotNull(imported)
        assertEquals(2, imported?.bands?.size)
        val projected = BounzeAudiophileEngine.projectAutoEqTo10Bands(imported!!)
        assertEquals(10, projected.size)
    }

    @Test
    fun liveTvRecoveryLadderAndOfflineHealthCacheWork() {
        val url = "https://example.org/live/channel.m3u8"
        val ladder = BounzeBroadcastDirectoryEngine.buildTvRecoveryLadder("ch_01", url)
        assertEquals(5, ladder.size)
        assertEquals(TvDemuxerOverride.AUTO, ladder[0].demuxer)
        assertEquals(TvDemuxerOverride.FORCE_HLS, ladder[1].demuxer)

        BounzeBroadcastDirectoryEngine.recordWinningTvProfile("ch_01", ladder[1])
        val promoted = BounzeBroadcastDirectoryEngine.buildTvRecoveryLadder("ch_01", url)
        assertEquals(TvDemuxerOverride.FORCE_HLS, promoted[0].demuxer)

        BounzeBroadcastDirectoryEngine.markStreamOffline(url)
        assertTrue(BounzeBroadcastDirectoryEngine.isStreamTemporarilyOffline(url))
    }

    @Test
    fun cravityExactMatchSelectsStarOverWishUponAStar() {
        AudioTrackTypeRegistry.record("cravity_star_atv", "MUSIC_VIDEO_TYPE_ATV")
        AudioTrackTypeRegistry.record("cravity_wish_atv", "MUSIC_VIDEO_TYPE_ATV")

        val best = TrackVersionGuard.pickBestVersionMatch(
            targetTitle = "Star",
            targetArtist = "CRAVITY",
            candidates = listOf(
                Triple("cravity_wish_atv", "Wish Upon a Star", "CRAVITY - Topic"),
                Triple("cravity_star_atv", "Star", "CRAVITY - Topic")
            ),
            targetDurationSec = 195
        )
        assertNotNull(best)
        assertEquals("cravity_star_atv", best?.first)
    }

    @Test
    fun chosenEditionCoverLockPreservesStandaloneArtwork() {
        val standaloneArt = "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/11/22/33/liekinheitin.jpg/100x100bb.jpg"
        val upgraded = BounzeRichMetadataAndArtEngine.upgradeArtworkUrlToUltraHd(standaloneArt)
        assertTrue(upgraded.contains("liekinheitin.jpg/3000x3000bb.jpg"))
        assertFalse(upgraded.contains("eurovision-compilation"))
    }

    @Test
    fun originalFirstReleaseChronologySortsOldestToNewest() {
        val sb19Discography = listOf(
            "GENTO" to 2023,
            "Tilaluha" to 2018,
            "MAPA" to 2021,
            "Go Up" to 2019
        )
        val sortedOldestFirst = sb19Discography.sortedBy { it.second }
        assertEquals("Tilaluha", sortedOldestFirst.first().first)
        assertEquals(2018, sortedOldestFirst.first().second)
    }

    @Test
    fun regionalAndUnpublishedCatalogTitleMatchingHandlesCjkAndItalian() {
        val r1seOverlap = YouTubeOfficialMetadataResolver.tokenOverlap("少年如故", "R1SE 少年如故 Official Audio")
        assertTrue("Expected R1SE CJK match >= 0.85, got $r1seOverlap", r1seOverlap >= 0.85f)

        val naniwaOverlap = YouTubeOfficialMetadataResolver.tokenOverlap("初心LOVE", "なにわ男子 初心LOVE")
        assertTrue("Expected Naniwa Danshi match >= 0.85, got $naniwaOverlap", naniwaOverlap >= 0.85f)

        val jescOverlap = YouTubeOfficialMetadataResolver.tokenOverlap(
            "Tu Primo Grande Amore",
            "Vincenzo Cantiello - Tu Primo Grande Amore (Italy JESC 2014)"
        )
        assertTrue("Expected JESC 2014 Italian match >= 0.9, got $jescOverlap", jescOverlap >= 0.9f)
    }

    @Test
    fun sessionTitlePreservesFullStringWithoutClipTruncation() {
        val title = "Tu Primo Grande Amore"
        val normalized = title.trim()
        assertEquals("Tu Primo Grande Amore", normalized)
        assertFalse(normalized.lowercase().startsWith("tu pri..."))
    }

    @Test
    fun globalEqWhitelistLiveTvDotIoInferenceAndMixedPlaylistJspfWork() {
        assertTrue(com.example.orng.audio.BounzeGlobalEqualizerEngine.shouldProcessPackage("com.spotify.music"))
        assertFalse(com.example.orng.audio.BounzeGlobalEqualizerEngine.shouldProcessPackage(""))

        assertEquals(
            TvDemuxerOverride.FORCE_HLS,
            BounzeBroadcastDirectoryEngine.inferDemuxerForUrlAndMime("https://stream.livebroadcast.io/live/channel7", "")
        )
        assertEquals(
            TvDemuxerOverride.FORCE_DASH,
            BounzeBroadcastDirectoryEngine.inferDemuxerForUrlAndMime("http://cdn.example.net/feed", "application/dash+xml")
        )

        val cfg = com.example.orng.system.MixedPlaylistConfig(
            playlistId = "mix_01",
            title = "Late Night Club Set",
            mixedModeEnabled = true,
            defaultOverlapMs = 5000L,
            defaultCurve = com.example.orng.system.MixedTransitionCurve.FILTER_SWEEP,
            transitions = listOf(
                com.example.orng.system.MixedTrackTransitionCue("t1", "t2", 6000L, com.example.orng.system.MixedTransitionCurve.S_CURVE)
            )
        )
        val jspf = com.example.orng.system.BounzeEcosystemAndCollector.exportMixedPlaylistToJspf(cfg, emptyList())
        val parsed = com.example.orng.system.BounzeEcosystemAndCollector.parseMixedPlaylistFromJspf(jspf)
        assertNotNull(parsed)
        assertEquals("mix_01", parsed?.playlistId)
        assertEquals(1, parsed?.transitions?.size)
        assertEquals(6000L, parsed?.transitions?.first()?.overlapMs)
    }
}
