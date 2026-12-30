package com.example.orng.ui
import androidx.compose.ui.text.style.TextOverflow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.orng.online.BounzeNativeGoogleAccountPicker
import com.example.orng.online.NativeYouTubeAuthOutcome

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalOrngTokens

/**
 * Direct in-app YouTube Music OAuth WebView modal so users never bounce out to an
 * external browser. Intercepts bounze:// / orng:// OAuth redirect callbacks natively.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppYouTubeOAuthDialog(
    authUrl: String,
    callbackSchemes: Set<String> = setOf("bounze", "orng", "com.example.orng"),
    onOAuthCallbackUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var useCloudOAuth by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Sign in to your YouTube Music account to sync playlists & likes") }
    var syncingNow by remember { mutableStateOf(false) }
    var capturedCookies by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun tryCaptureYtmSession(view: WebView?, url: String?, showNotReadyMsg: Boolean = false) {
        if (capturedCookies || syncingNow) return
        val cm = CookieManager.getInstance()
        val c1 = runCatching { cm.getCookie("https://music.youtube.com").orEmpty() }.getOrDefault("")
        val c2 = runCatching { cm.getCookie("https://www.youtube.com").orEmpty() }.getOrDefault("")
        val c3 = if (!url.isNullOrBlank()) runCatching { cm.getCookie(url).orEmpty() }.getOrDefault("") else ""
        val merged = listOf(c1, c2, c3).filter { it.isNotBlank() }.joinToString("; ")
        val sapisid = com.example.orng.online.YouTubePersonalLibraryClient.extractSapisidFromCookie(merged)
        val onYtmHost = url.orEmpty().contains("music.youtube.com", ignoreCase = true) &&
            !url.orEmpty().contains("accounts.google.com", ignoreCase = true)

        if (sapisid.isNotBlank() && (onYtmHost || showNotReadyMsg)) {
            capturedCookies = true
            syncingNow = true
            statusBanner = "Connected! Syncing your real YouTube Music playlists & likes..."
            com.example.orng.online.YouTubePersonalLibraryClient.saveYouTubeMusicCookies(context, merged)
            scope.launch {
                val snap = runCatching {
                    com.example.orng.online.YouTubePersonalLibraryClient.fetchFullPersonalLibrary(context)
                }.getOrNull()
                syncingNow = false
                val totalPl = snap?.playlists?.size ?: 0
                val totalLiked = snap?.likedTracks?.size ?: 0
                statusBanner = "Synced $totalPl playlists & $totalLiked liked songs!"
                val scheme = callbackSchemes.firstOrNull { it.isNotBlank() } ?: "bounze"
                onOAuthCallbackUri(Uri.parse("$scheme://ytm-cookie-synced?playlists=$totalPl&liked=$totalLiked"))
                onDismiss()
            }
        } else if (showNotReadyMsg) {
            statusBanner = "Finish signing in to Google inside YouTube Music first, then tap SYNC NOW."
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1017))
                .navigationBarsPadding()
        ) {
            BrutalModalTopHeader(
                title = "YOUTUBE MUSIC SIGN IN",
                subtitle = if (syncingNow) "SYNCING YOUR REAL LIBRARY..." else "DIRECT ACCOUNT & PLAYLIST SYNC",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss,
                mascotMood = BounzyMood.WINK_GUIDE
            )

            if (isLoading || syncingNow) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFCCFF00),
                    trackColor = Color(0xFF232736)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF151822))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                androidx.compose.material3.Text(
                    text = statusBanner,
                    color = Color(0xFFE5E7EB),
                    fontSize = 12.sp,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(1.6.dp, Color(0xFF111111), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .clickable(enabled = !syncingNow) {
                            tryCaptureYtmSession(webViewRef, webViewRef?.url, showNotReadyMsg = true)
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = if (syncingNow) "SYNCING..." else "SYNC NOW",
                        color = Color(0xFF111111),
                        fontSize = 10.5.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black
                    )
                }
            }

            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme in callbackSchemes) {
                                    onOAuthCallbackUri(uri)
                                    onDismiss()
                                    return true
                                }
                                if (scheme == "intent" || scheme == "vnd.youtube" || scheme == "vnd.youtube.music") {
                                    return true
                                }
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                if (!useCloudOAuth) {
                                    tryCaptureYtmSession(view, url, showNotReadyMsg = false)
                                }
                            }
                        }
                        loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F")
                    }
                }
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF12141C))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                        .background(if (!useCloudOAuth) Color(0xFFCCFF00) else Color(0xFF232736))
                        .clickable {
                            useCloudOAuth = false
                            statusBanner = "Sign in to YouTube Music to sync playlists & likes"
                            webViewRef?.loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F")
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    androidx.compose.material3.Text(
                        "YOUTUBE MUSIC",
                        color = if (!useCloudOAuth) Color(0xFF111111) else Color(0xFFE5E7EB),
                        fontSize = 10.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                        .background(if (useCloudOAuth) Color(0xFF7CD4FF) else Color(0xFF232736))
                        .clickable {
                            useCloudOAuth = true
                            statusBanner = "Optional BOUNZE Cloud Backup sign-in"
                            webViewRef?.loadUrl(authUrl)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    androidx.compose.material3.Text(
                        "CLOUD BACKUP",
                        color = if (useCloudOAuth) Color(0xFF111111) else Color(0xFFE5E7EB),
                        fontSize = 10.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeSavedGoogleAccountBar(
    authUrl: String,
    callbackSchemes: Set<String>,
    onOAuthCallbackUri: (Uri) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    fun deliverNativeToken(accessToken: String) {
        val scheme = callbackSchemes.firstOrNull { it.isNotBlank() } ?: "bounze"
        val enc = Uri.encode(accessToken)
        val callbackUri = Uri.parse(
            "$scheme://auth-callback#access_token=$enc&provider_token=$enc&token_type=bearer&source=native_google_account"
        )
        onOAuthCallbackUri(callbackUri)
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        busy = false
        val act = activity ?: return@rememberLauncherForActivityResult
        when (val parsed = BounzeNativeGoogleAccountPicker.parseYouTubeResolutionResult(act, activityResult.data)) {
            is NativeYouTubeAuthOutcome.Granted -> {
                statusText = null
                deliverNativeToken(parsed.accessToken)
            }
            is NativeYouTubeAuthOutcome.Failed -> {
                statusText = parsed.message
            }
            is NativeYouTubeAuthOutcome.NeedsResolution -> {
                statusText = "Additional Google permission required"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF151822))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .clickable(enabled = !busy) {
                        val act = activity
                        if (act == null) {
                            statusText = "Unable to open device account sheet"
                            return@clickable
                        }
                        busy = true
                        statusText = null
                        scope.launch {
                            when (val outcome = BounzeNativeGoogleAccountPicker.requestYouTubeReadOnlyToken(act)) {
                                is NativeYouTubeAuthOutcome.Granted -> {
                                    busy = false
                                    deliverNativeToken(outcome.accessToken)
                                }
                                is NativeYouTubeAuthOutcome.NeedsResolution -> {
                                    consentLauncher.launch(outcome.intentSenderRequest)
                                }
                                is NativeYouTubeAuthOutcome.Failed -> {
                                    busy = false
                                    statusText = "Add this app SHA-1 in Google Cloud Console, or tap 1-TAP CHROME."
                                }
                            }
                        }
                    }
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = if (busy) "OPENING ACCOUNTS..." else "SAVED GOOGLE ACCOUNT",
                    color = Color(0xFF111114),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF7CD4FF))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .clickable {
                        openAuthInChromeCustomTab(context, authUrl)
                    }
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "1-TAP CHROME",
                    color = Color(0xFF111114),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!statusText.isNullOrBlank()) {
            Text(
                text = statusText.orEmpty(),
                color = Color(0xFFFFD84D),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun openAuthInChromeCustomTab(context: Context, authUrl: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
        val extras = Bundle().apply {
            putBinder("android.support.customtabs.extra.SESSION", null)
        }
        putExtras(extras)
        putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0E1017.toInt())
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}
