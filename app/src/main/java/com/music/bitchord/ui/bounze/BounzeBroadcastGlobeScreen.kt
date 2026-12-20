package com.music.bitchord.ui.bounze

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.music.bitchord.data.bounze.BounzeBroadcastDirectoryEngine
import com.music.bitchord.data.bounze.GlobeCountryPin
import com.music.bitchord.data.Http
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class GlobeCountry(
    val code: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val region: String,
)

data class BroadcastChannel(
    val id: String,
    val name: String,
    val countryCode: String,
    val category: String,
    val streamUrl: String,
    val backupUrls: List<String> = emptyList(),
    val isRadio: Boolean = false,
    val sourceLabel: String = "Live",
)

/**
 * Complete directory of 205 sovereign countries & territories (lat/lon centroids)
 * so EVERY country on Earth is directly clickable on the edge-to-edge 3D Globe
 * and searchable alphabetically for Live TV + World Radio.
 */
object BounzeWorldDirectory {

    val countries: List<GlobeCountry> = listOf(
        GlobeCountry("AF", "Afghanistan", 33.9, 67.7, "Asia"),
        GlobeCountry("AL", "Albania", 41.1, 20.2, "Europe"),
        GlobeCountry("DZ", "Algeria", 28.0, 1.7, "Africa"),
        GlobeCountry("AD", "Andorra", 42.5, 1.5, "Europe"),
        GlobeCountry("AO", "Angola", -11.2, 17.9, "Africa"),
        GlobeCountry("AG", "Antigua and Barbuda", 17.1, -61.8, "Americas"),
        GlobeCountry("AR", "Argentina", -38.4, -63.6, "Americas"),
        GlobeCountry("AM", "Armenia", 40.1, 45.0, "Asia"),
        GlobeCountry("AW", "Aruba", 12.5, -70.0, "Americas"),
        GlobeCountry("AU", "Australia", -25.3, 133.8, "Oceania"),
        GlobeCountry("AT", "Austria", 47.5, 14.6, "Europe"),
        GlobeCountry("AZ", "Azerbaijan", 40.1, 47.6, "Asia"),
        GlobeCountry("BS", "Bahamas", 25.0, -77.4, "Americas"),
        GlobeCountry("BH", "Bahrain", 26.0, 50.5, "Asia"),
        GlobeCountry("BD", "Bangladesh", 23.7, 90.4, "Asia"),
        GlobeCountry("BB", "Barbados", 13.2, -59.5, "Americas"),
        GlobeCountry("BY", "Belarus", 53.7, 27.9, "Europe"),
        GlobeCountry("BE", "Belgium", 50.5, 4.5, "Europe"),
        GlobeCountry("BZ", "Belize", 17.2, -88.5, "Americas"),
        GlobeCountry("BJ", "Benin", 9.3, 2.3, "Africa"),
        GlobeCountry("BM", "Bermuda", 32.3, -64.8, "Americas"),
        GlobeCountry("BT", "Bhutan", 27.5, 90.4, "Asia"),
        GlobeCountry("BO", "Bolivia", -16.3, -63.6, "Americas"),
        GlobeCountry("BA", "Bosnia and Herzegovina", 43.9, 17.7, "Europe"),
        GlobeCountry("BW", "Botswana", -22.3, 24.7, "Africa"),
        GlobeCountry("BR", "Brazil", -14.2, -51.9, "Americas"),
        GlobeCountry("BN", "Brunei", 4.5, 114.7, "Asia"),
        GlobeCountry("BG", "Bulgaria", 42.7, 25.5, "Europe"),
        GlobeCountry("BF", "Burkina Faso", 12.2, -1.6, "Africa"),
        GlobeCountry("BI", "Burundi", -3.4, 29.9, "Africa"),
        GlobeCountry("KH", "Cambodia", 12.6, 105.0, "Asia"),
        GlobeCountry("CM", "Cameroon", 7.4, 12.4, "Africa"),
        GlobeCountry("CA", "Canada", 56.1, -106.3, "Americas"),
        GlobeCountry("CV", "Cape Verde", 16.5, -23.0, "Africa"),
        GlobeCountry("KY", "Cayman Islands", 19.3, -81.3, "Americas"),
        GlobeCountry("CF", "Central African Republic", 6.6, 20.9, "Africa"),
        GlobeCountry("TD", "Chad", 15.5, 18.7, "Africa"),
        GlobeCountry("CL", "Chile", -35.7, -71.5, "Americas"),
        GlobeCountry("CN", "China", 35.9, 104.2, "Asia"),
        GlobeCountry("CO", "Colombia", 4.6, -74.3, "Americas"),
        GlobeCountry("KM", "Comoros", -11.6, 43.3, "Africa"),
        GlobeCountry("CG", "Congo", -0.2, 15.8, "Africa"),
        GlobeCountry("CD", "DR Congo", -4.0, 21.8, "Africa"),
        GlobeCountry("CR", "Costa Rica", 9.7, -83.8, "Americas"),
        GlobeCountry("CI", "Cote d'Ivoire", 7.5, -5.5, "Africa"),
        GlobeCountry("HR", "Croatia", 45.1, 15.2, "Europe"),
        GlobeCountry("CU", "Cuba", 21.5, -77.8, "Americas"),
        GlobeCountry("CW", "Curacao", 12.2, -69.0, "Americas"),
        GlobeCountry("CY", "Cyprus", 35.1, 33.4, "Europe"),
        GlobeCountry("CZ", "Czechia", 49.8, 15.5, "Europe"),
        GlobeCountry("DK", "Denmark", 56.3, 9.5, "Europe"),
        GlobeCountry("DJ", "Djibouti", 11.8, 42.6, "Africa"),
        GlobeCountry("DM", "Dominica", 15.4, -61.4, "Americas"),
        GlobeCountry("DO", "Dominican Republic", 18.7, -70.2, "Americas"),
        GlobeCountry("EC", "Ecuador", -1.8, -78.2, "Americas"),
        GlobeCountry("EG", "Egypt", 26.8, 30.8, "Africa"),
        GlobeCountry("SV", "El Salvador", 13.8, -88.9, "Americas"),
        GlobeCountry("GQ", "Equatorial Guinea", 1.7, 10.3, "Africa"),
        GlobeCountry("ER", "Eritrea", 15.2, 39.8, "Africa"),
        GlobeCountry("EE", "Estonia", 58.6, 25.0, "Europe"),
        GlobeCountry("SZ", "Eswatini", -26.5, 31.5, "Africa"),
        GlobeCountry("ET", "Ethiopia", 9.1, 40.5, "Africa"),
        GlobeCountry("FO", "Faroe Islands", 61.9, -6.9, "Europe"),
        GlobeCountry("FJ", "Fiji", -17.7, 178.1, "Oceania"),
        GlobeCountry("FI", "Finland", 61.9, 25.7, "Europe"),
        GlobeCountry("FR", "France", 46.2, 2.2, "Europe"),
        GlobeCountry("GF", "French Guiana", 3.9, -53.1, "Americas"),
        GlobeCountry("PF", "French Polynesia", -17.7, -149.4, "Oceania"),
        GlobeCountry("GA", "Gabon", -0.8, 11.6, "Africa"),
        GlobeCountry("GM", "Gambia", 13.4, -15.3, "Africa"),
        GlobeCountry("GE", "Georgia", 42.3, 43.4, "Europe"),
        GlobeCountry("DE", "Germany", 51.2, 10.5, "Europe"),
        GlobeCountry("GH", "Ghana", 7.9, -1.0, "Africa"),
        GlobeCountry("GI", "Gibraltar", 36.1, -5.3, "Europe"),
        GlobeCountry("GR", "Greece", 39.1, 21.8, "Europe"),
        GlobeCountry("GL", "Greenland", 71.7, -42.6, "Americas"),
        GlobeCountry("GD", "Grenada", 12.1, -61.7, "Americas"),
        GlobeCountry("GP", "Guadeloupe", 16.3, -61.6, "Americas"),
        GlobeCountry("GU", "Guam", 13.4, 144.8, "Oceania"),
        GlobeCountry("GT", "Guatemala", 15.8, -90.2, "Americas"),
        GlobeCountry("GN", "Guinea", 9.9, -9.7, "Africa"),
        GlobeCountry("GW", "Guinea-Bissau", 11.8, -15.2, "Africa"),
        GlobeCountry("GY", "Guyana", 4.9, -58.9, "Americas"),
        GlobeCountry("HT", "Haiti", 19.0, -72.3, "Americas"),
        GlobeCountry("HN", "Honduras", 15.2, -86.2, "Americas"),
        GlobeCountry("HK", "Hong Kong", 22.3, 114.2, "Asia"),
        GlobeCountry("HU", "Hungary", 47.2, 19.5, "Europe"),
        GlobeCountry("IS", "Iceland", 65.0, -19.0, "Europe"),
        GlobeCountry("IN", "India", 20.6, 79.0, "Asia"),
        GlobeCountry("ID", "Indonesia", -0.8, 113.9, "Asia"),
        GlobeCountry("IR", "Iran", 32.4, 53.7, "Asia"),
        GlobeCountry("IQ", "Iraq", 33.2, 43.7, "Asia"),
        GlobeCountry("IE", "Ireland", 53.1, -7.7, "Europe"),
        GlobeCountry("IL", "Israel", 31.0, 34.9, "Asia"),
        GlobeCountry("IT", "Italy", 41.9, 12.6, "Europe"),
        GlobeCountry("JM", "Jamaica", 18.1, -77.3, "Americas"),
        GlobeCountry("JP", "Japan", 36.2, 138.3, "Asia"),
        GlobeCountry("JO", "Jordan", 30.6, 36.2, "Asia"),
        GlobeCountry("KZ", "Kazakhstan", 48.0, 66.9, "Asia"),
        GlobeCountry("KE", "Kenya", -0.0, 37.9, "Africa"),
        GlobeCountry("KI", "Kiribati", -3.4, -168.7, "Oceania"),
        GlobeCountry("KP", "North Korea", 40.3, 127.5, "Asia"),
        GlobeCountry("KR", "South Korea", 35.9, 127.8, "Asia"),
        GlobeCountry("XK", "Kosovo", 42.6, 20.9, "Europe"),
        GlobeCountry("KW", "Kuwait", 29.3, 47.5, "Asia"),
        GlobeCountry("KG", "Kyrgyzstan", 41.2, 74.8, "Asia"),
        GlobeCountry("LA", "Laos", 19.9, 102.5, "Asia"),
        GlobeCountry("LV", "Latvia", 56.9, 24.6, "Europe"),
        GlobeCountry("LB", "Lebanon", 33.9, 35.9, "Asia"),
        GlobeCountry("LS", "Lesotho", -29.6, 28.2, "Africa"),
        GlobeCountry("LR", "Liberia", 6.4, -9.4, "Africa"),
        GlobeCountry("LY", "Libya", 26.3, 17.2, "Africa"),
        GlobeCountry("LI", "Liechtenstein", 47.2, 9.6, "Europe"),
        GlobeCountry("LT", "Lithuania", 55.2, 23.9, "Europe"),
        GlobeCountry("LU", "Luxembourg", 49.8, 6.1, "Europe"),
        GlobeCountry("MO", "Macau", 22.2, 113.5, "Asia"),
        GlobeCountry("MG", "Madagascar", -18.8, 46.9, "Africa"),
        GlobeCountry("MW", "Malawi", -13.3, 34.3, "Africa"),
        GlobeCountry("MY", "Malaysia", 4.2, 102.0, "Asia"),
        GlobeCountry("MV", "Maldives", 3.2, 73.2, "Asia"),
        GlobeCountry("ML", "Mali", 17.6, -4.0, "Africa"),
        GlobeCountry("MT", "Malta", 35.9, 14.4, "Europe"),
        GlobeCountry("MH", "Marshall Islands", 7.1, 171.2, "Oceania"),
        GlobeCountry("MQ", "Martinique", 14.6, -61.0, "Americas"),
        GlobeCountry("MR", "Mauritania", 21.0, -10.9, "Africa"),
        GlobeCountry("MU", "Mauritius", -20.3, 57.6, "Africa"),
        GlobeCountry("MX", "Mexico", 23.6, -102.6, "Americas"),
        GlobeCountry("FM", "Micronesia", 7.4, 150.6, "Oceania"),
        GlobeCountry("MD", "Moldova", 47.4, 28.4, "Europe"),
        GlobeCountry("MC", "Monaco", 43.7, 7.4, "Europe"),
        GlobeCountry("MN", "Mongolia", 46.9, 103.8, "Asia"),
        GlobeCountry("ME", "Montenegro", 42.7, 19.4, "Europe"),
        GlobeCountry("MA", "Morocco", 31.8, -7.1, "Africa"),
        GlobeCountry("MZ", "Mozambique", -18.7, 35.5, "Africa"),
        GlobeCountry("MM", "Myanmar", 21.9, 96.0, "Asia"),
        GlobeCountry("NA", "Namibia", -22.9, 18.5, "Africa"),
        GlobeCountry("NR", "Nauru", -0.5, 166.9, "Oceania"),
        GlobeCountry("NP", "Nepal", 28.4, 84.1, "Asia"),
        GlobeCountry("NL", "Netherlands", 52.1, 5.3, "Europe"),
        GlobeCountry("NC", "New Caledonia", -20.9, 165.6, "Oceania"),
        GlobeCountry("NZ", "New Zealand", -40.9, 174.9, "Oceania"),
        GlobeCountry("NI", "Nicaragua", 12.9, -85.2, "Americas"),
        GlobeCountry("NE", "Niger", 17.6, 8.1, "Africa"),
        GlobeCountry("NG", "Nigeria", 9.1, 8.7, "Africa"),
        GlobeCountry("MK", "North Macedonia", 41.6, 21.7, "Europe"),
        GlobeCountry("NO", "Norway", 60.5, 8.5, "Europe"),
        GlobeCountry("OM", "Oman", 21.5, 55.9, "Asia"),
        GlobeCountry("PK", "Pakistan", 30.4, 69.3, "Asia"),
        GlobeCountry("PW", "Palau", 7.5, 134.6, "Oceania"),
        GlobeCountry("PS", "Palestine", 31.9, 35.2, "Asia"),
        GlobeCountry("PA", "Panama", 8.5, -80.8, "Americas"),
        GlobeCountry("PG", "Papua New Guinea", -6.3, 143.9, "Oceania"),
        GlobeCountry("PY", "Paraguay", -23.4, -58.4, "Americas"),
        GlobeCountry("PE", "Peru", -9.2, -75.0, "Americas"),
        GlobeCountry("PH", "Philippines", 12.9, 121.8, "Asia"),
        GlobeCountry("PL", "Poland", 51.9, 19.1, "Europe"),
        GlobeCountry("PT", "Portugal", 39.4, -8.2, "Europe"),
        GlobeCountry("PR", "Puerto Rico", 18.2, -66.6, "Americas"),
        GlobeCountry("QA", "Qatar", 25.4, 51.2, "Asia"),
        GlobeCountry("RE", "Reunion", -21.1, 55.5, "Africa"),
        GlobeCountry("RO", "Romania", 45.9, 25.0, "Europe"),
        GlobeCountry("RU", "Russia", 61.5, 105.3, "Europe"),
        GlobeCountry("RW", "Rwanda", -1.9, 29.9, "Africa"),
        GlobeCountry("KN", "Saint Kitts and Nevis", 17.4, -62.8, "Americas"),
        GlobeCountry("LC", "Saint Lucia", 13.9, -61.0, "Americas"),
        GlobeCountry("VC", "Saint Vincent", 13.0, -61.2, "Americas"),
        GlobeCountry("WS", "Samoa", -13.8, -172.1, "Oceania"),
        GlobeCountry("SM", "San Marino", 43.9, 12.5, "Europe"),
        GlobeCountry("ST", "Sao Tome and Principe", 0.2, 6.6, "Africa"),
        GlobeCountry("SA", "Saudi Arabia", 23.9, 45.1, "Asia"),
        GlobeCountry("SN", "Senegal", 14.5, -14.5, "Africa"),
        GlobeCountry("RS", "Serbia", 44.0, 21.0, "Europe"),
        GlobeCountry("SC", "Seychelles", -4.7, 55.5, "Africa"),
        GlobeCountry("SL", "Sierra Leone", 8.5, -11.8, "Africa"),
        GlobeCountry("SG", "Singapore", 1.35, 103.8, "Asia"),
        GlobeCountry("SK", "Slovakia", 48.7, 19.7, "Europe"),
        GlobeCountry("SI", "Slovenia", 46.2, 15.0, "Europe"),
        GlobeCountry("SB", "Solomon Islands", -9.6, 160.2, "Oceania"),
        GlobeCountry("SO", "Somalia", 5.2, 46.2, "Africa"),
        GlobeCountry("ZA", "South Africa", -30.6, 22.9, "Africa"),
        GlobeCountry("SS", "South Sudan", 6.9, 31.3, "Africa"),
        GlobeCountry("ES", "Spain", 40.5, -3.7, "Europe"),
        GlobeCountry("LK", "Sri Lanka", 7.9, 80.8, "Asia"),
        GlobeCountry("SD", "Sudan", 12.9, 30.2, "Africa"),
        GlobeCountry("SR", "Suriname", 3.9, -56.0, "Americas"),
        GlobeCountry("SE", "Sweden", 60.1, 18.6, "Europe"),
        GlobeCountry("CH", "Switzerland", 46.8, 8.2, "Europe"),
        GlobeCountry("SY", "Syria", 34.8, 39.0, "Asia"),
        GlobeCountry("TW", "Taiwan", 23.7, 121.0, "Asia"),
        GlobeCountry("TJ", "Tajikistan", 38.9, 71.3, "Asia"),
        GlobeCountry("TZ", "Tanzania", -6.4, 34.9, "Africa"),
        GlobeCountry("TH", "Thailand", 15.9, 100.9, "Asia"),
        GlobeCountry("TL", "Timor-Leste", -8.9, 125.7, "Asia"),
        GlobeCountry("TG", "Togo", 8.6, 0.8, "Africa"),
        GlobeCountry("TO", "Tonga", -21.2, -175.2, "Oceania"),
        GlobeCountry("TT", "Trinidad and Tobago", 10.7, -61.2, "Americas"),
        GlobeCountry("TN", "Tunisia", 33.9, 9.5, "Africa"),
        GlobeCountry("TR", "Turkey", 39.0, 35.2, "Asia"),
        GlobeCountry("TM", "Turkmenistan", 38.9, 59.6, "Asia"),
        GlobeCountry("TV", "Tuvalu", -7.1, 177.6, "Oceania"),
        GlobeCountry("UG", "Uganda", 1.4, 32.3, "Africa"),
        GlobeCountry("UA", "Ukraine", 48.4, 31.2, "Europe"),
        GlobeCountry("AE", "United Arab Emirates", 23.4, 53.8, "Asia"),
        GlobeCountry("GB", "United Kingdom", 55.4, -3.4, "Europe"),
        GlobeCountry("US", "United States", 37.1, -95.7, "Americas"),
        GlobeCountry("UY", "Uruguay", -32.5, -55.8, "Americas"),
        GlobeCountry("UZ", "Uzbekistan", 41.4, 64.6, "Asia"),
        GlobeCountry("VU", "Vanuatu", -15.4, 166.9, "Oceania"),
        GlobeCountry("VA", "Vatican City", 41.9, 12.5, "Europe"),
        GlobeCountry("VE", "Venezuela", 6.4, -66.6, "Americas"),
        GlobeCountry("VN", "Vietnam", 14.1, 108.3, "Asia"),
        GlobeCountry("YE", "Yemen", 15.6, 48.5, "Asia"),
        GlobeCountry("ZM", "Zambia", -13.1, 27.8, "Africa"),
        GlobeCountry("ZW", "Zimbabwe", -19.0, 29.2, "Africa"),
    ).sortedBy { it.name }

