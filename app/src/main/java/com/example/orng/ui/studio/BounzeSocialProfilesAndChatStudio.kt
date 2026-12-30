package com.example.orng.ui.studio

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.social.BounzeChatMessage
import com.example.orng.social.BounzeChatThread
import com.example.orng.social.BounzeListenerProfile
import com.example.orng.social.BounzeSharedTrackAttachment
import com.example.orng.social.BounzeSocialEngine
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale

private val chatStickerMoods: List<Pair<BounzyMood, String>> = listOf(
    BounzyMood.CELEBRATE to "Hype",
    BounzyMood.DJ_SCRATCH to "DJ Spin",
    BounzyMood.HEART_EYES_LOVE to "Love It",
    BounzyMood.HEADBANG_METAL to "Headbang",
    BounzyMood.SINGING_KARAOKE to "Sing Along",
    BounzyMood.SAD_CRYING to "In Feels",
    BounzyMood.PARTY_JAM_HOST to "Open Aux",
    BounzyMood.VINYL_CRATE to "Vinyl",
    BounzyMood.DISCO_FEVER to "Disco",
    BounzyMood.ROCK_HYPE to "Fire",
    BounzyMood.CHILL_LOFI_SIP to "Chill",
    BounzyMood.FIREWORKS_FINALE to "Encore",
    BounzyMood.STAR_GAZER to "Dreamy",
    BounzyMood.RADIO_TUNER to "On Air",
    BounzyMood.WAVE_GREETING to "Hey!",
    BounzyMood.HAPPY_BOUNCE to "Bounze!"
)

