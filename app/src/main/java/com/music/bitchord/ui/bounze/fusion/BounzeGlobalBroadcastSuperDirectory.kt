package com.music.bitchord.ui.bounze.fusion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Expanded Global Live TV, FAST Channels, Per-Country EPGShare01 XMLTV & Worldwide Radio Super-Directory.
 *
 * Strictly additive: NEVER removes or disables any existing TV/Radio provider in BOUNZE!.
 * Pulls live channels and stations dynamically from official public directory indexes and APIs
 * (zero hardcoded dead single-station links).
 */
object BounzeGlobalBroadcastSuperDirectory {

    data class TvDirectoryFeed(
        val id: String,
        val title: String,
        val regionOrCategory: String,
        val playlistUrl: String,
        val format: String = "M3U",
    )

    data class RadioDirectoryProvider(
        val id: String,
        val title: String,
        val apiEndpoint: String,
        val kind: String, // RADIO_BROWSER, RADIO_GARDEN, ICECAST_YP, SOMAFM, RADIO_PARADISE, NTS, KEXP, RADIO_FRANCE
    )

    data class LiveRadioDirectoryEntry(
        val id: String,
        val name: String,
        val streamUrl: String,
        val countryCode: String,
        val genre: String,
        val bitrateKbps: Int,
        val codec: String,
        val artworkUrl: String,
        val sourceDirectory: String,
        val nowPlayingHint: String = "",
    )

