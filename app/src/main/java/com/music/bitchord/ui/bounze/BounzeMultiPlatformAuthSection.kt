package com.music.bitchord.ui.bounze

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens

enum class BounzeMusicPlatform(
    val id: String,
    val title: String,
    val subtitle: String,
    val loginUrl: String,
    val cookieDomain: String,
    val authCookieHints: List<String>,
    val accentHex: Long,
) {
    QOBUZ(
        id = "qobuz",
        title = "Qobuz",
        subtitle = "Hi-Res 24-bit FLAC catalog & favorites",
        loginUrl = "https://play.qobuz.com/login",
        cookieDomain = "https://play.qobuz.com",
        authCookieHints = listOf("user_auth_token", "qobuz_session", "qobuz"),
        accentHex = 0xFF38BDF8,
    ),
    TIDAL(
        id = "tidal",
        title = "TIDAL",
        subtitle = "Lossless FLAC & playlists",
        loginUrl = "https://login.tidal.com",
        cookieDomain = "https://listen.tidal.com",
        authCookieHints = listOf("tidal_session", "session", "token"),
        accentHex = 0xFFCCFF00,
    ),
    APPLE_MUSIC(
        id = "apple_music",
        title = "Apple Music",
        subtitle = "Motion artwork & library bridge",
        loginUrl = "https://music.apple.com",
        cookieDomain = "https://music.apple.com",
        authCookieHints = listOf("media-user-token", "itua"),
        accentHex = 0xFFFF4D9E,
    ),
    DEEZER(
        id = "deezer",
        title = "Deezer",
        subtitle = "HiFi catalog & ARL session sync",
        loginUrl = "https://www.deezer.com/login",
        cookieDomain = "https://www.deezer.com",
        authCookieHints = listOf("arl", "sid"),
        accentHex = 0xFFC7B8FF,
    ),
    NETEASE(
        id = "netease",
        title = "NetEase Cloud Music",
        subtitle = "Full Asian & C-Pop discographies",
        loginUrl = "https://music.163.com/#/login",
        cookieDomain = "https://music.163.com",
        authCookieHints = listOf("MUSIC_U", "__csrf"),
        accentHex = 0xFFFF3358,
    ),
    QQ_MUSIC(
        id = "qqmusic",
        title = "QQ Music",
        subtitle = "Regional catalogs & live stages",
        loginUrl = "https://y.qq.com",
        cookieDomain = "https://y.qq.com",
        authCookieHints = listOf("qm_keyst", "qqmusic_key", "uin"),
        accentHex = 0xFF22C55E,
    ),
    SOUNDCLOUD(
        id = "soundcloud",
        title = "SoundCloud",
        subtitle = "Unreleased demos, mixes & indie tracks",
        loginUrl = "https://soundcloud.com/signin",
        cookieDomain = "https://soundcloud.com",
        authCookieHints = listOf("oauth_token", "sc_anonymous_id"),
        accentHex = 0xFFFF6B35,
    ),
    BANDCAMP(
        id = "bandcamp",
        title = "Bandcamp",
        subtitle = "Purchased lossless albums & independent artists",
        loginUrl = "https://bandcamp.com/login",
        cookieDomain = "https://bandcamp.com",
        authCookieHints = listOf("identity", "client_id"),
        accentHex = 0xFF7CD4FF,
    ),
    LASTFM(
        id = "lastfm",
        title = "Last.fm",
        subtitle = "Scrobbling & listening history",
        loginUrl = "https://www.last.fm/login",
        cookieDomain = "https://www.last.fm",
        authCookieHints = listOf("sessionid", "csrftoken"),
        accentHex = 0xFFFFD84D,
    ),
    AMAZON_MUSIC(
        id = "amazon_music",
        title = "Amazon Music",
        subtitle = "Ultra HD lossless catalog & playlists",
        loginUrl = "https://music.amazon.com",
        cookieDomain = "https://music.amazon.com",
        authCookieHints = listOf("at-main", "session-id"),
        accentHex = 0xFF00E5FF,
    ),
    KUGOU(
        id = "kugou",
        title = "KuGou Music",
        subtitle = "Chinese catalog, KRC karaoke & live cuts",
        loginUrl = "https://www.kugou.com",
        cookieDomain = "https://www.kugou.com",
        authCookieHints = listOf("kg_mid", "KuGoo"),
        accentHex = 0xFF5C85FF,
    ),
    KUWO(
        id = "kuwo",
        title = "KuWo Music",
        subtitle = "Lossless C-Pop & stage performances",
        loginUrl = "https://www.kuwo.cn",
        cookieDomain = "https://www.kuwo.cn",
        authCookieHints = listOf("kw_token", "Hm_lvt"),
        accentHex = 0xFFFFD166,
    ),
    MELON(
        id = "melon",
        title = "Melon",
        subtitle = "Korean charts, K-Pop albums & singles",
        loginUrl = "https://member.melon.com/muid/mobile/login/login_inform.htm",
        cookieDomain = "https://www.melon.com",
        authCookieHints = listOf("PCID", "MELON"),
        accentHex = 0xFF00CD3C,
    ),
    GENIE(
        id = "genie",
        title = "Genie Music",
        subtitle = "Korean lossless FLAC & K-Pop releases",
        loginUrl = "https://www.genie.co.kr/member/popLogin",
        cookieDomain = "https://www.genie.co.kr",
        authCookieHints = listOf("genie", "JSESSIONID"),
        accentHex = 0xFF38BDF8,
    ),
    BUGS(
        id = "bugs",
        title = "Bugs! Music",
        subtitle = "Korean Hi-Res FLAC & official releases",
        loginUrl = "https://secure.bugs.co.kr/login",
        cookieDomain = "https://music.bugs.co.kr",
        authCookieHints = listOf("bugs", "JSESSIONID"),
        accentHex = 0xFFFF5C35,
    ),
    FLO(
        id = "flo",
        title = "FLO",
        subtitle = "Korean streaming catalog & playlists",
        loginUrl = "https://www.music-flo.com/member/signin",
        cookieDomain = "https://www.music-flo.com",
        authCookieHints = listOf("flo", "access_token"),
        accentHex = 0xFF7B61FF,
    ),
    LINE_MUSIC(
        id = "line_music",
        title = "LINE MUSIC",
        subtitle = "J-Pop, anime & Japanese digital editions",
        loginUrl = "https://music.line.me",
        cookieDomain = "https://music.line.me",
        authCookieHints = listOf("lm_", "session"),
        accentHex = 0xFF22C55E,
    ),
    AWA(
        id = "awa",
        title = "AWA Japan",
        subtitle = "Japanese catalog & curated mixes",
        loginUrl = "https://s.awa.fm",
        cookieDomain = "https://s.awa.fm",
        authCookieHints = listOf("awa", "session"),
        accentHex = 0xFFFF4D8D,
    ),
    BILIBILI(
        id = "bilibili",
        title = "Bilibili Music",
        subtitle = "Vocaloid, anime, live stages & covers",
        loginUrl = "https://passport.bilibili.com/login",
        cookieDomain = "https://www.bilibili.com",
        authCookieHints = listOf("SESSDATA", "bili_jct"),
        accentHex = 0xFFFB7299,
    ),
    AUDIOMACK(
        id = "audiomack",
        title = "Audiomack",
        subtitle = "Independent releases, mixtapes & hip-hop",
        loginUrl = "https://audiomack.com/login",
        cookieDomain = "https://audiomack.com",
        authCookieHints = listOf("am_", "session"),
        accentHex = 0xFFFFA200,
    ),
    MIXCLOUD(
        id = "mixcloud",
        title = "Mixcloud",
        subtitle = "DJ sets, radio shows & continuous mixes",
        loginUrl = "https://www.mixcloud.com/login/",
        cookieDomain = "https://www.mixcloud.com",
        authCookieHints = listOf("sessionid", "csrftoken"),
        accentHex = 0xFF7CD4FF,
    ),
    NHACCUATUI(
        id = "nhaccuatui",
        title = "NhacCuaTui",
        subtitle = "V-Pop & Southeast Asian lossless catalog",
        loginUrl = "https://www.nhaccuatui.com",
        cookieDomain = "https://www.nhaccuatui.com",
        authCookieHints = listOf("NCT", "session"),
        accentHex = 0xFF00E5FF,
    ),
    JIOSAAVN(
        id = "jiosaavn",
        title = "JioSaavn",
        subtitle = "South Asian 320 kbps catalog & soundtracks",
        loginUrl = "https://www.jiosaavn.com/login",
        cookieDomain = "https://www.jiosaavn.com",
        authCookieHints = listOf("B", "L"),
        accentHex = 0xFF2BC5B4,
    ),
    YANDEX_MUSIC(
        id = "yandex_music",
        title = "Yandex Music",
        subtitle = "Eastern European & regional catalog",
        loginUrl = "https://music.yandex.com",
        cookieDomain = "https://music.yandex.com",
        authCookieHints = listOf("Session_id", "yandexuid"),
        accentHex = 0xFFFFCC00,
    ),
    PLEX(
        id = "plex",
        title = "Plex / Plexamp",
        subtitle = "Personal lossless media server streaming",
        loginUrl = "https://app.plex.tv/auth",
        cookieDomain = "https://app.plex.tv",
        authCookieHints = listOf("plex", "token"),
        accentHex = 0xFFE5A00D,
    ),
    INTERNET_ARCHIVE(
        id = "archive_org",
        title = "Internet Archive",
        subtitle = "Live concert tapes, rare releases & demos",
        loginUrl = "https://archive.org/account/login",
        cookieDomain = "https://archive.org",
        authCookieHints = listOf("logged-in-user", "logged-in-sig"),
        accentHex = 0xFFC7B8FF,
    ),
}

