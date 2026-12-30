package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.orng.system.BounzeReleaseAssetInfo
import com.example.orng.system.BounzeReleaseAutoUpdaterEngine
import com.example.orng.system.BounzeParsedAnnouncementSection
import com.example.orng.system.BounzeUpdateDownloadState
import com.example.orng.system.BounzeUpdateReleasePayload
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// =============================================================================
// PUBLIC ENTRY POINT
// =============================================================================

@Composable
fun BounzeReleaseUpdateNoticeDialog(
    payload: com.example.orng.system.BounzeUpdateReleasePayload,
    downloadState: com.example.orng.system.BounzeUpdateDownloadState,
    onInstallClick: (com.example.orng.system.BounzeReleaseAssetInfo?) -> Unit,
    onRetryInstallFile: (java.io.File) -> Unit,
    onCancelDownload: () -> Unit,
    onRemindLater: () -> Unit,
    onSkipVersion: () -> Unit,
    onOpenReleaseWeb: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = remember(tokens) { buildUpdateModalPalette(tokens) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val requiresPermissionPrompt by BounzeReleaseAutoUpdaterEngine
        .requiresInstallPermissionPrompt
        .collectAsState()

    var canInstallUnknownApps by remember {
        mutableStateOf(BounzeReleaseAutoUpdaterEngine.canInstallPackages(context))
    }

    // Automatically refresh Android "Install unknown apps" permission when user returns from Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallUnknownApps = BounzeReleaseAutoUpdaterEngine.canInstallPackages(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Active selected APK asset (defaults to engine-recommended APK)
    var selectedAsset by remember(payload.updateFingerprint, payload.selectedApk?.name) {
        mutableStateOf(payload.selectedApk ?: payload.allApkAssets.firstOrNull())
    }

    // Reader view mode: Structured Highlights vs Raw Markdown Notes
    var viewMode by remember(payload.updateFingerprint) {
        mutableStateOf(UpdateReaderTab.HIGHLIGHTS)
    }

    // Active category badge filter
    var selectedCategoryBadge by remember(payload.updateFingerprint) {
        mutableStateOf("ALL")
    }

    // Optional inline search filter for large release notes
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember(payload.updateFingerprint) { mutableStateOf("") }

    // Collapsible sections expansion map (all expanded by default)
    val collapsedSections = remember(payload.updateFingerprint) {
        mutableStateMapOf<String, Boolean>()
    }

    // APK variant selector expansion (expanded by default when > 1 APK variant exists)
    var variantsExpanded by remember(payload.updateFingerprint) {
        mutableStateOf(payload.allApkAssets.size > 1)
    }

    // Copy confirmation feedback state
    var copiedFeedbackLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedFeedbackLabel) {
        if (copiedFeedbackLabel != null) {
            kotlinx.coroutines.delay(1800L)
            copiedFeedbackLabel = null
        }
    }

    // Smooth modal entrance scale + alpha
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val entranceScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.95f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "update_modal_scale"
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "update_modal_alpha"
    )

    val isTransferActive = downloadState is BounzeUpdateDownloadState.Connecting ||
        downloadState is BounzeUpdateDownloadState.Downloading ||
        downloadState is BounzeUpdateDownloadState.Verifying

    val remoteBuildNumber = remember(payload.updateFingerprint) {
        BounzeReleaseAutoUpdaterEngine.extractBuildNumberFromPayload(payload)
    }

    val deviceProfileLabel = remember(context) {
        resolveCompactDeviceProfileLabel(context)
    }

    val availableCategories = remember(payload.sections) {
        val unique = payload.sections.map { it.badge }.distinct()
        if (unique.size >= 2) listOf("ALL") + unique else emptyList()
    }

    val totalBulletCount = remember(payload.sections) {
        payload.sections.sumOf { it.bullets.size }
    }

    val filteredSections = remember(payload.sections, selectedCategoryBadge, searchQuery) {
        filterAnnouncementSections(
            sections = payload.sections,
            selectedBadge = selectedCategoryBadge,
            query = searchQuery
        )
    }

    val scrollState = rememberScrollState()

    BounzeFullBleedDialog(
        onDismissRequest = {
            if (!isTransferActive) {
                onDismiss()
            }
        },
        lightStatusBarIcons = !palette.isDark,
        compactCardMaxWidth = 640.dp,
        dismissOnClickOutside = !isTransferActive
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !isTransferActive,
                    onClick = onDismiss
                )
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val outerHorizontalPad = if (isWideScreen) 24.dp else 12.dp
            val outerVerticalPad = if (isWideScreen) 22.dp else 10.dp
            val cardShape = RoundedCornerShape(palette.outerCornerRadius)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = outerHorizontalPad, vertical = outerVerticalPad),
                contentAlignment = Alignment.Center
            ) {
                // Crisp editorial drop shadow slab (for neo-brutal or elevated depth)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .heightIn(max = 880.dp)
                        .scale(entranceScale)
                        .alpha(entranceAlpha)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // swallow clicks inside sheet
                        )
                ) {
                    if (palette.shadowOffset > 0.dp) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = palette.shadowOffset, y = palette.shadowOffset)
                                .clip(cardShape)
                                .background(palette.shadowColor)
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = cardShape,
                        color = palette.sheetBg,
                        border = BorderStroke(palette.borderWidth, palette.borderStrong),
                        tonalElevation = 0.dp,
                        shadowElevation = if (palette.shadowOffset > 0.dp) 0.dp else 18.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // 1. Scrollable editorial content (Hero Crest + Reader + Variant Deck + Telemetry)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(scrollState)
                            ) {
                                UpdateCapsuleCrestHero(
                                    payload = payload,
                                    downloadState = downloadState,
                                    selectedAsset = selectedAsset,
                                    remoteBuildNumber = remoteBuildNumber,
                                    deviceProfileLabel = deviceProfileLabel,
                                    palette = palette,
                                    tokens = tokens,
                                    canClose = !isTransferActive,
                                    onCloseClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDismiss()
                                    }
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // 2. Live Download Progress / Verification / Ready / Error Telemetry Stage
                                    LiveDownloadTelemetryStage(
                                        payload = payload,
                                        selectedAsset = selectedAsset,
                                        downloadState = downloadState,
                                        canInstallUnknownApps = canInstallUnknownApps,
                                        requiresPermissionPrompt = requiresPermissionPrompt,
                                        copiedFeedbackLabel = copiedFeedbackLabel,
                                        palette = palette,
                                        tokens = tokens,
                                        onCopySha256 = { sha ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            clipboard.setText(AnnotatedString(sha))
                                            copiedFeedbackLabel = "SHA-256 copied"
                                        },
                                        onOpenUnknownSources = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            BounzeReleaseAutoUpdaterEngine.openUnknownSourcesSettings(context)
                                        },
                                        onRetryInstall = { apkFile ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            canInstallUnknownApps = BounzeReleaseAutoUpdaterEngine.canInstallPackages(context)
                                            onRetryInstallFile(apkFile)
                                        },
                                        onCancelDownload = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCancelDownload()
                                        },
                                        onRetryDownload = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onInstallClick(selectedAsset)
                                        }
                                    )

                                    // 3. Interactive APK Variant Selector (Phone/Tablet vs Android TV / ABI splits)
                                    if (payload.allApkAssets.isNotEmpty()) {
                                        ApkVariantSelectorDeck(
                                            payload = payload,
                                            selectedAsset = selectedAsset,
                                            expanded = variantsExpanded,
                                            selectionLocked = isTransferActive,
                                            palette = palette,
                                            tokens = tokens,
                                            onToggleExpanded = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                variantsExpanded = !variantsExpanded
                                            },
                                            onSelectAsset = { asset ->
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedAsset = asset
                                                BounzeReleaseAutoUpdaterEngine.selectAssetVariant(asset)
                                            }
                                        )
                                    }

                                    // 4. Complete Editorial Announcement View (Structured Highlights + Raw Markdown)
                                    EditorialAnnouncementReader(
                                        payload = payload,
                                        viewMode = viewMode,
                                        availableCategories = availableCategories,
                                        selectedCategoryBadge = selectedCategoryBadge,
                                        filteredSections = filteredSections,
                                        totalBulletCount = totalBulletCount,
                                        showSearchBar = showSearchBar,
                                        searchQuery = searchQuery,
                                        collapsedSections = collapsedSections,
                                        copiedFeedbackLabel = copiedFeedbackLabel,
                                        palette = palette,
                                        tokens = tokens,
                                        onSelectViewMode = { mode ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewMode = mode
                                        },
                                        onSelectCategory = { badge ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedCategoryBadge = badge
                                        },
                                        onToggleSearchBar = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showSearchBar = !showSearchBar
                                            if (!showSearchBar) searchQuery = ""
                                        },
                                        onSearchQueryChange = { searchQuery = it },
                                        onToggleSectionCollapse = { headingKey ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val currentlyCollapsed = collapsedSections[headingKey] == true
                                            collapsedSections[headingKey] = !currentlyCollapsed
                                        },
                                        onCopyRawNotes = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            clipboard.setText(AnnotatedString(payload.rawBodyMarkdown))
                                            copiedFeedbackLabel = "Release notes copied"
                                        }
                                    )

                                    // 5. Release Verification & Metadata Footer Strip
                                    ReleaseVerificationMetadataCard(
                                        payload = payload,
                                        selectedAsset = selectedAsset,
                                        deviceProfileLabel = deviceProfileLabel,
                                        canInstallUnknownApps = canInstallUnknownApps,
                                        palette = palette,
                                        tokens = tokens,
                                        onOpenPermissionSettings = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            BounzeReleaseAutoUpdaterEngine.openUnknownSourcesSettings(context)
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }

                            // 6. Pinned Bottom Action Dock (1-Tap Primary CTA + Later / Skip / GitHub)
                            UpdateModalBottomActionDock(
                                payload = payload,
                                selectedAsset = selectedAsset,
                                downloadState = downloadState,
                                canInstallUnknownApps = canInstallUnknownApps,
                                palette = palette,
                                tokens = tokens,
                                onPrimaryClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    when (downloadState) {
                                        is BounzeUpdateDownloadState.ReadyToInstall -> {
                                            canInstallUnknownApps = BounzeReleaseAutoUpdaterEngine.canInstallPackages(context)
                                            onRetryInstallFile(downloadState.apkFile)
                                        }
                                        is BounzeUpdateDownloadState.Idle,
                                        is BounzeUpdateDownloadState.Error -> {
                                            onInstallClick(selectedAsset)
                                        }
                                        is BounzeUpdateDownloadState.Connecting,
                                        is BounzeUpdateDownloadState.Downloading,
                                        is BounzeUpdateDownloadState.Verifying -> {
                                            // Keep active transfer undisturbed; dedicated Cancel button handles abort
                                        }
                                    }
                                },
                                onCancelDownload = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCancelDownload()
                                },
                                onRemindLater = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRemindLater()
                                },
                                onSkipVersion = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSkipVersion()
                                },
                                onOpenReleaseWeb = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenReleaseWeb()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// PRIVATE THEME & CONTRAST ENGINE (GUARANTEED WCAG LEGIBILITY)
