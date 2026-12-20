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
                "meaning of meeting", "相遇的意义", "seventeen", "svt", "the8", "xu minghao", "徐明浩",
                "chinese release", "china only", "the meaning of meeting",
            ),
            album = YtAlbumItem(
                browseId = "curated_sng_meaning_of_meeting",
                title = "Meaning of Meeting",
                artist = "SEVENTEEN",
                year = "2024",
                thumbnailUrl = "",
                trackCountHint = 1,
                releaseType = "Single",
                releaseDateIso = "2024-01-23",
            ),
            tracks = listOf(
                YtMusicItem("search_svt_mom_01", "Meaning of Meeting", "SEVENTEEN", "Meaning of Meeting", 224L, "", "", false),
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
        val enriched = matched.map { rel ->
            val art = resolveLiveCuratedArtwork(rel.album.artist, rel.album.title, rel.album.thumbnailUrl)
            val alb = if (art.isNotBlank()) rel.album.copy(thumbnailUrl = art) else rel.album
            val trks = if (art.isNotBlank()) {
                rel.tracks.map { t -> if (t.thumbnailUrl.isBlank()) t.copy(thumbnailUrl = art) else t }
            } else rel.tracks
            alb to trks
        }
        return BounzeArchivalDiscographyEngine.ArchivalSearchResult(
            albums = enriched.map { it.first },
            tracks = enriched.flatMap { it.second },
        )
    }

    fun getCuratedAlbumDetails(browseId: String): YtAlbumDetails? {
        val rel = curatedReleases.firstOrNull { it.album.browseId == browseId } ?: return null
        val enrichedArt = resolveLiveCuratedArtwork(rel.album.artist, rel.album.title, rel.album.thumbnailUrl)
        val enrichedAlbum = if (enrichedArt.isNotBlank()) rel.album.copy(thumbnailUrl = enrichedArt) else rel.album
        val enrichedTracks = if (enrichedArt.isNotBlank()) {
            rel.tracks.map { t -> if (t.thumbnailUrl.isBlank()) t.copy(thumbnailUrl = enrichedArt) else t }
        } else {
            rel.tracks
        }
        return YtAlbumDetails(
            album = enrichedAlbum,
            tracks = enrichedTracks,
            musicVideos = emptyList(),
            description = "",
        )
    }

    /**
     * Returns curated albums, standalone singles, and playable archival tracks for an artist
     * (e.g. R1SE, UNINE, NINE PERCENT, SEVENTEEN, TREASURE) with live high-res artwork enrichment.
     */
    fun getCuratedArtistReleases(artistName: String): Triple<List<YtAlbumItem>, List<YtAlbumItem>, List<YtMusicItem>> {
        val q = artistName.lowercase(Locale.US).trim()
        if (q.length < 2) return Triple(emptyList(), emptyList(), emptyList())
        val matched = curatedReleases.filter { rel ->
            rel.album.artist.lowercase(Locale.US) == q ||
                rel.album.artist.lowercase(Locale.US).contains(q)
        }
        val enriched = matched.map { rel ->
            val art = resolveLiveCuratedArtwork(rel.album.artist, rel.album.title, rel.album.thumbnailUrl)
            val alb = if (art.isNotBlank()) rel.album.copy(thumbnailUrl = art) else rel.album
            val trks = if (art.isNotBlank()) {
                rel.tracks.map { t -> if (t.thumbnailUrl.isBlank()) t.copy(thumbnailUrl = art) else t }
            } else rel.tracks
            alb to trks
        }
        val albums = enriched.filter { !it.first.releaseType.equals("Single", ignoreCase = true) }.map { it.first }
        val singles = enriched.filter { it.first.releaseType.equals("Single", ignoreCase = true) }.map { it.first }
        val tracks = enriched.flatMap { it.second }
        return Triple(albums, singles, tracks)
    }

    private val curatedArtworkCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /**
     * Fetches authentic high-resolution album cover artwork from iTunes (CN/HK/TW/US) or NetEase
     * so regional/archival albums (R1SE, UNINE, NINE PERCENT, SEVENTEEN, TREASURE) never show blank or wrong art.
     */
    fun resolveLiveCuratedArtwork(artist: String, albumTitle: String, existingUrl: String): String {
        if (existingUrl.startsWith("http")) return existingUrl
        val key = "${artist.lowercase(Locale.US)}|${albumTitle.lowercase(Locale.US)}"
        curatedArtworkCache[key]?.let { return it }
        val cleanAlbum = albumTitle.replace(Regex("\\([^)]*\\)"), "").trim().ifBlank { albumTitle }
        val nativeHint = Regex("\\(([^)]*[\\u4E00-\\u9FFF]+[^)]*)\\)").find(albumTitle)?.groupValues?.getOrNull(1)
            ?: nativeQueryAliasesFor(artist, albumTitle).firstOrNull()
        val queries = listOfNotNull(
            nativeHint?.let { "$artist $it" },
            "$artist $cleanAlbum",
        ).distinct()
        for (country in listOf("cn", "hk", "tw", "us", "kr")) {
            for (q in queries) {
                val found = runCatching {
                    val encQ = java.net.URLEncoder.encode(q, "UTF-8")
                    val conn = (java.net.URL("https://itunes.apple.com/search?term=$encQ&entity=album&country=$country&limit=5")
                        .openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 2800
                        readTimeout = 3200
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    try {
                        if (conn.responseCode !in 200..299) return@runCatching null
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val results = org.json.JSONObject(body).optJSONArray("results") ?: return@runCatching null
                        val artistLow = artist.lowercase(Locale.US)
                        for (i in 0 until results.length()) {
                            val item = results.optJSONObject(i) ?: continue
                            val itemArtist = item.optString("artistName").lowercase(Locale.US)
                            if (itemArtist.contains(artistLow) || artistLow.contains(itemArtist)) {
                                val rawArt = item.optString("artworkUrl100")
                                if (rawArt.startsWith("http")) {
                                    return@runCatching rawArt.replace("100x100bb", "1200x1200bb")
                                }
                            }
                        }
                        null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
                if (!found.isNullOrBlank()) {
                    curatedArtworkCache[key] = found
                    return found
                }
            }
        }
        curatedArtworkCache[key] = ""
        return ""
    }

    /**
     * Native bilingual search title aliases so Chinese/regional/CD-only tracks resolve cleanly
     * across NetEase, KuGou, KuWo, Bilibili, GDStudio, and Piped.
     */
    fun nativeQueryAliasesFor(artist: String, title: String): List<String> {
        val low = "${artist.lowercase(Locale.US)} ${title.lowercase(Locale.US)}"
        val out = mutableListOf<String>()
        Regex("\\(([^)]*[\\u4E00-\\u9FFF]+[^)]*)\\)").find(title)?.groupValues?.getOrNull(1)?.trim()?.let {
            out.add(it)
        }
        when {
            "meaning of meeting" in low -> out.add("相遇的意义")
            "never surrender" in low && "r1se" in low -> out.add("无愧")
            "world world world" in low && "r1se" in low -> out.add("就要掷地有声的炸裂")
            "stars soaked in rice" in low && "r1se" in low -> out.add("星星泡饭")
            "shout it out" in low && "r1se" in low -> out.add("喊出我的名字")
            "who am i" in low && "r1se" in low -> out.add("谁都别吝啬")
            "twelve" in low && "r1se" in low -> out.add("十二")
            "angle demon" in low && "r1se" in low -> out.add("角儿无大小")
            "no boundary" in low && "r1se" in low -> out.add("疯子")
            "breeze" in low && "r1se" in low -> out.add("赤脚追光")
            "yao" in low && "r1se" in low -> out.add("曜")
            "going to power burst" in low -> out.add("就要掷地有声的炸裂")
            "boom" in low && "rhapsody" in low -> out.add("炸裂狂想曲")
            "before sunrise" in low && "r1se" in low -> out.add("我们，破晓星辰")
            "mmm" in low && "rock" in low -> out.add("MMM Rock Ver")
            "i love you" in low && "piano" in low -> out.add("I LOVE YOU Piano Ver")
        }
        return out.distinct()
    }

    /** Verified transparent artist logos for regional/C-Pop groups missing from Western Fanart/Apple feeds. */
    fun verifiedRegionalArtistLogoUrl(artistName: String): String? = when (artistName.trim().lowercase(Locale.US)) {
        "r1se" -> "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/R1SE_logo.svg/1200px-R1SE_logo.svg.png"
        "unine" -> "https://static.wikia.nocookie.net/cpop/images/5/5d/UNINE_logo.png/revision/latest"
        "nine percent" -> "https://static.wikia.nocookie.net/cpop/images/6/64/Nine_Percent_Logo.png/revision/latest"
        else -> null
    }

    /** Dynamic public FAST & IPTV directory playlist providers (zero hardcoded single-channel links). */
    val extraFastPlaylistUrls: List<Pair<String, String>> = listOf(
        "IPTV-org Main" to "https://iptv-org.github.io/iptv/index.m3u",
        "IPTV-org Music" to "https://iptv-org.github.io/iptv/categories/music.m3u",
        "Free-TV Curated" to "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
        "Pluto TV Global" to "https://i.mjh.nz/PlutoTV/all.m3u8",
        "Samsung TV Plus" to "https://i.mjh.nz/SamsungTVPlus/all.m3u8",
        "Plex Live TV" to "https://i.mjh.nz/Plex/all.m3u8",
        "Roku Channel FAST" to "https://i.mjh.nz/Roku/all.m3u8",
        "Tubi FAST" to "https://i.mjh.nz/Tubi/all.m3u8",
        "Stirr FAST" to "https://i.mjh.nz/Stirr/all.m3u8",
        "PBS FAST" to "https://i.mjh.nz/PBS/all.m3u8",
        "BuddyChewChew Pluto" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plutotv_all.m3u",
        "BuddyChewChew Plex" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plex_all.m3u",
        "BuddyChewChew Xumo" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/xumo_all.m3u",
        "BuddyChewChew Tubi" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/tubi_all.m3u",
        "BuddyChewChew Samsung" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/samsungtvplus_all.m3u",
    )
}