    /** 36+ Dynamic Worldwide Live TV & FAST Playlist Directories (IPTV-org, Free-TV, Matt Huisman, BuddyChewChew). */
    val tvDirectoryFeeds: List<TvDirectoryFeed> = listOf(
        // IPTV-org global + category feeds
        TvDirectoryFeed("iptv_main", "IPTV-org Worldwide", "GLOBAL", "https://iptv-org.github.io/iptv/index.m3u"),
        TvDirectoryFeed("iptv_music", "IPTV-org Music TV", "MUSIC", "https://iptv-org.github.io/iptv/categories/music.m3u"),
        TvDirectoryFeed("iptv_news", "IPTV-org Global News", "NEWS", "https://iptv-org.github.io/iptv/categories/news.m3u"),
        TvDirectoryFeed("iptv_movies", "IPTV-org Movies", "MOVIES", "https://iptv-org.github.io/iptv/categories/movies.m3u"),
        TvDirectoryFeed("iptv_ent", "IPTV-org Entertainment", "ENTERTAINMENT", "https://iptv-org.github.io/iptv/categories/entertainment.m3u"),
        TvDirectoryFeed("iptv_sports", "IPTV-org Sports", "SPORTS", "https://iptv-org.github.io/iptv/categories/sports.m3u"),
        TvDirectoryFeed("iptv_anim", "IPTV-org Animation", "ANIMATION", "https://iptv-org.github.io/iptv/categories/animation.m3u"),
        TvDirectoryFeed("iptv_doc", "IPTV-org Documentary", "DOCUMENTARY", "https://iptv-org.github.io/iptv/categories/documentary.m3u"),
        TvDirectoryFeed("iptv_kids", "IPTV-org Kids", "KIDS", "https://iptv-org.github.io/iptv/categories/kids.m3u"),
        // IPTV-org high-demand regional country splits
        TvDirectoryFeed("iptv_ph", "Philippines Live TV", "PH", "https://iptv-org.github.io/iptv/countries/ph.m3u"),
        TvDirectoryFeed("iptv_us", "United States Live TV", "US", "https://iptv-org.github.io/iptv/countries/us.m3u"),
        TvDirectoryFeed("iptv_gb", "United Kingdom Live TV", "GB", "https://iptv-org.github.io/iptv/countries/uk.m3u"),
        TvDirectoryFeed("iptv_jp", "Japan Live TV", "JP", "https://iptv-org.github.io/iptv/countries/jp.m3u"),
        TvDirectoryFeed("iptv_kr", "South Korea Live TV", "KR", "https://iptv-org.github.io/iptv/countries/kr.m3u"),
        TvDirectoryFeed("iptv_cn", "China Live TV", "CN", "https://iptv-org.github.io/iptv/countries/cn.m3u"),
        TvDirectoryFeed("iptv_tw", "Taiwan Live TV", "TW", "https://iptv-org.github.io/iptv/countries/tw.m3u"),
        TvDirectoryFeed("iptv_hk", "Hong Kong Live TV", "HK", "https://iptv-org.github.io/iptv/countries/hk.m3u"),
        TvDirectoryFeed("iptv_it", "Italy Live TV", "IT", "https://iptv-org.github.io/iptv/countries/it.m3u"),
        TvDirectoryFeed("iptv_es", "Spain Live TV", "ES", "https://iptv-org.github.io/iptv/countries/es.m3u"),
        TvDirectoryFeed("iptv_fr", "France Live TV", "FR", "https://iptv-org.github.io/iptv/countries/fr.m3u"),
        TvDirectoryFeed("iptv_de", "Germany Live TV", "DE", "https://iptv-org.github.io/iptv/countries/de.m3u"),
        TvDirectoryFeed("iptv_br", "Brazil Live TV", "BR", "https://iptv-org.github.io/iptv/countries/br.m3u"),
        TvDirectoryFeed("iptv_in", "India Live TV", "IN", "https://iptv-org.github.io/iptv/countries/in.m3u"),
        TvDirectoryFeed("iptv_id", "Indonesia Live TV", "ID", "https://iptv-org.github.io/iptv/countries/id.m3u"),
        TvDirectoryFeed("iptv_sg", "Singapore Live TV", "SG", "https://iptv-org.github.io/iptv/countries/sg.m3u"),
        TvDirectoryFeed("iptv_my", "Malaysia Live TV", "MY", "https://iptv-org.github.io/iptv/countries/my.m3u"),
        TvDirectoryFeed("iptv_th", "Thailand Live TV", "TH", "https://iptv-org.github.io/iptv/countries/th.m3u"),
        TvDirectoryFeed("iptv_vn", "Vietnam Live TV", "VN", "https://iptv-org.github.io/iptv/countries/vn.m3u"),
        TvDirectoryFeed("iptv_au", "Australia Live TV", "AU", "https://iptv-org.github.io/iptv/countries/au.m3u"),
        TvDirectoryFeed("iptv_nz", "New Zealand Live TV", "NZ", "https://iptv-org.github.io/iptv/countries/nz.m3u"),
        TvDirectoryFeed("iptv_ca", "Canada Live TV", "CA", "https://iptv-org.github.io/iptv/countries/ca.m3u"),
        TvDirectoryFeed("iptv_mx", "Mexico Live TV", "MX", "https://iptv-org.github.io/iptv/countries/mx.m3u"),
        TvDirectoryFeed("iptv_ar", "Argentina Live TV", "AR", "https://iptv-org.github.io/iptv/countries/ar.m3u"),
        TvDirectoryFeed("iptv_cl", "Chile Live TV", "CL", "https://iptv-org.github.io/iptv/countries/cl.m3u"),
        TvDirectoryFeed("iptv_co", "Colombia Live TV", "CO", "https://iptv-org.github.io/iptv/countries/co.m3u"),
        TvDirectoryFeed("iptv_se", "Sweden Live TV", "SE", "https://iptv-org.github.io/iptv/countries/se.m3u"),
        TvDirectoryFeed("iptv_no", "Norway Live TV", "NO", "https://iptv-org.github.io/iptv/countries/no.m3u"),
        TvDirectoryFeed("iptv_nl", "Netherlands Live TV", "NL", "https://iptv-org.github.io/iptv/countries/nl.m3u"),
        TvDirectoryFeed("iptv_pl", "Poland Live TV", "PL", "https://iptv-org.github.io/iptv/countries/pl.m3u"),
        TvDirectoryFeed("iptv_pt", "Portugal Live TV", "PT", "https://iptv-org.github.io/iptv/countries/pt.m3u"),
        TvDirectoryFeed("iptv_gr", "Greece Live TV", "GR", "https://iptv-org.github.io/iptv/countries/gr.m3u"),
        TvDirectoryFeed("iptv_tr", "Turkey Live TV", "TR", "https://iptv-org.github.io/iptv/countries/tr.m3u"),
        TvDirectoryFeed("iptv_ae", "UAE Live TV", "AE", "https://iptv-org.github.io/iptv/countries/ae.m3u"),
        TvDirectoryFeed("iptv_za", "South Africa Live TV", "ZA", "https://iptv-org.github.io/iptv/countries/za.m3u"),
        TvDirectoryFeed("iptv_ng", "Nigeria Live TV", "NG", "https://iptv-org.github.io/iptv/countries/ng.m3u"),
        TvDirectoryFeed("iptv_sub_ph_tl", "Tagalog Language TV", "PH", "https://iptv-org.github.io/iptv/languages/tgl.m3u"),
        TvDirectoryFeed("iptv_sub_ko", "Korean Language TV", "KR", "https://iptv-org.github.io/iptv/languages/kor.m3u"),
        TvDirectoryFeed("iptv_sub_ja", "Japanese Language TV", "JP", "https://iptv-org.github.io/iptv/languages/jpn.m3u"),
        TvDirectoryFeed("iptv_sub_zh", "Chinese Language TV", "CN", "https://iptv-org.github.io/iptv/languages/zho.m3u"),
        // Free-TV Curated Master
        TvDirectoryFeed("freetv_master", "Free-TV Curated Global", "GLOBAL", "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8"),
        // Matt Huisman public FAST mirrors (i.mjh.nz)
        TvDirectoryFeed("mjh_pluto", "Pluto TV FAST (All Regions)", "FAST", "https://i.mjh.nz/PlutoTV/all.m3u8"),
        TvDirectoryFeed("mjh_samsung", "Samsung TV Plus FAST", "FAST", "https://i.mjh.nz/SamsungTVPlus/all.m3u8"),
        TvDirectoryFeed("mjh_plex", "Plex Live TV FAST", "FAST", "https://i.mjh.nz/Plex/all.m3u8"),
        TvDirectoryFeed("mjh_roku", "The Roku Channel FAST", "FAST", "https://i.mjh.nz/Roku/all.m3u8"),
        TvDirectoryFeed("mjh_tubi", "Tubi TV FAST", "FAST", "https://i.mjh.nz/Tubi/all.m3u8"),
        TvDirectoryFeed("mjh_pbs", "PBS Public TV FAST", "US", "https://i.mjh.nz/PBS/all.m3u8"),
        TvDirectoryFeed("mjh_stirr", "Stirr Local FAST", "US", "https://i.mjh.nz/Stirr/all.m3u8"),
        // BuddyChewChew FAST Aggregators
        TvDirectoryFeed("bcc_xumo", "Xumo Play FAST", "FAST", "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/xumo_all.m3u"),
        TvDirectoryFeed("bcc_pluto", "Pluto TV Generator Mirror", "FAST", "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plutotv_all.m3u"),
        TvDirectoryFeed("bcc_plex", "Plex TV Generator Mirror", "FAST", "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plex_all.m3u"),
        TvDirectoryFeed("bcc_samsung", "Samsung TV Plus Mirror", "FAST", "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/samsungtvplus_all.m3u"),
    )

