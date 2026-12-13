package com.example.bounze.core.integration

import java.net.URLEncoder

enum class ProviderCategory {
    LYRICS_TIER_1_SYLLABLE,
    LYRICS_TIER_2_LINE,
    LYRICS_TIER_3_CJK_ASIAN,
    LYRICS_TIER_4_JP_KR,
    LYRICS_TIER_5_STREAMING,
    LYRICS_TIER_6_PLAIN_FALLBACK,
    COVER_ART_STATIC,
    COVER_ART_ANIMATED,
    ARTIST_LOGO_SIGNATURE,
    METADATA_CORE,
    METADATA_ID_RESOLVER,
    AUDIO_FINGERPRINT_FEATURES,
    METADATA_REGIONAL_NICHE,
    UNPUBLISHED_DELISTED,
    LIVE_TV_EPG,
    LIVE_RADIO,
    GLOBE_FLAGS,
    STREAMING_ENGINE,
    CLOUD_SELF_HOSTED,
    TRANSLATION_ROMANIZATION,
    SONG_RECOGNITION,
    AI_VOCAL_AUTO_LYRICS,
    DSP_DECODERS_THEORY,
    CHARTS_CONCERTS_REVIEWS,
    SCROBBLING_PLAYLIST_SYNC,
    PODCASTS_SOUNDSCAPES_ARCADE,
    SOCIAL_P2P_AUTH_DIST
}

data class ProviderEndpoint(
    val id: String,
    val name: String,
    val category: ProviderCategory,
    val baseUrl: String,
    val fallbackUrls: List<String> = emptyList(),
    val requiresAuth: Boolean = false,
    val supportsIsrc: Boolean = false,
    val supportsSyllableSync: Boolean = false,
    val license: String = "Public / Open Endpoint"
)

object BounzeProviderCatalog {

