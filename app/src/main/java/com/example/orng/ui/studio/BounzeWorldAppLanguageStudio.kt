package com.example.orng.ui.studio

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.lyrics.BounzeWorldLanguagesAndTransliterationRegistry
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.ui.BounzeLocalizedStrings
import com.example.orng.ui.resolveBounzeLocalizedStrings
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

/**
 * Dynamic 1,406+ World Languages App-Wide UI Translator & Cache Engine.
 * Instant 0ms native tables for our 29 flagship languages, and on-demand cached translation
 * across ALL 1,406+ languages in [BounzeWorldLanguagesAndTransliterationRegistry]!
 */
object BounzeDynamicWorldLanguageEngine {
    private const val PREF_NAME = "bounze_dynamic_app_locale_cache_v1"

    fun loadCachedOrBuiltIn(context: Context, langCode: String): BounzeLocalizedStrings {
        val base = resolveBounzeLocalizedStrings(langCode)
        val norm = langCode.trim().lowercase(Locale.ROOT)
        if (norm.isBlank() || norm == "system" || base.langCode.equals(norm, true) || norm.startsWith(base.langCode)) {
            return base
        }
        val raw = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("lang_$norm", null) ?: return base
        return runCatching {
            val o = JSONObject(raw)
            base.copy(
                langCode = norm,
                navLibrary = o.optString("navLibrary", base.navLibrary),
                navHub = o.optString("navHub", base.navHub),
                navEqualizer = o.optString("navEqualizer", base.navEqualizer),
                navSearch = o.optString("navSearch", base.navSearch),
                navExplore = o.optString("navExplore", base.navExplore),
                settingsTitle = o.optString("settingsTitle", base.settingsTitle),
                eqTabMain = o.optString("eqTabMain", base.eqTabMain),
                eqTabEffects = o.optString("eqTabEffects", base.eqTabEffects),
                eqTabFocus = o.optString("eqTabFocus", base.eqTabFocus),
                nowPlayingQueue = o.optString("nowPlayingQueue", base.nowPlayingQueue),
                nowPlayingLyrics = o.optString("nowPlayingLyrics", base.nowPlayingLyrics),
                nowPlayingUpNext = o.optString("nowPlayingUpNext", base.nowPlayingUpNext),
                queueFamiliar = o.optString("queueFamiliar", base.queueFamiliar),
                queueDiscovery = o.optString("queueDiscovery", base.queueDiscovery),
                queueMix = o.optString("queueMix", base.queueMix),
                queueAutoplay = o.optString("queueAutoplay", base.queueAutoplay),
                actionPlay = o.optString("actionPlay", base.actionPlay),
                actionPause = o.optString("actionPause", base.actionPause),
                actionShuffle = o.optString("actionShuffle", base.actionShuffle),
                actionRepeat = o.optString("actionRepeat", base.actionRepeat),
                actionSave = o.optString("actionSave", base.actionSave),
                actionCancel = o.optString("actionCancel", base.actionCancel),
                actionDone = o.optString("actionDone", base.actionDone),
                actionSearchHint = o.optString("actionSearchHint", base.actionSearchHint),
                sectionRecentlyPlayed = o.optString("sectionRecentlyPlayed", base.sectionRecentlyPlayed),
                sectionFavorites = o.optString("sectionFavorites", base.sectionFavorites),
                sectionPlaylists = o.optString("sectionPlaylists", base.sectionPlaylists),
                sectionAlbums = o.optString("sectionAlbums", base.sectionAlbums),
                sectionArtists = o.optString("sectionArtists", base.sectionArtists),
                sectionTracks = o.optString("sectionTracks", base.sectionTracks),
                sectionFolders = o.optString("sectionFolders", base.sectionFolders),
                hubQuickPicks = o.optString("hubQuickPicks", base.hubQuickPicks),
                hubListenAgain = o.optString("hubListenAgain", base.hubListenAgain),
                hubForgottenFavorites = o.optString("hubForgottenFavorites", base.hubForgottenFavorites),
                hubNewReleases = o.optString("hubNewReleases", base.hubNewReleases),
                exploreTitle = o.optString("exploreTitle", base.exploreTitle),
                exploreSubtitle = o.optString("exploreSubtitle", base.exploreSubtitle),
                widgetsStudioTitle = o.optString("widgetsStudioTitle", base.widgetsStudioTitle),
                oneUiPreviewTitle = o.optString("oneUiPreviewTitle", base.oneUiPreviewTitle),
                appLanguageLabel = o.optString("appLanguageLabel", base.appLanguageLabel),
                startScreenLabel = o.optString("startScreenLabel", base.startScreenLabel),
                startLibraryFirst = o.optString("startLibraryFirst", base.startLibraryFirst),
                startOnlineFirst = o.optString("startOnlineFirst", base.startOnlineFirst)
            )
        }.getOrDefault(base)
    }

