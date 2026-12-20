package com.example.orng.auth

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VpnKey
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Clean, crash-hardened, 100% edge-to-edge native WebView sign-in & session managers
 * for Discord (12-retry iframe localStorage alert extractor), Spotify (`sp_dc` cookie capture),
 * and YouTube Music (`SAPISID` capture).
 */
object BounzeWebSessionCleaner {

    private val WEBVIEW_VERSION_TOKEN = Regex("""Version/\d+(\.\d+)*\s*""")

    private const val FALLBACK_CHROME_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val DISCORD_ORIGINS = listOf("https://discord.com", "https://discordapp.com")
    private val SPOTIFY_ORIGINS = listOf(
        "https://open.spotify.com",
        "https://accounts.spotify.com",
        "https://www.spotify.com",
        "https://spotify.com",
    )

    /** Strips `; wv` and `Version/4.0` from the device's genuine WebView UA so Cloudflare & Discord render normally. */
    fun cleanChromeMobileUa(rawPlatformUa: String?, desktop: Boolean = false): String {
        if (desktop) {
            return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }
        val stripped = rawPlatformUa
            ?.replace("; wv", "")
            ?.replace(WEBVIEW_VERSION_TOKEN, "")
            ?.replace("  ", " ")
            ?.trim()
        return stripped?.takeIf { it.contains("Chrome/") } ?: FALLBACK_CHROME_UA
    }

    /** Clears ONLY Discord cookies & WebStorage without disturbing Google/Spotify sessions. */
    fun clearDiscordSession() {
        clearOrigins(DISCORD_ORIGINS, listOf(".discord.com", ".discordapp.com"))
    }

    /** Clears ONLY Spotify cookies & WebStorage without disturbing Google/Discord sessions. */
    fun clearSpotifySession() {
        clearOrigins(SPOTIFY_ORIGINS, listOf(".spotify.com"))
    }

    private fun clearOrigins(origins: List<String>, domains: List<String>) {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull()
        if (cm != null) {
            origins.forEach { origin ->
                val names = cm.getCookie(origin)?.split(";")
                    ?.map { it.substringBefore("=").trim() }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
                names.forEach { name ->
                    val expired = "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/"
                    cm.setCookie(origin, expired)
                    domains.forEach { d -> cm.setCookie(origin, "$expired; Domain=$d") }
                }
            }
            runCatching { cm.flush() }
        }
        runCatching {
            val storage = WebStorage.getInstance()
            origins.forEach { storage.deleteOrigin(it) }
        }
    }

    fun looksLikeDiscordToken(raw: String): Boolean {
        val t = raw.trim().trim('"')
        if (t.length < 50 || t.length > 240 || t.any { it.isWhitespace() }) return false
        if (t.startsWith("Basic ", true) || t.startsWith("Bot ", true) || t.startsWith("Bearer ", true)) return false
        if (t.startsWith("mfa.")) return t.length >= 60
        val parts = t.split('.')
        return parts.size == 3 && parts[0].length >= 16 && parts[1].length >= 5 && parts[2].length >= 20
    }
}

private const val DISCORD_IFRAME_TOKEN_SNIPPET = """
    (function () {
      try {
        var frame = document.createElement('iframe');
        frame.style.display = 'none';
        document.body.appendChild(frame);
        var tok = frame.contentWindow && frame.contentWindow.localStorage ? frame.contentWindow.localStorage.token : '';
        document.body.removeChild(frame);
        alert(tok ? String(tok).replace(/^"+|"+$/g, '') : '');
      } catch (e) {
        alert('');
      }
    })();
"""

