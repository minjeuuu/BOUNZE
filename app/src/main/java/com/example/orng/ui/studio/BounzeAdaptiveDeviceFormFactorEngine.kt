package com.example.orng.ui.studio

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.orng.audio.BounzeAudiophileDspAndDsdSuite

/**
 * Unified Multi-Device Adaptive Form Factor Engine for BOUNZE!.
 *
 * Classifies phones (portrait & landscape), foldables, tablets, Samsung DeX/desktop windows,
 * Android TV (10-foot D-Pad UI), Android Auto, and compact Hi-Res Digital Audio Players (HiBy, FiiO,
 * Shanling, Sony Walkman) so layouts, touch targets, column counts, and typography scale cleanly everywhere.
 */
object BounzeAdaptiveDeviceFormFactorEngine {

    enum class DeviceFormFactor(val label: String) {
        PHONE_PORTRAIT("Phone Portrait"),
        PHONE_LANDSCAPE("Phone Landscape"),
        DAP_COMPACT("Hi-Res DAP"),
        TABLET_PORTRAIT("Tablet Portrait"),
        TABLET_LANDSCAPE("Tablet / Desktop"),
        ANDROID_TV("Android TV"),
    }

    data class AdaptiveLayoutMetrics(
        val formFactor: DeviceFormFactor,
        val isLandscape: Boolean,
        val isTv: Boolean,
        val isCompactDap: Boolean,
        val gridColumns: Int,
        val cardHorizontalPadding: Dp,
        val maxContentWidth: Dp,
        val minTouchTarget: Dp,
        val useSplitTwoPane: Boolean,
    )

    fun detectMetrics(context: Context, widthDp: Int, heightDp: Int): AdaptiveLayoutMetrics {
        val uiModeMgr = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv = uiModeMgr?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val isLandscape = widthDp > heightDp
        val isDapBrand = BounzeAudiophileDspAndDsdSuite.BounzeAudiophileDacProfiles.detectCurrentDeviceProfile() != null
        val isCompactDap = isDapBrand && minOf(widthDp, heightDp) <= 400

        val factor = when {
            isTv -> DeviceFormFactor.ANDROID_TV
            isCompactDap -> DeviceFormFactor.DAP_COMPACT
            widthDp >= 840 && isLandscape -> DeviceFormFactor.TABLET_LANDSCAPE
            widthDp >= 600 && !isLandscape -> DeviceFormFactor.TABLET_PORTRAIT
            isLandscape -> DeviceFormFactor.PHONE_LANDSCAPE
            else -> DeviceFormFactor.PHONE_PORTRAIT
        }

        val cols = when (factor) {
            DeviceFormFactor.ANDROID_TV -> 5
            DeviceFormFactor.TABLET_LANDSCAPE -> 4
            DeviceFormFactor.TABLET_PORTRAIT -> 3
            DeviceFormFactor.PHONE_LANDSCAPE -> 3
            DeviceFormFactor.DAP_COMPACT -> 2
            DeviceFormFactor.PHONE_PORTRAIT -> 2
        }

        return AdaptiveLayoutMetrics(
            formFactor = factor,
            isLandscape = isLandscape,
            isTv = isTv,
            isCompactDap = isCompactDap,
            gridColumns = cols,
            cardHorizontalPadding = if (isTv) 32.dp else if (isCompactDap) 10.dp else 16.dp,
            maxContentWidth = when (factor) {
                DeviceFormFactor.ANDROID_TV -> 1440.dp
                DeviceFormFactor.TABLET_LANDSCAPE -> 1320.dp
                DeviceFormFactor.TABLET_PORTRAIT -> 840.dp
                else -> Dp.Unspecified
            },
            minTouchTarget = if (isTv) 56.dp else 44.dp,
            useSplitTwoPane = factor in setOf(DeviceFormFactor.TABLET_LANDSCAPE, DeviceFormFactor.PHONE_LANDSCAPE, DeviceFormFactor.ANDROID_TV),
        )
    }
}

@Composable
fun rememberBounzeAdaptiveLayoutMetrics(): BounzeAdaptiveDeviceFormFactorEngine.AdaptiveLayoutMetrics {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    return remember(cfg.screenWidthDp, cfg.screenHeightDp) {
        BounzeAdaptiveDeviceFormFactorEngine.detectMetrics(ctx, cfg.screenWidthDp, cfg.screenHeightDp)
    }
}