// =============================================================================

private enum class UpdateReaderTab {
    HIGHLIGHTS,
    RAW_NOTES
}

private data class UpdateModalPalette(
    val isDark: Boolean,
    val scrim: Color,
    val sheetBg: Color,
    val cardBg: Color,
    val cardBgElevated: Color,
    val heroBgTop: Color,
    val heroBgBottom: Color,
    val heroInk: Color,
    val heroInkMuted: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val danger: Color,
    val onDanger: Color,
    val borderStrong: Color,
    val borderSubtle: Color,
    val shadowColor: Color,
    val shadowOffset: Dp,
    val borderWidth: Dp,
    val outerCornerRadius: Dp,
    val cardCornerRadius: Dp
)

private data class BadgeVisualStyle(
    val container: Color,
    val content: Color,
    val border: Color,
    val glyphKind: String
)

private fun ensureReadableInk(background: Color, preferredLight: Color, preferredDark: Color): Color {
    return if (background.luminance() > 0.44f) preferredDark else preferredLight
}

private fun buildUpdateModalPalette(tokens: OrngThemeTokens): UpdateModalPalette {
    val p = tokens.palette
    val isDark = p.isDark

    val sheetBg = p.bg
    val cardBg = p.surface
    val cardBgElevated = p.surface2

    val ink = ensureReadableInk(
        background = sheetBg,
        preferredLight = Color(0xFFF6F7FB),
        preferredDark = Color(0xFF101218)
    ).let { safeInk ->
        // Preserve theme ink if it already has strong contrast with sheetBg
        val contrastDiff = kotlin.math.abs(p.ink.luminance() - sheetBg.luminance())
        if (contrastDiff >= 0.38f) p.ink else safeInk
    }

    val inkMuted = lerp(ink, sheetBg, if (isDark) 0.36f else 0.42f)

    // Hero crest backdrop harmonizes with active theme while keeping crisp contrast
    val heroBgTop = if (isDark) {
        lerp(p.surface2, p.accent, 0.16f)
    } else {
        lerp(p.surface, p.accent, 0.14f)
    }
    val heroBgBottom = if (isDark) {
        lerp(p.surface, p.accent2, 0.10f)
    } else {
        lerp(p.bg, p.accent2, 0.10f)
    }

    val heroInk = ensureReadableInk(
        background = lerp(heroBgTop, heroBgBottom, 0.5f),
        preferredLight = Color(0xFFF8F9FD),
        preferredDark = Color(0xFF0E1016)
    )
    val heroInkMuted = lerp(heroInk, heroBgBottom, if (isDark) 0.34f else 0.38f)

    val accent = p.accent
    val accent2 = p.accent2
    val onAccent = ensureReadableInk(
        background = accent,
        preferredLight = Color(0xFFFFFFFF),
        preferredDark = Color(0xFF0D0F14)
    )

    val success = if (isDark) Color(0xFF3FE08D) else Color(0xFF15804B)
    val onSuccess = ensureReadableInk(success, Color(0xFFFFFFFF), Color(0xFF071B10))

    val warning = if (isDark) Color(0xFFFFC857) else Color(0xFFB45309)
    val onWarning = ensureReadableInk(warning, Color(0xFFFFFFFF), Color(0xFF1E1302))

    val danger = if (isDark) Color(0xFFFF6B7B) else Color(0xFFC81E3A)
    val onDanger = ensureReadableInk(danger, Color(0xFFFFFFFF), Color(0xFF21040A))

    val borderStrong = if (tokens.borderWidth >= 2.dp) {
        if (isDark) ink.copy(alpha = 0.28f) else ink.copy(alpha = 0.86f)
    } else {
        if (isDark) ink.copy(alpha = 0.18f) else ink.copy(alpha = 0.16f)
    }
    val borderSubtle = if (isDark) ink.copy(alpha = 0.13f) else ink.copy(alpha = 0.12f)

    val outerRadius = tokens.cardRadius.coerceIn(14.dp, 26.dp)
    val cardRadius = (outerRadius - 4.dp).coerceAtLeast(10.dp)
    val borderWidth = tokens.borderWidth.coerceIn(1.dp, 2.5.dp)
    val shadowOffset = if (tokens.shadowOffset > 0.dp) tokens.shadowOffset.coerceAtMost(5.dp) else 0.dp

    return UpdateModalPalette(
        isDark = isDark,
        scrim = Color(0xFF05060A).copy(alpha = if (isDark) 0.78f else 0.62f),
        sheetBg = sheetBg,
        cardBg = cardBg,
        cardBgElevated = cardBgElevated,
        heroBgTop = heroBgTop,
        heroBgBottom = heroBgBottom,
        heroInk = heroInk,
        heroInkMuted = heroInkMuted,
        ink = ink,
        inkMuted = inkMuted,
        accent = accent,
        accent2 = accent2,
        onAccent = onAccent,
        success = success,
        onSuccess = onSuccess,
        warning = warning,
        onWarning = onWarning,
        danger = danger,
        onDanger = onDanger,
        borderStrong = borderStrong,
        borderSubtle = borderSubtle,
        shadowColor = tokens.shadowColor,
        shadowOffset = shadowOffset,
        borderWidth = borderWidth,
        outerCornerRadius = outerRadius,
        cardCornerRadius = cardRadius
    )
}

