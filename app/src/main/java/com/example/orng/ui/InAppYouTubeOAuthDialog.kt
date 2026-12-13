package com.example.orng.ui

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
