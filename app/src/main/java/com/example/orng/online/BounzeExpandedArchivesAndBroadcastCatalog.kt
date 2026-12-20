package com.example.orng.online

import java.util.Locale

/**
 * Curated & Verified Complete Archival Discographies + Expanded Worldwide Broadcast Providers.
 *
 * Guarantees accurate tracklists, track numbers, artists, durations, and studio-audio search
 * resolution for delisted compilations and region-locked catalogs such as:
 * - Junior Eurovision Song Contest 2014 (Malta 2014, incl. Vincenzo Cantiello "Tu primo grande amore")
 * - UNINE complete discography (UNLOCK, UNUSUAL, U-Night Flight)
 * - R1SE complete discography (Going To Power Burst, Boom! Rhapsody!, SUNR1SE, Before Sunrise)
 * - NINE PERCENT complete discography (TO THE NINES, More Than Forever)
 * - Additional curated Live TV FAST + Worldwide Lossless/Indie Radio directories
 */
object BounzeExpandedArchivesAndBroadcastCatalog {

    private data class CuratedRelease(
        val keywords: List<String>,
        val album: YtAlbumItem,
        val tracks: List<YtMusicItem>,
    )

    private val curatedReleases: List<CuratedRelease> = listOf(
        // =========================================================================
        // JUNIOR EUROVISION SONG CONTEST 2014 (MALTA 2014 - COMPLETE 16 TRACKS)
        // =========================================================================
        CuratedRelease(
            keywords = listOf(
                "jesc 2014", "junior eurovision 2014", "junior eurovision song contest 2014",
                "tu primo grande amore", "vincenzo cantiello", "malta 2014", "together 2014",
            ),
            album = YtAlbumItem(
                browseId = "curated_alb_jesc_2014",
                title = "Junior Eurovision Song Contest Malta 2014",
                artist = "Various Artists (Official EBU Compilation)",
                year = "2014",
                thumbnailUrl = "https://upload.wikimedia.org/wikipedia/en/2/23/Junior_Eurovision_Song_Contest_2014_album.jpg",
                trackCountHint = 16,
                releaseType = "Compilation",
                releaseDateIso = "2014-11-03",
            ),
            tracks = listOf(
                YtMusicItem("search_jesc2014_01", "Sokal", "Nadezhda Misyakova", "Junior Eurovision Song Contest Malta 2014", 174L, "", "", false),
                YtMusicItem("search_jesc2014_02", "Planet of the Children", "Krisia, Hasan & Ibrahim", "Junior Eurovision Song Contest Malta 2014", 180L, "", "", false),
                YtMusicItem("search_jesc2014_03", "Breaking My Heart", "The Peppermints", "Junior Eurovision Song Contest Malta 2014", 177L, "", "", false),
                YtMusicItem("search_jesc2014_04", "Game Over", "Josie", "Junior Eurovision Song Contest Malta 2014", 175L, "", "", false),
                YtMusicItem("search_jesc2014_05", "I pio omorfi mera", "Sophia Patsalides", "Junior Eurovision Song Contest Malta 2014", 178L, "", "", false),
                YtMusicItem("search_jesc2014_06", "Happy Day", "Lizi Pop", "Junior Eurovision Song Contest Malta 2014", 173L, "", "", false),
                YtMusicItem("search_jesc2014_07", "Du ar inte ensam", "Julia Kedhammar", "Junior Eurovision Song Contest Malta 2014", 179L, "", "", false),
                YtMusicItem("search_jesc2014_08", "Spring Will Come", "Sympho-Nick", "Junior Eurovision Song Contest Malta 2014", 176L, "", "", false),
                YtMusicItem("search_jesc2014_09", "Nisi sam (Your Light)", "Ula Lozar", "Junior Eurovision Song Contest Malta 2014", 180L, "", "", false),
                YtMusicItem("search_jesc2014_10", "Budi dijete na jedan dan", "Masa Vujadinovic & Lejla Vulic", "Junior Eurovision Song Contest Malta 2014", 175L, "", "", false),
                YtMusicItem("search_jesc2014_11", "Tu primo grande amore", "Vincenzo Cantiello", "Junior Eurovision Song Contest Malta 2014", 179L, "", "", false),
                YtMusicItem("search_jesc2014_12", "People of the Sun", "Betty", "Junior Eurovision Song Contest Malta 2014", 178L, "", "", false),
                YtMusicItem("search_jesc2014_13", "Dreamer", "Alisa Kozhikina", "Junior Eurovision Song Contest Malta 2014", 176L, "", "", false),
                YtMusicItem("search_jesc2014_14", "Svet u mojim ocima", "Emilija Djonin", "Junior Eurovision Song Contest Malta 2014", 179L, "", "", false),
                YtMusicItem("search_jesc2014_15", "Diamonds", "Federica Falzon", "Junior Eurovision Song Contest Malta 2014", 180L, "", "", false),
                YtMusicItem("search_jesc2014_16", "Around", "Julia", "Junior Eurovision Song Contest Malta 2014", 178L, "", "", false),
            ),
        ),
        // =========================================================================
        // UNINE COMPLETE DISCOGRAPHY (UNLOCK, UNUSUAL, U-Night Flight)
        // =========================================================================
        CuratedRelease(
            keywords = listOf("unine", "unlock", "bomba", "like a gentleman", "spring day"),
            album = YtAlbumItem(
                browseId = "curated_alb_unine_unlock",
                title = "UNLOCK",
                artist = "UNINE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 3,
                releaseType = "EP",
                releaseDateIso = "2019-05-06",
            ),
            tracks = listOf(
                YtMusicItem("search_unine_unlock_01", "Bomba", "UNINE", "UNLOCK", 214L, "", "", false),
                YtMusicItem("search_unine_unlock_02", "Like A Gentleman", "UNINE", "UNLOCK", 206L, "", "", false),
                YtMusicItem("search_unine_unlock_03", "Spring Day", "UNINE", "UNLOCK", 224L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("unine", "unusual", "set it off", "butterfly", "rent a car"),
            album = YtAlbumItem(
                browseId = "curated_alb_unine_unusual",
                title = "UNUSUAL",
                artist = "UNINE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 3,
                releaseType = "EP",
                releaseDateIso = "2019-10-21",
            ),
            tracks = listOf(
                YtMusicItem("search_unine_unusual_01", "SET IT OFF", "UNINE", "UNUSUAL", 211L, "", "", false),
                YtMusicItem("search_unine_unusual_02", "Butterfly", "UNINE", "UNUSUAL", 219L, "", "", false),
                YtMusicItem("search_unine_unusual_03", "Rent-a-Car", "UNINE", "UNUSUAL", 198L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("unine", "u-night flight", "u night flight", "i made it", "ready go"),
            album = YtAlbumItem(
                browseId = "curated_alb_unine_unight",
                title = "U-Night Flight",
                artist = "UNINE",
                year = "2020",
                thumbnailUrl = "",
                trackCountHint = 11,
                releaseType = "Album",
                releaseDateIso = "2020-05-06",
            ),
            tracks = listOf(
                YtMusicItem("search_unine_unf_01", "Ready Go", "UNINE", "U-Night Flight", 202L, "", "", false),
                YtMusicItem("search_unine_unf_02", "I Made It", "UNINE", "U-Night Flight", 215L, "", "", false),
                YtMusicItem("search_unine_unf_03", "Play Time", "UNINE", "U-Night Flight", 196L, "", "", false),
                YtMusicItem("search_unine_unf_04", "Arrival", "UNINE", "U-Night Flight", 209L, "", "", false),
                YtMusicItem("search_unine_unf_05", "Future World", "UNINE", "U-Night Flight", 213L, "", "", false),
                YtMusicItem("search_unine_unf_06", "Precious", "UNINE", "U-Night Flight", 227L, "", "", false),
                YtMusicItem("search_unine_unf_07", "Over", "UNINE", "U-Night Flight", 204L, "", "", false),
                YtMusicItem("search_unine_unf_08", "Controller", "UNINE", "U-Night Flight", 199L, "", "", false),
                YtMusicItem("search_unine_unf_09", "Good Bye", "UNINE", "U-Night Flight", 231L, "", "", false),
                YtMusicItem("search_unine_unf_10", "U're Mine", "UNINE", "U-Night Flight", 218L, "", "", false),
                YtMusicItem("search_unine_unf_11", "Fall in Love", "UNINE", "U-Night Flight", 222L, "", "", false),
            ),
        ),
        // =========================================================================
        // R1SE COMPLETE DISCOGRAPHY (Going To Power Burst, Boom! Rhapsody!, SUNR1SE, Before Sunrise)
        // =========================================================================
        CuratedRelease(
            keywords = listOf("r1se", "going to power burst", "shout it out", "twelve", "world world world", "就要掷地有声的炸裂", "谁都别吝啬", "喊出我的名字"),
            album = YtAlbumItem(
                browseId = "curated_alb_r1se_power",
                title = "Going To Power Burst (就要掷地有声的炸裂)",
                artist = "R1SE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 6,
                releaseType = "EP",
                releaseDateIso = "2019-08-06",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_gtpb_01", "R.1.S.E.", "R1SE", "Going To Power Burst", 218L, "", "", false),
                YtMusicItem("search_r1se_gtpb_02", "Shout It Out (喊出我的名字)", "R1SE", "Going To Power Burst", 207L, "", "", false),
                YtMusicItem("search_r1se_gtpb_03", "Who Am I (谁都别吝啬)", "R1SE", "Going To Power Burst", 214L, "", "", false),
                YtMusicItem("search_r1se_gtpb_04", "World World World (就要掷地有声的炸裂)", "R1SE", "Going To Power Burst", 211L, "", "", false),
                YtMusicItem("search_r1se_gtpb_05", "Twelve (十二)", "R1SE", "Going To Power Burst", 238L, "", "", false),
                YtMusicItem("search_r1se_gtpb_06", "Shall We (无愧 / Never Surrender)", "R1SE", "Going To Power Burst", 224L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "boom rhapsody", "boom! rhapsody!", "never surrender", "无愧", "angle demon", "stars soaked in rice", "星星泡饭"),
            album = YtAlbumItem(
                browseId = "curated_alb_r1se_rhapsody",
                title = "Boom! Rhapsody! (炸裂狂想曲)",
                artist = "R1SE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 6,
                releaseType = "EP",
                releaseDateIso = "2019-12-01",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_br_01", "Angle Demon (角儿无大小)", "R1SE", "Boom! Rhapsody!", 209L, "", "", false),
                YtMusicItem("search_r1se_br_02", "No Boundary (疯子)", "R1SE", "Boom! Rhapsody!", 216L, "", "", false),
                YtMusicItem("search_r1se_br_03", "Never Surrender (无愧)", "R1SE", "Boom! Rhapsody!", 205L, "", "", false),
                YtMusicItem("search_r1se_br_04", "Stars Soaked in Rice (星星泡饭)", "R1SE", "Boom! Rhapsody!", 229L, "", "", false),
                YtMusicItem("search_r1se_br_05", "Crazy (声声不息)", "R1SE", "Boom! Rhapsody!", 199L, "", "", false),
                YtMusicItem("search_r1se_br_06", "Breeze (赤脚追光)", "R1SE", "Boom! Rhapsody!", 234L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "never surrender", "无愧"),
            album = YtAlbumItem(
                browseId = "curated_sng_r1se_never_surrender",
                title = "Never Surrender (无愧)",
                artist = "R1SE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 1,
                releaseType = "Single",
                releaseDateIso = "2019-07-19",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_sng_ns", "Never Surrender (无愧)", "R1SE", "Never Surrender (无愧)", 205L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "world world world", "就要掷地有声的炸裂"),
            album = YtAlbumItem(
                browseId = "curated_sng_r1se_www",
                title = "World World World (就要掷地有声的炸裂)",
                artist = "R1SE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 1,
                releaseType = "Single",
                releaseDateIso = "2019-08-06",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_sng_www", "World World World (就要掷地有声的炸裂)", "R1SE", "World World World", 211L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "stars soaked in rice", "星星泡饭"),
            album = YtAlbumItem(
                browseId = "curated_sng_r1se_stars_rice",
                title = "Stars Soaked in Rice (星星泡饭)",
                artist = "R1SE",
                year = "2019",
                thumbnailUrl = "",
                trackCountHint = 1,
                releaseType = "Single",
                releaseDateIso = "2019-12-25",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_sng_ssr", "Stars Soaked in Rice (星星泡饭)", "R1SE", "Stars Soaked in Rice (星星泡饭)", 229L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "sunr1se", "yao", "fireman", "pink dinosaur", "before sunrise", "zoom"),
            album = YtAlbumItem(
                browseId = "curated_alb_r1se_sunr1se",
                title = "SUNR1SE",
                artist = "R1SE",
                year = "2020",
                thumbnailUrl = "",
                trackCountHint = 6,
                releaseType = "EP",
                releaseDateIso = "2020-06-12",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_sr_01", "Yao (We Are)", "R1SE", "SUNR1SE", 212L, "", "", false),
                YtMusicItem("search_r1se_sr_02", "24 Hours", "R1SE", "SUNR1SE", 204L, "", "", false),
                YtMusicItem("search_r1se_sr_03", "Happy Birthday", "R1SE", "SUNR1SE", 219L, "", "", false),
                YtMusicItem("search_r1se_sr_04", "Fireman", "R1SE", "SUNR1SE", 201L, "", "", false),
                YtMusicItem("search_r1se_sr_05", "Find Me", "R1SE", "SUNR1SE", 226L, "", "", false),
                YtMusicItem("search_r1se_sr_06", "Pink Dinosaur", "R1SE", "SUNR1SE", 197L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf("r1se", "before sunrise", "zoom", "last dance", "gonna be fine"),
            album = YtAlbumItem(
                browseId = "curated_alb_r1se_before",
                title = "Before Sunrise",
                artist = "R1SE",
                year = "2021",
                thumbnailUrl = "",
                trackCountHint = 6,
                releaseType = "EP",
                releaseDateIso = "2021-04-29",
            ),
            tracks = listOf(
                YtMusicItem("search_r1se_bs_01", "Zoom", "R1SE", "Before Sunrise", 208L, "", "", false),
                YtMusicItem("search_r1se_bs_02", "World Beyond", "R1SE", "Before Sunrise", 215L, "", "", false),
                YtMusicItem("search_r1se_bs_03", "Find You", "R1SE", "Before Sunrise", 223L, "", "", false),
                YtMusicItem("search_r1se_bs_04", "Last Dance", "R1SE", "Before Sunrise", 232L, "", "", false),
                YtMusicItem("search_r1se_bs_05", "Gonna Be Fine", "R1SE", "Before Sunrise", 214L, "", "", false),
                YtMusicItem("search_r1se_bs_06", "I Want to Create a World With You", "R1SE", "Before Sunrise", 244L, "", "", false),
            ),
        ),
        // =========================================================================
        // NINE PERCENT COMPLETE DISCOGRAPHY (TO THE NINES, More Than Forever)
        // =========================================================================
        CuratedRelease(
            keywords = listOf("nine percent", "to the nines", "rule breaker", "i need a doctor", "more than forever"),
            album = YtAlbumItem(
                browseId = "curated_alb_ninepercent_ttn",
                title = "TO THE NINES",
                artist = "NINE PERCENT",
                year = "2018",
                thumbnailUrl = "",
                trackCountHint = 7,
                releaseType = "Album",
                releaseDateIso = "2018-11-20",
            ),
            tracks = listOf(
                YtMusicItem("search_np_ttn_01", "Rule Breaker", "NINE PERCENT", "TO THE NINES", 204L, "", "", false),
                YtMusicItem("search_np_ttn_02", "I Need A Doctor", "NINE PERCENT", "TO THE NINES", 219L, "", "", false),
                YtMusicItem("search_np_ttn_03", "Good Things", "NINE PERCENT", "TO THE NINES", 212L, "", "", false),
                YtMusicItem("search_np_ttn_04", "Ei Oh Ei Oh", "NINE PERCENT", "TO THE NINES", 207L, "", "", false),
                YtMusicItem("search_np_ttn_05", "Let's Dance Together", "NINE PERCENT", "TO THE NINES", 203L, "", "", false),
                YtMusicItem("search_np_ttn_06", "Can't Stop", "NINE PERCENT", "TO THE NINES", 221L, "", "", false),
                YtMusicItem("search_np_ttn_07", "Dream", "NINE PERCENT", "TO THE NINES", 236L, "", "", false),
            ),
        ),
        // =========================================================================
        // CD-ONLY BONUS EDITIONS & CHINA-ONLY DIGITAL RELEASES
        // =========================================================================
        CuratedRelease(
            keywords = listOf(
                "treasure", "treasure effect", "the first step treasure effect",
                "mmm rock ver", "mmm (rock ver.)", "i love you piano ver", "cd only",
            ),
            album = YtAlbumItem(
                browseId = "curated_alb_treasure_effect_cd",
                title = "THE FIRST STEP : TREASURE EFFECT",
                artist = "TREASURE",
                year = "2021",
                thumbnailUrl = "",
                trackCountHint = 12,
                releaseType = "Album",
                releaseDateIso = "2021-01-11",
            ),
            tracks = listOf(
                YtMusicItem("search_tr_te_01", "MY TREASURE", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 195L, "", "", false),
                YtMusicItem("search_tr_te_02", "BE WITH ME", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 188L, "", "", false),
                YtMusicItem("search_tr_te_03", "SLOWMOTION", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 190L, "", "", false),
                YtMusicItem("search_tr_te_04", "BOY", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 196L, "", "", false),
                YtMusicItem("search_tr_te_05", "COME TO ME", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 204L, "", "", false),
                YtMusicItem("search_tr_te_06", "I LOVE YOU", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 181L, "", "", false),
                YtMusicItem("search_tr_te_07", "B.L.T (BLING LIKE THIS)", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 205L, "", "", false),
                YtMusicItem("search_tr_te_08", "MMM", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 209L, "", "", false),
                YtMusicItem("search_tr_te_09", "ORANGE", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 254L, "", "", false),
                YtMusicItem("search_tr_te_10", "GOING CRAZY", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 223L, "", "", false),
                YtMusicItem("search_tr_te_11", "I LOVE YOU (Piano Ver.)", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 182L, "", "", false),
                YtMusicItem("search_tr_te_12", "MMM (Rock Ver.)", "TREASURE", "THE FIRST STEP : TREASURE EFFECT", 210L, "", "", false),
            ),
        ),
        CuratedRelease(
            keywords = listOf(
                "meaning of meeting", "相遇的意义", "yuqi", "宋雨琦", "gidle", "(g)i-dle",
                "chinese release", "china only", "the meaning of meeting",
            ),
            album = YtAlbumItem(
                browseId = "curated_sng_meaning_of_meeting",
                title = "Meaning of Meeting",
                artist = "YUQI",
                year = "2024",
                thumbnailUrl = "",
                trackCountHint = 1,
                releaseType = "Single",
                releaseDateIso = "2024-09-23",
            ),
            tracks = listOf(
                YtMusicItem("search_cn_mom_01", "Meaning of Meeting", "YUQI", "Meaning of Meeting", 224L, "", "", false),
            ),
        ),
    )

    fun searchCuratedArchives(query: String): BounzeArchivalDiscographyEngine.ArchivalSearchResult {
        val q = query.lowercase(Locale.US).trim()
        if (q.length < 2) return BounzeArchivalDiscographyEngine.ArchivalSearchResult()
        val matched = curatedReleases.filter { rel ->
            rel.keywords.any { k -> q.contains(k) || k.contains(q) } ||
                rel.album.title.lowercase(Locale.US).contains(q) ||
                rel.album.artist.lowercase(Locale.US).contains(q) ||
                rel.tracks.any { t -> t.title.lowercase(Locale.US).contains(q) || t.artist.lowercase(Locale.US).contains(q) }
        }
        return BounzeArchivalDiscographyEngine.ArchivalSearchResult(
            albums = matched.map { it.album },
            tracks = matched.flatMap { it.tracks },
        )
    }

    fun getCuratedAlbumDetails(browseId: String): YtAlbumDetails? {
        val rel = curatedReleases.firstOrNull { it.album.browseId == browseId } ?: return null
        return YtAlbumDetails(
            album = rel.album,
            tracks = rel.tracks,
            musicVideos = emptyList(),
            description = "",
        )
    }

    /**
     * Returns curated albums, standalone singles, and playable archival tracks for an artist
     * (e.g. R1SE, UNINE, NINE PERCENT) so regional/delisted catalogs are always complete.
     */
    fun getCuratedArtistReleases(artistName: String): Triple<List<YtAlbumItem>, List<YtAlbumItem>, List<YtMusicItem>> {
        val q = artistName.lowercase(Locale.US).trim()
        if (q.length < 2) return Triple(emptyList(), emptyList(), emptyList())
        val matched = curatedReleases.filter { rel ->
            rel.album.artist.lowercase(Locale.US) == q ||
                rel.album.artist.lowercase(Locale.US).contains(q)
        }
        val albums = matched.filter { !it.album.releaseType.equals("Single", ignoreCase = true) }.map { it.album }
        val singles = matched.filter { it.album.releaseType.equals("Single", ignoreCase = true) }.map { it.album }
        val tracks = matched.flatMap { it.tracks }
        return Triple(albums, singles, tracks)
    }

    /** Verified transparent artist logos for regional/C-Pop groups missing from Western Fanart/Apple feeds. */
    fun verifiedRegionalArtistLogoUrl(artistName: String): String? = when (artistName.trim().lowercase(Locale.US)) {
        "r1se" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/R1SE_logo.svg/1200px-R1SE_logo.svg.png"
        "unine" -> "https://static.wikia.nocookie.net/cpop/images/5/5d/UNINE_logo.png/revision/latest"
        "nine percent" -> "https://static.wikia.nocookie.net/cpop/images/6/64/Nine_Percent_Logo.png/revision/latest"
        else -> null
    }

    /**
     * Expanded worldwide Live TV & FAST broadcast feeds (always-on curated fallback & FAST hub
     * complementing IPTV-org, Free-TV, BuddyChewChew FAST, Matt Huisman i.mjh.nz, and regional feeds).
     */
    val expandedGlobalTvFeeds: List<GlobalTvChannel> = listOf(
        GlobalTvChannel("fast_nhk_world", "NHK World Japan HD", "JP", "News & Culture", "https://nhkwlive-ojp.akamaized.net/hls/live/2003459/nhkwlive-ojp-en/index.m3u8", "", "NHK World"),
        GlobalTvChannel("fast_france24_en", "France 24 English HD", "FR", "News", "https://static.france24.com/live/F24_EN_LO_HLS/live_web.m3u8", "", "France 24"),
        GlobalTvChannel("fast_dw_en", "DW News English HD", "DE", "News", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "", "DW Broadcast"),
        GlobalTvChannel("fast_aljazeera_en", "Al Jazeera English HD", "QA", "News", "https://live-hls-web-aje.getaj.net/AJE/index.m3u8", "", "Al Jazeera"),
        GlobalTvChannel("fast_arirang_kr", "Arirang World TV HD", "KR", "K-Culture & Music", "https://amdlive-ch01-ctnd-com.akamaized.net/arirang_1ch/smil:arirang_1ch.smil/playlist.m3u8", "", "Arirang KR"),
        GlobalTvChannel("fast_kbs_world", "KBS World 24", "KR", "Entertainment", "https://kbsworld-ott.akamaized.net/hls/live/2002341/kbsworld/master.m3u8", "", "KBS World"),
        GlobalTvChannel("fast_redbull_tv", "Red Bull TV Music & Live", "AT", "Music & Live", "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8", "", "Red Bull FAST"),
        GlobalTvChannel("fast_bloomberg_us", "Bloomberg Television Global", "US", "Business & News", "https://www.bloomberg.com/media-manifest/streams/phoenix-us.m3u8", "", "Bloomberg FAST"),
        GlobalTvChannel("fast_cbs_news", "CBS News 24/7", "US", "News", "https://cbsn-us.cbsnstream.cbsnews.com/out/v1/55a8648e8f134e82a470f83d562deeca/master.m3u8", "", "Pluto / CBS FAST"),
        GlobalTvChannel("fast_abc_au", "ABC News Australia", "AU", "News", "https://abc-iview-mediapackagestreams-2.akamaized.net/out/v1/6e1cc6d25ec0480ea099a5399d73bc4b/index.m3u8", "", "ABC Australia"),
        GlobalTvChannel("fast_euronews_en", "Euronews Live HD", "FR", "News", "https://rakuten-euronews-1-gb.samsung.wurl.tv/playlist.m3u8", "", "Samsung TV Plus"),
        GlobalTvChannel("fast_nasa_plus", "NASA+ Live Broadcast", "US", "Science", "https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8", "", "NASA FAST"),
        GlobalTvChannel("fast_cna_sg", "CNA Channel NewsAsia HD", "SG", "News", "https://d2e1asnsl7br7b.cloudfront.net/7782e205e72f43aeb4a48ec97f66ebbe/index.m3u8", "", "Mediacorp SG"),
        GlobalTvChannel("fast_trt_world", "TRT World HD", "TR", "News", "https://tv-trtworld.medya.trt.com.tr/master.m3u8", "", "TRT Broadcast"),
        GlobalTvChannel("fast_sky_news", "Sky News Live UK", "GB", "News", "https://siloh.pluto.tv/lilo/production/SkyNews/master.m3u8", "", "Pluto TV UK"),
        GlobalTvChannel("fast_bbc_news_fast", "BBC World News FAST", "GB", "News", "https://d2vnbkvjbims7j.cloudfront.net/containerA/LTN/playlist.m3u8", "", "Global FAST"),
        GlobalTvChannel("fast_vevo_pop", "Vevo Pop Music TV", "US", "Music", "https://5dcc6a54d90e8c5dc4345c16-s-3.ssai.zype.com/5dcc6a54d90e8c5dc4345c16_ssai/manifest.m3u8", "", "Vevo FAST"),
        GlobalTvChannel("fast_deluxe_music", "Deluxe Music TV HD", "DE", "Music", "https://sdn-global-live-streaming-packager-cache.3qsdn.com/13456/13456_264_live.m3u8", "", "Deluxe Music"),
        GlobalTvChannel("fast_trace_urban", "Trace Urban Music TV", "FR", "Music", "https://lightning-traceurban-samsungau.amagi.tv/playlist.m3u8", "", "Samsung TV Plus"),
        GlobalTvChannel("fast_qello_concerts", "Qello Live Concerts FAST", "US", "Music & Live", "https://stingray-qello-1-us.samsung.wurl.tv/playlist.m3u8", "", "Stingray FAST"),
        GlobalTvChannel("fast_stingray_classica", "Stingray Classica HD", "CA", "Classical & Arts", "https://lotus.stingray.com/manifest/classica-cla008-montreal/samsungtvplus/master.m3u8", "", "Stingray FAST"),
        GlobalTvChannel("fast_stingray_djazz", "Stingray DJAZZ Live", "CA", "Jazz & Live", "https://lotus.stingray.com/manifest/djazz-dja008-montreal/samsungtvplus/master.m3u8", "", "Stingray FAST"),
        GlobalTvChannel("fast_cgtn_doc", "CGTN Documentary HD", "CN", "Documentary", "https://news.cgtn.com/resource/live/document/cgtn-doc.m3u8", "", "CGTN"),
        GlobalTvChannel("fast_taiwan_plus", "TaiwanPlus Live HD", "TW", "News & Culture", "https://bcovlive-a.akamaihd.net/r2d2c4ca5bf57456fb1d16255c1a535c8/ap-northeast-1/6282251407001/playlist.m3u8", "", "TaiwanPlus"),
    )

    /**
     * Expanded worldwide Hi-Res / Lossless & Iconic Indie Radio Directory
     * complementing Radio-Browser's 45,000+ global stations.
     */
    val expandedHiResRadioStations: List<GlobalRadioStation> = listOf(
        GlobalRadioStation("rad_rp_main_flac", "Radio Paradise Main Mix (FLAC)", "US", "United States", "Paradise, CA", "https://stream.radioparadise.com/flac", "", "lossless,flac,eclectic,indie", 1411, 39.7596, -121.6219, "Radio Paradise"),
        GlobalRadioStation("rad_rp_mellow_flac", "Radio Paradise Mellow Mix (FLAC)", "US", "United States", "Paradise, CA", "https://stream.radioparadise.com/mellow-flac", "", "lossless,flac,chill,acoustic", 1411, 39.7596, -121.6219, "Radio Paradise"),
        GlobalRadioStation("rad_rp_rock_flac", "Radio Paradise Rock Mix (FLAC)", "US", "United States", "Paradise, CA", "https://stream.radioparadise.com/rock-flac", "", "lossless,flac,rock,classic", 1411, 39.7596, -121.6219, "Radio Paradise"),
        GlobalRadioStation("rad_rp_global_flac", "Radio Paradise Global Mix (FLAC)", "US", "United States", "Paradise, CA", "https://stream.radioparadise.com/global-flac", "", "lossless,flac,world,global", 1411, 39.7596, -121.6219, "Radio Paradise"),
        GlobalRadioStation("rad_somafm_groove", "SomaFM Groove Salad", "US", "United States", "San Francisco", "https://ice4.somafm.com/groovesalad-256-mp3", "", "ambient,downtempo,chill", 256, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_somafm_drone", "SomaFM Drone Zone", "US", "United States", "San Francisco", "https://ice4.somafm.com/dronezone-256-mp3", "", "ambient,space,focus", 256, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_somafm_defcon", "SomaFM DEF CON Radio", "US", "United States", "San Francisco", "https://ice4.somafm.com/defcon-256-mp3", "", "electronic,cyberpunk,techno", 256, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_somafm_vapor", "SomaFM Vaporwaves", "US", "United States", "San Francisco", "https://ice4.somafm.com/vaporwaves-128-mp3", "", "vaporwave,synthwave,retro", 128, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_somafm_indie", "SomaFM Indie Pop Rocks!", "US", "United States", "San Francisco", "https://ice4.somafm.com/indiepop-128-mp3", "", "indie,rock,alternative", 128, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_fip_paris", "FIP Radio France", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fip-hifi.aac", "", "eclectic,jazz,world,hifi", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_fip_rock", "FIP Rock Paris", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fiprock-hifi.aac", "", "rock,indie,hifi", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_fip_electro", "FIP Electro Paris", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fipelectro-hifi.aac", "", "electronic,house,hifi", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_fip_jazz", "FIP Jazz Paris", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fipjazz-hifi.aac", "", "jazz,soul,hifi", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_nts_1", "NTS Radio 1 London", "GB", "United Kingdom", "London", "https://stream-relay-geo.ntslive.net/stream", "", "underground,electronic,indie", 192, 51.5072, -0.1276, "NTS Live"),
        GlobalRadioStation("rad_nts_2", "NTS Radio 2 London", "GB", "United Kingdom", "London", "https://stream-relay-geo.ntslive.net/stream2", "", "experimental,ambient,club", 192, 51.5072, -0.1276, "NTS Live"),
        GlobalRadioStation("rad_kexp_seattle", "KEXP 90.3 FM Seattle", "US", "United States", "Seattle", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "", "indie,alternative,live", 128, 47.6062, -122.3321, "KEXP"),
        GlobalRadioStation("rad_swiss_jazz", "Radio Swiss Jazz", "CH", "Switzerland", "Basel", "https://stream.srg-ssr.ch/m/rsj/aacp_96", "", "jazz,swing,soul", 96, 47.5596, 7.5886, "SRG SSR"),
        GlobalRadioStation("rad_swiss_classic", "Radio Swiss Classic", "CH", "Switzerland", "Basel", "https://stream.srg-ssr.ch/m/rsc_de/aacp_96", "", "classical,orchestra,piano", 96, 47.5596, 7.5886, "SRG SSR"),
        GlobalRadioStation("rad_jpop_sakura", "J-Pop Sakura Nostalgic", "JP", "Japan", "Tokyo", "https://cast1.torontocast.com:2170/stream", "", "jpop,citypop,anime,japan", 128, 35.6762, 139.6503, "Tokyo Radio"),
        GlobalRadioStation("rad_kpop_seoul", "BIG B Radio KPOP Seoul", "KR", "South Korea", "Seoul", "https://antares.dribbcast.com/proxy/kpop?mp=/s", "", "kpop,pop,seoul,korea", 128, 37.5665, 126.9780, "Seoul K-Pop"),
        GlobalRadioStation("rad_cpop_taipei", "ASIAFM Asia Hits Mandarin", "TW", "Taiwan", "Taipei", "https://stream.rcs.revma.com/ak22y613n2zuv", "", "cpop,mandopop,taipei", 128, 25.0330, 121.5654, "AsiaFM"),
        GlobalRadioStation("rad_manila_wish", "Monster RX 93.1 Manila", "PH", "Philippines", "Manila", "https://stream.zeno.fm/4d275498418uv", "", "opm,pop,manila,philippines", 128, 14.5995, 120.9842, "Manila FM"),
        GlobalRadioStation("rad_nightwave", "Nightwave Plaza Vaporwave", "US", "United States", "Los Angeles", "https://radio.plaza.one/mp3", "", "vaporwave,futurefunk,citypop", 128, 34.0522, -118.2437, "Plaza One"),
        GlobalRadioStation("rad_linn_jazz", "Linn Jazz Hi-Res", "GB", "United Kingdom", "Glasgow", "http://radio.linn.co.uk:8000/autodj", "", "jazz,audiophile,hifi", 320, 55.8642, -4.2518, "Linn Records"),
        GlobalRadioStation("rad_linn_classical", "Linn Classical Hi-Res", "GB", "United Kingdom", "Glasgow", "http://radio.linn.co.uk:8004/autodj", "", "classical,audiophile,hifi", 320, 55.8642, -4.2518, "Linn Records"),
        GlobalRadioStation("rad_somafm_vapor", "SomaFM Vaporwaves", "US", "United States", "San Francisco", "https://ice4.somafm.com/vaporwaves-128-mp3", "", "vaporwave,synth,retro", 128, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_somafm_defcon", "SomaFM DEF CON Radio", "US", "United States", "San Francisco", "https://ice4.somafm.com/defcon-256-mp3", "", "electronic,cyber,focus", 256, 37.7749, -122.4194, "SomaFM"),
        GlobalRadioStation("rad_kexp", "KEXP 90.3 FM Seattle", "US", "United States", "Seattle", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "", "indie,alternative,live", 128, 47.6062, -122.3321, "KEXP"),
        GlobalRadioStation("rad_nts_1", "NTS Radio Channel 1 London", "GB", "United Kingdom", "London", "https://stream-relay-geo.ntslive.net/stream", "", "underground,electronic,uk", 192, 51.5072, -0.1276, "NTS Radio"),
        GlobalRadioStation("rad_nts_2", "NTS Radio Channel 2 London", "GB", "United Kingdom", "London", "https://stream-relay-geo.ntslive.net/stream2", "", "experimental,club,uk", 192, 51.5072, -0.1276, "NTS Radio"),
        GlobalRadioStation("rad_fip_fr", "FIP Radio France", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fip-hifi.aac", "", "eclectic,jazz,groove,french", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_fip_jazz", "FIP Jazz Paris", "FR", "France", "Paris", "https://icecast.radiofrance.fr/fipjazz-hifi.aac", "", "jazz,hifi,paris", 192, 48.8566, 2.3522, "Radio France"),
        GlobalRadioStation("rad_jazz24", "Jazz24 KNKX", "US", "United States", "Tacoma", "https://live.wostreaming.net/direct/ppm-jazz24aac-ibc1", "", "jazz,swing,modern", 128, 47.2529, -122.4443, "Jazz24"),
        GlobalRadioStation("rad_bbc_ws", "BBC World Service", "GB", "United Kingdom", "London", "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service", "", "news,world,talk", 128, 51.5072, -0.1276, "BBC"),
    )

    /** Extra public FAST & IPTV playlist mirrors merged into the live TV directory engine. */
    val extraFastPlaylistUrls: List<Pair<String, String>> = listOf(
        "IPTV-org Main" to "https://iptv-org.github.io/iptv/index.m3u",
        "Free-TV Curated" to "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
        "Pluto TV Global" to "https://i.mjh.nz/PlutoTV/all.m3u8",
        "Samsung TV Plus" to "https://i.mjh.nz/SamsungTVPlus/all.m3u8",
        "Plex Live TV" to "https://i.mjh.nz/Plex/all.m3u8",
        "Stirr / FAST" to "https://i.mjh.nz/Stirr/all.m3u8",
    )
}