/**
 * BOUNZE! Social — Followable Listener Profiles, Friends Listening Activity &
 * Unlimited-Character Real-Time Music & Animated Sticker Chat.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSocialProfilesAndChatScreen(
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    myDisplayName: String,
    onPlaySharedTrack: (trackId: String, title: String, artist: String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val state by BounzeSocialEngine.state.collectAsState()

    LaunchedEffect(myDisplayName, tracks.size) {
        BounzeSocialEngine.hydrate(context, myDisplayName, tracks)
    }
    LaunchedEffect(currentTrack?.id) {
        BounzeSocialEngine.updateMyNowPlaying(context, currentTrack)
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Activity & Profiles, 1=Messages, 2=My Profile
    var searchQuery by remember { mutableStateOf("") }
    var inspectingProfileHandle by remember { mutableStateOf<String?>(null) }
    var activeChatThreadId by remember { mutableStateOf<String?>(null) }
    var showAddFriendModal by remember { mutableStateOf(false) }
    var addFriendInput by remember { mutableStateOf("") }
    var addFriendDisplayName by remember { mutableStateOf("") }

    val inspectingProfile = remember(inspectingProfileHandle, state.profiles) {
        inspectingProfileHandle?.let { h -> state.profiles.firstOrNull { it.handle.equals(h, true) } }
    }
    val activeThread = remember(activeChatThreadId, state.threads) {
        activeChatThreadId?.let { id -> state.threads.firstOrNull { it.id == id } }
    }

    // Full-screen Active Chat Room overlay
    if (activeThread != null) {
        BounzeUnlimitedChatRoomView(
            thread = activeThread,
            messages = state.messagesByThread[activeThread.id].orEmpty(),
            peerProfile = state.profiles.firstOrNull { it.handle.equals(activeThread.peerHandle, true) },
            tracks = tracks,
            currentTrack = currentTrack,
            syncStatus = state.relayStatusByThread[activeThread.id] ?: com.example.orng.social.BounzeRelaySyncStatus(),
            onBack = { activeChatThreadId = null },
            onOpenPeerProfile = {
                inspectingProfileHandle = activeThread.peerHandle
                activeChatThreadId = null
            },
            onSendMessage = { text, attachedTrack, stickerMood, replyPreview ->
                BounzeSocialEngine.sendChatMessage(
                    context = context,
                    threadId = activeThread.id,
                    text = text,
                    attachedTrack = attachedTrack,
                    stickerMoodName = stickerMood,
                    replyPreview = replyPreview
                )
            },
            onToggleReaction = { msgId, tag ->
                BounzeSocialEngine.toggleMessageReaction(context, activeThread.id, msgId, tag)
            },
            onSyncRelay = {
                scope.launch {
                    val res = BounzeSocialEngine.syncLiveRelayThread(context, activeThread.id)
                    if (res.isSuccess) {
                        val pulled = res.getOrDefault(0)
                        onShowToast(if (pulled > 0) "Synced $pulled new live messages" else "Chat room up to date")
                    } else {
                        onShowToast("Live sync offline: ${res.exceptionOrNull()?.message ?: "try again"}")
                    }
                }
            },
            onPlaySharedTrack = onPlaySharedTrack,
            onShowToast = onShowToast,
            modifier = modifier
        )
        return
    }

    // Full-screen Listener Profile Inspection overlay
    if (inspectingProfile != null) {
        BounzeListenerProfileDetailView(
            profile = inspectingProfile,
            compatibilityPct = BounzeSocialEngine.computeTasteCompatibility(inspectingProfile, state.myProfile.favoriteGenres),
            onBack = { inspectingProfileHandle = null },
            onToggleFollow = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val nowFollowing = BounzeSocialEngine.toggleFollow(context, inspectingProfile.handle)
                onShowToast(if (nowFollowing) "Following ${inspectingProfile.displayName}" else "Unfollowed ${inspectingProfile.displayName}")
            },
            onOpenChat = {
                val th = BounzeSocialEngine.openOrCreateThreadForProfile(context, inspectingProfile.handle)
                if (th != null) {
                    inspectingProfileHandle = null
                    activeTab = 1
                    activeChatThreadId = th.id
                }
            },
            onPlayTrack = { att ->
                onPlaySharedTrack(att.trackId, att.title, att.artist)
            },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Top Navigation Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BounzeInteractiveMascotStageCompanion(
                    defaultMood = BounzyMood.WAVE_GREETING,
                    accentColor = tokens.palette.accent,
                    secondaryColor = tokens.palette.accent2,
                    size = 44.dp
                )
                Column {
                    Text(
                        text = "BOUNZE! SOCIAL",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "${state.profiles.count { it.isFollowed }} Following · Unlimited Music Chat",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.accent)
                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .clickable { showAddFriendModal = !showAddFriendModal }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(15.dp))
                    Text("ADD", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Expandable Add Friend by @Handle or Profile Code Drawer
        AnimatedVisibility(visible = showAddFriendModal) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Text("Follow Friend by @handle or Share Code", color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                OutlinedTextField(
                    value = addFriendInput,
                    onValueChange = { addFriendInput = it },
                    label = { Text("@handle or bounze://profile/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = addFriendDisplayName,
                    onValueChange = { addFriendDisplayName = it },
                    label = { Text("Display Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface2)
                            .clickable { showAddFriendModal = false }
                    ) {
                        Text("Cancel", color = tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.accent)
                            .clickable {
                                if (addFriendInput.isNotBlank()) {
                                    val addedRes = BounzeSocialEngine.addFriendByHandleOrCode(context, addFriendInput, addFriendDisplayName)
                                    val added = addedRes.getOrNull()
                                    if (added != null) {
                                        onShowToast("Now following ${added.displayName} (${added.handle})")
                                        addFriendInput = ""
                                        addFriendDisplayName = ""
                                        showAddFriendModal = false
                                    } else {
                                        onShowToast(addedRes.exceptionOrNull()?.message ?: "Enter a valid @handle or profile code")
                                    }
                                }
                            }
                    ) {
                        Text("Follow & Add", color = tokens.palette.onAccent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        }

        // 3 Segmented Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            val totalUnread = state.threads.sumOf { it.unreadCount }
            listOf(
                0 to "Profiles",
                1 to if (totalUnread > 0) "Chat ($totalUnread)" else "Chat",
                2 to "My Profile"
            ).forEach { (idx, label) ->
                val sel = activeTab == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            activeTab = idx
                        }
                ) {
                    Text(
                        text = label,
                        color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "social_tab_body",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { tab ->
            when (tab) {
                0 -> {
                    val followed = remember(state.profiles) { state.profiles.filter { it.isFollowed } }
                    val filtered = remember(state.profiles, searchQuery) {
                        val q = searchQuery.trim().lowercase(Locale.US)
                        if (q.isBlank()) state.profiles
                        else state.profiles.filter {
                            it.displayName.lowercase(Locale.US).contains(q) ||
                                it.handle.lowercase(Locale.US).contains(q) ||
                                it.nowPlayingTitle.lowercase(Locale.US).contains(q) ||
                                it.favoriteGenres.any { g -> g.lowercase(Locale.US).contains(q) }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (followed.isNotEmpty()) {
                            item(key = "friends_listening_now") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "FRIENDS LISTENING NOW",
                                        color = tokens.palette.inkMuted,
                                        fontFamily = tokens.monoFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(followed, key = { "now_${it.handle}" }) { friend ->
                                            val ringColor = Color(friend.accentHex)
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .width(86.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(tokens.palette.surface)
                                                    .border(1.4.dp, ringColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                                    .clickable { inspectingProfileHandle = friend.handle }
                                                    .padding(8.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(ringColor.copy(alpha = 0.22f))
                                                        .border(2.2.dp, ringColor, CircleShape)
                                                ) {
                                                    Text(
                                                        text = friend.displayName.take(2).uppercase(Locale.US),
                                                        color = tokens.palette.ink,
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 15.sp
                                                    )
                                                }
                                                Text(
                                                    text = friend.displayName,
                                                    color = tokens.palette.ink,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    softWrap = false,
                                                )
                                                Text(
                                                    text = friend.nowPlayingTitle.ifBlank { "Idle" },
                                                    color = tokens.palette.inkMuted,
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "social_search_bar") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search listeners, @handles, genres...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        items(filtered, key = { "prof_${it.handle}" }) { prof ->
                            val accent = Color(prof.accentHex)
                            val compat = BounzeSocialEngine.computeTasteCompatibility(prof, state.myProfile.favoriteGenres)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                    .clickable { inspectingProfileHandle = prof.handle }
                                    .padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.24f))
                                        .border(2.dp, accent, CircleShape)
                                ) {
                                    Text(
                                        text = prof.displayName.take(2).uppercase(Locale.US),
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = prof.displayName,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        if (prof.isVerifiedCreator) {
                                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = "${prof.handle} · $compat% taste match",
                                        color = tokens.palette.inkMuted,
                                        fontSize = 11.sp
                                    )
                                    if (prof.nowPlayingTitle.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "${prof.nowPlayingTitle} — ${prof.nowPlayingArtist}",
                                                color = tokens.palette.ink.copy(alpha = 0.85f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                                    val followBg by animateColorAsState(
                                        if (prof.isFollowed) tokens.palette.surface2 else tokens.palette.accent,
                                        label = "follow_btn"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(followBg)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                BounzeSocialEngine.toggleFollow(context, prof.handle)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (prof.isFollowed) "Following" else "Follow",
                                            color = if (prof.isFollowed) tokens.palette.ink else tokens.palette.onAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = "Chat →",
                                        color = tokens.palette.accent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            val th = BounzeSocialEngine.openOrCreateThreadForProfile(context, prof.handle)
                                            if (th != null) {
                                                activeTab = 1
                                                activeChatThreadId = th.id
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.threads, key = { it.id }) { thread ->
                            val peer = state.profiles.firstOrNull { it.handle.equals(thread.peerHandle, true) }
                            val accent = Color(peer?.accentHex ?: 0xFF38BDF8L)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                    .clickable {
                                        BounzeSocialEngine.markThreadRead(context, thread.id)
                                        activeChatThreadId = thread.id
                                    }
                                    .padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.24f))
                                        .border(2.dp, accent, CircleShape)
                                ) {
                                    Text(
                                        text = thread.peerName.take(2).uppercase(Locale.US),
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = thread.peerName,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = BounzeSocialEngine.formatRelativeTime(thread.lastTimestampMs),
                                            color = tokens.palette.inkMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Text(
                                        text = thread.lastMessagePreview.ifBlank { "Send unlimited messages, tracks & stickers!" },
                                        color = tokens.palette.inkMuted,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (thread.unreadCount > 0) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.accent)
                                    ) {
                                        Text(
                                            text = thread.unreadCount.toString(),
                                            color = tokens.palette.onAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    var editName by remember(state.myProfile.displayName) { mutableStateOf(state.myProfile.displayName) }
                    var editHandle by remember(state.myProfile.handle) { mutableStateOf(state.myProfile.handle) }
                    var editBio by remember(state.myProfile.bio) { mutableStateOf(state.myProfile.bio) }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 110.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.palette.accent.copy(alpha = 0.22f), tokens.palette.surface)
                                    )
                                )
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                BounzeInteractiveMascotStageCompanion(
                                    defaultMood = BounzyMood.CELEBRATE,
                                    accentColor = tokens.palette.accent,
                                    secondaryColor = tokens.palette.accent2,
                                    size = 58.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(state.myProfile.displayName, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                    Text(state.myProfile.handle, color = tokens.palette.inkMuted, fontSize = 12.sp)
                                    Text(
                                        "${state.myProfile.followersCount} Followers · ${state.profiles.count { it.isFollowed }} Following",
                                        color = tokens.palette.accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (currentTrack != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface2)
                                        .padding(10.dp)
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Now Playing: ${currentTrack.title} — ${currentTrack.artist}",
                                        color = tokens.palette.ink,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.accent)
                                    .clickable {
                                        val shareCode = BounzeSocialEngine.buildMyShareableProfileCode(state.myProfile.displayName, currentTrack)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Follow me on BOUNZE! $shareCode")
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, "Share BOUNZE! Profile")) }
                                    }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(16.dp))
                                    Text("SHARE MY PROFILE CODE", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editHandle,
                            onValueChange = { editHandle = it },
                            label = { Text("Handle (@name)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it },
                            label = { Text("Bio (Unlimited length)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Public Playlists Showcase right on My Profile (Apple Music / Spotify style!)
                        val autoPublicPlaylists = remember(tracks) {
                            val favs = tracks.filter { it.isFavorite }
                            val hiRes = tracks.filter { it.codec.contains("FLAC", true) || it.bitDepth >= 24 }
                            val byGenre = tracks.groupBy { it.genre.ifBlank { "Studio Mix" } }
                                .entries.sortedByDescending { it.value.size }.take(3)
                            buildList {
                                if (favs.isNotEmpty()) add(Triple("Favorites Vault", favs, Color(0xFFFF4D8D)))
                                if (hiRes.isNotEmpty()) add(Triple("Hi-Res Lossless Crate", hiRes, Color(0xFF38BDF8)))
                                byGenre.forEachIndexed { i, (g, list) ->
                                    val c = listOf(Color(0xFFCCFF00), Color(0xFFA78BFA), Color(0xFF34D399))[i % 3]
                                    add(Triple("$g Essentials", list, c))
                                }
                            }
                        }
                        if (autoPublicPlaylists.isNotEmpty()) {
                            Text(
                                text = "MY PUBLIC PLAYLISTS",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(autoPublicPlaylists) { (plTitle, plTracks, plColor) ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .width(136.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.4.dp, plColor.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                            .clickable {
                                                val first = plTracks.firstOrNull()
                                                if (first != null) onPlaySharedTrack(first.id, first.title, first.artist)
                                            }
                                            .padding(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(Brush.linearGradient(listOf(plColor.copy(alpha = 0.35f), Color(0xFF141826))))
                                        ) {
                                            val art = plTracks.firstOrNull { !it.artUri.isNullOrBlank() }?.artUri
                                            if (!art.isNullOrBlank()) {
                                                AsyncImage(model = art, contentDescription = plTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = plColor, modifier = Modifier.size(30.dp))
                                            }
                                        }
                                        Text(plTitle, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        Text("${plTracks.size} tracks · Public", color = tokens.palette.inkMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .clickable {
                                    BounzeSocialEngine.updateMyProfile(
                                        context = context,
                                        displayName = editName,
                                        handle = editHandle,
                                        bio = editBio,
                                        favoriteGenres = state.myProfile.favoriteGenres
                                    )
                                    onShowToast("Profile saved!")
                                }
                        ) {
                            Text("SAVE PROFILE", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BounzeListenerProfileDetailView(
    profile: BounzeListenerProfile,
    compatibilityPct: Int,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenChat: () -> Unit,
    onPlayTrack: (BounzeSharedTrackAttachment) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val accent = Color(profile.accentHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                Text("Back", color = tokens.palette.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Text("$compatibilityPct% Taste Match", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }

        // Hero Banner
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), tokens.palette.surface)))
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.30f))
                        .border(2.5.dp, accent, CircleShape)
                ) {
                    Text(
                        text = profile.displayName.take(2).uppercase(Locale.US),
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(profile.displayName, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        if (profile.isVerifiedCreator) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(profile.handle, color = tokens.palette.inkMuted, fontSize = 12.5.sp)
                    Text("${profile.followersCount} Followers · ${profile.followingCount} Following", color = tokens.palette.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (profile.bio.isNotBlank()) {
                Text(profile.bio, color = tokens.palette.ink.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 19.sp)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                profile.favoriteGenres.forEach { genre ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(genre, color = tokens.palette.ink, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (profile.isFollowed) tokens.palette.surface2 else tokens.palette.accent)
                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleFollow)
                ) {
                    Text(
                        text = if (profile.isFollowed) "FOLLOWING ✓" else "+ FOLLOW",
                        color = if (profile.isFollowed) tokens.palette.ink else tokens.palette.onAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface)
                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenChat)
                ) {
                    Text("MESSAGE", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (profile.pinnedTracks.isNotEmpty()) {
            Text("PINNED TRACKS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            profile.pinnedTracks.forEach { att ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .clickable { onPlayTrack(att) }
                        .padding(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.25f))
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(att.title, color = tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text("${att.artist} · ${att.codecBadge}", color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (profile.publicPlaylists.isNotEmpty()) {
            Text("PUBLIC PLAYLISTS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            profile.publicPlaylists.forEach { pl ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(1.4.dp, Color(pl.accentHex).copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(pl.title, color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("${pl.trackCount} tracks · ${pl.moodTag}", color = tokens.palette.inkMuted, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(pl.accentHex))
                }
            }
        }
    }
}

@Composable
private fun BounzeUnlimitedChatRoomView(
    thread: BounzeChatThread,
    messages: List<BounzeChatMessage>,
    peerProfile: BounzeListenerProfile?,
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    syncStatus: com.example.orng.social.BounzeRelaySyncStatus,
    onBack: () -> Unit,
    onOpenPeerProfile: () -> Unit,
    onSendMessage: (text: String, attachedTrack: BounzeSharedTrackAttachment?, stickerMoodName: String?, replyPreview: String?) -> Unit,
    onToggleReaction: (messageId: String, reactionTag: String) -> Unit,
    onSyncRelay: () -> Unit,
    onPlaySharedTrack: (trackId: String, title: String, artist: String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val listState = rememberLazyListState()
    var composerText by remember { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(false) }
    var musicFilter by remember { mutableStateOf("") }
    var replyPreview by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.lastIndex) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Chat Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.palette.surface)
                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = tokens.palette.ink,
                modifier = Modifier.size(22.dp).clickable(onClick = onBack)
            )
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenPeerProfile)) {
                Text(thread.peerName, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black)
                Text(
                    text = "${thread.peerHandle} · Relay #${thread.relayCode}",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .clickable(onClick = onSyncRelay)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Sync Live", tint = tokens.palette.accent, modifier = Modifier.size(14.dp))
                    Text(if (syncStatus.isSyncing) "SYNC..." else "LIVE SYNC", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Messages Stream
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(messages, key = { it.id }) { msg ->
                val align = if (msg.isFromMe) Alignment.End else Alignment.Start
                val bubbleBg = if (msg.isFromMe) tokens.palette.accent else tokens.palette.surface
                val bubbleInk = if (msg.isFromMe) tokens.palette.onAccent else tokens.palette.ink

                Column(
                    horizontalAlignment = align,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isFromMe) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isFromMe) 4.dp else 18.dp
                                )
                            )
                            .background(bubbleBg)
                            .border(1.3.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                            .clickable { replyPreview = msg.text.ifBlank { msg.attachedTrack?.title ?: "Sticker" }.take(60) }
                            .padding(12.dp)
                    ) {
                        if (!msg.replyPreview.isNullOrBlank()) {
                            Text(
                                text = "↩ ${msg.replyPreview}",
                                color = bubbleInk.copy(alpha = 0.72f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }

                        // Animated Bounzy Sticker Bubble
                        if (!msg.stickerMoodName.isNullOrBlank()) {
                            val mood = BounzyMood.values().firstOrNull { it.name == msg.stickerMoodName } ?: BounzyMood.HAPPY_BOUNCE
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.14f))
                                    .padding(6.dp)
                            ) {
                                BounzeMascotCanvas(
                                    mood = mood,
                                    accentColor = tokens.palette.accent,
                                    secondaryColor = tokens.palette.accent2,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Playable Shared Music Card inside Chat!
                        msg.attachedTrack?.let { att ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (msg.isFromMe) Color.Black.copy(alpha = 0.16f) else tokens.palette.surface2)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onPlaySharedTrack(att.trackId, att.title, att.artist)
                                    }
                                    .padding(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF141826))
                                ) {
                                    if (att.artUri.isNotBlank()) {
                                        AsyncImage(
                                            model = att.artUri,
                                            contentDescription = att.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.title, color = bubbleInk, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Text(att.artist, color = bubbleInk.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Text("${att.codecBadge} · Tap to play", color = bubbleInk.copy(alpha = 0.7f), fontFamily = tokens.monoFont, fontSize = 9.sp)
                                }
                            }
                        }

                        // Unlimited-Length Message Text!
                        if (msg.text.isNotBlank()) {
                            Text(
                                text = msg.text,
                                color = bubbleInk,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("LOVE", "FIRE", "VIBE").forEach { tag ->
                                    val active = msg.reactions.contains(tag)
                                    Text(
                                        text = if (active) "★ $tag" else tag,
                                        color = bubbleInk.copy(alpha = if (active) 1f else 0.55f),
                                        fontFamily = tokens.monoFont,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.clickable { onToggleReaction(msg.id, tag) }
                                    )
                                }
                            }
                            Text(
                                text = BounzeSocialEngine.formatChatClock(msg.timestampMs),
                                color = bubbleInk.copy(alpha = 0.65f),
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Animated Sticker Drawer
        AnimatedVisibility(visible = showStickerTray) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                items(chatStickerMoods) { (mood, label) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSendMessage("", null, mood.name, replyPreview)
                                replyPreview = null
                                showStickerTray = false
                            }
                            .padding(8.dp)
                    ) {
                        BounzeMascotCanvas(
                            mood = mood,
                            accentColor = tokens.palette.accent,
                            secondaryColor = tokens.palette.accent2,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(label, color = tokens.palette.ink, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Send Music Picker Drawer
        AnimatedVisibility(visible = showMusicPicker) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SEND A TRACK TO CHAT", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp).clickable { showMusicPicker = false })
                }
                if (currentTrack != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.accent.copy(alpha = 0.22f))
                            .clickable {
                                onSendMessage(composerText.trim(), BounzeSocialEngine.trackToAttachment(currentTrack), null, replyPreview)
                                composerText = ""
                                replyPreview = null
                                showMusicPicker = false
                                onShowToast("Sent ${currentTrack.title}")
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text("Now Playing: ${currentTrack.title} — ${currentTrack.artist}", color = tokens.palette.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                        Text("SEND", color = tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
                OutlinedTextField(
                    value = musicFilter,
                    onValueChange = { musicFilter = it },
                    placeholder = { Text("Filter your library tracks...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val matching = remember(tracks, musicFilter) {
                    val q = musicFilter.trim().lowercase(Locale.US)
                    tracks.filter { q.isBlank() || it.title.lowercase(Locale.US).contains(q) || it.artist.lowercase(Locale.US).contains(q) }.take(25)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    items(matching, key = { it.id }) { tr ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.surface2)
                                .clickable {
                                    onSendMessage(composerText.trim(), BounzeSocialEngine.trackToAttachment(tr), null, replyPreview)
                                    composerText = ""
                                    replyPreview = null
                                    showMusicPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("${tr.title} — ${tr.artist}", color = tokens.palette.ink, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                            Icon(Icons.Rounded.Send, contentDescription = "Send", tint = tokens.palette.accent, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // Reply Banner
        if (!replyPreview.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Replying to: $replyPreview", color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = tokens.palette.inkMuted, modifier = Modifier.size(15.dp).clickable { replyPreview = null })
            }
        }

        // Unlimited-Character Multi-Line Composer Bar
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (showMusicPicker) tokens.palette.accent else tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                    .clickable {
                        showMusicPicker = !showMusicPicker
                        if (showMusicPicker) showStickerTray = false
                    }
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = "Send Music", tint = if (showMusicPicker) tokens.palette.onAccent else tokens.palette.ink, modifier = Modifier.size(20.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (showStickerTray) tokens.palette.accent else tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                    .clickable {
                        showStickerTray = !showStickerTray
                        if (showStickerTray) showMusicPicker = false
                    }
            ) {
                Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Stickers", tint = if (showStickerTray) tokens.palette.onAccent else tokens.palette.ink, modifier = Modifier.size(20.dp))
            }
            OutlinedTextField(
                value = composerText,
                onValueChange = { composerText = it }, // UNLIMITED characters — zero cap!
                placeholder = { Text("Message (unlimited characters)...") },
                maxLines = 5,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.accent)
                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                    .clickable {
                        val trimmed = composerText.trim()
                        if (trimmed.isNotBlank()) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSendMessage(trimmed, null, null, replyPreview)
                            composerText = ""
                            replyPreview = null
                        }
                    }
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Send", tint = tokens.palette.onAccent, modifier = Modifier.size(20.dp))
            }
        }
        if (composerText.length > 200) {
            Text(
                text = "${composerText.length} characters · Unlimited mode active",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp
            )
        }
    }
}