private fun resolveCategoryBadgeStyle(badge: String, palette: UpdateModalPalette): BadgeVisualStyle {
    val key = badge.uppercase(Locale.US)
    val seed = when (key) {
        "NEW" -> if (palette.isDark) Color(0xFF5CF28B) else Color(0xFF15803D)
        "FIXED" -> if (palette.isDark) Color(0xFFFF7A8A) else Color(0xFFBE123C)
        "AUDIO" -> if (palette.isDark) Color(0xFF5BE3FF) else Color(0xFF0369A1)
        "UI" -> if (palette.isDark) Color(0xFFC59BFF) else Color(0xFF6D28D9)
        "CLOUD" -> if (palette.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        "TV" -> if (palette.isDark) Color(0xFFFFB86C) else Color(0xFFC2410C)
        "PERF" -> if (palette.isDark) Color(0xFFFDE047) else Color(0xFFA16207)
        "SECURITY" -> if (palette.isDark) Color(0xFF34D399) else Color(0xFF047857)
        "IMPROVED" -> if (palette.isDark) Color(0xFFFF9BD2) else Color(0xFFBE185D)
        else -> palette.accent
    }
    val container = if (palette.isDark) {
        seed.copy(alpha = 0.20f)
    } else {
        seed.copy(alpha = 0.13f)
    }
    val content = if (palette.isDark) {
        lerp(seed, Color.White, 0.22f)
    } else {
        lerp(seed, Color(0xFF0E1016), 0.16f)
    }
    return BadgeVisualStyle(
        container = container,
        content = content,
        border = seed.copy(alpha = if (palette.isDark) 0.45f else 0.35f),
        glyphKind = key
    )
}

// =============================================================================
// 1. TOP ANIMATED HERO HEADER — BESPOKE CANVAS UPDATE CAPSULE CREST
// =============================================================================

@Composable
private fun UpdateCapsuleCrestHero(
    payload: BounzeUpdateReleasePayload,
    downloadState: BounzeUpdateDownloadState,
    selectedAsset: BounzeReleaseAssetInfo?,
    remoteBuildNumber: Long?,
    deviceProfileLabel: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    canClose: Boolean,
    onCloseClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "crest_hero_anim")
    val shimmerSweep by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_orbit"
    )

    val statusTint = when (downloadState) {
        is BounzeUpdateDownloadState.ReadyToInstall -> palette.success
        is BounzeUpdateDownloadState.Error -> palette.danger
        is BounzeUpdateDownloadState.Verifying -> palette.warning
        is BounzeUpdateDownloadState.Downloading,
        is BounzeUpdateDownloadState.Connecting -> palette.accent2
        is BounzeUpdateDownloadState.Idle -> palette.accent
    }

    val channelPillText = when {
        downloadState is BounzeUpdateDownloadState.ReadyToInstall -> "VERIFIED APK READY"
        downloadState is BounzeUpdateDownloadState.Downloading -> "STREAMING PACKAGE"
        downloadState is BounzeUpdateDownloadState.Verifying -> "VERIFYING DIGEST"
        payload.isNewerVersion -> "NEW RELEASE AVAILABLE"
        payload.isNewerAssetBuild -> "FRESH BUILD PUBLISHED"
        else -> "LATEST RELEASE"
    }

    val releaseDateRelative = remember(payload.assetUpdatedAtIso, payload.publishedAtIso) {
        val iso = payload.assetUpdatedAtIso.ifBlank { payload.publishedAtIso }
        BounzeReleaseAutoUpdaterEngine.formatRelativeReleaseDate(iso)
    }
    val releaseDateShort = remember(payload.publishedAtIso, payload.assetUpdatedAtIso) {
        val iso = payload.publishedAtIso.ifBlank { payload.assetUpdatedAtIso }
        BounzeReleaseAutoUpdaterEngine.formatReleaseDateShort(iso)
    }

    val selectedSizeText = remember(selectedAsset?.sizeBytes) {
        selectedAsset?.sizeBytes?.takeIf { it > 0L }?.let {
            BounzeReleaseAutoUpdaterEngine.formatBytes(it)
        } ?: "APK"
    }

    val totalDownloads = remember(payload.allApkAssets) {
        payload.allApkAssets.sumOf { it.downloadCount }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.heroBgTop, palette.heroBgBottom)
                )
            )
    ) {
        // Bespoke multi-layer Canvas backdrop: micro-grid, orbital arcs, shimmer sheen & BOUNZY sparkle arc
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            drawHeroEditorialGridBackdrop(
                inkColor = palette.heroInk,
                accentColor = statusTint,
                accent2Color = palette.accent2,
                isDark = palette.isDark,
                shimmerProgress = shimmerSweep,
                phase = pulsePhase
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Release Channel Pill + Release Date + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Animated pulsing status badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusTint.copy(alpha = if (palette.isDark) 0.22f else 0.16f))
                            .border(
                                width = 1.dp,
                                color = statusTint.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pulseScale = 0.85f + 0.22f * sin(pulsePhase * 2f)
                        Canvas(modifier = Modifier.size(8.dp)) {
                            drawCircle(
                                color = statusTint.copy(alpha = 0.35f),
                                radius = (size.minDimension * 0.5f) * pulseScale
                            )
                            drawCircle(
                                color = statusTint,
                                radius = size.minDimension * 0.32f
                            )
                        }
                        Text(
                            text = channelPillText,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            color = palette.heroInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }

                    // APK Size quick pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBg.copy(alpha = if (palette.isDark) 0.72f else 0.85f))
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = selectedSizeText,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Close Button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg.copy(alpha = if (palette.isDark) 0.78f else 0.90f))
                        .border(1.dp, palette.borderSubtle, CircleShape)
                        .alpha(if (canClose) 1f else 0.4f)
                        .clickable(enabled = canClose, onClick = onCloseClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close update dialog",
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Center Hero Identity: Animated BOUNZY Capsule Crest Emblem + Release Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BounzyUpdateCapsuleCrestEmblem(
                    statusTint = statusTint,
                    palette = palette,
                    downloadState = downloadState,
                    phase = pulsePhase,
                    shimmer = shimmerSweep,
                    modifier = Modifier.size(72.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = payload.releaseTitle,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        color = palette.heroInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = releaseDateShort,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.heroInkMuted
                        )
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(palette.heroInkMuted.copy(alpha = 0.65f))
                        )
                        Text(
                            text = releaseDateRelative,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = palette.heroInkMuted
                        )
                    }
                }
            }

            // Version Transition Pill: v1.3.0 (b417) -> v1.3.0 (b418)
            VersionTransitionCapsuleStrip(
                installedVersion = payload.installedVersionName,
                installedBuild = payload.installedVersionCode,
                targetVersion = payload.versionName,
                targetBuild = remoteBuildNumber,
                isAssetRebuild = !payload.isNewerVersion && payload.isNewerAssetBuild,
                phase = pulsePhase,
                palette = palette,
                tokens = tokens
            )

            // Quick Telemetry Summary Strip (3 crisp chips)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroTelemetryStatChip(
                    label = "PACKAGE",
                    value = selectedSizeText,
                    palette = palette,
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                HeroTelemetryStatChip(
                    label = "TARGET",
                    value = deviceProfileLabel,
                    palette = palette,
                    tokens = tokens,
                    modifier = Modifier.weight(1.2f)
                )
                HeroTelemetryStatChip(
                    label = if (totalDownloads > 0) "DOWNLOADS" else "CHANNEL",
                    value = if (totalDownloads > 0) formatCompactCount(totalDownloads) else "GITHUB",
                    palette = palette,
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Crisp bottom border separating hero crest from body
        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 1.dp,
            color = palette.borderSubtle
        )
    }
}