    /**
     * Verified live broadcast feeds combined with global directory streams and world radio.
     */
    val curatedFeaturedTv: List<BroadcastChannel> = listOf(
        BroadcastChannel(
            id = "ph-kapamilya",
            name = "Kapamilya Channel",
            countryCode = "PH",
            category = "Philippines",
            streamUrl = "https://cdn-ue1-prod.tsv2.amagi.tv/linear/amg01006-abs-cbn-kapamilyachannel-dash-abscbnono/index.m3u8",
            backupUrls = listOf(
                "https://amg01006-abs-cbn-abscbn-kapamilya-xumo-7p5f2.amagi.tv/playlist.m3u8",
                "https://iptv-org.github.io/iptv/countries/ph.m3u",
            ),
            sourceLabel = "Live Broadcast",
        ),
        BroadcastChannel(
            id = "ph-kapamilya-online",
            name = "Kapamilya Online Live",
            countryCode = "PH",
            category = "Philippines",
            streamUrl = "https://cdn-ue1-prod.tsv2.amagi.tv/linear/amg01006-abs-cbn-abscbn-kapamilya-xumo/playlist.m3u8",
            sourceLabel = "Live Broadcast",
        ),
        BroadcastChannel(
            id = "ph-anc",
            name = "ANC News Channel",
            countryCode = "PH",
            category = "News",
            streamUrl = "https://cdn-ue1-prod.tsv2.amagi.tv/linear/amg01006-abs-cbn-anc-global-dash-abscbnono/index.m3u8",
            sourceLabel = "Live News",
        ),
        BroadcastChannel(
            id = "ph-teleradyo",
            name = "TeleRadyo Serbisyo",
            countryCode = "PH",
            category = "News",
            streamUrl = "https://cdn-ue1-prod.tsv2.amagi.tv/linear/amg01006-abs-cbn-teleradyo-dash-abscbnono/index.m3u8",
            sourceLabel = "Live News",
        ),
        BroadcastChannel(
            id = "ph-myx",
            name = "MYX Global Music TV",
            countryCode = "PH",
            category = "Music",
            streamUrl = "https://myx-xumo.amagi.tv/playlist.m3u8",
            sourceLabel = "Music TV",
        ),
        BroadcastChannel(
            id = "ph-cinemo",
            name = "CineMo!",
            countryCode = "PH",
            category = "Movies",
            streamUrl = "https://cdn-ue1-prod.tsv2.amagi.tv/linear/amg01006-abs-cbn-cinemo-dash-abscbnono/index.m3u8",
            sourceLabel = "Cinema",
        ),
        BroadcastChannel(
            id = "ph-ptv4",
            name = "PTV 4 Philippines",
            countryCode = "PH",
            category = "Public",
            streamUrl = "https://stream.ptv.ph/hls/ptv4.m3u8",
            sourceLabel = "PH Public",
        ),
        BroadcastChannel(
            id = "kr-arirang",
            name = "Arirang TV Korea",
            countryCode = "KR",
            category = "Culture & K-Pop",
            streamUrl = "https://amdlive-ch01-ctnd-com.akamaized.net/arirang_1ch/smil:arirang_1ch.smil/playlist.m3u8",
            sourceLabel = "KR Free-TV",
        ),
        BroadcastChannel(
            id = "jp-nhk",
            name = "NHK World Japan",
            countryCode = "JP",
            category = "News",
            streamUrl = "https://nhkwlive-ojp.akamaized.net/hls/live/2003459/nhkwlive-ojp-en/index.m3u8",
            sourceLabel = "JP Public",
        ),
        BroadcastChannel(
            id = "gb-bbc-news",
            name = "BBC News FAST",
            countryCode = "GB",
            category = "News",
            streamUrl = "https://d2vnbkvjbims7j.cloudfront.net/containerA/LTN/playlist.m3u8",
            sourceLabel = "UK FAST",
        ),
        BroadcastChannel(
            id = "us-vevo-pop",
            name = "Vevo Pop Live",
            countryCode = "US",
            category = "Music",
            streamUrl = "https://5dcc6a54d90e8c5dc4345c16-s-5.ssai.zype.com/5dcc6a54d90e8c5dc4345c16-s-5/manifest.m3u8",
            sourceLabel = "US FAST",
        ),
        BroadcastChannel(
            id = "fr-france24",
            name = "France 24 English",
            countryCode = "FR",
            category = "News",
            streamUrl = "https://live.france24.com/hls/live/2037218/F24_EN_HI_HLS/master.m3u8",
            sourceLabel = "FR Public",
        ),
        BroadcastChannel(
            id = "de-dw",
            name = "DW English",
            countryCode = "DE",
            category = "News",
            streamUrl = "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8",
            sourceLabel = "DE Public",
        ),
        BroadcastChannel(
            id = "qa-aljazeera",
            name = "Al Jazeera English",
            countryCode = "QA",
            category = "News",
            streamUrl = "https://live-hls-web-aje.getaj.net/AJE/index.m3u8",
            sourceLabel = "Global News",
        ),
    )