    suspend fun translateAndCacheForLanguage(
        context: Context,
        langCode: String
    ): BounzeLocalizedStrings = withContext(Dispatchers.IO) {
        val norm = langCode.trim().lowercase(Locale.ROOT)
        val builtIn = resolveBounzeLocalizedStrings(norm)
        if (norm.isBlank() || norm == "system" || norm == "en" || builtIn.langCode.equals(norm, true)) {
            return@withContext builtIn
        }
        val existing = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("lang_v2_$norm", null)
        if (!existing.isNullOrBlank()) {
            return@withContext loadCachedOrBuiltIn(context, norm)
        }

        val pairs = listOf(
            "navLibrary" to "Library",
            "navHub" to "Hub",
            "navEqualizer" to "Equalizer",
            "navSearch" to "Search",
            "navExplore" to "Explore",
            "settingsTitle" to "Settings",
            "eqTabMain" to "EQ",
            "eqTabEffects" to "Effects",
            "eqTabFocus" to "Focus",
            "nowPlayingQueue" to "Queue",
            "nowPlayingLyrics" to "Lyrics",
            "nowPlayingUpNext" to "Up Next",
            "queueFamiliar" to "Familiar",
            "queueDiscovery" to "Discovery",
            "queueMix" to "Mix",
            "queueAutoplay" to "Autoplay",
            "actionPlay" to "Play",
            "actionPause" to "Pause",
            "actionShuffle" to "Shuffle",
            "actionRepeat" to "Repeat",
            "actionSave" to "Save",
            "actionCancel" to "Cancel",
            "actionDone" to "Done",
            "actionSearchHint" to "Songs, albums, artists, lyrics...",
            "sectionRecentlyPlayed" to "Recently Played",
            "sectionFavorites" to "Favorites",
            "sectionPlaylists" to "Playlists",
            "sectionAlbums" to "Albums",
            "sectionArtists" to "Artists",
            "sectionTracks" to "Songs",
            "sectionFolders" to "Folders",
            "hubQuickPicks" to "Quick Picks",
            "hubListenAgain" to "Listen Again",
            "hubForgottenFavorites" to "Forgotten Favorites",
            "hubNewReleases" to "New Releases",
            "exploreTitle" to "Explore",
            "exploreSubtitle" to "Studio, radio, sessions & arcades",
            "widgetsStudioTitle" to "Widget Studio",
            "oneUiPreviewTitle" to "One UI Home & Lock Preview",
            "appLanguageLabel" to "App Language",
            "startScreenLabel" to "Starting Experience",
            "startLibraryFirst" to "Local Library First",
            "startOnlineFirst" to "Online Hub First"
        )
        val translatedMap = coroutineScope {
            pairs.map { (key, en) ->
                async {
                    val tr = runCatching {
                        LyricsTranslator.translateSingleLine(en, "en", norm)
                    }.getOrDefault("").trim()
                    key to tr.ifBlank { en }
                }
            }.awaitAll().toMap()
        }

        val json = JSONObject().apply {
            translatedMap.forEach { (k, v) -> put(k, v) }
        }
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("lang_$norm", json.toString())
            .putString("lang_v2_$norm", "1")
            .apply()

        loadCachedOrBuiltIn(context, norm)
    }
}

/**
 * Searchable Modal Picker for ALL 1,406+ World Languages in BOUNZE!
 * Accessible from both Settings -> App Language and Welcome Walkthrough!
 */
@Composable
fun BounzeAllWorldLanguagesPickerDialog(
    selectedLangCode: String,
    onSelectLanguage: (code: String, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var query by remember { mutableStateOf("") }
    val totalCount = remember { BounzeWorldLanguagesAndTransliterationRegistry.totalCount }
    val results = remember(query) {
        BounzeWorldLanguagesAndTransliterationRegistry.search(query, limit = 180)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(620.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "ALL $totalCount+ APP LANGUAGES",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "Instant native packs + cached dynamic UI translation",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface2)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search any language, dialect, script or region...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                item(key = "sys_default") {
                    val isSys = selectedLangCode.isBlank() || selectedLangCode.equals("system", true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSys) tokens.palette.accent else tokens.palette.surface2)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectLanguage("system", "System Default")
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "System Default (Auto)",
                            color = if (isSys) tokens.palette.onAccent else tokens.palette.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                        if (isSys) Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                    }
                }

                items(results, key = { "${it.isoCode}_${it.englishName}" }) { lang ->
                    val selected = selectedLangCode.equals(lang.isoCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) tokens.palette.accent else tokens.palette.surface2)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectLanguage(lang.isoCode, lang.nativeName.ifBlank { lang.englishName })
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lang.nativeName.ifBlank { lang.englishName }} (${lang.englishName})",
                                color = if (selected) tokens.palette.onAccent else tokens.palette.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = "${lang.isoCode.uppercase(Locale.US)} · ${lang.region} · ${lang.scriptFamily}",
                                color = if (selected) tokens.palette.onAccent.copy(alpha = 0.8f) else tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
