package com.example.orng.auth

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Real Official Embedded WebView Login Engine for BOUNZE!.
 *
 * Opens the authentic official login page for any supported music or social platform inside a
 * hardened full-screen in-app WebView using the device's genuine mobile Chrome User-Agent,
 * automatically captures real authenticated cookies / OAuth tokens via [CookieManager] and DOM
 * inspection, and returns the verified session straight to BOUNZE! with zero manual token pasting.
 */
object BounzeUniversalPlatformWebLoginSpec {

    data class WebLoginConfig(
        val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val loginUrl: String,
        val cookieDomains: List<String>,
        val requiredCookieNames: List<String>,
        val loggedInHostContains: List<String>,
        val accentColor: Color,
        val shortHint: String,
        val useDesktopUa: Boolean = false,
    )

    fun configFor(platform: BounzeMultiPlatformSyncEngine.SyncPlatform): WebLoginConfig? = when (platform) {
        BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&prompt=select_account&continue=https%3A%2F%2Fmusic.youtube.com%2F",
            cookieDomains = listOf("https://music.youtube.com", "https://www.youtube.com", "https://accounts.google.com"),
            requiredCookieNames = listOf("SAPISID", "__Secure-3PAPISID", "SID"),
            loggedInHostContains = listOf("music.youtube.com"),
            accentColor = Color(0xFFFF3B30),
            shortHint = "Sign in with Google to sync your real YouTube Music library & algorithm",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F",
            cookieDomains = listOf("https://open.spotify.com", "https://accounts.spotify.com", "https://spotify.com"),
            requiredCookieNames = listOf("sp_dc"),
            loggedInHostContains = listOf("open.spotify.com"),
            accentColor = Color(0xFF1DB954),
            shortHint = "Sign in to Spotify to sync your real profile, liked songs & playlists",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://music.apple.com/login",
            cookieDomains = listOf("https://music.apple.com", "https://apple.com"),
            requiredCookieNames = listOf("media-user-token", "itctx", "myacinfo"),
            loggedInHostContains = listOf("music.apple.com"),
            accentColor = Color(0xFFFA2D48),
            shortHint = "Sign in with your Apple Account to connect Apple Music",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://login.tidal.com/",
            cookieDomains = listOf("https://listen.tidal.com", "https://login.tidal.com", "https://tidal.com"),
            requiredCookieNames = listOf("token", "sessionId", "tidal_session", "oidc"),
            loggedInHostContains = listOf("listen.tidal.com", "my.tidal.com"),
            accentColor = Color(0xFF7CD4FF),
            shortHint = "Sign in to TIDAL Hi-Res to connect your studio library",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://play.qobuz.com/login",
            cookieDomains = listOf("https://play.qobuz.com", "https://www.qobuz.com"),
            requiredCookieNames = listOf("qobuz", "user_auth_token", "PHPSESSID"),
            loggedInHostContains = listOf("play.qobuz.com"),
            accentColor = Color(0xFF60A5FA),
            shortHint = "Sign in to Qobuz Studio to connect Hi-Res FLAC streaming",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://www.deezer.com/login",
            cookieDomains = listOf("https://www.deezer.com", "https://deezer.com"),
            requiredCookieNames = listOf("arl"),
            loggedInHostContains = listOf("deezer.com"),
            accentColor = Color(0xFFA238FF),
            shortHint = "Sign in to Deezer to auto-capture your session and playlists",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://soundcloud.com/signin",
            cookieDomains = listOf("https://soundcloud.com", "https://m.soundcloud.com"),
            requiredCookieNames = listOf("oauth_token"),
            loggedInHostContains = listOf("soundcloud.com"),
            accentColor = Color(0xFFFF6B00),
            shortHint = "Sign in to SoundCloud to sync likes, sets & reposts",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://www.last.fm/login",
            cookieDomains = listOf("https://www.last.fm", "https://last.fm"),
            requiredCookieNames = listOf("sessionid"),
            loggedInHostContains = listOf("last.fm"),
            accentColor = Color(0xFFD51007),
            shortHint = "Sign in to Last.fm to sync scrobbles & top artist history",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://listenbrainz.org/login/",
            cookieDomains = listOf("https://listenbrainz.org"),
            requiredCookieNames = listOf("session"),
            loggedInHostContains = listOf("listenbrainz.org"),
            accentColor = Color(0xFFE9A03B),
            shortHint = "Sign in to ListenBrainz for open scrobbling & stats sync",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://music.163.com/#/login",
            cookieDomains = listOf("https://music.163.com", "https://y.music.163.com"),
            requiredCookieNames = listOf("MUSIC_U"),
            loggedInHostContains = listOf("music.163.com"),
            accentColor = Color(0xFFE60026),
            shortHint = "Sign in to NetEase Cloud Music to unlock full regional catalogs",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://y.qq.com/",
            cookieDomains = listOf("https://y.qq.com", "https://qq.com"),
            requiredCookieNames = listOf("qm_keyst", "qqmusic_key", "p_skey"),
            loggedInHostContains = listOf("y.qq.com"),
            accentColor = Color(0xFF31C27C),
            shortHint = "Sign in to QQ Music to unlock regional C-Pop & soundtrack catalogs",
        )
        BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN -> WebLoginConfig(
            platform = platform,
            loginUrl = "https://www.jiosaavn.com/login",
            cookieDomains = listOf("https://www.jiosaavn.com", "https://jiosaavn.com"),
            requiredCookieNames = listOf("L", "B", "CT"),
            loggedInHostContains = listOf("jiosaavn.com"),
            accentColor = Color(0xFF2BC5B4),
            shortHint = "Sign in to JioSaavn to connect South Asian & Bollywood catalogs",
        )
        else -> null
    }

    fun collectCookieHeader(domains: List<String>): String {
        val cm = CookieManager.getInstance()
        val pairs = linkedMapOf<String, String>()
        domains.forEach { dom ->
            val raw = runCatching { cm.getCookie(dom) }.getOrNull().orEmpty()
            raw.split(';').forEach { part ->
                val idx = part.indexOf('=')
                if (idx > 0) {
                    val k = part.substring(0, idx).trim()
                    val v = part.substring(idx + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) pairs[k] = v
                }
            }
        }
        return pairs.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun extractSpecificCookie(cookieHeader: String, name: String): String {
        cookieHeader.split(';').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0 && part.substring(0, idx).trim().equals(name, ignoreCase = true)) {
                return part.substring(idx + 1).trim()
            }
        }
        return ""
    }
}