    suspend fun fetchLiveTvForCountry(countryCode: String): List<BroadcastChannel> = withContext(Dispatchers.IO) {
        val codeLower = countryCode.lowercase(Locale.ROOT)
        val curated = curatedFeaturedTv.filter { it.countryCode.equals(countryCode, ignoreCase = true) }
        val fromIptvOrg = parseM3u("https://iptv-org.github.io/iptv/countries/$codeLower.m3u", countryCode, "IPTV-org")
        val combined = LinkedHashMap<String, BroadcastChannel>()
        (curated + fromIptvOrg).forEach { ch ->
            val key = ch.name.lowercase(Locale.ROOT).trim()
            if (!combined.containsKey(key)) combined[key] = ch
        }
        combined.values.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    suspend fun fetchWorldRadioForCountry(countryCode: String): List<BroadcastChannel> = withContext(Dispatchers.IO) {
        val url = "https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${URLEncoder.encode(countryCode, "UTF-8")}?limit=60&order=clickcount&reverse=true&hidebroken=true"
        val body = httpGet(url) ?: return@withContext emptyList()
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext emptyList()
        val out = mutableListOf<BroadcastChannel>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val stream = obj.optString("url_resolved").ifBlank { obj.optString("url") }.trim()
            if (name.isEmpty() || !stream.startsWith("http")) continue
            val tags = obj.optString("tags").split(",").firstOrNull()?.trim()?.ifBlank { "Radio" } ?: "Radio"
            val bitrate = obj.optInt("bitrate", 0)
            out.add(
                BroadcastChannel(
                    id = "radio-${obj.optString("stationuuid").ifBlank { "$countryCode-$i" }}",
                    name = name,
                    countryCode = countryCode,
                    category = if (bitrate > 0) "$tags (${bitrate} kbps)" else tags,
                    streamUrl = stream,
                    isRadio = true,
                    sourceLabel = "Radio-Browser",
                ),
            )
        }
        out.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    private fun parseM3u(url: String, countryCode: String, sourceLabel: String): List<BroadcastChannel> {
        val body = httpGet(url) ?: return emptyList()
        val lines = body.lines()
        val channels = mutableListOf<BroadcastChannel>()
        var pendingName: String? = null
        var pendingGroup = "General"
        for (raw in lines) {
            val line = raw.trim()
            if (line.startsWith("#EXTINF")) {
                pendingName = line.substringAfterLast(",").trim()
                val grp = Regex("""group-title="([^"]*)"""").find(line)?.groupValues?.getOrNull(1)
                pendingGroup = grp?.takeIf { it.isNotBlank() } ?: "Live TV"
            } else if ((line.startsWith("http://") || line.startsWith("https://")) && pendingName != null) {
                channels.add(
                    BroadcastChannel(
                        id = "iptv-$countryCode-${channels.size}",
                        name = pendingName,
                        countryCode = countryCode,
                        category = pendingGroup,
                        streamUrl = line,
                        sourceLabel = sourceLabel,
                    ),
                )
                pendingName = null
            }
        }
        return channels
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/1.2.0 (Android)")
            .get()
            .build()
        return runCatching {
            Http.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }
}

/**
 * Interactive 3D World Broadcast Globe + Live TV & World Radio Hub.
 * Supports all 247+ countries & territories with real continent polygons,
 * pure-vector flags, 3D/2D atlas toggle, and responsive portrait & landscape layouts.
 */
@OptIn(UnstableApi::class)
@Composable
fun BounzeBroadcastGlobeScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allCountries = remember {
        BounzeBroadcastDirectoryEngine.globePins
            .map { pin ->
                GlobeCountry(
                    code = pin.countryCode,
                    name = pin.countryName,
                    lat = pin.latDeg,
                    lon = pin.lonDeg,
                    region = "",
                )
            }
            .sortedBy { it.name }
    }

    var selectedCountry by remember {
        mutableStateOf(allCountries.firstOrNull { it.code == "PH" } ?: allCountries.first())
    }
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Live TV, 1 = World Radio
    var searchQuery by remember { mutableStateOf("") }
    var channels by remember { mutableStateOf<List<BroadcastChannel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var activeChannel by remember { mutableStateOf<BroadcastChannel?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)
            .setUserAgent("Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val cur = activeChannel
                val fallback = cur?.backupUrls?.firstOrNull()
                if (fallback != null && cur.streamUrl != fallback) {
                    activeChannel = cur.copy(streamUrl = fallback, backupUrls = cur.backupUrls.drop(1))
                    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(fallback)))
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                } else {
                    playerError = "Stream unavailable right now. Try another feed."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    suspend fun loadChannelsFor(code: String, radioMode: Boolean): List<BroadcastChannel> {
        return if (!radioMode) {
            val curated = BounzeWorldDirectory.curatedFeaturedTv.filter {
                it.countryCode.equals(code, ignoreCase = true)
            }
            val engineTv = runCatching {
                BounzeBroadcastDirectoryEngine.fetchLiveTvForCountry(code).map { tv ->
                    BroadcastChannel(
                        id = tv.id,
                        name = tv.name,
                        countryCode = tv.countryCode,
                        category = tv.category.ifBlank { "Live TV" },
                        streamUrl = tv.streamUrl,
                        isRadio = false,
                        sourceLabel = tv.sourceProvider,
                    )
                }
            }.getOrDefault(emptyList())
            val fallbackTv = if (engineTv.isEmpty()) {
                BounzeWorldDirectory.fetchLiveTvForCountry(code)
            } else emptyList()
            (curated + engineTv + fallbackTv).distinctBy { it.streamUrl }
        } else {
            val engineRadio = runCatching {
                BounzeBroadcastDirectoryEngine.fetchLiveRadioForCountry(code, limit = 80).map { r ->
                    BroadcastChannel(
                        id = r.id,
                        name = r.name,
                        countryCode = r.countryCode,
                        category = r.tags.ifBlank { "Radio" },
                        streamUrl = r.streamUrl,
                        isRadio = true,
                        sourceLabel = if (r.bitrateKbps > 0) "${r.bitrateKbps} kbps" else "World Radio",
                    )
                }
            }.getOrDefault(emptyList())
            val fallbackRadio = if (engineRadio.isEmpty()) {
                BounzeWorldDirectory.fetchWorldRadioForCountry(code)
            } else emptyList()
            (engineRadio + fallbackRadio).distinctBy { it.streamUrl }
        }
    }

    LaunchedEffect(selectedCountry.code, modeTab) {
        loading = true
        channels = loadChannelsFor(selectedCountry.code, modeTab == 1)
        loading = false
    }

    fun playChannel(ch: BroadcastChannel) {
        playerError = null
        activeChannel = ch
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(ch.streamUrl)))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    val filteredCountries = remember(searchQuery, allCountries) {
        if (searchQuery.isBlank()) allCountries
        else allCountries.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.code.equals(searchQuery.trim(), ignoreCase = true)
        }
    }
    val filteredChannels = remember(channels, searchQuery) {
        if (searchQuery.isBlank()) channels
        else channels.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    fun selectPin(pin: GlobeCountryPin) {
        selectedCountry = allCountries.firstOrNull { it.code.equals(pin.countryCode, true) }
            ?: GlobeCountry(pin.countryCode, pin.countryName, pin.latDeg, pin.lonDeg, "")
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
    ) {
        val isWideLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isWideLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BounzeInteractive3DGlobeCard(
                        selectedCountryCode = selectedCountry.code,
                        onSelectCountry = ::selectPin,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BroadcastControlsAndList(
                        selectedCountry = selectedCountry,
                        modeTab = modeTab,
                        onModeChange = { modeTab = it },
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        countries = filteredCountries,
                        totalCountriesCount = allCountries.size,
                        onSelectCountry = { c -> selectedCountry = c },
                        channels = filteredChannels,
                        loading = loading,
                        activeChannel = activeChannel,
                        isPlaying = isPlaying,
                        playerError = playerError,
                        exoPlayer = exoPlayer,
                        onPlayChannel = ::playChannel,
                        onClosePlayer = {
                            exoPlayer.stop()
                            activeChannel = null
                        },
                        onRefresh = {
                            scope.launch {
                                loading = true
                                channels = loadChannelsFor(selectedCountry.code, modeTab == 1)
                                loading = false
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BounzeInteractive3DGlobeCard(
                    selectedCountryCode = selectedCountry.code,
                    onSelectCountry = ::selectPin,
                    modifier = Modifier.fillMaxWidth(),
                )
                BroadcastControlsAndList(
                    selectedCountry = selectedCountry,
                    modeTab = modeTab,
                    onModeChange = { modeTab = it },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    countries = filteredCountries,
                    totalCountriesCount = allCountries.size,
                    onSelectCountry = { c -> selectedCountry = c },
                    channels = filteredChannels,
                    loading = loading,
                    activeChannel = activeChannel,
                    isPlaying = isPlaying,
                    playerError = playerError,
                    exoPlayer = exoPlayer,
                    onPlayChannel = ::playChannel,
                    onClosePlayer = {
                        exoPlayer.stop()
                        activeChannel = null
                    },
                    onRefresh = {
                        scope.launch {
                            loading = true
                            channels = loadChannelsFor(selectedCountry.code, modeTab == 1)
                            loading = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EdgeToEdgeBroadcastGlobe(
    countries: List<GlobeCountry>,
    selectedCountry: GlobeCountry,
    rotLon: Float,
    rotLat: Float,
    onRotate: (Float, Float) -> Unit,
    onSelectCountry: (GlobeCountry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val pulse by rememberInfiniteTransition(label = "globePulse").animateFloat(
        initialValue = 0.7f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    var projectedPins by remember { mutableStateOf<List<Pair<GlobeCountry, Offset>>>(emptyList()) }

    Box(
        modifier = modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (tokens.isDark) Color(0xFF141E30) else Color(0xFFE7EFFA),
                        tokens.canvas,
                    ),
                ),
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onRotate(dragAmount.x * 0.008f, dragAmount.y * 0.008f)
                }
            }
            .pointerInput(projectedPins) {
                detectTapGestures { tap ->
                    val nearest = projectedPins
                        .minByOrNull { (_, pos) -> hypot((pos.x - tap.x).toDouble(), (pos.y - tap.y).toDouble()) }
                    if (nearest != null) {
                        val dist = hypot((nearest.second.x - tap.x).toDouble(), (nearest.second.y - tap.y).toDouble())
                        if (dist <= 64.0) {
                            onSelectCountry(nearest.first)
                        }
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = (minOf(size.width, size.height) * 0.45f).coerceAtLeast(80f)

            // Outer neobrutalist atmosphere ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1B3A5C),
                        Color(0xFF0E1D34),
                        Color(0xFF070D19),
                    ),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.35f,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )

            // Latitude & longitude graticule lines (orthographic 3D projection)
            val gridColor = Color.White.copy(alpha = 0.14f)
            for (latDeg in -60..60 step 30) {
                val latRad = latDeg * PI / 180.0
                val path = Path()
                var started = false
                for (lonDeg in -180..180 step 8) {
                    val lonRad = lonDeg * PI / 180.0 + rotLon
                    val z = sin(rotLat.toDouble()) * sin(latRad) + cos(rotLat.toDouble()) * cos(latRad) * cos(lonRad)
                    if (z >= 0) {
                        val x = cx + (radius * cos(latRad) * sin(lonRad)).toFloat()
                        val y = cy - (radius * (cos(rotLat.toDouble()) * sin(latRad) - sin(rotLat.toDouble()) * cos(latRad) * cos(lonRad))).toFloat()
                        if (!started) {
                            path.moveTo(x, y)
                            started = true
                        } else {
                            path.lineTo(x, y)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(path, gridColor, style = Stroke(width = 1.2f))
            }

            for (lonDeg in -180 until 180 step 30) {
                val lonRad = lonDeg * PI / 180.0 + rotLon
                val path = Path()
                var started = false
                for (latDeg in -85..85 step 6) {
                    val latRad = latDeg * PI / 180.0
                    val z = sin(rotLat.toDouble()) * sin(latRad) + cos(rotLat.toDouble()) * cos(latRad) * cos(lonRad)
                    if (z >= 0) {
                        val x = cx + (radius * cos(latRad) * sin(lonRad)).toFloat()
                        val y = cy - (radius * (cos(rotLat.toDouble()) * sin(latRad) - sin(rotLat.toDouble()) * cos(latRad) * cos(lonRad))).toFloat()
                        if (!started) {
                            path.moveTo(x, y)
                            started = true
                        } else {
                            path.lineTo(x, y)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(path, gridColor, style = Stroke(width = 1.2f))
            }

            // Crisp neobrutalist globe outline
            drawCircle(
                color = tokens.accent,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 3.5f),
            )

            // Project ALL 205 clickable countries onto the visible front hemisphere
            val visiblePins = mutableListOf<Pair<GlobeCountry, Offset>>()
            for (c in countries) {
                val latRad = c.lat * PI / 180.0
                val lonRad = c.lon * PI / 180.0 + rotLon
                val z = sin(rotLat.toDouble()) * sin(latRad) + cos(rotLat.toDouble()) * cos(latRad) * cos(lonRad)
                if (z > 0.05) {
                    val px = cx + (radius * cos(latRad) * sin(lonRad)).toFloat()
                    val py = cy - (radius * (cos(rotLat.toDouble()) * sin(latRad) - sin(rotLat.toDouble()) * cos(latRad) * cos(lonRad))).toFloat()
                    val pos = Offset(px, py)
                    visiblePins.add(c to pos)
                    val isSel = c.code == selectedCountry.code
                    if (isSel) {
                        drawCircle(tokens.accent.copy(alpha = 0.35f), radius = 14f * pulse, center = pos)
                        drawCircle(tokens.accent, radius = 7.5f, center = pos)
                        drawCircle(Color.Black, radius = 7.5f, center = pos, style = Stroke(width = 2f))
                    } else {
                        drawCircle(Color(0xFF7DD3FC).copy(alpha = (0.45f + z.toFloat() * 0.55f).coerceIn(0f, 1f)), radius = 3.6f, center = pos)
                    }
                }
            }
            projectedPins = visiblePins
        }

        // Top-left active country badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .bounzeBrutalSurface(
                    background = tokens.accent,
                    borderColor = Color(0xFF0E0E12),
                    shadowOffset = 3.dp,
                    cornerRadius = 8.dp,
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = tokens.onAccent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "${selectedCountry.name} (${selectedCountry.code}) - ${countries.size} Countries",
                color = tokens.onAccent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun BroadcastControlsAndList(
    selectedCountry: GlobeCountry,
    modeTab: Int,
    onModeChange: (Int) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    countries: List<GlobeCountry>,
    totalCountriesCount: Int,
    onSelectCountry: (GlobeCountry) -> Unit,
    channels: List<BroadcastChannel>,
    loading: Boolean,
    activeChannel: BroadcastChannel?,
    isPlaying: Boolean,
    playerError: String?,
    exoPlayer: ExoPlayer,
    onPlayChannel: (BroadcastChannel) -> Unit,
    onClosePlayer: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Active Live TV / Radio Player Drawer
        AnimatedVisibility(visible = activeChannel != null) {
            val ch = activeChannel ?: return@AnimatedVisibility
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = tokens.card,
                        borderColor = tokens.accent,
                        cornerRadius = 12.dp,
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ch.name,
                            color = tokens.ink,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${ch.category} | ${ch.sourceLabel}",
                            color = tokens.mutedInk,
                            fontSize = 11.sp,
                        )
                    }
                    Row {
                        IconButton(onClick = { if (isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or Pause",
                                tint = tokens.accent,
                            )
                        }
                        IconButton(onClick = onClosePlayer) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Stream",
                                tint = tokens.ink,
                            )
                        }
                    }
                }
                if (!ch.isRadio) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black),
                    )
                }
                if (playerError != null) {
                    Text(
                        text = playerError,
                        color = Color(0xFFFF6B81),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Mode switcher (Live TV vs World Radio) + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Live TV" to Icons.Rounded.LiveTv, "World Radio" to Icons.Rounded.Radio)
                .forEachIndexed { idx, (label, icon) ->
                    val selected = modeTab == idx
                    val bg = if (selected) tokens.accent else tokens.card
                    val fg = BounzeContrastGuard.ensureReadable(if (selected) tokens.onAccent else tokens.ink, bg)
                    BounzeBrutalCard(
                        onClick = { onModeChange(idx) },
                        background = bg,
                        borderColor = if (selected) Color(0xFF0E0E12) else tokens.border,
                        shadowOffset = 3.dp,
                        cornerRadius = 8.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = tokens.ink)
            }
        }

        // Country & channel filter input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search $totalCountriesCount countries or channels...") },
            modifier = Modifier.fillMaxWidth(),
        )

        // Horizontal alphabetical country selector strip (all 247+ countries with pure-vector flags)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            countries.forEach { country ->
                val active = country.code == selectedCountry.code
                val chipBg = if (active) tokens.accent else tokens.cardElevated
                val chipFg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, chipBg)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBg)
                        .border(1.8.dp, if (active) Color(0xFF0E0E12) else tokens.border, RoundedCornerShape(8.dp))
                        .clickable { onSelectCountry(country) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BounzeNeoBrutalFlagBadge(countryCode = country.code, width = 22.dp, height = 15.dp)
                    Text(
                        text = country.name,
                        color = chipFg,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        // Channel list
        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = tokens.accent)
            }
        } else if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No feeds found for ${selectedCountry.name}. Tap another country on the 3D globe.",
                    color = tokens.mutedInk,
                    fontSize = 13.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(channels, key = { it.id }) { ch ->
                    val playingThis = activeChannel?.id == ch.id
                    BounzeBrutalCard(
                        onClick = { onPlayChannel(ch) },
                        background = if (playingThis) tokens.cardElevated else tokens.card,
                        borderColor = if (playingThis) tokens.accent else tokens.border,
                        shadowOffset = 3.dp,
                        cornerRadius = 10.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    color = tokens.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${ch.category} | ${ch.sourceLabel}",
                                    color = tokens.mutedInk,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (playingThis) tokens.accent else tokens.cardElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (playingThis && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    tint = if (playingThis) tokens.onAccent else tokens.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
