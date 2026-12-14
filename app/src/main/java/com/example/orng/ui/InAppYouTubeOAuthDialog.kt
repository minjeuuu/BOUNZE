package com.example.orng.ui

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
    val tokens = LocalOrngTokens.current
    var isLoading by remember { mutableStateOf(true) }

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
                title = "GOOGLE & YOUTUBE MUSIC",
                subtitle = "UNIFIED ACCOUNT & LIBRARY SYNC",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss,
                mascotMood = BounzyMood.WINK_GUIDE
            )

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFCCFF00),
                    trackColor = Color(0xFF232736)
                )
            }

            BounzeSavedGoogleAccountBar(
                authUrl = authUrl,
                callbackSchemes = callbackSchemes,
                onOAuthCallbackUri = onOAuthCallbackUri
            )

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        // Clean mobile Chrome UA (strips "; wv" token so Google OAuth permits in-app sign-in)
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36"
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme in callbackSchemes || uri.toString().contains("access_token=") || uri.toString().contains("code=")) {
                                    if (scheme in callbackSchemes) {
                                        onOAuthCallbackUri(uri)
                                        onDismiss()
                                        return true
                                    }
                                }
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }
                        }
                        loadUrl(authUrl)
                    }
                }
            )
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
                    maxLines = 1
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
                    maxLines = 1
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
