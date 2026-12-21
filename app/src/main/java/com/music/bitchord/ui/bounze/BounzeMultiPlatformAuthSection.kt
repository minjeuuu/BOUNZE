package com.music.bitchord.ui.bounze

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface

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
        authCookieHints = listOf("qobuz", "user_auth_token", "session"),
        accentHex = 0xFF38BDF8,
    ),
    TIDAL(
        id = "tidal",
        title = "TIDAL",
        subtitle = "Lossless FLAC & playlists",
        loginUrl = "https://login.tidal.com",
        cookieDomain = "https://listen.tidal.com",
        authCookieHints = listOf("session", "tidal", "token"),
        accentHex = 0xFFCCFF00,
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
    APPLE_MUSIC(
        id = "apple_music",
        title = "Apple Music",
        subtitle = "Motion artwork & library bridge",
        loginUrl = "https://music.apple.com",
        cookieDomain = "https://music.apple.com",
        authCookieHints = listOf("media-user-token", "itua"),
        accentHex = 0xFFFF4D9E,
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
    }
}

/**
 * Neo-Editorial Brutalist Multi-Platform Music Account Hub.
 * Mounted inside Settings -> Account & Scrobbling so listeners can connect
 * Qobuz, TIDAL, Deezer, NetEase Cloud Music, QQ Music, Apple Music, SoundCloud,
 * Bandcamp, and Last.fm directly inside the app via native WebView login.
 */
@Composable
fun BounzeMultiPlatformAuthSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    var activeLoginPlatform by remember { mutableStateOf<BounzeMusicPlatform?>(null) }
    var refreshTick by remember { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tokens.accent)
                    .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "MUSIC PLATFORMS",
                    color = tokens.onAccent,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                )
            }
            Text(
                text = "Direct in-app sign-in",
                color = tokens.mutedInk,
                fontSize = 11.sp,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BounzeMusicPlatform.entries.forEach { platform ->
                val connected = remember(refreshTick, platform) {
                    BounzePlatformAuthStore.isConnected(context, platform)
                }
                val accent = Color(platform.accentHex)
                val badgeFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), accent)

                BounzeBrutalCard(
                    onClick = { activeLoginPlatform = platform },
                    background = tokens.card,
                    borderColor = if (connected) accent else tokens.border,
                    shadowOffset = 3.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent)
                                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = platform.title,
                                color = tokens.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (connected) "Connected | Tap to refresh session" else platform.subtitle,
                                color = if (connected) accent else tokens.mutedInk,
                                fontSize = 11.sp,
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
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Logout,
                                    contentDescription = "Disconnect ${platform.title}",
                                    tint = tokens.mutedInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(tokens.cardElevated)
                                    .border(1.5.dp, tokens.border, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Login, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(13.dp))
                                    Text("SIGN IN", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                }
                            }
                        }
                    }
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
    val tokens = LocalBounzeTokens.current
    val accent = Color(platform.accentHex)
    val accentFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), accent)
    var latestUrl by remember { mutableStateOf(platform.loginUrl) }
    var statusText by remember { mutableStateOf("Sign in to ${platform.title}, then tap Save Session.") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .bounzeBrutalSurface(
                    background = tokens.canvas,
                    borderColor = accent,
                    shadowOffset = 5.dp,
                    cornerRadius = 16.dp,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${platform.title} Sign-In",
                        color = tokens.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = statusText,
                        color = tokens.mutedInk,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent)
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                            .clickable {
                                val cm = CookieManager.getInstance()
                                cm.flush()
                                val raw = cm.getCookie(latestUrl).orEmpty() + "; " + cm.getCookie(platform.cookieDomain).orEmpty()
                                val cleaned = raw.trim().trim(';')
                                if (cleaned.isNotBlank()) {
                                    onCaptured(cleaned)
                                } else {
                                    statusText = "No session cookie found yet. Finish logging in first."
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("SAVE SESSION", color = accentFg, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.ink)
                    }
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) {
                                    latestUrl = url
                                    val c = CookieManager.getInstance().getCookie(url).orEmpty()
                                    if (platform.authCookieHints.any { hint -> c.contains(hint, ignoreCase = true) }) {
                                        statusText = "Session detected! Tap SAVE SESSION to connect."
                                    }
                                }
                            }
                        }
                        loadUrl(platform.loginUrl)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}