object BounzePlatformAuthStore {
    private const val PREFS = "bounze_platform_auth"

    fun isConnected(context: Context, platform: BounzeMusicPlatform): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return !prefs.getString("cookie_${platform.id}", null).isNullOrBlank()
    }

    fun getCookie(context: Context, platform: BounzeMusicPlatform): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString("cookie_${platform.id}", null)?.takeIf { it.isNotBlank() }
    }

    fun saveSession(context: Context, platform: BounzeMusicPlatform, cookie: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("cookie_${platform.id}", cookie)
            .putLong("ts_${platform.id}", System.currentTimeMillis())
            .apply()
    }

    fun disconnect(context: Context, platform: BounzeMusicPlatform) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("cookie_${platform.id}")
            .remove("ts_${platform.id}")
            .apply()
        runCatching {
            val cm = CookieManager.getInstance()
            listOf(platform.loginUrl, platform.cookieDomain).forEach { origin ->
                val raw = cm.getCookie(origin).orEmpty()
                raw.split(';').forEach { entry ->
                    val name = entry.substringBefore('=').trim()
                    if (name.isNotEmpty()) {
                        cm.setCookie(origin, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/")
                    }
                }
            }
            cm.flush()
            WebStorage.getInstance().deleteOrigin(platform.cookieDomain)
        }
    }
}