    val allProviders: List<ProviderEndpoint> = listOf(
        ProviderEndpoint("lrc_red", "lrc.red", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://lrc.red", supportsIsrc = true, supportsSyllableSync = true),
        ProviderEndpoint("amll_ttml_db", "AMLL TTML DB", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://api.amll.dev", listOf("https://raw.githubusercontent.com/amll-dev/amll-ttml-db/main"), supportsSyllableSync = true, license = "CC0"),
        ProviderEndpoint("spicy_lyrics", "Spicy Lyrics", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://developers.spicylyrics.org", supportsSyllableSync = true),
        ProviderEndpoint("unison", "Unison", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://unison.betterlyrics.org", listOf("https://unison.boidu.dev"), supportsIsrc = true, supportsSyllableSync = true, license = "ODbL"),
        ProviderEndpoint("better_lyrics", "Better Lyrics API", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://api.betterlyrics.org", listOf("https://lyrics-api.boidu.dev"), supportsSyllableSync = true, license = "GPL-3.0"),
        ProviderEndpoint("better_lyrics_portato", "BetterLyrics Portato", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://api.betterlyrics.org/ttml/getLyrics", supportsSyllableSync = true, license = "GPL-3.0"),
        ProviderEndpoint("bini_lyrics", "BiniLyrics", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://lyrics-api.binimum.org", supportsSyllableSync = true),
        ProviderEndpoint("youlyplus", "YouLyPlus (LyricsPlus)", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://lyricsplus.binimum.org", listOf("https://lyricsplus.atomix.one"), supportsSyllableSync = true),
        ProviderEndpoint("lastwave_clashgram", "LastWaveLyricsAPI", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://clashgram.org", supportsIsrc = true, supportsSyllableSync = true),
        ProviderEndpoint("paxsenix", "Paxsenix Lyrics API", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://lyrics.paxsenix.org", supportsSyllableSync = true),
        ProviderEndpoint("lyricify_syllable", "Lyricify Syllable", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://api.lyricify.app", listOf("https://api.credits.fm"), supportsIsrc = true, supportsSyllableSync = true),
        ProviderEndpoint("lunabeat", "LunaBeat Mirror", ProviderCategory.LYRICS_TIER_1_SYLLABLE, "https://2755337087.github.io"),

        ProviderEndpoint("lrclib", "LRCLIB", ProviderCategory.LYRICS_TIER_2_LINE, "https://lrclib.net/api"),
        ProviderEndpoint("lrcmux", "LRCMux", ProviderCategory.LYRICS_TIER_2_LINE, "https://lrcmux.dev", license = "MIT"),
        ProviderEndpoint("simpmusic", "SimpMusic Lyrics API", ProviderCategory.LYRICS_TIER_2_LINE, "https://api-lyrics.simpmusic.org"),
        ProviderEndpoint("textyl", "Textyl API", ProviderCategory.LYRICS_TIER_2_LINE, "https://api.textyl.co/api/lyrics"),
        ProviderEndpoint("megalobiz", "Megalobiz", ProviderCategory.LYRICS_TIER_2_LINE, "https://www.megalobiz.com"),
        ProviderEndpoint("lyricsify", "Lyricsify", ProviderCategory.LYRICS_TIER_2_LINE, "https://www.lyricsify.com"),
        ProviderEndpoint("rc_lyrics_band", "RC Lyrics Band", ProviderCategory.LYRICS_TIER_2_LINE, "https://rclyricsband.com"),
        ProviderEndpoint("rentanadviser", "RentAnAdviser", ProviderCategory.LYRICS_TIER_2_LINE, "https://www.rentanadviser.com/subtitles/getsubtitle.aspx"),

        ProviderEndpoint("netease", "NetEase Cloud Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://music.163.com", supportsSyllableSync = true),
        ProviderEndpoint("qq_music", "QQ Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://c.y.qq.com", listOf("https://u.y.qq.com"), supportsSyllableSync = true),
        ProviderEndpoint("kugou", "KuGou Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://lyrics.kugou.com", listOf("https://krcdn.kugou.com"), supportsSyllableSync = true),
        ProviderEndpoint("kuwo", "KuWo Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://m.kuwo.cn", listOf("https://newlyric.kuwo.cn"), supportsSyllableSync = true),
        ProviderEndpoint("migu", "Migu Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://music.migu.cn", supportsSyllableSync = true),
        ProviderEndpoint("soda_qishui", "Soda / Qishui Music", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://api.qishui.com", listOf("https://beta-luna.douyin.com"), supportsSyllableSync = true),
        ProviderEndpoint("bilibili_subtitles", "Bilibili Subtitles", ProviderCategory.LYRICS_TIER_3_CJK_ASIAN, "https://api.bilibili.com"),

        ProviderEndpoint("petitlyrics", "PetitLyrics", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://p0.petitlyrics.com", supportsSyllableSync = true),
        ProviderEndpoint("alsong", "ALSong", ProviderCategory.LYRICS_TIER_4_JP_KR, "http://lyrics.alsong.co.kr/alsongwebservice/service1.asmx"),
        ProviderEndpoint("bugs_music", "Bugs! Music", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://m.bugs.co.kr", listOf("https://music.bugs.co.kr")),
        ProviderEndpoint("melon_genie_flo", "Melon / Genie / FLO", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://www.music-flo.com", listOf("https://www.melon.com", "https://www.genie.co.kr")),
        ProviderEndpoint("utaten_utanet", "UtaTen & Uta-Net", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://utaten.com", listOf("https://www.uta-net.com")),
        ProviderEndpoint("lyrical_nonsense", "Lyrical Nonsense", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://www.lyrical-nonsense.com"),
        ProviderEndpoint("color_coded_lyrics", "Color Coded Lyrics & Klyrics", ProviderCategory.LYRICS_TIER_4_JP_KR, "https://colorcodedlyrics.com", listOf("https://klyrics.net")),

        ProviderEndpoint("musixmatch", "Musixmatch", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://apic-desktop.musixmatch.com/ws/1.1", supportsSyllableSync = true),
        ProviderEndpoint("spotify_lyrics", "Spotify Color-Lyrics", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://spclient.wg.spotify.com/color-lyrics/v2/track", requiresAuth = true),
        ProviderEndpoint("apple_music_lyrics", "Apple Music Lyrics", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://amp-api.music.apple.com/v1/catalog", requiresAuth = true, supportsSyllableSync = true),
        ProviderEndpoint("ytm_innertube_lyrics", "YouTube Music InnerTube & TimedText", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://music.youtube.com/youtubei/v1", listOf("https://www.youtube.com/api/timedtext")),
        ProviderEndpoint("deezer_lyrics", "Deezer Lyrics", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://pipe.deezer.com/api", listOf("https://www.deezer.com/ajax/gw-light.php")),
        ProviderEndpoint("tidal_lyrics", "Tidal Lyrics", ProviderCategory.LYRICS_TIER_5_STREAMING, "https://listen.tidal.com/v1/tracks", requiresAuth = true),

        ProviderEndpoint("genius", "Genius", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://api.genius.com"),
        ProviderEndpoint("lyrics_ovh", "Lyrics.ovh", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://api.lyrics.ovh/v1"),
        ProviderEndpoint("lyrist", "Lyrist", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://lyrist.vercel.app/api", license = "MIT"),
        ProviderEndpoint("vagalume", "Vagalume", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://api.vagalume.com.br/search.php"),
        ProviderEndpoint("letras_mus_br", "Letras.mus.br", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://www.letras.mus.br"),
        ProviderEndpoint("chartlyrics", "ChartLyrics", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "http://api.chartlyrics.com/apiv1.asmx/SearchLyricDirect"),
        ProviderEndpoint("azlyrics_bandcamp", "AZLyrics / SongLyrics / Bandcamp", ProviderCategory.LYRICS_TIER_6_PLAIN_FALLBACK, "https://bandcamp.com"),

        ProviderEndpoint("itunes_artwork", "iTunes / Apple Music CDN", ProviderCategory.COVER_ART_STATIC, "https://itunes.apple.com/search"),
        ProviderEndpoint("cover_art_archive", "Cover Art Archive", ProviderCategory.COVER_ART_STATIC, "https://coverartarchive.org"),
        ProviderEndpoint("event_art_archive", "Event Art Archive", ProviderCategory.COVER_ART_STATIC, "https://eventartarchive.org"),
        ProviderEndpoint("deezer_art", "Deezer Public API", ProviderCategory.COVER_ART_STATIC, "https://api.deezer.com"),
        ProviderEndpoint("fanart_tv", "Fanart.tv v3.2", ProviderCategory.ARTIST_LOGO_SIGNATURE, "https://webservice.fanart.tv/v3.2/music"),
        ProviderEndpoint("theaudiodb", "TheAudioDB", ProviderCategory.ARTIST_LOGO_SIGNATURE, "https://www.theaudiodb.com/api/v1/json/2"),
        ProviderEndpoint("wikidata_commons", "Wikidata & Wikimedia Commons Logos/Signatures", ProviderCategory.ARTIST_LOGO_SIGNATURE, "https://www.wikidata.org/wiki/Special:EntityData", listOf("https://commons.wikimedia.org/w/api.php")),
        ProviderEndpoint("m8tec_animated", "Apple Music Animated Artworks", ProviderCategory.COVER_ART_ANIMATED, "https://artwork.m8tec.top/api/v1/artwork"),
        ProviderEndpoint("better_lyrics_artwork", "Better Lyrics Animated Artwork", ProviderCategory.COVER_ART_ANIMATED, "https://api.betterlyrics.org/artwork"),

        ProviderEndpoint("musicbrainz", "MusicBrainz WS/2", ProviderCategory.METADATA_CORE, "https://musicbrainz.org/ws/2", supportsIsrc = true),
        ProviderEndpoint("discogs", "Discogs API", ProviderCategory.METADATA_CORE, "https://api.discogs.com"),
        ProviderEndpoint("wikipedia_rest", "Wikipedia REST API", ProviderCategory.METADATA_CORE, "https://en.wikipedia.org/api/rest_v1/page/summary"),
        ProviderEndpoint("lastfm", "Last.fm API", ProviderCategory.METADATA_CORE, "https://ws.audioscrobbler.com/2.0"),
        ProviderEndpoint("listenbrainz", "ListenBrainz & MBID Mapper", ProviderCategory.METADATA_CORE, "https://api.listenbrainz.org/1", listOf("https://labs.api.listenbrainz.org/mbid-mapping")),
        ProviderEndpoint("gnudb", "GnuDB CDDB", ProviderCategory.METADATA_CORE, "https://gnudb.gnudb.org/~cddb/cddb.cgi"),
        ProviderEndpoint("songlink_odesli", "Songlink / Odesli", ProviderCategory.METADATA_ID_RESOLVER, "https://api.song.link/v1-alpha.1/links", supportsIsrc = true),
        ProviderEndpoint("musicfetch", "Musicfetch", ProviderCategory.METADATA_ID_RESOLVER, "https://api.musicfetch.io", supportsIsrc = true),
        ProviderEndpoint("spotify_web_api", "Spotify Web API", ProviderCategory.METADATA_ID_RESOLVER, "https://api.spotify.com/v1", requiresAuth = true, supportsIsrc = true),

        ProviderEndpoint("acoustid", "AcoustID Chromaprint", ProviderCategory.AUDIO_FINGERPRINT_FEATURES, "https://api.acoustid.org/v2/lookup"),
        ProviderEndpoint("reccobeats", "ReccoBeats", ProviderCategory.AUDIO_FINGERPRINT_FEATURES, "https://api.reccobeats.com"),
        ProviderEndpoint("acousticbrainz", "AcousticBrainz Archive", ProviderCategory.AUDIO_FINGERPRINT_FEATURES, "https://acousticbrainz.org"),
        ProviderEndpoint("freqblog", "FreqBlog Music API", ProviderCategory.AUDIO_FINGERPRINT_FEATURES, "https://freqblog.com"),

        ProviderEndpoint("vgmdb", "VGMdb", ProviderCategory.METADATA_REGIONAL_NICHE, "https://vgmdb.info/album", listOf("https://vgmdb.net")),
        ProviderEndpoint("vocadb", "VocaDB", ProviderCategory.METADATA_REGIONAL_NICHE, "https://vocadb.net/api"),
        ProviderEndpoint("touhoudb", "TouhouDB", ProviderCategory.METADATA_REGIONAL_NICHE, "https://touhoudb.com/api"),
        ProviderEndpoint("open_opus", "Open Opus Classical", ProviderCategory.METADATA_REGIONAL_NICHE, "https://api.openopus.org"),
        ProviderEndpoint("secondhandsongs", "SecondHandSongs", ProviderCategory.METADATA_REGIONAL_NICHE, "https://secondhandsongs.com", license = "CC BY-NC 3.0"),

        ProviderEndpoint("wayback_cdx", "Wayback Machine CDX", ProviderCategory.UNPUBLISHED_DELISTED, "https://web.archive.org/cdx/search/cdx"),
        ProviderEndpoint("douban_music", "Douban Music", ProviderCategory.UNPUBLISHED_DELISTED, "https://music.douban.com"),
        ProviderEndpoint("eurovisionworld", "Eurovisionworld", ProviderCategory.UNPUBLISHED_DELISTED, "https://eurovisionworld.com"),
        ProviderEndpoint("fourlyrics", "4Lyrics.eu", ProviderCategory.UNPUBLISHED_DELISTED, "https://4lyrics.eu"),
        ProviderEndpoint("diggiloo", "Diggiloo Thrush", ProviderCategory.UNPUBLISHED_DELISTED, "https://diggiloo.net"),
        ProviderEndpoint("lyricstranslate", "LyricsTranslate", ProviderCategory.UNPUBLISHED_DELISTED, "https://lyricstranslate.com"),
        ProviderEndpoint("fandom_cpop", "C-Pop Fandom Wiki", ProviderCategory.UNPUBLISHED_DELISTED, "https://cpop.fandom.com/api.php"),
        ProviderEndpoint("fandom_jesc", "Junior Eurovision Fandom Wiki", ProviderCategory.UNPUBLISHED_DELISTED, "https://junioreurovision.fandom.com/api.php", listOf("https://eurosong-contest.fandom.com/api.php")),
        ProviderEndpoint("fandom_kpop", "K-Pop & Produce Fandom Wiki", ProviderCategory.UNPUBLISHED_DELISTED, "https://kpop.fandom.com/api.php", listOf("https://produce101.fandom.com/api.php")),
        ProviderEndpoint("fandom_lostmedia", "Lost Media Archive Wiki", ProviderCategory.UNPUBLISHED_DELISTED, "https://lostmediaarchive.fandom.com/api.php", listOf("https://lostmediawiki.com")),
        ProviderEndpoint("namuwiki_moegirl", "NamuWiki & Moegirlpedia", ProviderCategory.UNPUBLISHED_DELISTED, "https://en.namu.wiki", listOf("https://zh.moegirl.org.cn")),
        ProviderEndpoint("internet_archive", "Internet Archive Metadata", ProviderCategory.UNPUBLISHED_DELISTED, "https://archive.org/advancedsearch.php", listOf("https://archive.org/metadata", "https://archive.org/services/search/v1/scrape")),
        ProviderEndpoint("google_sheets_tracker", "Community Fan Trackers", ProviderCategory.UNPUBLISHED_DELISTED, "https://docs.google.com/spreadsheets/d"),

        ProviderEndpoint("iptv_org", "IPTV-org Playlists & API", ProviderCategory.LIVE_TV_EPG, "https://iptv-org.github.io/iptv/index.m3u", listOf("https://iptv-org.github.io/api/channels.json", "https://iptv-org.github.io/api/streams.json")),
        ProviderEndpoint("free_tv_iptv", "Free-TV / IPTV", ProviderCategory.LIVE_TV_EPG, "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8"),
        ProviderEndpoint("buddychewchew_fast", "BuddyChewChew FAST", ProviderCategory.LIVE_TV_EPG, "https://github.com/BuddyChewChew/app-m3u-generator"),
        ProviderEndpoint("fastchannels", "FastChannels", ProviderCategory.LIVE_TV_EPG, "https://github.com/kineticman/FastChannels"),
        ProviderEndpoint("mjh_fast", "Matt Huisman FAST Mirrors", ProviderCategory.LIVE_TV_EPG, "https://i.mjh.nz"),
        ProviderEndpoint("epgshare01", "EPGShare01 XMLTV", ProviderCategory.LIVE_TV_EPG, "https://epgshare01.online/epgshare01"),

        ProviderEndpoint("radio_browser", "Radio Browser API", ProviderCategory.LIVE_RADIO, "https://all.api.radio-browser.info", license = "Public Domain / GPL"),
        ProviderEndpoint("radio_garden", "Radio Garden API", ProviderCategory.LIVE_RADIO, "https://radio.garden/api"),
        ProviderEndpoint("icecast_yp", "Icecast Official YP", ProviderCategory.LIVE_RADIO, "https://dir.xiph.org/yp.xml"),
        ProviderEndpoint("somafm", "SomaFM Public API", ProviderCategory.LIVE_RADIO, "https://somafm.com/channels.json"),
        ProviderEndpoint("supplementary_radio", "Supplementary Radio Directories", ProviderCategory.LIVE_RADIO, "https://onlineradiobox.com", listOf("https://streema.com", "https://mytuner-radio.com", "https://www.internet-radio.com", "https://tunein.com", "https://www.radio.net", "https://airablenow.com")),

        ProviderEndpoint("natural_earth", "Natural Earth GeoJSON", ProviderCategory.GLOBE_FLAGS, "https://github.com/martynafford/natural-earth-geojson", license = "CC0"),
        ProviderEndpoint("lipis_flags", "Flag Icons SVG", ProviderCategory.GLOBE_FLAGS, "https://github.com/lipis/flag-icons", license = "MIT"),
        ProviderEndpoint("rest_countries", "REST Countries API", ProviderCategory.GLOBE_FLAGS, "https://restcountries.com/v3.1"),

        ProviderEndpoint("audius", "Audius Streaming API", ProviderCategory.STREAMING_ENGINE, "https://api.audius.co"),
        ProviderEndpoint("jamendo", "Jamendo API", ProviderCategory.STREAMING_ENGINE, "https://api.jamendo.com/v3.0"),
        ProviderEndpoint("sponsorblock", "SponsorBlock API", ProviderCategory.STREAMING_ENGINE, "https://sponsor.ajay.app/api/skipSegments"),

        ProviderEndpoint("libretranslate", "LibreTranslate", ProviderCategory.TRANSLATION_ROMANIZATION, "https://libretranslate.com"),
        ProviderEndpoint("lingva", "Lingva Translate", ProviderCategory.TRANSLATION_ROMANIZATION, "https://lingva.ml"),
        ProviderEndpoint("mymemory", "MyMemory Translation API", ProviderCategory.TRANSLATION_ROMANIZATION, "https://api.mymemory.translated.net/get"),
        ProviderEndpoint("moedict_tw", "MOEDict Taiwan", ProviderCategory.TRANSLATION_ROMANIZATION, "https://www.moedict.tw/uni"),

        ProviderEndpoint("apple_rss_charts", "Apple Services RSS Charts", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://rss.applemarketingtools.com/api/v2"),
        ProviderEndpoint("deezer_charts", "Deezer Public Charts", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://api.deezer.com/chart"),
        ProviderEndpoint("imvdb", "IMVDb", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://imvdb.com/api/v1"),
        ProviderEndpoint("setlistfm", "Setlist.fm REST API", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://api.setlist.fm/rest/1.0"),
        ProviderEndpoint("critiquebrainz", "CritiqueBrainz API", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://critiquebrainz.org/ws/1"),
        ProviderEndpoint("muspy", "Muspy Release Tracker", ProviderCategory.CHARTS_CONCERTS_REVIEWS, "https://muspy.com/api/1"),

        ProviderEndpoint("podcast_index", "Podcast Index API", ProviderCategory.PODCASTS_SOUNDSCAPES_ARCADE, "https://api.podcastindex.org/api/1.0", license = "MIT"),
        ProviderEndpoint("freesound", "Freesound API", ProviderCategory.PODCASTS_SOUNDSCAPES_ARCADE, "https://freesound.org/apiv2"),
        ProviderEndpoint("bbc_sound_effects", "BBC Sound Effects Archive", ProviderCategory.PODCASTS_SOUNDSCAPES_ARCADE, "https://sound-effects.bbcrewind.co.uk", license = "BBC RemArc"),
        ProviderEndpoint("opentdb", "Open Trivia Database", ProviderCategory.PODCASTS_SOUNDSCAPES_ARCADE, "https://opentdb.com/api.php", license = "CC BY-SA 4.0"),
        ProviderEndpoint("google_fonts", "Google Fonts Developer API", ProviderCategory.SOCIAL_P2P_AUTH_DIST, "https://www.googleapis.com/webfonts/v1/webfonts")
    )

    fun byCategory(category: ProviderCategory): List<ProviderEndpoint> =
        allProviders.filter { it.category == category }

    fun upgradeArtworkUrl(rawUrl: String, preferUncompressedMaster: Boolean = true): String {
        if (rawUrl.isBlank()) return rawUrl
        val appleThumb = Regex("""https?://is\d+-ssl\.mzstatic\.com/image/thumb/(.+?)/\d+x\d+bb\.[a-zA-Z]+""")
        appleThumb.find(rawUrl)?.let { match ->
            val path = match.groupValues[1]
            return if (preferUncompressedMaster) {
                "https://a1.mzstatic.com/us/r1000/063/$path"
            } else {
                rawUrl.replace(Regex("""\d+x\d+bb\.[a-zA-Z]+$"""), "3000x3000bb.jpg")
            }
        }
        if (rawUrl.contains("mzstatic.com/image/thumb/")) {
            return rawUrl.replace(Regex("""\d+x\d+bb\.[a-zA-Z]+$"""), "3000x3000bb.jpg")
        }
        if (rawUrl.contains("dzcdn.net") || rawUrl.contains("deezer.com")) {
            return rawUrl.replace(Regex("""\d+x\d+-000000-\d+-0-0\.jpg"""), "1400x1400-000000-100-0-0.jpg")
        }
        if (rawUrl.contains("bcbits.com/img/a")) {
            return rawUrl.replace(Regex("""_\d+\.(jpg|png)$"""), "_0.jpg")
        }
        if (rawUrl.contains("i.scdn.co/image/ab67616d0000b273")) {
            return rawUrl.replace("ab67616d0000b273", "ab67616d000082c1")
        }
        if (rawUrl.contains("lh3.googleusercontent.com")) {
            return rawUrl.replace(Regex("""=w\d+-h\d+[^&]*$"""), "=w1200-h1200-l95-rj")
        }
        if (rawUrl.contains("sndcdn.com/artworks-")) {
            return rawUrl.replace(Regex("""-(large|t\d+x\d+)\.(jpg|png)$"""), "-original.$2")
        }
        if (rawUrl.contains("static.qobuz.com/images/covers/")) {
            return rawUrl.replace(Regex("""_\d+\.jpg$"""), "_max.jpg")
        }
        if (rawUrl.contains("resources.tidal.com/images/")) {
            return rawUrl.replace(Regex("""/\d+x\d+\.jpg$"""), "/1280x1280.jpg")
        }
        if (rawUrl.contains("music.126.net")) {
            return rawUrl.substringBefore("?param=")
        }
        return rawUrl
    }

    fun buildWaybackRawUrl(timestamp: String, originalUrl: String): String =
        "https://web.archive.org/web/${timestamp}id_/$originalUrl"

    fun buildEpgShareCountryUrl(countryCode: String): String =
        "https://epgshare01.online/epgshare01/epg_ripper_${countryCode.uppercase()}1.xml.gz"

    fun buildSponsorBlockMusicOfftopicUrl(videoId: String): String {
        val encoded = URLEncoder.encode(videoId, "UTF-8")
        return "https://sponsor.ajay.app/api/skipSegments?videoID=$encoded&category=music_offtopic"
    }

    fun buildRegionalItunesSearchUrls(query: String): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val storefronts = listOf("US", "PH", "JP", "KR", "CN", "TW", "HK", "GB", "MT", "IT", "SE")
        return storefronts.map { code ->
            "https://itunes.apple.com/search?term=$encoded&country=$code&entity=song&limit=10"
        }
    }

    fun buildGoogleSheetJsonUrl(sheetId: String): String =
        "https://docs.google.com/spreadsheets/d/$sheetId/gviz/tq?tqx=out:json"
}