/**
 * True Edge-to-Edge Full-Bleed In-App Discord Login Screen.
 *
 * Uses Discord's real login page with a clean Chrome UA (`; wv` and `Version/4.0` stripped),
 * 12-attempt iframe `onJsAlert` localStorage token extraction (no injected bridge that blocks login),
 * Authorization header capture, 1-tap clipboard paste fallback, and clean WebView teardown.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BounzeDiscordEdgeToEdgeLoginDialog(
    onTokenCaptured: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current

    var statusText by remember { mutableStateOf("Sign in to your Discord account below") }
    var loadProgress by remember { mutableIntStateOf(15) }
    var useDesktopUa by remember { mutableStateOf(false) }
    var showTokenTab by remember { mutableStateOf(false) }
    var manualToken by remember { mutableStateOf("") }
    var capturedOnce by remember { mutableStateOf(false) }
    var tokenAttempts by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    fun deliverIfValid(raw: String) {
        val clean = raw.trim().trim('"')
        if (!capturedOnce && BounzeWebSessionCleaner.looksLikeDiscordToken(clean)) {
            capturedOnce = true
            statusText = "Discord connected! Activating Rich Presence..."
            onTokenCaptured(clean)
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false,
        dismissOnClickOutside = false,
    ) {
        BackHandler(enabled = true) {
            val wv = webViewRef
            if (!showTokenTab && wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF313338))
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "DISCORD RICH PRESENCE",
                subtitle = statusText.uppercase(Locale.US),
                headerBg = Color(0xFF5865F2),
                onClose = onDismiss,
            )

            // Crisp Mode Switcher Strip (Web Login vs 1-Tap Token Paste vs Reset/Browser)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1F22))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                DiscordBarChip(
                    label = "WEB LOGIN",
                    active = !showTokenTab,
                    accent = Color(0xFFCCFF00),
                    onClick = { showTokenTab = false },
                )
                DiscordBarChip(
                    label = "PASTE TOKEN",
                    active = showTokenTab,
                    accent = Color(0xFF7CD4FF),
                    onClick = { showTokenTab = true },
                )
                Spacer(Modifier.weight(1f))
                if (!showTokenTab) {
                    DiscordBarChip(
                        label = if (useDesktopUa) "MOBILE" else "DESKTOP",
                        active = useDesktopUa,
                        accent = Color(0xFFFFD84D),
                        onClick = {
                            useDesktopUa = !useDesktopUa
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(
                                    runCatching { WebSettings.getDefaultUserAgent(wv.context) }.getOrNull(),
                                    desktop = useDesktopUa,
                                )
                                statusText = if (useDesktopUa) "Loading Desktop Discord..." else "Loading Mobile Discord..."
                                wv.loadUrl("https://discord.com/login")
                            }
                        },
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2B2D31))
                            .border(1.2.dp, Color(0xFF4E5058), RoundedCornerShape(8.dp))
                            .clickable {
                                BounzeWebSessionCleaner.clearDiscordSession()
                                tokenAttempts = 0
                                statusText = "Session cleared. Reloading Discord..."
                                webViewRef?.loadUrl("https://discord.com/login")
                            },
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (loadProgress in 1..99 && !showTokenTab) {
                LinearProgressIndicator(
                    progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Color(0xFFCCFF00),
                    trackColor = Color(0xFF1E1F22),
                )
            }

            if (showTokenTab) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                ) {
                    Text(
                        text = "DIRECT TOKEN SIGN-IN",
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = "Use this if your network blocks WebView captchas. Paste your Discord token below and BOUNZE! will immediately verify your profile and broadcast live Listening status.",
                        color = tokens.palette.inkMuted,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    ) {
                        if (manualToken.isEmpty()) {
                            Text("Paste Discord token here...", color = tokens.palette.inkMuted.copy(alpha = 0.6f), fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = manualToken,
                            onValueChange = { manualToken = it },
                            singleLine = true,
                            textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(Color(0xFF5865F2)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                                    if (clip.isNotBlank()) {
                                        manualToken = clip
                                        statusText = "Pasted from clipboard"
                                    } else {
                                        statusText = "Clipboard is empty"
                                    }
                                }
                                .padding(vertical = 11.dp),
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                            Text("PASTE", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1.3f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                .clickable {
                                    val clean = manualToken.trim().trim('"')
                                    if (clean.length >= 25) {
                                        capturedOnce = true
                                        onTokenCaptured(clean)
                                    } else {
                                        statusText = "Enter a valid Discord token"
                                    }
                                }
                                .padding(vertical = 11.dp),
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                            Text("CONNECT NOW", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.com/login"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }
                            .padding(vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                        Text("OPEN DISCORD IN EXTERNAL BROWSER", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF313338)),
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            runCatching {
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    setBackgroundColor(android.graphics.Color.parseColor("#313338"))
                                    isFocusable = true
                                    isFocusableInTouchMode = true
                                    webViewRef = this

                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(
                                        settings.userAgentString,
                                        desktop = useDesktopUa,
                                    )

                                    runCatching {
                                        val cm = CookieManager.getInstance()
                                        cm.setAcceptCookie(true)
                                        cm.setAcceptThirdPartyCookies(this, true)
                                    }

                                    fun scheduleIframePoll(wv: WebView) {
                                        if (capturedOnce || tokenAttempts >= 12) return
                                        tokenAttempts++
                                        wv.postDelayed({
                                            if (!capturedOnce) {
                                                runCatching { wv.evaluateJavascript(DISCORD_IFRAME_TOKEN_SNIPPET, null) }
                                            }
                                        }, 500L)
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                        }

                                        override fun onJsAlert(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: JsResult?,
                                        ): Boolean {
                                            result?.confirm()
                                            val candidate = message.orEmpty().trim()
                                            if (BounzeWebSessionCleaner.looksLikeDiscordToken(candidate)) {
                                                view?.post { deliverIfValid(candidate) }
                                            } else if (view != null && !capturedOnce && tokenAttempts < 12) {
                                                scheduleIframePoll(view)
                                            }
                                            return true
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            if (target.startsWith("discord://", true) ||
                                                target.startsWith("intent://", true) ||
                                                target.startsWith("market://", true) ||
                                                target.contains("play.google.com/store", true)
                                            ) {
                                                view?.loadUrl("https://discord.com/channels/@me")
                                                return true
                                            }
                                            return false
                                        }

                                        override fun shouldInterceptRequest(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                        ): WebResourceResponse? {
                                            val u = request?.url?.toString().orEmpty()
                                            if (u.contains("discord.com/api/", ignoreCase = true)) {
                                                val auth = request?.requestHeaders?.entries
                                                    ?.firstOrNull { it.key.equals("Authorization", ignoreCase = true) }
                                                    ?.value
                                                if (!auth.isNullOrBlank()) {
                                                    view?.post { deliverIfValid(auth) }
                                                }
                                            }
                                            return super.shouldInterceptRequest(view, request)
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?,
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                statusText = "Network issue. Tap PASTE TOKEN or Reset."
                                            }
                                        }

                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: android.webkit.RenderProcessGoneDetail?,
                                        ): Boolean {
                                            statusText = "WebView restarted. Tap Reset."
                                            return true
                                        }

                                        private fun checkIfSignedIn(view: WebView?, url: String?) {
                                            val signedIn = url != null &&
                                                url.startsWith("https://discord.com/") &&
                                                !url.contains("/login") &&
                                                !url.contains("/register")
                                            if (signedIn && view != null && !capturedOnce) {
                                                statusText = "Signed in! Capturing Discord RPC session..."
                                                scheduleIframePoll(view)
                                            }
                                        }

                                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                            super.doUpdateVisitedHistory(view, url, isReload)
                                            checkIfSignedIn(view, url)
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            loadProgress = 100
                                            checkIfSignedIn(view, url)
                                        }
                                    }

                                    loadUrl("https://discord.com/login")
                                }
                            }.getOrElse {
                                statusText = "WebView unavailable on this device. Use PASTE TOKEN."
                                showTokenTab = true
                                android.view.View(ctx)
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * True Edge-to-Edge Full-Bleed In-App Spotify Login Screen.
 * Lets `accounts.spotify.com` handle login naturally and captures the `sp_dc` cookie automatically.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BounzeSpotifyEdgeToEdgeLoginDialog(
    onSpDcCaptured: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var statusText by remember { mutableStateOf("Sign in to Spotify to sync playlists & canvas") }
    var loadProgress by remember { mutableIntStateOf(15) }
    var sentOnce by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    fun tryCaptureSpDc(url: String?) {
        if (sentOnce) return
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val merged = listOf(
            cm.getCookie("https://open.spotify.com").orEmpty(),
            cm.getCookie("https://accounts.spotify.com").orEmpty(),
            url?.let { cm.getCookie(it).orEmpty() }.orEmpty(),
        ).joinToString("; ")
        val spDc = merged.split(';')
            .map { it.trim() }
            .firstOrNull { it.startsWith("sp_dc=") }
            ?.substringAfter("sp_dc=")
            ?.trim()
            .orEmpty()
        if (spDc.length >= 20) {
            sentOnce = true
            statusText = "Spotify connected!"
            onSpDcCaptured(spDc)
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false,
        dismissOnClickOutside = false,
    ) {
        BackHandler(enabled = true) {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) wv.goBack() else onDismiss()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212))
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "SPOTIFY SIGN IN",
                subtitle = statusText.uppercase(Locale.US),
                headerBg = Color(0xFF1DB954),
                onClose = onDismiss,
            )
            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Color(0xFF1DB954),
                    trackColor = Color(0xFF1A1A1A),
                )
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    runCatching {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            setBackgroundColor(0xFF121212.toInt())
                            webViewRef = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(settings.userAgentString)
                            runCatching {
                                val cm = CookieManager.getInstance()
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    if (scheme != "https" && scheme != "http") return true
                                    return false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    loadProgress = 100
                                    if (url.orEmpty().contains("open.spotify.com", ignoreCase = true)) {
                                        tryCaptureSpDc(url)
                                    }
                                }
                            }
                            loadUrl("https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F")
                        }
                    }.getOrElse { android.view.View(ctx) }
                },
            )
        }
    }
}

@Composable
private fun DiscordBarChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent else Color(0xFF2B2D31))
            .border(1.4.dp, if (active) Color(0xFF111114) else Color(0xFF4E5058), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF111114) else Color.White,
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
        )
    }
}