private fun DrawScope.drawHeroEditorialGridBackdrop(
    inkColor: Color,
    accentColor: Color,
    accent2Color: Color,
    isDark: Boolean,
    shimmerProgress: Float,
    phase: Float
) {
    val w = size.width
    val h = size.height

    // Subtle architectural dot matrix
    val gridStep = 18.dp.toPx()
    val dotAlpha = if (isDark) 0.08f else 0.09f
    val dotRadius = 1.15.dp.toPx()
    var x = gridStep * 0.5f
    while (x < w) {
        var y = gridStep * 0.5f
        while (y < h) {
            drawCircle(
                color = inkColor.copy(alpha = dotAlpha),
                radius = dotRadius,
                center = Offset(x, y)
            )
            y += gridStep
        }
        x += gridStep
    }

    // Celebratory orbital sparkle arc on top-right corner
    val arcCenter = Offset(w * 0.90f, h * 0.16f)
    val outerRadius = min(w, h) * 0.56f
    drawCircle(
        color = accentColor.copy(alpha = if (isDark) 0.14f else 0.11f),
        radius = outerRadius,
        center = arcCenter,
        style = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), phase * 18f)
        )
    )
    drawCircle(
        color = accent2Color.copy(alpha = if (isDark) 0.12f else 0.09f),
        radius = outerRadius * 0.68f,
        center = arcCenter,
        style = Stroke(width = 1.dp.toPx())
    )

    // Animated diagonal sheen sweeping across the crest
    val sheenWidth = w * 0.28f
    val sheenStartX = (shimmerProgress * (w + sheenWidth)) - sheenWidth
    val sheenBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = if (isDark) 0.07f else 0.18f),
            Color.Transparent
        ),
        start = Offset(sheenStartX, 0f),
        end = Offset(sheenStartX + sheenWidth, h)
    )
    drawRect(brush = sheenBrush, size = size)

    // Floating celebratory 4-point sparkles along upper arc
    val sparkleOffsets = listOf(
        Triple(0.76f, 0.22f, 5.5f),
        Triple(0.88f, 0.38f, 4.2f),
        Triple(0.66f, 0.14f, 3.6f)
    )
    sparkleOffsets.forEachIndexed { idx, (fx, fy, baseDp) ->
        val twinkle = 0.62f + 0.38f * sin(phase * 2.2f + idx * 1.9f)
        val center = Offset(w * fx, h * fy)
        val r = baseDp.dp.toPx() * twinkle
        drawFourPointSparkle(
            center = center,
            radius = r,
            color = if (idx % 2 == 0) accentColor.copy(alpha = 0.55f * twinkle) else accent2Color.copy(alpha = 0.55f * twinkle)
        )
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.26f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun BounzyUpdateCapsuleCrestEmblem(
    statusTint: Color,
    palette: UpdateModalPalette,
    downloadState: BounzeUpdateDownloadState,
    phase: Float,
    shimmer: Float,
    modifier: Modifier = Modifier
) {
    val emblemCoreFill = palette.accent
    val emblemFaceInk = palette.onAccent
    val rimColor = palette.heroInk

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val baseR = size.minDimension * 0.38f
        val bobY = sin(phase * 2f) * 2.dp.toPx()

        // Outer ambient halo ring
        val haloScale = 1.0f + 0.06f * sin(phase * 2.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    statusTint.copy(alpha = 0.34f),
                    statusTint.copy(alpha = 0.0f)
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.54f * haloScale
            ),
            radius = size.minDimension * 0.54f * haloScale,
            center = Offset(cx, cy)
        )

        // Orbiting dashed telemetry ring
        rotate(degrees = (phase * 180f / PI.toFloat()) * 0.45f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = statusTint.copy(alpha = 0.72f),
                radius = baseR * 1.24f,
                center = Offset(cx, cy),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    cap = StrokeCap.Round
                )
            )
        }

        // Progress arc around emblem during live download
        if (downloadState is BounzeUpdateDownloadState.Downloading) {
            val arcR = baseR * 1.24f
            drawArc(
                color = statusTint,
                startAngle = -90f,
                sweepAngle = 360f * downloadState.progressFraction.coerceIn(0.03f, 1f),
                useCenter = false,
                topLeft = Offset(cx - arcR, cy - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // BOUNZY Capsule Mascot Body
        val bodyCenter = Offset(cx, cy + bobY)
        // Offset shadow
        drawCircle(
            color = palette.shadowColor.copy(alpha = 0.40f),
            radius = baseR,
            center = Offset(bodyCenter.x + 2.dp.toPx(), bodyCenter.y + 3.dp.toPx())
        )
        // Main vibrant capsule gradient
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    lerp(emblemCoreFill, Color.White, 0.16f),
                    emblemCoreFill,
                    lerp(emblemCoreFill, palette.accent2, 0.28f)
                ),
                start = Offset(bodyCenter.x - baseR, bodyCenter.y - baseR),
                end = Offset(bodyCenter.x + baseR, bodyCenter.y + baseR)
            ),
            radius = baseR,
            center = bodyCenter
        )
        // Crisp ink outline
        drawCircle(
            color = rimColor.copy(alpha = if (palette.isDark) 0.55f else 0.85f),
            radius = baseR,
            center = bodyCenter,
            style = Stroke(width = 2.dp.toPx())
        )

        // Subtle gloss arc top-left
        drawArc(
            color = Color.White.copy(alpha = 0.36f),
            startAngle = 205f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = Offset(bodyCenter.x - baseR * 0.78f, bodyCenter.y - baseR * 0.78f),
            size = Size(baseR * 1.56f, baseR * 1.56f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Expressive BOUNZY Mascot Face (adapts cleanly to update state)
        val eyeY = bodyCenter.y - baseR * 0.12f
        val eyeOffsetX = baseR * 0.30f
        when (downloadState) {
            is BounzeUpdateDownloadState.ReadyToInstall -> {
                // Celebratory checkmark emblem inside crest
                val checkPath = Path().apply {
                    moveTo(bodyCenter.x - baseR * 0.36f, bodyCenter.y + baseR * 0.02f)
                    lineTo(bodyCenter.x - baseR * 0.08f, bodyCenter.y + baseR * 0.28f)
                    lineTo(bodyCenter.x + baseR * 0.38f, bodyCenter.y - baseR * 0.26f)
                }
                drawPath(
                    path = checkPath,
                    color = emblemFaceInk,
                    style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            is BounzeUpdateDownloadState.Error -> {
                // Exclamation indicator
                drawLine(
                    color = emblemFaceInk,
                    start = Offset(bodyCenter.x, bodyCenter.y - baseR * 0.34f),
                    end = Offset(bodyCenter.x, bodyCenter.y + baseR * 0.10f),
                    strokeWidth = 3.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = emblemFaceInk,
                    radius = 2.2.dp.toPx(),
                    center = Offset(bodyCenter.x, bodyCenter.y + baseR * 0.32f)
                )
            }
            else -> {
                // Cheerful BOUNZY face: left solid pill eye + right celebratory wink arc + bright smile
                drawOval(
                    color = emblemFaceInk,
                    topLeft = Offset(bodyCenter.x - eyeOffsetX - 2.6.dp.toPx(), eyeY - 4.2.dp.toPx()),
                    size = Size(5.2.dp.toPx(), 8.4.dp.toPx())
                )
                // Wink arc on right eye
                val winkPath = Path().apply {
                    moveTo(bodyCenter.x + eyeOffsetX - 4.2.dp.toPx(), eyeY + 0.5.dp.toPx())
                    quadraticTo(
                        bodyCenter.x + eyeOffsetX,
                        eyeY - 4.8.dp.toPx(),
                        bodyCenter.x + eyeOffsetX + 4.4.dp.toPx(),
                        eyeY + 0.5.dp.toPx()
                    )
                }
                drawPath(
                    path = winkPath,
                    color = emblemFaceInk,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
                // Upbeat smile
                val smilePath = Path().apply {
                    moveTo(bodyCenter.x - baseR * 0.28f, bodyCenter.y + baseR * 0.20f)
                    quadraticTo(
                        bodyCenter.x,
                        bodyCenter.y + baseR * 0.48f,
                        bodyCenter.x + baseR * 0.28f,
                        bodyCenter.y + baseR * 0.20f
                    )
                }
                drawPath(
                    path = smilePath,
                    color = emblemFaceInk,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Orbiting celebratory star sparkle
        val starAngle = phase + (shimmer * 0.5f)
        val starDist = baseR * 1.24f
        val starPos = Offset(
            x = cx + cos(starAngle) * starDist,
            y = cy + sin(starAngle) * starDist
        )
        drawFourPointSparkle(
            center = starPos,
            radius = 5.5.dp.toPx(),
            color = statusTint
        )
    }
}

@Composable
private fun VersionTransitionCapsuleStrip(
    installedVersion: String,
    installedBuild: Long,
    targetVersion: String,
    targetBuild: Long?,
    isAssetRebuild: Boolean,
    phase: Float,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    val fromLabel = if (installedBuild > 0L) {
        "v$installedVersion (b$installedBuild)"
    } else {
        "v$installedVersion"
    }

    val toLabel = when {
        targetBuild != null -> "v$targetVersion (b$targetBuild)"
        isAssetRebuild -> "v$targetVersion (Fresh APK)"
        else -> "v$targetVersion"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardBg.copy(alpha = if (palette.isDark) 0.88f else 0.96f))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Installed version pill
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "INSTALLED",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = palette.inkMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = fromLabel,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Animated flowing chevrons Canvas
        Canvas(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(34.dp)
                .height(18.dp)
        ) {
            val midY = size.height * 0.5f
            val chevSize = 4.5.dp.toPx()
            val spacing = 9.dp.toPx()
            val startX = (size.width - spacing * 2f) * 0.5f
            for (i in 0..2) {
                val wave = 0.35f + 0.65f * ((sin(phase * 3.2f - i * 1.1f) + 1f) * 0.5f)
                val cx = startX + i * spacing
                val path = Path().apply {
                    moveTo(cx - chevSize * 0.55f, midY - chevSize)
                    lineTo(cx + chevSize * 0.55f, midY)
                    lineTo(cx - chevSize * 0.55f, midY + chevSize)
                }
                drawPath(
                    path = path,
                    color = palette.accent.copy(alpha = wave),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Target new version pill
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = if (isAssetRebuild) "REBUILT APK" else "NEW BUILD",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = palette.accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.16f))
                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = toLabel,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun HeroTelemetryStatChip(
    label: String,
    value: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(palette.cardBg.copy(alpha = if (palette.isDark) 0.72f else 0.86f))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            letterSpacing = 0.7.sp,
            color = palette.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

// =============================================================================
// 2. LIVE DOWNLOAD PROGRESS TELEMETRY STAGE (BESPOKE CANVAS VISUALIZERS)
// =============================================================================

@Composable
private fun LiveDownloadTelemetryStage(
    payload: BounzeUpdateReleasePayload,
    selectedAsset: BounzeReleaseAssetInfo?,
    downloadState: BounzeUpdateDownloadState,
    canInstallUnknownApps: Boolean,
    requiresPermissionPrompt: Boolean,
    copiedFeedbackLabel: String?,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onCopySha256: (String) -> Unit,
    onOpenUnknownSources: () -> Unit,
    onRetryInstall: (File) -> Unit,
    onCancelDownload: () -> Unit,
    onRetryDownload: () -> Unit
) {
    AnimatedContent(
        targetState = downloadState,
        transitionSpec = {
            fadeIn(tween(200)) togetherWith fadeOut(tween(160))
        },
        label = "download_telemetry_stage"
    ) { state ->
        when (state) {
            is BounzeUpdateDownloadState.Idle -> {
                PreFlightReadyStrip(
                    selectedAsset = selectedAsset,
                    hasSha256Sidecar = !payload.sha256AssetUrl.isNullOrBlank(),
                    palette = palette,
                    tokens = tokens
                )
            }

            is BounzeUpdateDownloadState.Connecting -> {
                ConnectingStageCard(
                    assetName = selectedAsset?.name ?: "BOUNZE-release.apk",
                    palette = palette,
                    tokens = tokens,
                    onCancel = onCancelDownload
                )
            }

            is BounzeUpdateDownloadState.Downloading -> {
                ActiveDownloadingTelemetryCard(
                    assetName = selectedAsset?.name ?: "BOUNZE-release.apk",
                    state = state,
                    palette = palette,
                    tokens = tokens,
                    onCancel = onCancelDownload
                )
            }

            is BounzeUpdateDownloadState.Verifying -> {
                VerifyingIntegrityStageCard(
                    sha256Preview = state.sha256Hex,
                    hasSidecar = !payload.sha256AssetUrl.isNullOrBlank(),
                    palette = palette,
                    tokens = tokens
                )
            }

            is BounzeUpdateDownloadState.ReadyToInstall -> {
                Sha256VerifiedSealCard(
                    apkFile = state.apkFile,
                    sha256Hex = state.sha256Hex,
                    canInstallUnknownApps = canInstallUnknownApps,
                    requiresPermissionPrompt = requiresPermissionPrompt,
                    copiedFeedbackLabel = copiedFeedbackLabel,
                    palette = palette,
                    tokens = tokens,
                    onCopySha256 = { onCopySha256(state.sha256Hex) },
                    onOpenUnknownSources = onOpenUnknownSources,
                    onRetryInstall = { onRetryInstall(state.apkFile) }
                )
            }

            is BounzeUpdateDownloadState.Error -> {
                DownloadErrorRecoveryCard(
                    errorMessage = state.message,
                    palette = palette,
                    tokens = tokens,
                    onRetry = onRetryDownload
                )
            }
        }
    }
}

@Composable
private fun PreFlightReadyStrip(
    selectedAsset: BounzeReleaseAssetInfo?,
    hasSha256Sidecar: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Custom Canvas verified package glyph
        Canvas(modifier = Modifier.size(30.dp)) {
            val r = size.minDimension * 0.46f
            drawCircle(
                color = palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                radius = r
            )
            drawCircle(
                color = palette.accent.copy(alpha = 0.5f),
                radius = r,
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Downward package install arrow
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            drawLine(
                color = palette.ink,
                start = Offset(cx, cy - 5.5.dp.toPx()),
                end = Offset(cx, cy + 3.5.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val arrow = Path().apply {
                moveTo(cx - 4.dp.toPx(), cy + 0.5.dp.toPx())
                lineTo(cx, cy + 4.8.dp.toPx())
                lineTo(cx + 4.dp.toPx(), cy + 0.5.dp.toPx())
            }
            drawPath(
                path = arrow,
                color = palette.ink,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawLine(
                color = palette.accent,
                start = Offset(cx - 5.dp.toPx(), cy + 7.dp.toPx()),
                end = Offset(cx + 5.dp.toPx(), cy + 7.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = selectedAsset?.name ?: "BOUNZE-release.apk",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = if (hasSha256Sidecar) {
                    "Direct GitHub stream · SHA-256 + APK manifest check"
                } else {
                    "Direct GitHub stream · Live SHA-256 & ZIP integrity check"
                },
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        if (selectedAsset != null && selectedAsset.sizeBytes > 0L) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardBgElevated)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = BounzeReleaseAutoUpdaterEngine.formatBytes(selectedAsset.sizeBytes),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = palette.ink
                )
            }
        }
    }
}

@Composable
private fun ConnectingStageCard(
    assetName: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onCancel: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "connecting_radar")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "connecting_sweep"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.5.dp, palette.accent2.copy(alpha = 0.55f), RoundedCornerShape(palette.cardCornerRadius))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CONNECTING TO GITHUB CDN...",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = palette.ink
                )
                Text(
                    text = assetName,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            SmallCancelPill(
                palette = palette,
                tokens = tokens,
                onClick = onCancel
            )
        }

        // Animated radar sweep bar Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.cardBgElevated)
        ) {
            val barW = size.width * 0.34f
            val xStart = (sweep * (size.width + barW)) - barW
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent2,
                        palette.accent,
                        Color.Transparent
                    ),
                    startX = xStart,
                    endX = xStart + barW
                ),
                topLeft = Offset(xStart, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
            )
        }
    }
}

@Composable
private fun ActiveDownloadingTelemetryCard(
    assetName: String,
    state: BounzeUpdateDownloadState.Downloading,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onCancel: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "dl_progress_smooth"
    )
    val percentInt = (animatedProgress * 100f).toInt().coerceIn(0, 100)
    val downloadedLabel = BounzeReleaseAutoUpdaterEngine.formatBytes(state.downloadedBytes)
    val totalLabel = if (state.totalBytes > 0L) {
        BounzeReleaseAutoUpdaterEngine.formatBytes(state.totalBytes)
    } else {
        "..."
    }
    val speedLabel = BounzeReleaseAutoUpdaterEngine.formatSpeed(state.speedBytesPerSec)
    val etaSeconds = BounzeReleaseAutoUpdaterEngine.estimateRemainingSeconds(
        downloadedBytes = state.downloadedBytes,
        totalBytes = state.totalBytes,
        speedBytesPerSec = state.speedBytesPerSec
    )
    val etaLabel = BounzeReleaseAutoUpdaterEngine.formatEta(etaSeconds)

    // Continuous frame phase for smooth fluid wave motion
    var wavePhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dt = (nowNanos - lastNanos) / 1_000_000_000f
                    wavePhase = (wavePhase + dt * 5.2f) % (2f * PI.toFloat())
                }
                lastNanos = nowNanos
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.5.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(palette.cardCornerRadius))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$percentInt%",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = palette.onAccent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DOWNLOADING UPDATE",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.ink
                    )
                    Text(
                        text = assetName,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            SmallCancelPill(
                palette = palette,
                tokens = tokens,
                onClick = onCancel
            )
        }

        // Bespoke Liquid + Segmented Studio Progress Canvas
        StudioLiquidProgressBarCanvas(
            progress = animatedProgress,
            wavePhase = wavePhase,
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )

        // Live Byte / Speed / ETA Telemetry Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryMetricPill(
                label = "$downloadedLabel / $totalLabel",
                highlighted = false,
                palette = palette,
                tokens = tokens,
                modifier = Modifier.weight(1.25f)
            )
            TelemetryMetricPill(
                label = speedLabel,
                highlighted = true,
                palette = palette,
                tokens = tokens,
                modifier = Modifier.weight(0.95f)
            )
            TelemetryMetricPill(
                label = etaLabel,
                highlighted = false,
                palette = palette,
                tokens = tokens,
                modifier = Modifier.weight(0.95f)
            )
        }
    }
}

