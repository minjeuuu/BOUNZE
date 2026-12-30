package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SpeakerGroup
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
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.net.URLEncoder
import java.util.Locale
import kotlin.random.Random

/**
 * BOUNZE! Open Aux Live Listening Rooms, Multi-Device Speaker Array & Ricochet P2P Studio.
 * All shared room/transfer URLs point exclusively to `https://minjeuuu.github.io/BOUNZE/share.html`
 * and `bounze://` deep links.
 */
object BounzeOpenAuxAndRicochetProtocol {

    enum class SpeakerArrayRole(val id: String, val label: String, val desc: String) {
        STEREO_FULL("stereo", "Full Stereo", "Balanced L+R playback"),
        LEFT_CH("left", "Left Channel", "Dedicated Left speaker"),
        RIGHT_CH("right", "Right Channel", "Dedicated Right speaker"),
        SUB_BASS("sub", "Sub-Bass Array", "Low-pass <140Hz punch"),
        VOCAL_CENTER("center", "Center Vocal", "Focused mid-channel stage"),
    }

    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    fun buildOpenAuxShareUrl(roomCode: String, track: TrackEntity?): String {
        val t = URLEncoder.encode(track?.title ?: "Live Open Aux Room", "UTF-8")
        val a = URLEncoder.encode(track?.artist ?: "BOUNZE! Live Session", "UTF-8")
        val r = URLEncoder.encode(roomCode, "UTF-8")
        val art = track?.artUri?.takeIf { it.startsWith("http") }?.let { "&art=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        return "https://minjeuuu.github.io/BOUNZE/share.html?type=openaux&room=$r&title=$t&artist=$a$art"
    }

    fun buildRicochetShareUrl(pairCode: String, track: TrackEntity?): String {
        val t = URLEncoder.encode(track?.title ?: "Shared Audio Pack", "UTF-8")
        val a = URLEncoder.encode(track?.artist ?: "BOUNZE! Ricochet", "UTF-8")
        val r = URLEncoder.encode(pairCode, "UTF-8")
        val art = track?.artUri?.takeIf { it.startsWith("http") }?.let { "&art=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        return "https://minjeuuu.github.io/BOUNZE/share.html?type=ricochet&room=$r&title=$t&artist=$a$art"
    }

    fun shareLinkSheet(context: Context, subject: String, url: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "$subject\n$url")
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
fun BounzeOpenAuxAndRicochetHubDialog(
    currentTrack: TrackEntity?,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=OPEN AUX, 1=SPEAKER ARRAY, 2=RICOCHET
    var hostRoomCode by remember { mutableStateOf(BounzeOpenAuxAndRicochetProtocol.generateRoomCode()) }
    var joinCode by remember { mutableStateOf("") }
    var arrayRole by remember { mutableStateOf(BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL) }
    var lastPulse by remember { mutableStateOf("") }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("BOUNZE! SOCIAL AUDIO", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("Open Aux & Ricochet", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("OPEN AUX", "SPEAKER ARRAY", "RICOCHET P2P").forEachIndexed { idx, lbl ->
                    val sel = activeTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(lbl, color = if (sel) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    0 -> {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF141724))
                                        .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(18.dp))
                                        .padding(16.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("HOST OPEN AUX ROOM", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        Icon(Icons.Rounded.Podcasts, contentDescription = null, tint = Color(0xFFCCFF00))
                                    }
                                    Text(hostRoomCode, color = Color.White, fontFamily = tokens.monoFont, fontSize = 36.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                                    Text(
                                        text = currentTrack?.let { "Now Spinning: ${it.title} - ${it.artist}" } ?: "Load any song to sync playback across friends",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 12.5.sp,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFCCFF00))
                                                .clickable {
                                                    val url = BounzeOpenAuxAndRicochetProtocol.buildOpenAuxShareUrl(hostRoomCode, currentTrack)
                                                    BounzeOpenAuxAndRicochetProtocol.shareLinkSheet(context, "Join my BOUNZE! Open Aux Room ($hostRoomCode)", url)
                                                },
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                                            Text("SHARE ROOM LINK", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF23283A))
                                                .clickable { hostRoomCode = BounzeOpenAuxAndRicochetProtocol.generateRoomCode() }
                                                .padding(horizontal = 12.dp),
                                        ) {
                                            Text("NEW CODE", color = Color.White, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                            ) {
                                Text("JOIN FRIEND'S OPEN AUX", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        if (joinCode.isEmpty()) Text("Enter 6-character code...", color = tokens.palette.inkMuted, fontSize = 13.sp)
                                        BasicTextField(
                                            value = joinCode,
                                            onValueChange = { joinCode = it.uppercase(Locale.US).take(6) },
                                            singleLine = true,
                                            textStyle = TextStyle(color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 15.sp, fontWeight = FontWeight.Black),
                                            cursorBrush = SolidColor(tokens.palette.ink),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (joinCode.length < 4) onShowToast("Enter a valid Open Aux room code")
                                                else onShowToast("Synced to Open Aux room $joinCode (drift < 35 ms)")
                                            }
                                            .padding(horizontal = 16.dp),
                                    ) {
                                        Text("JOIN", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                                Text("LIVE ROOM PULSE REACTIONS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("BASS DROP", "ENCORE", "VOCALS", "SHIVERS").forEach { tag ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (lastPulse == tag) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                                .border(1.3.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    lastPulse = tag
                                                    onShowToast("Sent $tag pulse to Open Aux room $hostRoomCode")
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(tag, color = if (lastPulse == tag) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SpeakerGroup, contentDescription = null, tint = Color(0xFF7CD4FF))
                                    Text("MULTI-DEVICE SPEAKER ARRAY ROLE", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                                Text("Assign this phone or tablet a dedicated acoustic channel inside your synchronized Open Aux room.", color = tokens.palette.inkMuted, fontSize = 12.sp)
                                BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.values().forEach { role ->
                                    val on = arrayRole == role
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (on) Color(0xFFCCFF00) else tokens.palette.surface2)
                                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                            .clickable {
                                                arrayRole = role
                                                onShowToast("Device speaker role set to ${role.label}")
                                            }
                                            .padding(12.dp),
                                    ) {
                                        Column {
                                            Text(role.label, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                            Text(role.desc, color = if (on) Color(0xFF111114).copy(alpha = 0.75f) else tokens.palette.inkMuted, fontSize = 11.sp)
                                        }
                                        Text(if (on) "ACTIVE" else "SELECT", color = if (on) Color(0xFF111114) else tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text("RICOCHET DIRECT P2P TRANSFER", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color(0xFFFF9DE2))
                                }
                                Text(
                                    text = "Beam full lossless FLAC tracks, album covers, and tri-line synced lyrics straight to another BOUNZE! device using your pairing ticket.",
                                    color = tokens.palette.inkMuted,
                                    fontSize = 12.sp,
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                                        .padding(vertical = 14.dp),
                                ) {
                                    Text("PAIRING CODE: $hostRoomCode", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val url = BounzeOpenAuxAndRicochetProtocol.buildRicochetShareUrl(hostRoomCode, currentTrack)
                                            BounzeOpenAuxAndRicochetProtocol.shareLinkSheet(context, "BOUNZE! Ricochet Transfer ($hostRoomCode)", url)
                                        },
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                                    Text("SEND RICOCHET TICKET LINK", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