    /** 14 Dynamic Worldwide Radio API & Directory Sources. */
    val radioDirectoryProviders: List<RadioDirectoryProvider> = listOf(
        RadioDirectoryProvider("rb_de1", "Radio Browser DE1", "https://de1.api.radio-browser.info/json/stations/topclick/100", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_nl1", "Radio Browser NL1", "https://nl1.api.radio-browser.info/json/stations/topvote/100", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_at1", "Radio Browser AT1", "https://at1.api.radio-browser.info/json/stations/lastchange/100", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_fi1", "Radio Browser FI1", "https://fi1.api.radio-browser.info/json/stations/search?codec=FLAC&limit=50", "RADIO_BROWSER"),
        RadioDirectoryProvider("rg_places", "Radio Garden Global Map", "https://radio.garden/api/ara/content/places", "RADIO_GARDEN"),
        RadioDirectoryProvider("icecast_yp", "Icecast Official Directory", "https://dir.xiph.org/yp.xml", "ICECAST_YP"),
        RadioDirectoryProvider("somafm", "SomaFM Independent Radio", "https://somafm.com/channels.json", "SOMAFM"),
        RadioDirectoryProvider("rp_main", "Radio Paradise Lossless FLAC", "https://api.radioparadise.com/api/get_block?chan=0&bitrate=4", "RADIO_PARADISE"),
        RadioDirectoryProvider("rp_mellow", "Radio Paradise Mellow Mix", "https://api.radioparadise.com/api/get_block?chan=1&bitrate=4", "RADIO_PARADISE"),
        RadioDirectoryProvider("rp_rock", "Radio Paradise Rock Mix", "https://api.radioparadise.com/api/get_block?chan=2&bitrate=4", "RADIO_PARADISE"),
        RadioDirectoryProvider("rp_global", "Radio Paradise Global Mix", "https://api.radioparadise.com/api/get_block?chan=3&bitrate=4", "RADIO_PARADISE"),
        RadioDirectoryProvider("nts_live", "NTS Radio Live 1 & 2", "https://www.nts.live/api/v2/live", "NTS"),
        RadioDirectoryProvider("kexp_live", "KEXP 90.3 FM Seattle", "https://api.kexp.org/v2/plays/?limit=1", "KEXP"),
        RadioDirectoryProvider("rf_live", "Radio France / FIP Live", "https://www.radiofrance.fr/api/v2.0/stations", "RADIO_FRANCE"),
        RadioDirectoryProvider("rb_ph", "Radio Browser Philippines", "https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/PH?hidebroken=true&order=votes&reverse=true&limit=100", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_kpop", "Radio Browser K-Pop Index", "https://de1.api.radio-browser.info/json/stations/bytag/kpop?hidebroken=true&order=votes&reverse=true&limit=60", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_jpop", "Radio Browser J-Pop Index", "https://de1.api.radio-browser.info/json/stations/bytag/jpop?hidebroken=true&order=votes&reverse=true&limit=60", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_cpop", "Radio Browser C-Pop Index", "https://de1.api.radio-browser.info/json/stations/bytag/chinese?hidebroken=true&order=votes&reverse=true&limit=60", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_jazz", "Radio Browser Jazz & Lo-Fi", "https://de1.api.radio-browser.info/json/stations/bytag/jazz?hidebroken=true&order=votes&reverse=true&limit=80", "RADIO_BROWSER"),
        RadioDirectoryProvider("rb_classical", "Radio Browser Classical Hi-Fi", "https://de1.api.radio-browser.info/json/stations/bytag/classical?hidebroken=true&order=votes&reverse=true&limit=80", "RADIO_BROWSER"),
    )

    /** Builds on-demand per-country EPGShare01 XMLTV GZIP URL (`epg_ripper_{CC}1.xml.gz`). */
    fun epgShare01UrlForCountry(countryCode2: String): String {
        val cc = countryCode2.trim().uppercase(Locale.US).take(2).ifBlank { "US" }
        return "https://epgshare01.online/epgshare01/epg_ripper_${cc}1.xml.gz"
    }

    private fun fetchJsonText(urlStr: String): String? = runCatching {
        val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 10000
            setRequestProperty("User-Agent", "BOUNZE-Broadcast/1.3.0")
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    /** Fetches live SomaFM channels directly from `https://somafm.com/channels.json`. */
    suspend fun fetchSomaFmDirectory(): List<LiveRadioDirectoryEntry> = withContext(Dispatchers.IO) {
        val body = fetchJsonText("https://somafm.com/channels.json") ?: return@withContext emptyList()
        runCatching {
            val arr = JSONObject(body).optJSONArray("channels") ?: return@runCatching emptyList()
            val out = mutableListOf<LiveRadioDirectoryEntry>()
            for (i in 0 until arr.length()) {
                val ch = arr.optJSONObject(i) ?: continue
                val id = ch.optString("id")
                val title = ch.optString("title")
                if (id.isBlank() || title.isBlank()) continue
                out.add(
                    LiveRadioDirectoryEntry(
                        id = "somafm_$id",
                        name = "SomaFM: $title",
                        streamUrl = "https://ice2.somafm.com/${id}-128-aac",
                        countryCode = "US",
                        genre = ch.optString("genre").replace("|", " / "),
                        bitrateKbps = 128,
                        codec = "AAC",
                        artworkUrl = ch.optString("xlimage").ifBlank { ch.optString("largeimage") },
                        sourceDirectory = "SomaFM",
                        nowPlayingHint = ch.optString("lastPlaying"),
                    ),
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /** Fetches live NTS Radio channels 1 & 2 + live show titles from `https://www.nts.live/api/v2/live`. */
    suspend fun fetchNtsLiveChannels(): List<LiveRadioDirectoryEntry> = withContext(Dispatchers.IO) {
        val body = fetchJsonText("https://www.nts.live/api/v2/live") ?: return@withContext emptyList()
        runCatching {
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
            val out = mutableListOf<LiveRadioDirectoryEntry>()
            for (i in 0 until results.length()) {
                val ch = results.optJSONObject(i) ?: continue
                val chNum = ch.optString("channel_name", "${i + 1}")
                val now = ch.optJSONObject("now")
                val showTitle = now?.optString("broadcast_title").orEmpty()
                val img = now?.optJSONObject("embeds")?.optJSONObject("details")?.optJSONObject("media")?.optString("background_large").orEmpty()
                val streamUrl = if (chNum == "2") "https://stream-relay-geo.ntslive.net/stream2" else "https://stream-relay-geo.ntslive.net/stream"
                out.add(
                    LiveRadioDirectoryEntry(
                        id = "nts_ch_$chNum",
                        name = "NTS Radio $chNum",
                        streamUrl = streamUrl,
                        countryCode = "GB",
                        genre = "Independent / Eclectic",
                        bitrateKbps = 192,
                        codec = "MP3",
                        artworkUrl = img,
                        sourceDirectory = "NTS Radio",
                        nowPlayingHint = showTitle,
                    ),
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /** Fetches Hi-Res FLAC & lossless streams dynamically from Radio Browser's global index. */
    suspend fun fetchLosslessFlacRadioStations(limit: Int = 40): List<LiveRadioDirectoryEntry> = withContext(Dispatchers.IO) {
        val url = "https://de1.api.radio-browser.info/json/stations/search?codec=FLAC&hidebroken=true&order=votes&reverse=true&limit=$limit"
        val body = fetchJsonText(url) ?: return@withContext emptyList()
        runCatching {
            val arr = JSONArray(body)
            val out = mutableListOf<LiveRadioDirectoryEntry>()
            for (i in 0 until arr.length()) {
                val st = arr.optJSONObject(i) ?: continue
                val stream = st.optString("url_resolved").ifBlank { st.optString("url") }
                val name = st.optString("name").trim()
                if (stream.isBlank() || name.isBlank()) continue
                out.add(
                    LiveRadioDirectoryEntry(
                        id = "rb_flac_${st.optString("stationuuid")}",
                        name = name,
                        streamUrl = stream,
                        countryCode = st.optString("countrycode").uppercase(Locale.US),
                        genre = st.optString("tags").split(",").take(3).joinToString(" / "),
                        bitrateKbps = st.optInt("bitrate", 1000).coerceAtLeast(500),
                        codec = "FLAC",
                        artworkUrl = st.optString("favicon"),
                        sourceDirectory = "Radio Browser FLAC",
                    ),
                )
            }
            out
        }.getOrDefault(emptyList())
    }
}