private val WEBVIEW_VERSION_REGEX = Regex("""Version/\d+(\.\d+)*\s*""")

private const val CLEAN_MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro Build/AP2A.240805.005) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36"

private fun cleanMobileBrowserUserAgent(platformUserAgent: String?): String {
    val stripped = platformUserAgent
        ?.replace("; wv", "")
        ?.replace(WEBVIEW_VERSION_REGEX, "")
        ?.replace("  ", " ")
        ?.trim()
    return stripped?.takeIf { it.contains("Chrome/") } ?: CLEAN_MOBILE_CHROME_UA
}

/**
 * Clean grouped Multi-Platform Music Account Hub matching BOUNZE!'s sleek
 * theme aesthetic. Supports real full-screen Chrome-UA WebView sign-in across
 * 26 streaming, regional, lossless, and archival music services.
 */
@Composable
fun BounzeMultiPlatformAuthSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens = LocalBounzeTokens.current

    var activeLoginPlatform by remember { mutableStateOf<BounzeMusicPlatform?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val connectedCount = remember(refreshTick) {
        BounzeMusicPlatform.entries.count { BounzePlatformAuthStore.isConnected(context, it) }
    }
    val filteredPlatforms = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) BounzeMusicPlatform.entries
        else BounzeMusicPlatform.entries.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "MUSIC PLATFORMS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (connectedCount > 0) "$connectedCount connected" else "26 supported",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.accent,
            )
        }

        // Sleek search filter field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Filter Qobuz, TIDAL, Apple Music, NetEase, QQ...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(tokens.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear filter",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { searchQuery = "" },
                )
            }
        }

        // Clean grouped card matching ReChord SettingsGroup aesthetic
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            filteredPlatforms.forEachIndexed { index, platform ->
                val connected = remember(refreshTick, platform) {
                    BounzePlatformAuthStore.isConnected(context, platform)
                }
                val accent = Color(platform.accentHex)
                val badgeFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), accent)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeLoginPlatform = platform }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (connected) accent else accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
                            contentDescription = null,
                            tint = if (connected) badgeFg else accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = platform.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (connected) "Connected · Tap to refresh" else platform.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (connected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (connected) {
                        IconButton(
                            onClick = {
                                BounzePlatformAuthStore.disconnect(context, platform)
                                refreshTick++
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = "Disconnect ${platform.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Login,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (index < filteredPlatforms.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }

    activeLoginPlatform?.let { platform ->
        PlatformWebLoginDialog(
            platform = platform,
            onDismiss = { activeLoginPlatform = null },
            onCaptured = { cookie ->
                BounzePlatformAuthStore.saveSession(context, platform, cookie)
                refreshTick++
                activeLoginPlatform = null
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PlatformWebLoginDialog(
    platform: BounzeMusicPlatform,
    onDismiss: () -> Unit,
    onCaptured: (String) -> Unit,
) {
    val accent = Color(platform.accentHex)
    val accentFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), accent)
    var latestUrl by remember { mutableStateOf(platform.loginUrl) }
    var loadProgress by remember { mutableIntStateOf(15) }
    var sessionDetected by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Sign in to ${platform.title} below") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    fun collectCombinedCookies(): String {
        val cm = CookieManager.getInstance()
        runCatching { cm.flush() }
        val parts = linkedSetOf<String>()
        listOf(latestUrl, platform.cookieDomain, platform.loginUrl).forEach { url ->
            cm.getCookie(url)
                ?.split(';')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it.contains('=') }
                ?.forEach { parts += it }
        }
        return parts.joinToString("; ")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sign in to ${platform.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (sessionDetected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sessionDetected) accent else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val cleaned = collectCombinedCookies()
                                if (cleaned.isNotBlank()) {
                                    onCaptured(cleaned)
                                } else {
                                    statusText = "Finish signing in first, then tap Save."
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = if (sessionDetected) "Save & Connect" else "Save",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (sessionDetected) accentFg else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            settings.userAgentString = cleanMobileBrowserUserAgent(settings.userAgentString)
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    canGoBack = view?.canGoBack() == true
                                    if (!url.isNullOrBlank()) {
                                        latestUrl = url
                                        val combined = collectCombinedCookies()
                                        val hit = platform.authCookieHints.any { hint ->
                                            combined.contains("$hint=", ignoreCase = true)
                                        }
                                        if (hit) {
                                            sessionDetected = true
                                            statusText = "Session ready · Tap Save & Connect"
                                        }
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(platform.loginUrl)
                        }
                    },
                    onRelease = { it.destroy() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}
