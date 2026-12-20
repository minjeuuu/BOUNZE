package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.LocalOrngTokens
import java.io.File
import java.net.URLEncoder

/**
 * Built-In In-App Feedback & Redacted Diagnostic Report Studio.
 * Split cleanly into Questions & Ideas vs Report a Problem, with 1-tap GitHub Issue submit,
 * offline report file save, and clipboard copy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeInAppFeedbackDialog(
    initialModeBug: Boolean = false,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current

    var isBugReport by remember { mutableStateOf(initialModeBug) }
    var selectedTopicIdx by remember { mutableIntStateOf(0) }
    var subjectText by remember { mutableStateOf("") }
    var detailsText by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    val topics = listOf("Audio & DSP", "Lyrics Sync", "Now Playing", "Live TV / Radio", "Artist & Covers", "Widgets", "Feature Idea")
    val deviceSnapshot = remember {
        "App: BOUNZE! v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Device: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    }

    fun buildFormattedReport(): String = buildString {
        appendLine("Type: ${if (isBugReport) "Bug Report" else "Question / Feature Idea"}")
        appendLine("Topic: ${topics[selectedTopicIdx]}")
        appendLine("Summary: ${subjectText.ifBlank { "User Feedback" }}")
        appendLine()
        appendLine(detailsText.ifBlank { "(No extra notes provided)" })
        if (includeDeviceInfo) {
            appendLine()
            appendLine("--- Diagnostics ---")
            appendLine(deviceSnapshot)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC8090A0F))
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.palette.surface)
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("IN-APP FEEDBACK", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text("DIRECT TO MATTHEW CORPUZ | BOUNZE! v${BuildConfig.VERSION_NAME}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                    }
                }

                // Mode Switch: Questions & Ideas vs Report a Problem
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isBugReport) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { isBugReport = false }
                            .padding(vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = if (!isBugReport) Color(0xFF111114) else tokens.palette.ink, modifier = Modifier.size(16.dp))
                        Text("Questions & Ideas", color = if (!isBugReport) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isBugReport) Color(0xFFFF9DE2) else tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { isBugReport = true }
                            .padding(vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = if (isBugReport) Color(0xFF111114) else tokens.palette.ink, modifier = Modifier.size(16.dp))
                        Text("Report a Problem", color = if (isBugReport) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                    }
                }

                // Topic Chips
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topics.forEachIndexed { idx, t ->
                        val active = idx == selectedTopicIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .clickable { selectedTopicIdx = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(t, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Subject Input
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (subjectText.isEmpty()) {
                        Text(if (isBugReport) "Short problem title..." else "Short idea or question title...", color = tokens.palette.inkMuted.copy(alpha = 0.65f), fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = subjectText,
                        onValueChange = { subjectText = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(Color(0xFFCCFF00)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Details Input
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                ) {
                    if (detailsText.isEmpty()) {
                        Text("Describe steps, track name, or what you want to see in BOUNZE!...", color = tokens.palette.inkMuted.copy(alpha = 0.65f), fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = detailsText,
                        onValueChange = { detailsText = it },
                        textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.sp),
                        cursorBrush = SolidColor(Color(0xFFCCFF00)),
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Redacted Diagnostics Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .clickable { includeDeviceInfo = !includeDeviceInfo }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("Attach redacted device & version info", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (includeDeviceInfo) "ON" else "OFF", color = if (includeDeviceInfo) Color(0xFFCCFF00) else tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }

                // Actions: Submit to GitHub Issues + Save Report Locally + Copy
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1.4f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                            .clickable {
                                val titleEnc = URLEncoder.encode("[${topics[selectedTopicIdx]}] ${subjectText.ifBlank { if (isBugReport) "Problem Report" else "Idea" }}", "UTF-8")
                                val bodyEnc = URLEncoder.encode(buildFormattedReport(), "UTF-8")
                                val url = "https://github.com/minjeuuu/BOUNZE/issues/new?title=$titleEnc&body=$bodyEnc"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                                onShowToast("Opening BOUNZE! Feedback submission...")
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                        Text("SEND FEEDBACK", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                val report = buildFormattedReport()
                                runCatching {
                                    val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                                    File(dir, "bounze_report_${System.currentTimeMillis()}.txt").writeText(report)
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("BOUNZE Report", report))
                                onShowToast("Saved & copied redacted report!")
                            }
                            .padding(vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                            Text("SAVE REPORT", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