@Composable
private fun StudioLiquidProgressBarCanvas(
    progress: Float,
    wavePhase: Float,
    palette: UpdateModalPalette,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.cardBgElevated)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
    ) {
        val w = size.width
        val h = size.height
        val clamped = progress.coerceIn(0f, 1f)
        val fillWidth = (w * clamped).coerceAtLeast(if (clamped > 0f) 6.dp.toPx() else 0f)

        // 1. Background 28-segment precision meter slots
        val segmentCount = 28
        val gap = 2.5.dp.toPx()
        val pad = 3.dp.toPx()
        val usableW = (w - pad * 2f).coerceAtLeast(1f)
        val segW = ((usableW - gap * (segmentCount - 1)) / segmentCount).coerceAtLeast(1.5f)
        val segH = h - pad * 2f

        for (i in 0 until segmentCount) {
            val sx = pad + i * (segW + gap)
            drawRoundRect(
                color = palette.ink.copy(alpha = if (palette.isDark) 0.10f else 0.08f),
                topLeft = Offset(sx, pad),
                size = Size(segW, segH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }

        // 2. Clipped fluid + segmented active energy fill
        if (fillWidth > 0f) {
            clipRect(left = 0f, top = 0f, right = fillWidth, bottom = h) {
                // Smooth fluid wave background gradient
                val wavePath = Path().apply {
                    moveTo(0f, h)
                    val stepPx = 6f
                    var x = 0f
                    while (x <= fillWidth + stepPx) {
                        val waveY = (h * 0.22f) + sin((x * 0.055f) + wavePhase) * 2.2.dp.toPx()
                        lineTo(x, waveY.coerceIn(0f, h))
                        x += stepPx
                    }
                    lineTo(fillWidth + stepPx, h)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.accent,
                            lerp(palette.accent, palette.accent2, 0.55f),
                            palette.accent2
                        ),
                        startX = 0f,
                        endX = w
                    )
                )

                // Lit LED meter segments overlaid on the fluid body
                for (i in 0 until segmentCount) {
                    val sx = pad + i * (segW + gap)
                    if (sx > fillWidth) break
                    val segFraction = i.toFloat() / (segmentCount - 1).toFloat()
                    val segColor = lerp(palette.accent, palette.accent2, segFraction)
                    drawRoundRect(
                        color = segColor.copy(alpha = 0.86f),
                        topLeft = Offset(sx, pad),
                        size = Size(segW, segH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }

                // Specular gloss band along top edge
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.48f
                    ),
                    size = Size(fillWidth, h * 0.48f)
                )
            }

            // Leading glow indicator line
            if (clamped in 0.02f..0.99f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(fillWidth - 1.dp.toPx(), 2.dp.toPx()),
                    end = Offset(fillWidth - 1.dp.toPx(), h - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricPill(
    label: String,
    highlighted: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted) {
                    palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                } else {
                    palette.cardBgElevated
                }
            )
            .border(
                width = 1.dp,
                color = if (highlighted) palette.accent.copy(alpha = 0.48f) else palette.borderSubtle,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun SmallCancelPill(
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.danger.copy(alpha = if (palette.isDark) 0.18f else 0.11f))
            .border(1.dp, palette.danger.copy(alpha = 0.48f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cancel download",
            tint = palette.danger,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "Cancel",
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = palette.danger,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VerifyingIntegrityStageCard(
    sha256Preview: String,
    hasSidecar: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    val infinite = rememberInfiniteTransition(label = "verify_scan")
    val scanPos by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "verify_scan_pos"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.5.dp, palette.warning.copy(alpha = 0.65f), RoundedCornerShape(palette.cardCornerRadius))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = palette.warning,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasSidecar) {
                        "VERIFYING SHA-256 & APK MANIFEST..."
                    } else {
                        "VERIFYING APK ARCHIVE & SHA-256..."
                    },
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.ink
                )
                if (sha256Preview.isNotBlank()) {
                    Text(
                        text = "SHA-256: ${sha256Preview.take(24)}...",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
        }

        // Cryptographic scanline progress Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(palette.cardBgElevated)
        ) {
            val scanX = scanPos * size.width
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.warning,
                        Color.Transparent
                    ),
                    startX = (scanX - size.width * 0.22f).coerceAtLeast(0f),
                    endX = (scanX + size.width * 0.22f).coerceAtMost(size.width)
                ),
                size = size
            )
        }
    }
}