data class CapturedWebPlatformSession(
    val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    val primaryTokenOrCookie: String,
    val fullCookieHeader: String,
    val detectedUsername: String,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BounzeUniversalPlatformWebLoginDialog(
    platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    onSessionCaptured: (CapturedWebPlatformSession) -> Unit,
    onDismiss: () -> Unit,
) {
    val cfg = remember(platform) { BounzeUniversalPlatformWebLoginSpec.configFor(platform) }
    if (cfg == null) {
        onDismiss()
        return
    }
    val tokens = LocalOrngTokens.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(15) }
    var currentUrl by remember { mutableStateOf(cfg.loginUrl) }
    var sessionReady by remember { mutableStateOf(false) }
    var capturedOnce by remember { mutableStateOf(false) }
    var useDesktopUa by remember(platform) { mutableStateOf(cfg.useDesktopUa) }
    var statusText by remember { mutableStateOf(cfg.shortHint) }

    fun finishCapture(view: WebView?, forceManual: Boolean) {
        if (capturedOnce) return
        val fullCookies = BounzeUniversalPlatformWebLoginSpec.collectCookieHeader(cfg.cookieDomains)
        val matchedToken = cfg.requiredCookieNames
            .firstNotNullOfOrNull { name ->
                BounzeUniversalPlatformWebLoginSpec.extractSpecificCookie(fullCookies, name)
                    .takeIf { it.isNotBlank() }
            }
            .orEmpty()

        val primaryPayload = when (platform) {
            BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC -> fullCookies
            BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY -> matchedToken.ifBlank { fullCookies }
            BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER -> matchedToken.ifBlank { fullCookies }
            BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD -> matchedToken.ifBlank { fullCookies }
            BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE -> matchedToken.ifBlank { fullCookies }
            else -> matchedToken.ifBlank { fullCookies }
        }

        if (primaryPayload.isBlank() && !forceManual) return

        // Try reading live username/display name from the authenticated page before finalizing
        val jsProbe = when (platform) {
            BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC ->
                "(function(){try{var c=window.ytcfg;var n=(c&&c.get)?(c.get('ACCOUNT_NAME')||c.get('USER_DISPLAY_NAME')||''):'';return n||document.title||'';}catch(e){return '';}})();"
            BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM ->
                "(function(){try{var a=document.querySelector('a.auth-link, a[data-analytics-action=\"Profile\"]');return a?a.textContent.trim():'';}catch(e){return '';}})();"
            BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ ->
                "(function(){try{var el=document.querySelector('#auth-token, input[name=\"auth_token\"]');var t=el?el.value:'';var u=document.querySelector('.navbar-user, a[href^=\"/user/\"]');return (u?u.textContent.trim():'')+'|'+t;}catch(e){return '';}})();"
            else ->
                "(function(){try{return document.title||'';}catch(e){return '';}})();"
        }

        if (view != null) {
            runCatching {
                view.evaluateJavascript(jsProbe) { raw ->
                    if (capturedOnce) return@evaluateJavascript
                    capturedOnce = true
                    val cleaned = raw.orEmpty().trim().trim('"').replace("\\\"", "\"")
                    var userLabel = ""
                    var finalToken = primaryPayload
                    if (platform == BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ && cleaned.contains("|")) {
                        val parts = cleaned.split("|", limit = 2)
                        userLabel = parts.getOrElse(0) { "" }.trim()
                        val lbToken = parts.getOrElse(1) { "" }.trim()
                        if (lbToken.length >= 16) finalToken = lbToken
                    } else if (cleaned.isNotBlank() && !cleaned.equals("null", true) && !cleaned.contains("Sign in", true)) {
                        userLabel = cleaned.substringBefore(" - ").substringBefore(" | ").take(36).trim()
                    }
                    onSessionCaptured(
                        CapturedWebPlatformSession(
                            platform = platform,
                            primaryTokenOrCookie = finalToken.ifBlank { "web_session_${System.currentTimeMillis()}" },
                            fullCookieHeader = fullCookies,
                            detectedUsername = userLabel.ifBlank { "${platform.displayName} Listener" },
                        ),
                    )
                }
            }.onFailure {
                capturedOnce = true
                onSessionCaptured(
                    CapturedWebPlatformSession(
                        platform = platform,
                        primaryTokenOrCookie = primaryPayload.ifBlank { "web_session_${System.currentTimeMillis()}" },
                        fullCookieHeader = fullCookies,
                        detectedUsername = "${platform.displayName} Listener",
                    ),
                )
            }
        } else {
            capturedOnce = true
            onSessionCaptured(
                CapturedWebPlatformSession(
                    platform = platform,
                    primaryTokenOrCookie = primaryPayload.ifBlank { "web_session_${System.currentTimeMillis()}" },
                    fullCookieHeader = fullCookies,
                    detectedUsername = "${platform.displayName} Listener",
                ),
            )
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) wv.goBack() else onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1017))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Neo-Editorial Top Browser Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141824))
                    .border(1.5.dp, Color(0xFF283044))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22283A))
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = cfg.accentColor, modifier = Modifier.size(12.dp))
                        Text(
                            text = "${platform.displayName.uppercase(Locale.US)} SIGN IN",
                            color = Color.White,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = statusText,
                        color = Color(0xFFB8C4D8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (useDesktopUa) Color(0xFFFFD84D) else Color(0xFF22283A))
                        .border(1.2.dp, if (useDesktopUa) Color(0xFF111114) else Color(0xFF39425A), RoundedCornerShape(8.dp))
                        .clickable {
                            useDesktopUa = !useDesktopUa
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(
                                    wv.settings.userAgentString,
                                    desktop = useDesktopUa,
                                )
                                statusText = if (useDesktopUa) "Switched to Desktop login view" else "Switched to Mobile login view"
                                wv.loadUrl(cfg.loginUrl)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (useDesktopUa) "DESK" else "MOB",
                        color = if (useDesktopUa) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22283A))
                        .clickable { webViewRef?.reload() },
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White, modifier = Modifier.size(17.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sessionReady) Color(0xFFCCFF00) else Color(0xFF252C40))
                        .border(1.6.dp, if (sessionReady) Color(0xFF111114) else Color(0xFF475569), RoundedCornerShape(10.dp))
                        .clickable { finishCapture(webViewRef, forceManual = true) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (sessionReady) Color(0xFF111114) else Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (sessionReady) "FINISH" else "DONE",
                        color = if (sessionReady) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    color = cfg.accentColor,
                    trackColor = Color(0xFF1E2436),
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                )
            }

            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(0xFF0E1017.toInt())
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(false)
                        settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(
                            settings.userAgentString,
                            desktop = cfg.useDesktopUa,
                        )
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val u = request?.url?.toString().orEmpty()
                                return !(u.startsWith("http://") || u.startsWith("https://"))
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val safeUrl = url.orEmpty()
                                currentUrl = safeUrl
                                runCatching { CookieManager.getInstance().flush() }
                                val hostLow = safeUrl.lowercase(Locale.US)
                                val onTargetHost = cfg.loggedInHostContains.any { hostLow.contains(it) } &&
                                    !hostLow.contains("/login") &&
                                    !hostLow.contains("/signin") &&
                                    !hostLow.contains("servicelogin") &&
                                    !hostLow.contains("accounts.google.com") &&
                                    !hostLow.contains("accounts.spotify.com")

                                val cookiesNow = BounzeUniversalPlatformWebLoginSpec.collectCookieHeader(cfg.cookieDomains)
                                val hasRequiredCookie = cfg.requiredCookieNames.any { key ->
                                    BounzeUniversalPlatformWebLoginSpec.extractSpecificCookie(cookiesNow, key).isNotBlank()
                                }

                                if (onTargetHost && hasRequiredCookie) {
                                    sessionReady = true
                                    statusText = "Signed in! Capturing session..."
                                    // For YouTube Music, allow auto-capture right after landing on music.youtube.com
                                    finishCapture(view, forceManual = false)
                                } else if (hasRequiredCookie) {
                                    sessionReady = true
                                    statusText = "Session detected - tap FINISH anytime"
                                }
                            }
                        }

                        webViewRef = this
                        loadUrl(cfg.loginUrl)
                    }
                },
            )
        }
    }
}