@Composable
private fun Sha256VerifiedSealCard(
    apkFile: File,
    sha256Hex: String,
    canInstallUnknownApps: Boolean,
    requiresPermissionPrompt: Boolean,
    copiedFeedbackLabel: String?,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onCopySha256: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onRetryInstall: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "verified_seal_ring")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seal_rotation"
    )

    var showFullHash by remember { mutableStateOf(false) }
    val showPermissionAction = !canInstallUnknownApps || requiresPermissionPrompt

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.success.copy(alpha = if (palette.isDark) 0.13f else 0.09f))
            .border(1.5.dp, palette.success.copy(alpha = 0.60f), RoundedCornerShape(palette.cardCornerRadius))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bespoke SHA-256 Verified Seal Canvas
            Canvas(modifier = Modifier.size(44.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.44f

                rotate(degrees = ringRotation, pivot = Offset(cx, cy)) {
                    drawCircle(
                        color = palette.success.copy(alpha = 0.72f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                            cap = StrokeCap.Round
                        )
                    )
                }

                // Shield body
                val shieldR = r * 0.74f
                val shieldPath = Path().apply {
                    moveTo(cx, cy - shieldR)
                    lineTo(cx + shieldR * 0.86f, cy - shieldR * 0.56f)
                    lineTo(cx + shieldR * 0.78f, cy + shieldR * 0.24f)
                    quadraticTo(cx + shieldR * 0.44f, cy + shieldR * 0.78f, cx, cy + shieldR)
                    quadraticTo(cx - shieldR * 0.44f, cy + shieldR * 0.78f, cx - shieldR * 0.78f, cy + shieldR * 0.24f)
                    lineTo(cx - shieldR * 0.86f, cy - shieldR * 0.56f)
                    close()
                }
                drawPath(path = shieldPath, color = palette.success)

                // Checkmark inside shield
                val check = Path().apply {
                    moveTo(cx - shieldR * 0.34f, cy + shieldR * 0.02f)
                    lineTo(cx - shieldR * 0.08f, cy + shieldR * 0.28f)
                    lineTo(cx + shieldR * 0.38f, cy - shieldR * 0.26f)
                }
                drawPath(
                    path = check,
                    color = palette.onSuccess,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "SHA-256 VERIFIED · READY TO INSTALL",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.ink
                )
                Text(
                    text = "${apkFile.name} · ${BounzeReleaseAutoUpdaterEngine.formatBytes(apkFile.length())}",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        // Interactive SHA-256 digest strip (tap to expand / tap pill to copy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.cardBg.copy(alpha = if (palette.isDark) 0.80f else 0.94f))
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                .clickable { showFullHash = !showFullHash }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SHA-256 DIGEST",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.7.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (showFullHash) sha256Hex else "${sha256Hex.take(18)}...${sha256Hex.takeLast(12)}",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    color = palette.ink,
                    maxLines = if (showFullHash) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardBgElevated)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                    .clickable(onClick = onCopySha256)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (copiedFeedbackLabel == "SHA-256 copied") "Copied" else "Copy",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = palette.ink
                )
            }
        }

        // Crisp Android 8+ "Install unknown apps" permission guide banner when needed
        AnimatedVisibility(
            visible = showPermissionAction,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.warning.copy(alpha = if (palette.isDark) 0.18f else 0.13f))
                    .border(1.dp, palette.warning.copy(alpha = 0.58f), RoundedCornerShape(12.dp))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Allow Install from BOUNZE! then tap Install Again",
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.ink
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.warning)
                            .clickable(onClick = onOpenUnknownSources)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Open Permission",
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.onWarning,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.cardBg)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(9.dp))
                            .clickable(onClick = onRetryInstall)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Install Again",
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadErrorRecoveryCard(
    errorMessage: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.danger.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
            .border(1.5.dp, palette.danger.copy(alpha = 0.62f), RoundedCornerShape(palette.cardCornerRadius))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = palette.danger,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(19.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "DOWNLOAD INTERRUPTED",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.ink
                )
                Text(
                    text = errorMessage,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.ink
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.danger)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.onDanger,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Retry Download",
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = palette.onDanger
                )
            }
        }
    }
}

// =============================================================================
// 3. INTERACTIVE APK VARIANT SELECTOR (PHONE/TABLET, ANDROID TV & ABI SPLITS)
// =============================================================================

@Composable
private fun ApkVariantSelectorDeck(
    payload: BounzeUpdateReleasePayload,
    selectedAsset: BounzeReleaseAssetInfo?,
    expanded: Boolean,
    selectionLocked: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onToggleExpanded: () -> Unit,
    onSelectAsset: (BounzeReleaseAssetInfo) -> Unit
) {
    val variantCount = payload.allApkAssets.size
    val hasMultiple = variantCount > 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
    ) {
        // Collapsible header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasMultiple) "APK VARIANTS ($variantCount)" else "APK PACKAGE",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.7.sp,
                        color = palette.ink
                    )
                    if (!expanded && selectedAsset != null) {
                        Text(
                            text = "${selectedAsset.name} · ${BounzeReleaseAutoUpdaterEngine.formatBytes(selectedAsset.sizeBytes)}",
                            fontFamily = tokens.monoFont,
                            fontSize = 10.5.sp,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }

            if (selectionLocked) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.cardBgElevated)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LOCKED",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse variants" else "Expand variants",
                tint = palette.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                payload.allApkAssets.forEach { asset ->
                    val isSelected = selectedAsset?.name == asset.name &&
                        selectedAsset.downloadUrl == asset.downloadUrl
                    val isRecommended = payload.selectedApk?.name == asset.name &&
                        payload.selectedApk.downloadUrl == asset.downloadUrl

                    ApkVariantRowCard(
                        asset = asset,
                        isSelected = isSelected,
                        isRecommended = isRecommended,
                        enabled = !selectionLocked,
                        palette = palette,
                        tokens = tokens,
                        onClick = { onSelectAsset(asset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ApkVariantRowCard(
    asset: BounzeReleaseAssetInfo,
    isSelected: Boolean,
    isRecommended: Boolean,
    enabled: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) {
        palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.12f)
    } else {
        palette.cardBgElevated
    }
    val borderColor = if (isSelected) {
        palette.accent.copy(alpha = 0.85f)
    } else {
        palette.borderSubtle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isSelected) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .alpha(if (enabled || isSelected) 1f else 0.55f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Custom Canvas Form-Factor Glyph (Android TV Screen vs Handheld Phone)
        Canvas(modifier = Modifier.size(28.dp)) {
            val strokeW = 1.8.dp.toPx()
            val iconColor = if (isSelected) palette.accent else palette.inkMuted
            if (asset.isTvBuild) {
                // Wide TV display bezel + stand
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(2.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height * 0.58f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = strokeW)
                )
                drawLine(
                    color = iconColor,
                    start = Offset(size.width * 0.34f, size.height * 0.82f),
                    end = Offset(size.width * 0.66f, size.height * 0.82f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = iconColor,
                    start = Offset(size.width * 0.5f, size.height * 0.58f + 4.dp.toPx()),
                    end = Offset(size.width * 0.5f, size.height * 0.82f),
                    strokeWidth = strokeW
                )
            } else {
                // Sleek Android phone outline + home pill
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(size.width * 0.24f, 2.5.dp.toPx()),
                    size = Size(size.width * 0.52f, size.height - 5.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = strokeW)
                )
                drawLine(
                    color = iconColor,
                    start = Offset(size.width * 0.42f, size.height - 6.dp.toPx()),
                    end = Offset(size.width * 0.58f, size.height - 6.dp.toPx()),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = asset.name,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    softWrap = false,
                )

                if (isRecommended) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.accent)
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = "BEST MATCH",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp,
                            color = palette.onAccent
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VariantSpecMiniTag(
                    text = if (asset.isTvBuild) "ANDROID TV" else "PHONE / TABLET",
                    palette = palette,
                    tokens = tokens
                )
                VariantSpecMiniTag(
                    text = asset.abiTag.uppercase(Locale.US),
                    palette = palette,
                    tokens = tokens
                )
                Text(
                    text = BounzeReleaseAutoUpdaterEngine.formatBytes(asset.sizeBytes),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = palette.ink
                )
                if (asset.downloadCount > 0) {
                    Text(
                        text = "· ${formatCompactCount(asset.downloadCount)} dl",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        color = palette.inkMuted
                    )
                }
            }
        }

        // Tactile radio selection indicator
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isSelected) palette.accent else Color.Transparent)
                .border(
                    width = 1.8.dp,
                    color = if (isSelected) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected variant",
                    tint = palette.onAccent,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun VariantSpecMiniTag(
    text: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = text,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            color = palette.inkMuted
        )
    }
}

// =============================================================================
// 4. COMPLETE FORMATTED ANNOUNCEMENT READER (HIGHLIGHTS + RAW NOTES TOGGLE)
// =============================================================================

@Composable
private fun EditorialAnnouncementReader(
    payload: BounzeUpdateReleasePayload,
    viewMode: UpdateReaderTab,
    availableCategories: List<String>,
    selectedCategoryBadge: String,
    filteredSections: List<BounzeParsedAnnouncementSection>,
    totalBulletCount: Int,
    showSearchBar: Boolean,
    searchQuery: String,
    collapsedSections: Map<String, Boolean>,
    copiedFeedbackLabel: String?,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onSelectViewMode: (UpdateReaderTab) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleSearchBar: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSectionCollapse: (String) -> Unit,
    onCopyRawNotes: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row: Section Title + Segmented Highlights / Raw Notes Toggle + Filter Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "WHAT'S NEW",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.8.sp,
                    color = palette.ink
                )
                if (totalBulletCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBgElevated)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$totalBulletCount",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            color = palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Quick filter toggle when changelog is substantial
                if (totalBulletCount >= 6 && viewMode == UpdateReaderTab.HIGHLIGHTS) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (showSearchBar || searchQuery.isNotBlank()) {
                                    palette.accent.copy(alpha = 0.22f)
                                } else {
                                    palette.cardBg
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (showSearchBar) palette.accent else palette.borderSubtle,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable(onClick = onToggleSearchBar),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filter release notes",
                            tint = palette.ink,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Segmented Reader Switch: Highlights | Raw
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardBg)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReaderSegmentTabButton(
                        label = "Highlights",
                        selected = viewMode == UpdateReaderTab.HIGHLIGHTS,
                        palette = palette,
                        tokens = tokens,
                        onClick = { onSelectViewMode(UpdateReaderTab.HIGHLIGHTS) }
                    )
                    ReaderSegmentTabButton(
                        label = "Raw Notes",
                        selected = viewMode == UpdateReaderTab.RAW_NOTES,
                        palette = palette,
                        tokens = tokens,
                        onClick = { onSelectViewMode(UpdateReaderTab.RAW_NOTES) }
                    )
                }
            }
        }

        // Collapsible quick keyword filter input
        AnimatedVisibility(
            visible = showSearchBar && viewMode == UpdateReaderTab.HIGHLIGHTS,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.cardBg)
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Filter notes (e.g. audio, lyrics, widget, fix)...",
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            color = palette.inkMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        textStyle = TextStyle(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = palette.ink
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear filter",
                        tint = palette.inkMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                }
            }
        }

        // Category Filter Ribbon (shown in Highlights mode when >= 2 categories exist)
        if (viewMode == UpdateReaderTab.HIGHLIGHTS && availableCategories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                availableCategories.forEach { badge ->
                    val isSelected = selectedCategoryBadge == badge
                    val badgeStyle = if (badge == "ALL") {
                        BadgeVisualStyle(
                            container = palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                            content = palette.ink,
                            border = palette.accent.copy(alpha = 0.6f),
                            glyphKind = "ALL"
                        )
                    } else {
                        resolveCategoryBadgeStyle(badge, palette)
                    }
                    val chipBg = if (isSelected) {
                        if (badge == "ALL") palette.accent else badgeStyle.content
                    } else {
                        palette.cardBg
                    }
                    val chipInk = if (isSelected) {
                        ensureReadableInk(chipBg, Color.White, Color(0xFF0E1016))
                    } else {
                        palette.ink
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(chipBg)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) chipBg else palette.borderSubtle,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onSelectCategory(badge) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!isSelected && badge != "ALL") {
                            Canvas(modifier = Modifier.size(6.dp)) {
                                drawCircle(color = badgeStyle.content)
                            }
                        }
                        Text(
                            text = badge,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = chipInk
                        )
                    }
                }
            }
        }

        // Main Reader Content Area
        AnimatedContent(
            targetState = viewMode,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "announcement_reader_mode"
        ) { mode ->
            when (mode) {
                UpdateReaderTab.HIGHLIGHTS -> {
                    if (filteredSections.isEmpty()) {
                        EmptyFilteredNotesCard(
                            query = searchQuery,
                            palette = palette,
                            tokens = tokens,
                            onReset = {
                                onSelectCategory("ALL")
                                onSearchQueryChange("")
                            }
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            filteredSections.forEachIndexed { index, section ->
                                val key = "${index}_${section.heading}"
                                val isCollapsed = collapsedSections[key] == true
                                EditorialChangelogSectionCard(
                                    section = section,
                                    collapsed = isCollapsed,
                                    palette = palette,
                                    tokens = tokens,
                                    onToggleCollapse = { onToggleSectionCollapse(key) }
                                )
                            }
                        }
                    }
                }

                UpdateReaderTab.RAW_NOTES -> {
                    RawReleaseNotesCard(
                        rawMarkdown = payload.rawBodyMarkdown,
                        copiedFeedbackLabel = copiedFeedbackLabel,
                        palette = palette,
                        tokens = tokens,
                        onCopy = onCopyRawNotes
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderSegmentTabButton(
    label: String,
    selected: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) palette.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (selected) palette.onAccent else palette.inkMuted
        )
    }
}

@Composable
private fun EditorialChangelogSectionCard(
    section: BounzeParsedAnnouncementSection,
    collapsed: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onToggleCollapse: () -> Unit
) {
    val badgeStyle = remember(section.badge, palette) {
        resolveCategoryBadgeStyle(section.badge, palette)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
    ) {
        // Section Header with Category Badge + Heading + Item Counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleCollapse)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Color-coded category badge pill with bespoke Canvas glyph
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(badgeStyle.container)
                    .border(1.dp, badgeStyle.border, RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CategoryBadgeMiniGlyphCanvas(
                    glyphKind = badgeStyle.glyphKind,
                    tint = badgeStyle.content,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = section.badge,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp,
                    color = badgeStyle.content
                )
            }

            Text(
                text = section.heading,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${section.bullets.size}",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = palette.inkMuted
            )

            Icon(
                imageVector = if (collapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = if (collapsed) "Expand section" else "Collapse section",
                tint = palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = !collapsed,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 13.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.borderSubtle.copy(alpha = 0.65f)
                )

                section.bullets.forEach { bullet ->
                    EditorialBulletRow(
                        text = bullet,
                        bulletTint = badgeStyle.content,
                        glyphKind = badgeStyle.glyphKind,
                        palette = palette,
                        tokens = tokens
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBadgeMiniGlyphCanvas(
    glyphKind: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.44f
        when (glyphKind) {
            "NEW" -> {
                drawFourPointSparkle(center = Offset(cx, cy), radius = r * 1.05f, color = tint)
            }
            "FIXED" -> {
                val check = Path().apply {
                    moveTo(cx - r * 0.7f, cy)
                    lineTo(cx - r * 0.15f, cy + r * 0.6f)
                    lineTo(cx + r * 0.8f, cy - r * 0.6f)
                }
                drawPath(
                    path = check,
                    color = tint,
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            "AUDIO" -> {
                // 3-bar mini equalizer glyph
                val barW = size.width * 0.22f
                drawRoundRect(tint, Offset(0f, size.height * 0.35f), Size(barW, size.height * 0.65f), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
                drawRoundRect(tint, Offset(size.width * 0.39f, 0f), Size(barW, size.height), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
                drawRoundRect(tint, Offset(size.width * 0.78f, size.height * 0.22f), Size(barW, size.height * 0.78f), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
            }
            "UI" -> {
                // Rotated diamond
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(diamond, color = tint)
            }
            "PERF" -> {
                // Lightning bolt
                val bolt = Path().apply {
                    moveTo(cx + r * 0.25f, cy - r)
                    lineTo(cx - r * 0.55f, cy + r * 0.08f)
                    lineTo(cx + r * 0.05f, cy + r * 0.08f)
                    lineTo(cx - r * 0.25f, cy + r)
                    lineTo(cx + r * 0.55f, cy - r * 0.08f)
                    lineTo(cx - r * 0.05f, cy - r * 0.08f)
                    close()
                }
                drawPath(bolt, color = tint)
            }
            else -> {
                drawCircle(color = tint, radius = r * 0.72f, center = Offset(cx, cy))
            }
        }
    }
}

@Composable
private fun EditorialBulletRow(
    text: String,
    bulletTint: Color,
    glyphKind: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    val styledText = remember(text, palette.ink, palette.inkMuted) {
        buildStyledBulletAnnotatedString(
            text = text,
            ink = palette.ink
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Custom geometric bullet marker aligned with first line of text
        Canvas(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(7.dp)
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.45f
            if (glyphKind == "NEW" || glyphKind == "UI") {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(p, color = bulletTint)
            } else {
                drawCircle(color = bulletTint, radius = r * 0.85f, center = Offset(cx, cy))
            }
        }

        Text(
            text = styledText,
            fontFamily = tokens.bodyFont,
            fontSize = 12.8.sp,
            lineHeight = 18.5.sp,
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RawReleaseNotesCard(
    rawMarkdown: String,
    copiedFeedbackLabel: String?,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onCopy: () -> Unit
) {
    val displayBody = rawMarkdown.ifBlank { "No raw release notes provided for this tag." }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBgElevated)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RAW GITHUB RELEASE MARKDOWN",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                color = palette.inkMuted
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.cardBg)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(7.dp))
                    .clickable(onClick = onCopy)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (copiedFeedbackLabel == "Release notes copied") "Copied" else "Copy",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = palette.ink
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val lines = remember(displayBody) {
                displayBody.replace("\r\n", "\n").lines()
            }
            lines.forEach { line ->
                val trimmed = line.trimStart()
                val isHeading = trimmed.startsWith("#")
                val isBullet = trimmed.startsWith("-") || trimmed.startsWith("*") || trimmed.startsWith("•")
                Text(
                    text = line.ifEmpty { " " },
                    fontFamily = tokens.monoFont,
                    fontWeight = when {
                        isHeading -> FontWeight.ExtraBold
                        isBullet -> FontWeight.Medium
                        else -> FontWeight.Normal
                    },
                    fontSize = if (isHeading) 12.sp else 11.2.sp,
                    lineHeight = 16.5.sp,
                    color = when {
                        isHeading -> palette.accent
                        else -> palette.ink
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyFilteredNotesCard(
    query: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (query.isNotBlank()) "No notes matching \"$query\"" else "No notes in this category",
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = palette.ink
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.accent)
                .clickable(onClick = onReset)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Show All Notes",
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = palette.onAccent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// =============================================================================
// 5. RELEASE VERIFICATION & METADATA CARD
// =============================================================================

@Composable
private fun ReleaseVerificationMetadataCard(
    payload: BounzeUpdateReleasePayload,
    selectedAsset: BounzeReleaseAssetInfo?,
    deviceProfileLabel: String,
    canInstallUnknownApps: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onOpenPermissionSettings: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardCornerRadius))
            .background(palette.cardBg)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(palette.cardCornerRadius))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "PACKAGE VERIFICATION & BUILD INFO",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = palette.inkMuted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 13.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                MetadataKeyValueRow("Release Tag", payload.tagName, palette, tokens)
                MetadataKeyValueRow("Fingerprint", payload.updateFingerprint.take(16), palette, tokens)
                MetadataKeyValueRow("Device Target", deviceProfileLabel, palette, tokens)
                MetadataKeyValueRow(
                    "Checksum",
                    if (!payload.sha256AssetUrl.isNullOrBlank()) "Remote .sha256 + local digest" else "Local SHA-256 + ZIP check",
                    palette,
                    tokens
                )
                MetadataKeyValueRow(
                    "Asset Updated",
                    BounzeReleaseAutoUpdaterEngine.formatReleaseDateShort(
                        selectedAsset?.updatedAtIso ?: payload.assetUpdatedAtIso
                    ),
                    palette,
                    tokens
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Install Permission",
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.5.sp,
                        color = palette.inkMuted
                    )
                    if (canInstallUnknownApps) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Done,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Allowed",
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = palette.success
                            )
                        }
                    } else {
                        Text(
                            text = "Tap to allow ->",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = palette.warning,
                            modifier = Modifier.clickable(onClick = onOpenPermissionSettings)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataKeyValueRow(
    key: String,
    value: String,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = key,
            fontFamily = tokens.bodyFont,
            fontSize = 11.5.sp,
            color = palette.inkMuted
        )
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

// =============================================================================
// 6. PINNED BOTTOM ACTION DOCK (1-TAP INSTALL CTA + LATER / SKIP / GITHUB)
// =============================================================================

@Composable
private fun UpdateModalBottomActionDock(
    payload: BounzeUpdateReleasePayload,
    selectedAsset: BounzeReleaseAssetInfo?,
    downloadState: BounzeUpdateDownloadState,
    canInstallUnknownApps: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onPrimaryClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onRemindLater: () -> Unit,
    onSkipVersion: () -> Unit,
    onOpenReleaseWeb: () -> Unit
) {
    val isTransferBusy = downloadState is BounzeUpdateDownloadState.Connecting ||
        downloadState is BounzeUpdateDownloadState.Downloading ||
        downloadState is BounzeUpdateDownloadState.Verifying

    val hasValidAsset = selectedAsset != null || payload.selectedApk != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.cardBg)
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Primary 1-Tap CTA Button
            PrimaryInstallCtaButton(
                downloadState = downloadState,
                selectedAsset = selectedAsset,
                hasValidAsset = hasValidAsset,
                canInstallUnknownApps = canInstallUnknownApps,
                palette = palette,
                tokens = tokens,
                onClick = onPrimaryClick
            )

            // Secondary Clean Action Row: Later · Skip · GitHub (or Cancel during transfer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isTransferBusy) {
                    SecondaryActionDockButton(
                        label = "Cancel Transfer",
                        accentTint = palette.danger,
                        palette = palette,
                        tokens = tokens,
                        onClick = onCancelDownload,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionDockButton(
                        label = "GitHub",
                        accentTint = null,
                        palette = palette,
                        tokens = tokens,
                        onClick = onOpenReleaseWeb,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SecondaryActionDockButton(
                        label = "Later",
                        accentTint = null,
                        palette = palette,
                        tokens = tokens,
                        onClick = onRemindLater,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionDockButton(
                        label = "Skip",
                        accentTint = null,
                        palette = palette,
                        tokens = tokens,
                        onClick = onSkipVersion,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionDockButton(
                        label = "GitHub",
                        accentTint = null,
                        palette = palette,
                        tokens = tokens,
                        onClick = onOpenReleaseWeb,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryInstallCtaButton(
    downloadState: BounzeUpdateDownloadState,
    selectedAsset: BounzeReleaseAssetInfo?,
    hasValidAsset: Boolean,
    canInstallUnknownApps: Boolean,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "cta_shimmer")
    val sheenOffset by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_sheen"
    )

    val buttonEnabled = when (downloadState) {
        is BounzeUpdateDownloadState.ReadyToInstall -> true
        is BounzeUpdateDownloadState.Idle,
        is BounzeUpdateDownloadState.Error -> hasValidAsset
        is BounzeUpdateDownloadState.Connecting,
        is BounzeUpdateDownloadState.Downloading,
        is BounzeUpdateDownloadState.Verifying -> false
    }

    val containerBg = when (downloadState) {
        is BounzeUpdateDownloadState.ReadyToInstall -> palette.success
        is BounzeUpdateDownloadState.Error -> palette.danger
        is BounzeUpdateDownloadState.Verifying -> palette.warning
        is BounzeUpdateDownloadState.Connecting,
        is BounzeUpdateDownloadState.Downloading -> palette.cardBgElevated
        is BounzeUpdateDownloadState.Idle -> if (hasValidAsset) palette.accent else palette.cardBgElevated
    }

    val contentFg = when (downloadState) {
        is BounzeUpdateDownloadState.ReadyToInstall -> palette.onSuccess
        is BounzeUpdateDownloadState.Error -> palette.onDanger
        is BounzeUpdateDownloadState.Verifying -> palette.onWarning
        is BounzeUpdateDownloadState.Connecting,
        is BounzeUpdateDownloadState.Downloading -> palette.ink
        is BounzeUpdateDownloadState.Idle -> if (hasValidAsset) palette.onAccent else palette.inkMuted
    }

    val labelText = when (downloadState) {
        is BounzeUpdateDownloadState.Idle -> {
            if (!hasValidAsset) "NO APK ATTACHED" else "DOWNLOAD & INSTALL"
        }
        is BounzeUpdateDownloadState.Connecting -> "CONNECTING..."
        is BounzeUpdateDownloadState.Downloading -> {
            val pct = (downloadState.progressFraction * 100f).toInt().coerceIn(0, 100)
            "DOWNLOADING $pct%..."
        }
        is BounzeUpdateDownloadState.Verifying -> "VERIFYING SHA-256..."
        is BounzeUpdateDownloadState.ReadyToInstall -> {
            if (canInstallUnknownApps) "TAP TO INSTALL APK" else "ALLOW & INSTALL APK"
        }
        is BounzeUpdateDownloadState.Error -> "RETRY DOWNLOAD"
    }

    val sizeBadge = if (downloadState is BounzeUpdateDownloadState.Idle && selectedAsset != null && selectedAsset.sizeBytes > 0L) {
        BounzeReleaseAutoUpdaterEngine.formatBytes(selectedAsset.sizeBytes)
    } else {
        null
    }

    val ctaShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(ctaShape)
            .background(containerBg)
            .border(
                width = if (downloadState is BounzeUpdateDownloadState.Downloading) 1.5.dp else 1.2.dp,
                color = when (downloadState) {
                    is BounzeUpdateDownloadState.Downloading -> palette.accent
                    is BounzeUpdateDownloadState.ReadyToInstall -> palette.success
                    else -> palette.borderStrong.copy(alpha = 0.55f)
                },
                shape = ctaShape
            )
            .clickable(enabled = buttonEnabled, onClick = onClick)
    ) {
        // Inline live progress fill bar when downloading
        if (downloadState is BounzeUpdateDownloadState.Downloading) {
            val smoothFrac by animateFloatAsState(
                targetValue = downloadState.progressFraction.coerceIn(0f, 1f),
                animationSpec = tween(110),
                label = "cta_inline_progress"
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(smoothFrac)
                    .background(palette.accent.copy(alpha = if (palette.isDark) 0.34f else 0.25f))
            )
        }

        // Subtle celebratory sheen sweep when Idle or ReadyToInstall
        if (downloadState is BounzeUpdateDownloadState.Idle ||
            downloadState is BounzeUpdateDownloadState.ReadyToInstall
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val sheenW = size.width * 0.24f
                val startX = (sheenOffset * (size.width + sheenW)) - sheenW
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = startX + sheenW
                    ),
                    size = size
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            when (downloadState) {
                is BounzeUpdateDownloadState.ReadyToInstall -> {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = contentFg,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                is BounzeUpdateDownloadState.Error -> {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = contentFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                is BounzeUpdateDownloadState.Downloading -> {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = contentFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                is BounzeUpdateDownloadState.Idle -> {
                    if (hasValidAsset) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = contentFg,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
                else -> Unit
            }

            Text(
                text = labelText,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.5.sp,
                letterSpacing = 0.6.sp,
                color = contentFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )

            if (sizeBadge != null) {
                Spacer(modifier = Modifier.width(9.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(contentFg.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = sizeBadge,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = contentFg
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryActionDockButton(
    label: String,
    accentTint: Color?,
    palette: UpdateModalPalette,
    tokens: OrngThemeTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = accentTint ?: palette.ink
    val bgColor = if (accentTint != null) {
        accentTint.copy(alpha = if (palette.isDark) 0.16f else 0.10f)
    } else {
        palette.cardBgElevated
    }
    val borderColor = if (accentTint != null) {
        accentTint.copy(alpha = 0.45f)
    } else {
        palette.borderSubtle
    }

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            softWrap = false,
        )
        if (label == "GitHub") {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.8f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

// =============================================================================
// PRIVATE FORMATTING, FILTERING & DEVICE PROFILE HELPERS
// =============================================================================

private fun filterAnnouncementSections(
    sections: List<BounzeParsedAnnouncementSection>,
    selectedBadge: String,
    query: String
): List<BounzeParsedAnnouncementSection> {
    val cleanQuery = query.trim().lowercase(Locale.US)
    val badgeFiltered = if (selectedBadge == "ALL") {
        sections
    } else {
        sections.filter { it.badge.equals(selectedBadge, ignoreCase = true) }
    }

    if (cleanQuery.isEmpty()) return badgeFiltered

    return badgeFiltered.mapNotNull { section ->
        val headingMatches = section.heading.lowercase(Locale.US).contains(cleanQuery) ||
            section.badge.lowercase(Locale.US).contains(cleanQuery)
        if (headingMatches) {
            section
        } else {
            val matchedBullets = section.bullets.filter {
                it.lowercase(Locale.US).contains(cleanQuery)
            }
            if (matchedBullets.isNotEmpty()) {
                section.copy(bullets = matchedBullets)
            } else {
                null
            }
        }
    }
}

private fun buildStyledBulletAnnotatedString(
    text: String,
    ink: Color
): AnnotatedString {
    val colonIdx = text.indexOf(": ")
    val dashIdx = text.indexOf(" — ")
    val splitIdx = when {
        colonIdx in 2..42 -> colonIdx
        dashIdx in 2..42 -> dashIdx
        else -> -1
    }

    return buildAnnotatedString {
        if (splitIdx > 0) {
            val lead = text.substring(0, splitIdx + 1)
            val rest = text.substring(splitIdx + 1)
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ink)) {
                append(lead)
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = ink.copy(alpha = 0.90f))) {
                append(rest)
            }
        } else {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = ink.copy(alpha = 0.94f))) {
                append(text)
            }
        }
    }
}

private fun resolveCompactDeviceProfileLabel(context: Context): String {
    val snap = BounzeReleaseAutoUpdaterEngine.getInstalledAppSnapshot(context)
    val abiShort = when (snap.primaryAbi.lowercase(Locale.US)) {
        "arm64-v8a" -> "ARM64"
        "armeabi-v7a" -> "ARMv7"
        "x86_64" -> "X86_64"
        "x86" -> "X86"
        else -> "UNI"
    }
    return if (snap.isTelevisionDevice) {
        "TV · $abiShort"
    } else {
        "PHONE · $abiShort"
    }
}

private fun formatCompactCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format(Locale.US, "%.1fk", count / 1_000.0)
        else -> count.toString()
    }
}
