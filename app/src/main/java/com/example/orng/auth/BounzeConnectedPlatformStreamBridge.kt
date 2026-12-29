package com.example.orng.auth

import android.content.Context
import android.util.Base64
import com.example.orng.online.AudioResolutionQuery
import com.example.orng.online.BounzeHiResLosslessResolver
import com.example.orng.online.BounzeMultiSourceAudioResolver
import com.example.orng.online.ResolvedAudioStream
import com.example.orng.online.YouTubePersonalLibraryClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.min

object BounzeConnectedPlatformStreamBridge {

    private const val PREFS_NAME = "bounze_platform_full_sync_v1"
    private const val KEY_BUNDLE_PREFIX = "bundle_json_"
    private const val KEY_PLAYLIST_PREFIX = "playlist_json_"
    private const val BUNDLE_TTL_MS = 10L * 60L * 1000L
    private const val PLAYLIST_TTL_MS = 15L * 60L * 1000L
    private const val STREAM_CACHE_TTL_MS = 25L * 60L * 1000L
    private const val TOKEN_CACHE_TTL_MS = 45L * 60L * 1000L
    private const val APPLE_DEV_TOKEN_TTL_MS = 6L * 60L * 60L * 1000L
    private const val SOUNDCLOUD_CLIENT_ID_TTL_MS = 12L * 60L * 60L * 1000L
    private const val QOBUZ_APP_CRED_TTL_MS = 12L * 60L * 60L * 1000L

    private const val DESKTOP_BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
    private const val MOBILE_BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
    private const val JSON_MEDIA_TYPE = "application/json; charset=utf-8"

    data class PlatformSyncedTrack(
        val id: String,
        val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val coverUrl: String,
        val isrc: String = "",
        val directStreamUrl: String? = null,
        val previewUrl: String? = null,
        val codecHint: String = "LOSSLESS",
        val sourceUri: String = "",
    )

    data class PlatformSyncedPlaylist(
        val id: String,
        val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val title: String,
        val description: String,
        val coverUrl: String,
        val trackCount: Int,
        val tracks: List<PlatformSyncedTrack> = emptyList(),
        val ownerName: String = "",
        val isLibraryCollection: Boolean = false,
    )

    data class PlatformFullAccountSyncBundle(
        val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val accountName: String,
        val avatarUrl: String = "",
        val playlists: List<PlatformSyncedPlaylist> = emptyList(),
        val likedTracks: List<PlatformSyncedTrack> = emptyList(),
        val recentlyPlayed: List<PlatformSyncedTrack> = emptyList(),
        val heavyRotationOrTop: List<PlatformSyncedTrack> = emptyList(),
        val syncedAtMs: Long = System.currentTimeMillis(),
        val hasDirectStreamCapability: Boolean = false,
        val statusLabel: String = "Synced",
    )

    data class PlatformResolvedPlayableStream(
        val streamUrl: String,
        val headers: Map<String, String> = emptyMap(),
        val codecLabel: String,
        val bitrateKbps: Int,
        val isLossless: Boolean,
        val sourcePlatform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val resolvedVia: String,
    )

    private data class CachedStreamEntry(
        val stream: PlatformResolvedPlayableStream,
        val expiresAtMs: Long,
    )

    private data class CachedPlaylistEntry(
        val tracks: List<PlatformSyncedTrack>,
        val expiresAtMs: Long,
    )

    private data class CachedStringValue(
        val value: String,
        val expiresAtMs: Long,
    )

    private data class CachedQobuzAppCredentials(
        val appId: String,
        val appSecret: String,
        val expiresAtMs: Long,
    )

    private data class ResolvedPlatformCredentials(
        val platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        val username: String,
        val primaryToken: String,
        val cookieHeader: String,
        val serverUrl: String,
    ) {
        fun isEmpty(): Boolean = primaryToken.isBlank() && cookieHeader.isBlank() && username.isBlank() && serverUrl.isBlank()
    }

    private data class HttpResponsePayload(
        val code: Int,
        val body: String,
        val headers: Map<String, String>,
        val finalUrl: String,
    ) {
        val isSuccessful: Boolean get() = code in 200..299
    }

    private data class TidalSessionContext(
        val bearerToken: String,
        val userId: String,
        val countryCode: String,
        val sessionId: String,
        val clientToken: String,
    )

    private data class DeezerGwContext(
        val arl: String,
        val cookieHeader: String,
        val apiToken: String,
        val userId: String,
        val userName: String,
        val avatarUrl: String,
        val licenseToken: String,
        val supportsLossless: Boolean,
    )

    private val _bundlesByPlatform =
        MutableStateFlow<Map<BounzeMultiPlatformSyncEngine.SyncPlatform, PlatformFullAccountSyncBundle>>(emptyMap())
    val bundlesByPlatform: StateFlow<Map<BounzeMultiPlatformSyncEngine.SyncPlatform, PlatformFullAccountSyncBundle>> =
        _bundlesByPlatform.asStateFlow()

    private val _activeSyncPlatforms =
        MutableStateFlow<Set<BounzeMultiPlatformSyncEngine.SyncPlatform>>(emptySet())
    val activeSyncPlatforms: StateFlow<Set<BounzeMultiPlatformSyncEngine.SyncPlatform>> =
        _activeSyncPlatforms.asStateFlow()

    private val platformMutexes =
        ConcurrentHashMap<BounzeMultiPlatformSyncEngine.SyncPlatform, Mutex>()
    private val resolvedStreamCache = ConcurrentHashMap<String, CachedStreamEntry>()
    private val playlistTracksCache = ConcurrentHashMap<String, CachedPlaylistEntry>()
    private val spotifyBearerCache = ConcurrentHashMap<String, CachedStringValue>()
    private val tidalSessionCache = ConcurrentHashMap<String, Pair<TidalSessionContext, Long>>()
    private val deezerContextCache = ConcurrentHashMap<String, Pair<DeezerGwContext, Long>>()

    @Volatile
    private var cachedAppleDevToken: CachedStringValue? = null
    private val appleDevTokenLock = Any()

    @Volatile
    private var cachedSoundCloudClientId: CachedStringValue? = null
    private val soundCloudClientIdLock = Any()

    @Volatile
    private var cachedQobuzAppCredentials: CachedQobuzAppCredentials? = null
    private val qobuzCredsLock = Any()

    private val secureRandom = SecureRandom()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(28, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun loadCachedBundles(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = linkedMapOf<BounzeMultiPlatformSyncEngine.SyncPlatform, PlatformFullAccountSyncBundle>()
        for (platform in BounzeMultiPlatformSyncEngine.SyncPlatform.entries) {
            val raw = prefs.getString(KEY_BUNDLE_PREFIX + platform.id, null) ?: continue
            val parsed = runCatching { deserializeBundle(JSONObject(raw), platform) }.getOrNull() ?: continue
            loaded[platform] = parsed
        }
        if (loaded.isNotEmpty()) {
            val merged = _bundlesByPlatform.value.toMutableMap()
            loaded.forEach { (plat, bundle) ->
                val existing = merged[plat]
                if (existing == null || bundle.syncedAtMs >= existing.syncedAtMs) {
                    merged[plat] = bundle
                }
            }
            _bundlesByPlatform.value = merged
        }
    }

    fun clearPlatformCache(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().remove(KEY_BUNDLE_PREFIX + platform.id)
        prefs.all.keys
            .filter { it.startsWith("${KEY_PLAYLIST_PREFIX}${platform.id}_") }
            .forEach { editor.remove(it) }
        editor.apply()

        val next = _bundlesByPlatform.value.toMutableMap()
        next.remove(platform)
        _bundlesByPlatform.value = next

        playlistTracksCache.keys.removeIf { it.startsWith("${platform.id}:") }
        resolvedStreamCache.keys.removeIf { it.startsWith("${platform.id}:") }
    }

    suspend fun syncFullPlatformAccount(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        forceRefresh: Boolean = false,
    ): Result<PlatformFullAccountSyncBundle> = withContext(Dispatchers.IO) {
        val mutex = platformMutexes.computeIfAbsent(platform) { Mutex() }
        mutex.withLock {
            val existing = _bundlesByPlatform.value[platform] ?: loadSingleCachedBundle(context, platform)
            val now = System.currentTimeMillis()
            if (!forceRefresh && existing != null && (now - existing.syncedAtMs) < BUNDLE_TTL_MS) {
                val hasData = existing.playlists.isNotEmpty() ||
                    existing.likedTracks.isNotEmpty() ||
                    existing.recentlyPlayed.isNotEmpty() ||
                    existing.heavyRotationOrTop.isNotEmpty()
                if (hasData) {
                    putBundleInMemory(existing)
                    return@withLock Result.success(existing)
                }
            }

            markSyncActive(platform, active = true)
            try {
                if (BounzeMultiPlatformSyncEngine.accounts.value.isEmpty()) {
                    BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
                }
                val creds = resolveCredentials(context, platform)
                if (creds.isEmpty()) {
                    return@withLock Result.failure(
                        IllegalStateException("No authenticated session found for ${platform.displayName}")
                    )
                }

                val synced = when (platform) {
                    BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC ->
                        syncAppleMusicAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY ->
                        syncSpotifyAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL ->
                        syncTidalAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ ->
                        syncQobuzAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER ->
                        syncDeezerAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD ->
                        syncSoundCloudAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC ->
                        syncYouTubeMusicAccount(context, creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE ->
                        syncNetEaseAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC ->
                        syncQqMusicAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM ->
                        syncLastFmAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ ->
                        syncListenBrainzAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN ->
                        syncJioSaavnAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME ->
                        syncOpenSubsonicAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN ->
                        syncJellyfinAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX ->
                        syncPlexAccount(creds)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF ->
                        syncAudiobookshelfAccount(creds)
                }

                if (synced == null) {
                    if (existing != null) {
                        val degraded = existing.copy(statusLabel = "Cached (refresh unavailable)")
                        putBundleInMemory(degraded)
                        return@withLock Result.success(degraded)
                    }
                    return@withLock Result.failure(
                        IllegalStateException("Failed to sync ${platform.displayName} library. Re-authenticate or check connectivity.")
                    )
                }

                val mergedBundle = mergeExistingHydratedPlaylists(synced, existing)
                putBundleInMemory(mergedBundle)
                persistSingleBundle(context, mergedBundle)
                Result.success(mergedBundle)
            } catch (t: Throwable) {
                if (existing != null) {
                    Result.success(existing.copy(statusLabel = "Cached (${t.message ?: "offline"})"))
                } else {
                    Result.failure(t)
                }
            } finally {
                markSyncActive(platform, active = false)
            }
        }
    }

    suspend fun fetchPlaylistTracks(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        playlistId: String,
    ): Result<List<PlatformSyncedTrack>> = withContext(Dispatchers.IO) {
        val cleanId = playlistId.trim()
        if (cleanId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Playlist ID cannot be blank"))
        }

        val cacheKey = "${platform.id}:$cleanId"
        val now = System.currentTimeMillis()
        playlistTracksCache[cacheKey]?.let { cached ->
            if (now < cached.expiresAtMs && cached.tracks.isNotEmpty()) {
                return@withContext Result.success(cached.tracks)
            }
        }

        val bundlePlaylist = _bundlesByPlatform.value[platform]
            ?.playlists
            ?.firstOrNull { it.id == cleanId }
        if (bundlePlaylist != null && bundlePlaylist.tracks.isNotEmpty() &&
            (now - (_bundlesByPlatform.value[platform]?.syncedAtMs ?: 0L)) < PLAYLIST_TTL_MS
        ) {
            playlistTracksCache[cacheKey] = CachedPlaylistEntry(bundlePlaylist.tracks, now + PLAYLIST_TTL_MS)
            return@withContext Result.success(bundlePlaylist.tracks)
        }

        runCatching {
            if (BounzeMultiPlatformSyncEngine.accounts.value.isEmpty()) {
                BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
            }
            val creds = resolveCredentials(context, platform)
            if (creds.isEmpty()) {
                throw IllegalStateException("No credentials available for ${platform.displayName}")
            }

            val fetched = when (platform) {
                BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC ->
                    fetchAppleMusicPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY ->
                    fetchSpotifyPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL ->
                    fetchTidalPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ ->
                    fetchQobuzPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER ->
                    fetchDeezerPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD ->
                    fetchSoundCloudPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC ->
                    fetchYouTubeMusicPlaylistTracks(context, creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE ->
                    fetchNetEasePlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC ->
                    fetchQqMusicPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ ->
                    fetchListenBrainzPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN ->
                    fetchJioSaavnPlaylistTracks(cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME ->
                    fetchOpenSubsonicPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN ->
                    fetchJellyfinPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX ->
                    fetchPlexPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF ->
                    fetchAudiobookshelfPlaylistTracks(creds, cleanId)
                BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM ->
                    emptyList()
            }

            val deduped = dedupeTracks(fetched)
            if (deduped.isNotEmpty()) {
                playlistTracksCache[cacheKey] = CachedPlaylistEntry(deduped, now + PLAYLIST_TTL_MS)
                persistPlaylistTracks(context, platform, cleanId, deduped)
                updatePlaylistTracksInBundle(context, platform, cleanId, deduped)
                deduped
            } else {
                val diskFallback = loadPersistedPlaylistTracks(context, platform, cleanId)
                if (diskFallback.isNotEmpty()) diskFallback else bundlePlaylist?.tracks.orEmpty()
            }
        }
    }

    suspend fun resolvePlayableStreamForPlatformTrack(
        context: Context,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? = withContext(Dispatchers.IO) {
        val cacheKey = buildStreamCacheKey(track)
        val now = System.currentTimeMillis()
        resolvedStreamCache[cacheKey]?.let { entry ->
            if (now < entry.expiresAtMs && entry.stream.streamUrl.isNotBlank()) {
                return@withContext entry.stream
            }
        }

        if (BounzeMultiPlatformSyncEngine.accounts.value.isEmpty()) {
            BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
        }
        val creds = resolveCredentials(context, track.platform)

        var resolved: PlatformResolvedPlayableStream? = null

        val directCandidate = track.directStreamUrl?.takeIf { it.startsWith("http") }
        if (directCandidate != null && !isLikelyPreviewUrl(directCandidate)) {
            val directHeaders = buildDirectPlaybackHeaders(track.platform, creds)
            if (probeStreamPlayable(directCandidate, directHeaders)) {
                resolved = PlatformResolvedPlayableStream(
                    streamUrl = directCandidate,
                    headers = directHeaders,
                    codecLabel = track.codecHint.ifBlank { "LOSSLESS" },
                    bitrateKbps = inferBitrateFromCodecHint(track.codecHint),
                    isLossless = isLosslessHint(track.codecHint),
                    sourcePlatform = track.platform,
                    resolvedVia = "${track.platform.displayName} Direct Stream",
                )
            }
        }

        if (resolved == null) {
            resolved = runCatching {
                when (track.platform) {
                    BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL ->
                        resolveTidalDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ ->
                        resolveQobuzDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD ->
                        resolveSoundCloudDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER ->
                        resolveDeezerDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE ->
                        resolveNetEaseDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC ->
                        resolveQqMusicDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC ->
                        resolveAppleMusicDirectOrNonDrm(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME ->
                        resolveOpenSubsonicDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN ->
                        resolveJellyfinDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX ->
                        resolvePlexDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF ->
                        resolveAudiobookshelfDirectStream(creds, track)
                    BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN ->
                        resolveJioSaavnDirectStream(track)
                    else -> null
                }
            }.getOrNull()
        }

        if (resolved == null) {
            resolved = resolveViaLosslessMasterBridge(track)
        }

        if (resolved == null) {
            val preview = track.previewUrl?.takeIf { it.startsWith("http") }
            if (preview != null) {
                resolved = PlatformResolvedPlayableStream(
                    streamUrl = preview,
                    headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                    codecLabel = "AAC Preview",
                    bitrateKbps = 256,
                    isLossless = false,
                    sourcePlatform = track.platform,
                    resolvedVia = "${track.platform.displayName} Preview Fallback",
                )
            }
        }

        if (resolved != null) {
            if (resolvedStreamCache.size > 350) {
                resolvedStreamCache.entries.removeIf { now >= it.value.expiresAtMs }
                if (resolvedStreamCache.size > 350) resolvedStreamCache.clear()
            }
            resolvedStreamCache[cacheKey] = CachedStreamEntry(resolved, now + STREAM_CACHE_TTL_MS)
        }
        resolved
    }

    suspend fun syncAllConnectedAccounts(context: Context): Int = withContext(Dispatchers.IO) {
        if (BounzeMultiPlatformSyncEngine.accounts.value.isEmpty()) {
            BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
        }
        val connected = linkedSetOf<BounzeMultiPlatformSyncEngine.SyncPlatform>()
        connected.addAll(BounzeMultiPlatformSyncEngine.accounts.value.keys)
        if (YouTubePersonalLibraryClient.hasYouTubeMusicCookies(context) ||
            YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)
        ) {
            connected.add(BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC)
        }
        if (connected.isEmpty()) return@withContext 0

        val successCount = AtomicInteger(0)
        val gate = Semaphore(4)
        coroutineScope {
            connected.map { platform ->
                async {
                    gate.withPermit {
                        val res = syncFullPlatformAccount(context, platform, forceRefresh = true)
                        if (res.isSuccess) successCount.incrementAndGet()
                    }
                }
            }.awaitAll()
        }
        successCount.get()
    }

    // -------------------------------------------------------------------------
    // Shared HTTP, Auth Credential Resolution, Crypto & Stream Bridge Utilities
    // -------------------------------------------------------------------------

    private fun markSyncActive(
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        active: Boolean,
    ) {
        val current = _activeSyncPlatforms.value
        val next = if (active) current + platform else current - platform
        _activeSyncPlatforms.value = next
    }

    private fun putBundleInMemory(bundle: PlatformFullAccountSyncBundle) {
        val next = _bundlesByPlatform.value.toMutableMap()
        next[bundle.platform] = bundle
        _bundlesByPlatform.value = next
    }

    private fun resolveCredentials(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ): ResolvedPlatformCredentials {
        val stored = BounzeMultiPlatformSyncEngine.accounts.value[platform]
        val cfg = BounzeUniversalPlatformWebLoginSpec.configFor(platform)
        val liveWebCookies = if (cfg != null) {
            runCatching { BounzeUniversalPlatformWebLoginSpec.collectCookieHeader(cfg.cookieDomains) }.getOrDefault("")
        } else {
            ""
        }

        val storedToken = stored?.accessToken.orEmpty().trim()
        val ytSavedCookies = if (platform == BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC) {
            YouTubePersonalLibraryClient.getSavedYouTubeMusicCookies(context)
        } else {
            ""
        }

        val mergedCookieHeader = mergeCookieHeaders(
            listOf(
                liveWebCookies,
                ytSavedCookies,
                if (looksLikeCookieHeader(storedToken)) storedToken else "",
            )
        )

        val resolvedPrimary = when {
            storedToken.isNotBlank() -> storedToken
            ytSavedCookies.isNotBlank() -> ytSavedCookies
            liveWebCookies.isNotBlank() && cfg != null -> {
                cfg.requiredCookieNames
                    .firstNotNullOfOrNull { name ->
                        extractCookieValue(liveWebCookies, name).takeIf { it.isNotBlank() }
                    }
                    .orEmpty()
                    .ifBlank { liveWebCookies }
            }
            else -> ""
        }

        val resolvedUser = stored?.username.orEmpty().ifBlank {
            if (platform == BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC) {
                YouTubePersonalLibraryClient.getSavedYouTubeAccountLabel(context)
            } else {
                ""
            }
        }

        val resolvedServer = stored?.serverUrl.orEmpty().trim().trimEnd('/')
            .ifBlank { platform.defaultApiBase }

        return ResolvedPlatformCredentials(
            platform = platform,
            username = resolvedUser,
            primaryToken = resolvedPrimary,
            cookieHeader = mergedCookieHeader,
            serverUrl = resolvedServer,
        )
    }

    private fun looksLikeCookieHeader(value: String): Boolean {
        if (value.isBlank()) return false
        if (value.startsWith("Bearer ", ignoreCase = true)) return false
        val eqIdx = value.indexOf('=')
        if (eqIdx <= 0) return false
        val keyPart = value.substring(0, eqIdx).trim()
        return keyPart.matches(Regex("^[A-Za-z0-9_.-]{1,64}$")) &&
            (value.contains(';') || keyPart.equals("sp_dc", true) || keyPart.equals("arl", true) ||
                keyPart.equals("MUSIC_U", true) || keyPart.equals("media-user-token", true) ||
                keyPart.equals("SAPISID", true) || keyPart.equals("oauth_token", true) ||
                keyPart.equals("qm_keyst", true) || keyPart.equals("user_auth_token", true))
    }

    private fun mergeCookieHeaders(headers: List<String>): String {
        val merged = linkedMapOf<String, String>()
        headers.forEach { header ->
            if (header.isBlank()) return@forEach
            header.split(';').forEach { segment ->
                val idx = segment.indexOf('=')
                if (idx > 0) {
                    val k = segment.substring(0, idx).trim()
                    val v = segment.substring(idx + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) {
                        merged[k] = v
                    }
                }
            }
        }
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun extractCookieValue(cookieHeader: String, cookieName: String): String {
        if (cookieHeader.isBlank()) return ""
        cookieHeader.split(';').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val key = part.substring(0, idx).trim()
                if (key.equals(cookieName, ignoreCase = true)) {
                    return part.substring(idx + 1).trim()
                }
            }
        }
        return ""
    }

    private fun extractTokenOrCookie(
        creds: ResolvedPlatformCredentials,
        vararg cookieNames: String,
    ): String {
        for (name in cookieNames) {
            val fromMerged = extractCookieValue(creds.cookieHeader, name)
            if (fromMerged.isNotBlank()) return fromMerged
            val fromPrimary = extractCookieValue(creds.primaryToken, name)
            if (fromPrimary.isNotBlank()) return fromPrimary
        }
        val clean = creds.primaryToken.removePrefix("Bearer ").removePrefix("bearer ").trim()
        if (clean.isNotBlank() && !clean.contains(';')) {
            return clean
        }
        return ""
    }

    private suspend fun httpGet(
        url: String,
        headers: Map<String, String> = emptyMap(),
        maxRetries: Int = 2,
    ): HttpResponsePayload? {
        val reqBuilder = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", DESKTOP_BROWSER_UA)
        headers.forEach { (k, v) ->
            if (v.isNotBlank()) reqBuilder.header(k, v)
        }
        return executeWithRetry(reqBuilder.build(), maxRetries)
    }

    private suspend fun httpPostJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String> = emptyMap(),
        maxRetries: Int = 2,
    ): HttpResponsePayload? {
        val body = jsonBody.toRequestBody(JSON_MEDIA_TYPE.toMediaType())
        val reqBuilder = Request.Builder()
            .url(url)
            .post(body)
            .header("User-Agent", DESKTOP_BROWSER_UA)
            .header("Content-Type", JSON_MEDIA_TYPE)
        headers.forEach { (k, v) ->
            if (v.isNotBlank()) reqBuilder.header(k, v)
        }
        return executeWithRetry(reqBuilder.build(), maxRetries)
    }

    private suspend fun httpPostForm(
        url: String,
        formParams: Map<String, String>,
        headers: Map<String, String> = emptyMap(),
        maxRetries: Int = 2,
    ): HttpResponsePayload? {
        val formBuilder = FormBody.Builder()
        formParams.forEach { (k, v) -> formBuilder.add(k, v) }
        val reqBuilder = Request.Builder()
            .url(url)
            .post(formBuilder.build())
            .header("User-Agent", DESKTOP_BROWSER_UA)
        headers.forEach { (k, v) ->
            if (v.isNotBlank()) reqBuilder.header(k, v)
        }
        return executeWithRetry(reqBuilder.build(), maxRetries)
    }

    private suspend fun executeWithRetry(
        request: Request,
        maxRetries: Int,
    ): HttpResponsePayload? {
        var attempt = 0
        while (attempt <= maxRetries) {
            val result = runCatching {
                httpClient.newCall(request).execute().use { resp ->
                    val respHeaders = linkedMapOf<String, String>()
                    for (i in 0 until resp.headers.size) {
                        val name = resp.headers.name(i).lowercase(Locale.US)
                        val value = resp.headers.value(i)
                        respHeaders[name] = if (respHeaders.containsKey(name)) {
                            "${respHeaders[name]}; $value"
                        } else {
                            value
                        }
                    }
                    HttpResponsePayload(
                        code = resp.code,
                        body = resp.body?.string().orEmpty(),
                        headers = respHeaders,
                        finalUrl = resp.request.url.toString(),
                    )
                }
            }.getOrNull()

            if (result != null) {
                val shouldRetry = result.code == 429 || result.code in listOf(502, 503, 504)
                if (!shouldRetry || attempt == maxRetries) {
                    return result
                }
                val retryAfterSec = result.headers["retry-after"]?.toLongOrNull()
                val sleepMs = if (retryAfterSec != null && retryAfterSec in 1L..5L) {
                    retryAfterSec * 1000L
                } else {
                    (400L * (attempt + 1)).coerceAtMost(2_000L)
                }
                delay(sleepMs)
            } else if (attempt < maxRetries) {
                delay(350L * (attempt + 1))
            }
            attempt++
        }
        return null
    }

    private fun probeStreamPlayable(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): Boolean {
        if (!url.startsWith("http")) return false
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", DESKTOP_BROWSER_UA)
                .header("Range", "bytes=0-1023")
            headers.forEach { (k, v) ->
                if (v.isNotBlank()) reqBuilder.header(k, v)
            }
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code !in listOf(200, 206)) return@use false
                val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                if (contentType.contains("text/html") || contentType.contains("application/json")) {
                    return@use false
                }
                val contentRange = resp.header("Content-Range").orEmpty()
                val totalFromRange = contentRange.substringAfter('/', "").toLongOrNull()
                val contentLength = resp.header("Content-Length")?.toLongOrNull()
                val isHlsOrDash = url.contains(".m3u8", true) || url.contains(".mpd", true) ||
                    contentType.contains("mpegurl") || contentType.contains("dash+xml")
                if (isHlsOrDash) return@use true
                val estimatedBytes = totalFromRange ?: contentLength ?: -1L
                estimatedBytes < 0L || estimatedBytes >= 16_384L
            }
        }.getOrDefault(false)
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun computeSapisidHash(
        sapisid: String,
        origin: String = "https://music.youtube.com",
        timestampSec: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val hash = sha1Hex("$timestampSec $sapisid $origin")
        return "SAPISIDHASH ${timestampSec}_$hash"
    }

    private fun decodeBase64ToString(b64: String): String {
        val cleaned = b64.trim()
        if (cleaned.isBlank()) return ""
        return runCatching {
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            String(bytes, StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun parseJsonObjectSafe(raw: String?): JSONObject? {
        if (raw.isNullOrBlank()) return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    private fun parseJsonArraySafe(raw: String?): JSONArray? {
        if (raw.isNullOrBlank()) return null
        return runCatching { JSONArray(raw) }.getOrNull()
    }

    private fun dedupeTracks(tracks: List<PlatformSyncedTrack>): List<PlatformSyncedTrack> {
        val seen = linkedSetOf<String>()
        val out = ArrayList<PlatformSyncedTrack>(tracks.size)
        for (t in tracks) {
            if (t.title.isBlank()) continue
            val key = if (t.id.isNotBlank()) {
                "${t.platform.id}:${t.id}"
            } else {
                "${t.platform.id}:${t.title.lowercase(Locale.ROOT)}|${t.artist.lowercase(Locale.ROOT)}"
            }
            if (seen.add(key)) out.add(t)
        }
        return out
    }

    private fun buildStreamCacheKey(track: PlatformSyncedTrack): String {
        val idPart = track.id.ifBlank { "${track.title}|${track.artist}" }
        return "${track.platform.id}:${idPart.lowercase(Locale.ROOT)}"
    }

    private fun isLikelyPreviewUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return lower.contains("p.scdn.co/mp3-preview") ||
            lower.contains("audio-ssl.itunes.apple.com") ||
            lower.contains("cdnt-preview.dzcdn.net") ||
            lower.contains("/preview/")
    }

    private fun inferBitrateFromCodecHint(codecHint: String): Int {
        val upper = codecHint.uppercase(Locale.US)
        return when {
            upper.contains("HI_RES") || upper.contains("HI-RES") || upper.contains("24-BIT") -> 4608
            upper.contains("ATMOS") -> 768
            upper.contains("FLAC") || upper.contains("ALAC") || upper.contains("LOSSLESS") -> 1411
            upper.contains("320") -> 320
            upper.contains("256") || upper.contains("AAC") -> 256
            upper.contains("OPUS") -> 160
            else -> 320
        }
    }

    private fun isLosslessHint(codecHint: String): Boolean {
        val upper = codecHint.uppercase(Locale.US)
        return upper.contains("FLAC") || upper.contains("ALAC") || upper.contains("LOSSLESS") ||
            upper.contains("HI_RES") || upper.contains("HI-RES") || upper.contains("WAV") ||
            upper.contains("24-BIT")
    }

    private fun buildDirectPlaybackHeaders(
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        creds: ResolvedPlatformCredentials,
    ): Map<String, String> {
        val map = linkedMapOf("User-Agent" to DESKTOP_BROWSER_UA)
        when (platform) {
            BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN -> {
                if (creds.primaryToken.isNotBlank()) map["X-Emby-Token"] = creds.primaryToken
            }
            BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX -> {
                if (creds.primaryToken.isNotBlank()) map["X-Plex-Token"] = creds.primaryToken
            }
            BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF -> {
                if (creds.primaryToken.isNotBlank()) map["Authorization"] = "Bearer ${creds.primaryToken}"
            }
            BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE -> {
                map["Referer"] = "https://music.163.com/"
                if (creds.cookieHeader.isNotBlank()) map["Cookie"] = creds.cookieHeader
            }
            BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC -> {
                map["Referer"] = "https://y.qq.com/"
            }
            else -> Unit
        }
        return map
    }

    private suspend fun resolveViaLosslessMasterBridge(
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val durationSec = if (track.durationMs > 0L) track.durationMs / 1000L else 0L
        val hiRes = runCatching {
            BounzeHiResLosslessResolver.resolveHighestQualityAudio(
                title = track.title,
                artist = track.artist,
                albumTitle = track.album.takeIf { it.isNotBlank() },
                expectedDurationSec = durationSec,
                timeoutMs = 4_500L,
            )
        }.getOrNull()

        if (hiRes != null && hiRes.streamUrl.startsWith("http")) {
            return mapResolvedAudioStream(hiRes, track.platform, "Hi-Res Lossless Bridge (${hiRes.providerName})")
        }

        val multi = runCatching {
            BounzeMultiSourceAudioResolver.resolveBestPlayableAudio(
                AudioResolutionQuery(
                    title = track.title,
                    artist = track.artist,
                    albumTitle = track.album.takeIf { it.isNotBlank() },
                    expectedDurationSec = durationSec,
                    isrc = track.isrc.takeIf { it.isNotBlank() },
                )
            )
        }.getOrNull()

        if (multi != null && multi.streamUrl.startsWith("http")) {
            return mapResolvedAudioStream(multi, track.platform, "Multi-Source Audio Bridge (${multi.providerName})")
        }
        return null
    }

    private fun mapResolvedAudioStream(
        stream: ResolvedAudioStream,
        sourcePlatform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        resolvedVia: String,
    ): PlatformResolvedPlayableStream {
        val codec = stream.codecLabel.ifBlank {
            when {
                stream.isDolbyAtmos -> "Dolby Atmos E-AC-3"
                stream.mimeType.contains("flac", true) ->
                    if (stream.bitDepth >= 24) "FLAC ${stream.bitDepth}-bit/${stream.sampleRateHz / 1000}kHz" else "FLAC 16-bit"
                stream.mimeType.contains("opus", true) -> "Opus"
                stream.mimeType.contains("mp4", true) || stream.mimeType.contains("aac", true) -> "AAC"
                else -> "MP3"
            }
        }
        val lossless = stream.mimeType.contains("flac", true) ||
            codec.contains("FLAC", true) ||
            codec.contains("ALAC", true) ||
            codec.contains("WAV", true) ||
            stream.bitDepth >= 24
        val bitrate = if (stream.bitrateKbps > 0) stream.bitrateKbps else inferBitrateFromCodecHint(codec)
        return PlatformResolvedPlayableStream(
            streamUrl = stream.streamUrl,
            headers = stream.headers,
            codecLabel = codec,
            bitrateKbps = bitrate,
            isLossless = lossless,
            sourcePlatform = sourcePlatform,
            resolvedVia = resolvedVia,
        )
    }

    private fun mergeExistingHydratedPlaylists(
        fresh: PlatformFullAccountSyncBundle,
        previous: PlatformFullAccountSyncBundle?,
    ): PlatformFullAccountSyncBundle {
        if (previous == null || previous.playlists.isEmpty()) return fresh
        val prevById = previous.playlists.associateBy { it.id }
        val mergedPlaylists = fresh.playlists.map { pl ->
            if (pl.tracks.isNotEmpty()) pl
            else {
                val old = prevById[pl.id]
                if (old != null && old.tracks.isNotEmpty()) pl.copy(tracks = old.tracks) else pl
            }
        }
        return fresh.copy(playlists = mergedPlaylists)
    }

    private fun updatePlaylistTracksInBundle(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        playlistId: String,
        tracks: List<PlatformSyncedTrack>,
    ) {
        val current = _bundlesByPlatform.value[platform] ?: return
        var updatedAny = false
        val updatedPlaylists = current.playlists.map { pl ->
            if (pl.id == playlistId) {
                updatedAny = true
                pl.copy(tracks = tracks, trackCount = max(pl.trackCount, tracks.size))
            } else {
                pl
            }
        }
        if (updatedAny) {
            val nextBundle = current.copy(playlists = updatedPlaylists)
            putBundleInMemory(nextBundle)
            persistSingleBundle(context, nextBundle)
        }
    }

    // -------------------------------------------------------------------------
    // Apple Music Authenticated Library & Stream Adapter (MusicKit / AMP API)
    // -------------------------------------------------------------------------

    private const val APPLE_AMP_BASE = "https://amp-api.music.apple.com"
    private const val APPLE_WEB_ORIGIN = "https://music.apple.com"
    private val appleJsBundleRegex = Regex(
        """(?:src|href)=["']((?:https://music\.apple\.com)?/assets/index[^"']+\.js)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val appleJwtRegex = Regex("""eyJhbGciOiJFUzI1NiIs[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{20,}""")

    private fun extractAppleMediaUserToken(creds: ResolvedPlatformCredentials): String {
        val fromCookie = extractTokenOrCookie(creds, "media-user-token", "Music-User-Token", "itctx")
        if (fromCookie.isNotBlank()) return fromCookie
        val raw = creds.primaryToken.trim()
        return if (raw.length >= 24 && !raw.contains(';')) raw else ""
    }

    private suspend fun resolveAppleMusicDeveloperToken(forceRefresh: Boolean = false): String? {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            cachedAppleDevToken?.let { cached ->
                if (now < cached.expiresAtMs && cached.value.isNotBlank()) {
                    return cached.value
                }
            }
        }

        val htmlResp = httpGet(
            url = "$APPLE_WEB_ORIGIN/us/browse",
            headers = mapOf(
                "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                "Accept-Language" to "en-US,en;q=0.9",
            ),
            maxRetries = 1,
        ) ?: return cachedAppleDevToken?.value

        val inlineJwt = appleJwtRegex.find(htmlResp.body)?.value
        if (!inlineJwt.isNullOrBlank()) {
            synchronized(appleDevTokenLock) {
                cachedAppleDevToken = CachedStringValue(inlineJwt, now + APPLE_DEV_TOKEN_TTL_MS)
            }
            return inlineJwt
        }

        val scriptCandidates = linkedSetOf<String>()
        appleJsBundleRegex.findAll(htmlResp.body).forEach { match ->
            val rawPath = match.groupValues.getOrNull(1).orEmpty()
            if (rawPath.isNotBlank()) {
                val full = if (rawPath.startsWith("http")) rawPath else "$APPLE_WEB_ORIGIN$rawPath"
                scriptCandidates.add(full)
            }
        }

        val fallbackScriptRegex = Regex("""["'](/assets/[A-Za-z0-9_~.-]+\.js)["']""")
        fallbackScriptRegex.findAll(htmlResp.body).take(8).forEach { match ->
            val path = match.groupValues.getOrNull(1).orEmpty()
            if (path.contains("index", ignoreCase = true) || path.contains("musickit", ignoreCase = true)) {
                scriptCandidates.add("$APPLE_WEB_ORIGIN$path")
            }
        }

        for (scriptUrl in scriptCandidates.take(6)) {
            val jsResp = httpGet(
                url = scriptUrl,
                headers = mapOf(
                    "Referer" to "$APPLE_WEB_ORIGIN/",
                    "Origin" to APPLE_WEB_ORIGIN,
                ),
                maxRetries = 1,
            ) ?: continue
            if (!jsResp.isSuccessful) continue
            val jwt = appleJwtRegex.find(jsResp.body)?.value
            if (!jwt.isNullOrBlank()) {
                synchronized(appleDevTokenLock) {
                    cachedAppleDevToken = CachedStringValue(jwt, now + APPLE_DEV_TOKEN_TTL_MS)
                }
                return jwt
            }
        }

        return cachedAppleDevToken?.value
    }

    private fun buildAppleMusicHeaders(
        devToken: String,
        mediaUserToken: String,
        cookieHeader: String = "",
    ): Map<String, String> {
        val map = linkedMapOf(
            "Authorization" to "Bearer $devToken",
            "Music-User-Token" to mediaUserToken,
            "Origin" to APPLE_WEB_ORIGIN,
            "Referer" to "$APPLE_WEB_ORIGIN/",
            "Accept" to "application/json",
            "Accept-Language" to "en-US,en;q=0.9",
        )
        if (cookieHeader.isNotBlank()) {
            map["Cookie"] = cookieHeader
        }
        return map
    }

    private suspend fun appleAmpGet(
        pathOrUrl: String,
        devToken: String,
        mediaUserToken: String,
        cookieHeader: String = "",
    ): JSONObject? {
        val url = if (pathOrUrl.startsWith("http")) pathOrUrl else "$APPLE_AMP_BASE$pathOrUrl"
        var resp = httpGet(url, buildAppleMusicHeaders(devToken, mediaUserToken, cookieHeader))
        if (resp?.code == 401) {
            val refreshedDev = resolveAppleMusicDeveloperToken(forceRefresh = true)
            if (!refreshedDev.isNullOrBlank() && refreshedDev != devToken) {
                resp = httpGet(url, buildAppleMusicHeaders(refreshedDev, mediaUserToken, cookieHeader))
            }
        }
        if (resp == null || !resp.isSuccessful) return null
        return parseJsonObjectSafe(resp.body)
    }

    private suspend fun syncAppleMusicAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val mediaUserToken = extractAppleMediaUserToken(creds)
        if (mediaUserToken.isBlank()) return@coroutineScope null
        val devToken = resolveAppleMusicDeveloperToken() ?: return@coroutineScope null

        val storefrontDeferred = async {
            appleAmpGet("/v1/me/storefront", devToken, mediaUserToken, creds.cookieHeader)
        }
        val playlistsDeferred = async {
            fetchAppleMusicPaginatedList(
                initialPath = "/v1/me/library/playlists?limit=100",
                devToken = devToken,
                mediaUserToken = mediaUserToken,
                cookieHeader = creds.cookieHeader,
                maxPages = 3,
            )
        }
        val librarySongsDeferred = async {
            fetchAppleMusicPaginatedList(
                initialPath = "/v1/me/library/songs?limit=100&include=catalog",
                devToken = devToken,
                mediaUserToken = mediaUserToken,
                cookieHeader = creds.cookieHeader,
                maxPages = 3,
            )
        }
        val recentDeferred = async {
            appleAmpGet(
                "/v1/me/recent/played/tracks?limit=30&types=songs,library-songs",
                devToken,
                mediaUserToken,
                creds.cookieHeader,
            )
        }
        val heavyDeferred = async {
            appleAmpGet(
                "/v1/me/history/heavy-rotation?limit=25",
                devToken,
                mediaUserToken,
                creds.cookieHeader,
            )
        }

        val storefrontJson = storefrontDeferred.await()
        val rawPlaylists = playlistsDeferred.await()
        val rawLibrarySongs = librarySongsDeferred.await()
        val recentJson = recentDeferred.await()
        val heavyJson = heavyDeferred.await()

        val storefrontObj = storefrontJson?.optJSONArray("data")?.optJSONObject(0)
        val storefrontId = storefrontObj?.optString("id").orEmpty().ifBlank { "us" }
        val storefrontName = storefrontObj?.optJSONObject("attributes")?.optString("name").orEmpty()

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        for (item in rawPlaylists) {
            val pl = parseAppleMusicPlaylistObject(item) ?: continue
            playlists.add(pl)
        }

        val likedTracks = dedupeTracks(
            rawLibrarySongs.mapNotNull { parseAppleMusicTrackObject(it, storefrontId) }
        )

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        recentJson?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseAppleMusicTrackObject(obj, storefrontId)?.let { recentTracks.add(it) }
            }
        }

        val heavyTracks = mutableListOf<PlatformSyncedTrack>()
        heavyJson?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val type = obj.optString("type")
                if (type == "songs" || type == "library-songs") {
                    parseAppleMusicTrackObject(obj, storefrontId)?.let { heavyTracks.add(it) }
                } else if (type == "playlists" || type == "library-playlists") {
                    val pl = parseAppleMusicPlaylistObject(obj)
                    if (pl != null && playlists.none { it.id == pl.id }) {
                        playlists.add(pl.copy(isLibraryCollection = true))
                    }
                } else if (type == "albums" || type == "library-albums") {
                    val relTracks = obj.optJSONObject("relationships")
                        ?.optJSONObject("tracks")
                        ?.optJSONArray("data")
                    if (relTracks != null) {
                        for (j in 0 until min(relTracks.length(), 4)) {
                            val trackObj = relTracks.optJSONObject(j) ?: continue
                            parseAppleMusicTrackObject(trackObj, storefrontId)?.let { heavyTracks.add(it) }
                        }
                    }
                }
            }
        }

        if (playlists.isEmpty() && likedTracks.isEmpty() && recentTracks.isEmpty() && storefrontJson == null) {
            return@coroutineScope null
        }

        val accountName = creds.username
            .takeIf { it.isNotBlank() && !it.equals("Apple Music", true) && !it.equals("Apple Music Listener", true) }
            ?: if (storefrontName.isNotBlank()) "Apple Music ($storefrontName)" else "Apple Music ($storefrontId)"

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC,
            accountName = accountName,
            playlists = playlists,
            likedTracks = likedTracks,
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(heavyTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Apple Music synced (${playlists.size} playlists, ${likedTracks.size} library songs)",
        )
    }

    private suspend fun fetchAppleMusicPaginatedList(
        initialPath: String,
        devToken: String,
        mediaUserToken: String,
        cookieHeader: String,
        maxPages: Int,
    ): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        var nextPath: String? = initialPath
        var page = 0
        while (!nextPath.isNullOrBlank() && page < maxPages) {
            val root = appleAmpGet(nextPath, devToken, mediaUserToken, cookieHeader) ?: break
            val data = root.optJSONArray("data") ?: break
            for (i in 0 until data.length()) {
                data.optJSONObject(i)?.let { out.add(it) }
            }
            val nextRaw = root.optString("next").trim()
            nextPath = nextRaw.takeIf { it.isNotBlank() }
            page++
        }
        return out
    }

    private suspend fun fetchAppleMusicPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val mediaUserToken = extractAppleMediaUserToken(creds)
        if (mediaUserToken.isBlank()) return emptyList()
        val devToken = resolveAppleMusicDeveloperToken() ?: return emptyList()

        val encodedId = urlEncode(playlistId)
        val isLibraryId = playlistId.startsWith("p.", ignoreCase = true)
        val primaryPath = if (isLibraryId) {
            "/v1/me/library/playlists/$encodedId/tracks?include=catalog&limit=100"
        } else {
            val sfJson = appleAmpGet("/v1/me/storefront", devToken, mediaUserToken, creds.cookieHeader)
            val sf = sfJson?.optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty().ifBlank { "us" }
            "/v1/catalog/$sf/playlists/$encodedId/tracks?limit=100"
        }

        var items = fetchAppleMusicPaginatedList(
            initialPath = primaryPath,
            devToken = devToken,
            mediaUserToken = mediaUserToken,
            cookieHeader = creds.cookieHeader,
            maxPages = 5,
        )

        if (items.isEmpty() && !isLibraryId) {
            items = fetchAppleMusicPaginatedList(
                initialPath = "/v1/me/library/playlists/$encodedId/tracks?include=catalog&limit=100",
                devToken = devToken,
                mediaUserToken = mediaUserToken,
                cookieHeader = creds.cookieHeader,
                maxPages = 5,
            )
        }

        return items.mapNotNull { parseAppleMusicTrackObject(it, "us") }
    }

    private suspend fun resolveAppleMusicDirectOrNonDrm(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val mediaUserToken = extractAppleMediaUserToken(creds)
        val devToken = resolveAppleMusicDeveloperToken()
        if (mediaUserToken.isBlank() || devToken.isNullOrBlank()) return null

        val catalogId = track.sourceUri.substringAfter("catalog:", "").takeIf { it.isNotBlank() }
            ?: track.id.takeIf { it.all { ch -> ch.isDigit() } }
        if (catalogId.isNullOrBlank()) return null

        val songJson = appleAmpGet(
            "/v1/catalog/us/songs/$catalogId?extend=extendedAssetUrls",
            devToken,
            mediaUserToken,
            creds.cookieHeader,
        ) ?: return null
        val attrs = songJson.optJSONArray("data")?.optJSONObject(0)?.optJSONObject("attributes") ?: return null
        val extended = attrs.optJSONObject("extendedAssetUrls")
        val candidateUrl = extended?.optString("enhancedHls").orEmpty()
            .ifBlank { extended?.optString("plus").orEmpty() }
        if (candidateUrl.startsWith("http") && !candidateUrl.contains("fairplay", true)) {
            val hlsManifest = httpGet(candidateUrl, mapOf("Origin" to APPLE_WEB_ORIGIN), maxRetries = 1)
            val body = hlsManifest?.body.orEmpty()
            val hasFairPlayDrm = body.contains("com.apple.streamingkeydelivery", ignoreCase = true) ||
                body.contains("SAMPLE-AES", ignoreCase = true) ||
                body.contains("skd://", ignoreCase = true)
            if (hlsManifest?.isSuccessful == true && body.contains("#EXTM3U") && !hasFairPlayDrm) {
                return PlatformResolvedPlayableStream(
                    streamUrl = candidateUrl,
                    headers = mapOf("Origin" to APPLE_WEB_ORIGIN, "User-Agent" to DESKTOP_BROWSER_UA),
                    codecLabel = "Apple ALAC HLS",
                    bitrateKbps = 1411,
                    isLossless = true,
                    sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC,
                    resolvedVia = "Apple Music Direct HLS",
                )
            }
        }
        return null
    }

    private fun parseAppleMusicPlaylistObject(obj: JSONObject): PlatformSyncedPlaylist? {
        val id = obj.optString("id").trim()
        val attrs = obj.optJSONObject("attributes") ?: return null
        val title = attrs.optString("name").trim()
        if (id.isBlank() || title.isBlank()) return null
        val desc = attrs.optJSONObject("description")?.optString("standard").orEmpty()
            .ifBlank { attrs.optJSONObject("description")?.optString("short").orEmpty() }
        val artworkTemplate = attrs.optJSONObject("artwork")?.optString("url").orEmpty()
        val cover = formatAppleArtworkUrl(artworkTemplate, 600)
        val curator = attrs.optString("curatorName").ifBlank {
            if (attrs.optBoolean("canEdit", false)) "My Library" else "Apple Music"
        }
        val playParams = attrs.optJSONObject("playParams")
        val resolvedId = playParams?.optString("id").orEmpty().ifBlank { id }
        val trackCount = obj.optJSONObject("relationships")
            ?.optJSONObject("tracks")
            ?.optJSONArray("data")
            ?.length()
            ?: attrs.optInt("trackCount", 0)
        return PlatformSyncedPlaylist(
            id = resolvedId,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC,
            title = title,
            description = desc,
            coverUrl = cover,
            trackCount = trackCount,
            ownerName = curator,
            isLibraryCollection = !attrs.optBoolean("canEdit", true),
        )
    }

    private fun parseAppleMusicTrackObject(
        obj: JSONObject,
        storefrontId: String,
    ): PlatformSyncedTrack? {
        val id = obj.optString("id").trim()
        val attrs = obj.optJSONObject("attributes") ?: return null
        val title = attrs.optString("name").trim()
        if (title.isBlank()) return null

        val catalogObj = obj.optJSONObject("relationships")
            ?.optJSONObject("catalog")
            ?.optJSONArray("data")
            ?.optJSONObject(0)
        val catalogAttrs = catalogObj?.optJSONObject("attributes")
        val catalogId = catalogObj?.optString("id").orEmpty()
            .ifBlank { attrs.optJSONObject("playParams")?.optString("catalogId").orEmpty() }

        val artist = attrs.optString("artistName").ifBlank { catalogAttrs?.optString("artistName").orEmpty() }
        val album = attrs.optString("albumName").ifBlank { catalogAttrs?.optString("albumName").orEmpty() }
        val durationMs = attrs.optLong("durationInMillis", 0L).let {
            if (it > 0L) it else catalogAttrs?.optLong("durationInMillis", 0L) ?: 0L
        }
        val artTemplate = attrs.optJSONObject("artwork")?.optString("url").orEmpty()
            .ifBlank { catalogAttrs?.optJSONObject("artwork")?.optString("url").orEmpty() }
        val cover = formatAppleArtworkUrl(artTemplate, 1000)
        val isrc = attrs.optString("isrc").ifBlank { catalogAttrs?.optString("isrc").orEmpty() }
        val preview = attrs.optJSONArray("previews")?.optJSONObject(0)?.optString("url").orEmpty()
            .ifBlank { catalogAttrs?.optJSONArray("previews")?.optJSONObject(0)?.optString("url").orEmpty() }
            .takeIf { it.startsWith("http") }

        val traits = catalogAttrs?.optJSONArray("audioTraits") ?: attrs.optJSONArray("audioTraits")
        val traitList = mutableListOf<String>()
        if (traits != null) {
            for (i in 0 until traits.length()) {
                traitList.add(traits.optString(i).lowercase(Locale.US))
            }
        }
        val codecHint = when {
            traitList.contains("hi-res-lossless") -> "ALAC HI_RES 24-BIT"
            traitList.contains("atmos") -> "DOLBY_ATMOS"
            traitList.contains("lossless") -> "ALAC LOSSLESS"
            else -> "LOSSLESS"
        }

        val sourceUri = if (catalogId.isNotBlank()) {
            "apple-music:$storefrontId:catalog:$catalogId"
        } else {
            "apple-music:$storefrontId:library:$id"
        }

        return PlatformSyncedTrack(
            id = catalogId.ifBlank { id },
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.APPLE_MUSIC,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            coverUrl = cover,
            isrc = isrc,
            directStreamUrl = null,
            previewUrl = preview,
            codecHint = codecHint,
            sourceUri = sourceUri,
        )
    }

    private fun formatAppleArtworkUrl(template: String, sizePx: Int): String {
        if (template.isBlank()) return ""
        return template
            .replace("{w}", sizePx.toString())
            .replace("{h}", sizePx.toString())
            .replace("{f}", "jpg")
            .replace("{c}", "bb")
    }

    // -------------------------------------------------------------------------
    // Spotify Authenticated Web API & sp_dc Token Exchange Adapter
    // -------------------------------------------------------------------------

    private const val SPOTIFY_API_BASE = "https://api.spotify.com/v1"

    private suspend fun resolveSpotifyBearerToken(
        creds: ResolvedPlatformCredentials,
        forceRefresh: Boolean = false,
    ): String? {
        val spDc = extractCookieValue(creds.cookieHeader, "sp_dc")
            .ifBlank { extractCookieValue(creds.primaryToken, "sp_dc") }
            .ifBlank {
                val raw = creds.primaryToken.removePrefix("Bearer ").trim()
                if (raw.startsWith("AQ") && !raw.startsWith("BQ")) raw else ""
            }

        val directBearer = creds.primaryToken.removePrefix("Bearer ").trim()
            .takeIf { it.startsWith("BQ") && !it.contains(';') }

        if (spDc.isBlank()) {
            return directBearer
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            spotifyBearerCache[spDc]?.let { cached ->
                if (now < cached.expiresAtMs && cached.value.isNotBlank()) {
                    return cached.value
                }
            }
        }

        val cookieVal = if (creds.cookieHeader.contains("sp_dc=", true)) {
            creds.cookieHeader
        } else {
            "sp_dc=$spDc"
        }

        val tokenEndpoints = listOf(
            "https://open.spotify.com/get_access_token?reason=transport&productType=web_player",
            "https://open.spotify.com/get_access_token?reason=init&productType=web-player",
        )
        for (endpoint in tokenEndpoints) {
            val resp = httpGet(
                url = endpoint,
                headers = mapOf(
                    "Cookie" to cookieVal,
                    "Accept" to "application/json",
                    "App-Platform" to "WebPlayer",
                    "Origin" to "https://open.spotify.com",
                    "Referer" to "https://open.spotify.com/",
                ),
                maxRetries = 1,
            ) ?: continue
            if (!resp.isSuccessful) continue
            val jo = parseJsonObjectSafe(resp.body) ?: continue
            val token = jo.optString("accessToken").trim()
            val isAnonymous = jo.optBoolean("isAnonymous", false)
            if (token.isNotBlank() && !isAnonymous) {
                val expMs = jo.optLong("accessTokenExpirationTimestampMs", now + TOKEN_CACHE_TTL_MS)
                spotifyBearerCache[spDc] = CachedStringValue(token, max(now + 60_000L, expMs - 60_000L))
                return token
            }
        }

        return directBearer
    }

    private suspend fun spotifyApiGet(
        pathOrUrl: String,
        creds: ResolvedPlatformCredentials,
        initialBearer: String,
    ): JSONObject? {
        val url = if (pathOrUrl.startsWith("http")) pathOrUrl else "$SPOTIFY_API_BASE$pathOrUrl"
        var resp = httpGet(
            url = url,
            headers = mapOf(
                "Authorization" to "Bearer $initialBearer",
                "Accept" to "application/json",
            ),
        )
        if (resp?.code == 401) {
            val refreshed = resolveSpotifyBearerToken(creds, forceRefresh = true)
            if (!refreshed.isNullOrBlank() && refreshed != initialBearer) {
                resp = httpGet(
                    url = url,
                    headers = mapOf(
                        "Authorization" to "Bearer $refreshed",
                        "Accept" to "application/json",
                    ),
                )
            }
        }
        if (resp == null || !resp.isSuccessful) return null
        return parseJsonObjectSafe(resp.body)
    }

    private suspend fun syncSpotifyAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val bearer = resolveSpotifyBearerToken(creds) ?: return@coroutineScope null

        val meDeferred = async { spotifyApiGet("/me", creds, bearer) }
        val playlistsDeferred = async { fetchSpotifyPaginatedPlaylists(creds, bearer, maxPages = 3) }
        val likedDeferred = async { fetchSpotifyPaginatedLikedTracks(creds, bearer, maxPages = 4) }
        val recentDeferred = async { spotifyApiGet("/me/player/recently-played?limit=50", creds, bearer) }
        val topDeferred = async { spotifyApiGet("/me/top/tracks?limit=50&time_range=short_term", creds, bearer) }

        val meJson = meDeferred.await()
        val playlists = playlistsDeferred.await()
        val likedTracks = likedDeferred.await()
        val recentJson = recentDeferred.await()
        val topJson = topDeferred.await()

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        recentJson?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val trackObj = arr.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseSpotifyTrackObject(trackObj)?.let { recentTracks.add(it) }
            }
        }

        val topTracks = mutableListOf<PlatformSyncedTrack>()
        topJson?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val trackObj = arr.optJSONObject(i) ?: continue
                parseSpotifyTrackObject(trackObj)?.let { topTracks.add(it) }
            }
        }

        if (meJson == null && playlists.isEmpty() && likedTracks.isEmpty() && recentTracks.isEmpty()) {
            return@coroutineScope null
        }

        val accountName = meJson?.optString("display_name").orEmpty()
            .ifBlank { meJson?.optString("id").orEmpty() }
            .ifBlank { creds.username.ifBlank { "Spotify Listener" } }
        val avatarUrl = meJson?.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty()

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(topTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Spotify synced (${playlists.size} playlists, ${likedTracks.size} liked)",
        )
    }

    private suspend fun fetchSpotifyPaginatedPlaylists(
        creds: ResolvedPlatformCredentials,
        bearer: String,
        maxPages: Int,
    ): List<PlatformSyncedPlaylist> {
        val out = mutableListOf<PlatformSyncedPlaylist>()
        var nextUrl: String? = "$SPOTIFY_API_BASE/me/playlists?limit=50"
        var page = 0
        while (!nextUrl.isNullOrBlank() && page < maxPages) {
            val root = spotifyApiGet(nextUrl, creds, bearer) ?: break
            val items = root.optJSONArray("items") ?: break
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("name").trim()
                if (id.isBlank() || title.isBlank()) continue
                val desc = obj.optString("description").trim()
                val cover = obj.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty()
                val count = obj.optJSONObject("tracks")?.optInt("total", 0) ?: 0
                val owner = obj.optJSONObject("owner")?.optString("display_name").orEmpty()
                    .ifBlank { obj.optJSONObject("owner")?.optString("id").orEmpty() }
                out.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY,
                        title = title,
                        description = desc,
                        coverUrl = cover,
                        trackCount = count,
                        ownerName = owner,
                        isLibraryCollection = false,
                    )
                )
            }
            nextUrl = root.optString("next").takeIf { it.startsWith("http") }
            page++
        }
        return out
    }

    private suspend fun fetchSpotifyPaginatedLikedTracks(
        creds: ResolvedPlatformCredentials,
        bearer: String,
        maxPages: Int,
    ): List<PlatformSyncedTrack> {
        val out = mutableListOf<PlatformSyncedTrack>()
        var nextUrl: String? = "$SPOTIFY_API_BASE/me/tracks?limit=50"
        var page = 0
        while (!nextUrl.isNullOrBlank() && page < maxPages) {
            val root = spotifyApiGet(nextUrl, creds, bearer) ?: break
            val items = root.optJSONArray("items") ?: break
            for (i in 0 until items.length()) {
                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseSpotifyTrackObject(trackObj)?.let { out.add(it) }
            }
            nextUrl = root.optString("next").takeIf { it.startsWith("http") }
            page++
        }
        return out
    }

    private suspend fun fetchSpotifyPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val bearer = resolveSpotifyBearerToken(creds) ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        var nextUrl: String? = "$SPOTIFY_API_BASE/playlists/${urlEncode(playlistId)}/tracks?limit=100&additional_types=track"
        var page = 0
        while (!nextUrl.isNullOrBlank() && page < 5) {
            val root = spotifyApiGet(nextUrl, creds, bearer) ?: break
            val items = root.optJSONArray("items") ?: break
            for (i in 0 until items.length()) {
                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                if (trackObj.optBoolean("is_local", false)) continue
                parseSpotifyTrackObject(trackObj)?.let { out.add(it) }
            }
            nextUrl = root.optString("next").takeIf { it.startsWith("http") }
            page++
        }
        return out
    }

    private fun parseSpotifyTrackObject(trackObj: JSONObject): PlatformSyncedTrack? {
        val id = trackObj.optString("id").trim()
        val title = trackObj.optString("name").trim()
        if (title.isBlank()) return null

        val artistsArr = trackObj.optJSONArray("artists")
        val artistNames = mutableListOf<String>()
        if (artistsArr != null) {
            for (i in 0 until artistsArr.length()) {
                val name = artistsArr.optJSONObject(i)?.optString("name").orEmpty().trim()
                if (name.isNotBlank()) artistNames.add(name)
            }
        }
        val albumObj = trackObj.optJSONObject("album")
        val albumName = albumObj?.optString("name").orEmpty()
        val coverUrl = albumObj?.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty()
        val durationMs = trackObj.optLong("duration_ms", 0L)
        val isrc = trackObj.optJSONObject("external_ids")?.optString("isrc").orEmpty()
        val previewUrl = trackObj.optString("preview_url").takeIf { it.startsWith("http") }
        val uri = trackObj.optString("uri").ifBlank { if (id.isNotBlank()) "spotify:track:$id" else "" }

        return PlatformSyncedTrack(
            id = id.ifBlank { "${title.hashCode()}_${artistNames.firstOrNull().orEmpty().hashCode()}" },
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY,
            title = title,
            artist = artistNames.joinToString(", "),
            album = albumName,
            durationMs = durationMs,
            coverUrl = coverUrl,
            isrc = isrc,
            directStreamUrl = null,
            previewUrl = previewUrl,
            codecHint = "LOSSLESS",
            sourceUri = uri,
        )
    }

    // -------------------------------------------------------------------------
    // TIDAL Hi-Res Authenticated Library & Playback Manifest Adapter
    // -------------------------------------------------------------------------

    private const val TIDAL_API_V1 = "https://api.tidal.com/v1"
    private const val TIDAL_FALLBACK_CLIENT_TOKEN = "CzET4vdadNUFQ5JU"

    private fun extractTidalBearerToken(creds: ResolvedPlatformCredentials): String {
        val fromCookie = extractTokenOrCookie(creds, "token", "access_token", "tidal_token", "oidc")
        if (fromCookie.isNotBlank()) return fromCookie
        return creds.primaryToken.removePrefix("Bearer ").removePrefix("bearer ").trim()
    }

    private suspend fun resolveTidalSession(
        creds: ResolvedPlatformCredentials,
        forceRefresh: Boolean = false,
    ): TidalSessionContext? {
        val bearer = extractTidalBearerToken(creds)
        if (bearer.isBlank()) return null

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            tidalSessionCache[bearer]?.let { (ctx, exp) ->
                if (now < exp) return ctx
            }
        }

        val headers = mapOf(
            "Authorization" to "Bearer $bearer",
            "Accept" to "application/json",
            "Origin" to "https://listen.tidal.com",
            "Referer" to "https://listen.tidal.com/",
        )
        val resp = httpGet("$TIDAL_API_V1/sessions", headers)
        val jo = resp?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        if (jo != null) {
            val uid = jo.optString("userId").ifBlank { jo.optLong("userId", 0L).takeIf { it > 0L }?.toString().orEmpty() }
            val cc = jo.optString("countryCode").ifBlank { "US" }
            val sid = jo.optString("sessionId")
            val clientToken = jo.optJSONObject("client")?.optString("token").orEmpty().ifBlank { TIDAL_FALLBACK_CLIENT_TOKEN }
            if (uid.isNotBlank()) {
                val ctx = TidalSessionContext(
                    bearerToken = bearer,
                    userId = uid,
                    countryCode = cc,
                    sessionId = sid,
                    clientToken = clientToken,
                )
                tidalSessionCache[bearer] = ctx to (now + TOKEN_CACHE_TTL_MS)
                return ctx
            }
        }

        val jwtPayload = parseJwtPayload(bearer)
        val jwtUid = jwtPayload?.optString("uid").orEmpty()
            .ifBlank { jwtPayload?.optString("sub").orEmpty() }
        if (jwtUid.isNotBlank()) {
            val fallbackCtx = TidalSessionContext(
                bearerToken = bearer,
                userId = jwtUid,
                countryCode = jwtPayload?.optString("cc").orEmpty().ifBlank { "US" },
                sessionId = "",
                clientToken = TIDAL_FALLBACK_CLIENT_TOKEN,
            )
            tidalSessionCache[bearer] = fallbackCtx to (now + 10L * 60L * 1000L)
            return fallbackCtx
        }
        return null
    }

    private fun buildTidalHeaders(session: TidalSessionContext): Map<String, String> {
        val map = linkedMapOf(
            "Authorization" to "Bearer ${session.bearerToken}",
            "Accept" to "application/json",
            "Origin" to "https://listen.tidal.com",
            "Referer" to "https://listen.tidal.com/",
        )
        if (session.clientToken.isNotBlank()) {
            map["X-Tidal-Token"] = session.clientToken
        }
        if (session.sessionId.isNotBlank()) {
            map["X-Tidal-SessionId"] = session.sessionId
        }
        return map
    }

    private suspend fun syncTidalAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val session = resolveTidalSession(creds) ?: return@coroutineScope null
        val headers = buildTidalHeaders(session)
        val uid = urlEncode(session.userId)
        val cc = urlEncode(session.countryCode)

        val userDeferred = async {
            httpGet("$TIDAL_API_V1/users/$uid?countryCode=$cc", headers)?.takeIf { it.isSuccessful }
                ?.let { parseJsonObjectSafe(it.body) }
        }
        val userPlaylistsDeferred = async {
            httpGet("$TIDAL_API_V1/users/$uid/playlists?countryCode=$cc&limit=50&offset=0", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val favPlaylistsDeferred = async {
            httpGet("$TIDAL_API_V1/users/$uid/favorites/playlists?countryCode=$cc&limit=50&offset=0", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val favTracksDeferred = async {
            fetchTidalFavoriteTracks(session, headers, maxPages = 2)
        }

        val userJson = userDeferred.await()
        val userPlJson = userPlaylistsDeferred.await()
        val favPlJson = favPlaylistsDeferred.await()
        val likedTracks = favTracksDeferred.await()

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seenPl = linkedSetOf<String>()

        userPlJson?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val pl = parseTidalPlaylistObject(obj, isCollection = false) ?: continue
                if (seenPl.add(pl.id)) playlists.add(pl)
            }
        }
        favPlJson?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val raw = arr.optJSONObject(i) ?: continue
                val obj = raw.optJSONObject("playlist") ?: raw
                val pl = parseTidalPlaylistObject(obj, isCollection = true) ?: continue
                if (seenPl.add(pl.id)) playlists.add(pl)
            }
        }

        if (userJson == null && playlists.isEmpty() && likedTracks.isEmpty()) {
            return@coroutineScope null
        }

        val accountName = listOf(
            userJson?.optString("firstName").orEmpty(),
            userJson?.optString("lastName").orEmpty(),
        ).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { userJson?.optString("username").orEmpty() }
            .ifBlank { userJson?.optString("nickname").orEmpty() }
            .ifBlank { creds.username.ifBlank { "TIDAL Hi-Res Listener" } }
        val avatarId = userJson?.optString("picture").orEmpty()
        val avatarUrl = if (avatarId.isNotBlank()) formatTidalImageUrl(avatarId, 320) else ""

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = emptyList(),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "TIDAL Hi-Res synced (${playlists.size} playlists, ${likedTracks.size} favorites)",
        )
    }

    private suspend fun fetchTidalFavoriteTracks(
        session: TidalSessionContext,
        headers: Map<String, String>,
        maxPages: Int,
    ): List<PlatformSyncedTrack> {
        val out = mutableListOf<PlatformSyncedTrack>()
        val uid = urlEncode(session.userId)
        val cc = urlEncode(session.countryCode)
        val limit = 100
        for (page in 0 until maxPages) {
            val offset = page * limit
            val resp = httpGet(
                "$TIDAL_API_V1/users/$uid/favorites/tracks?countryCode=$cc&limit=$limit&offset=$offset&order=DATE&orderDirection=DESC",
                headers,
            ) ?: break
            if (!resp.isSuccessful) break
            val root = parseJsonObjectSafe(resp.body) ?: break
            val items = root.optJSONArray("items") ?: break
            if (items.length() == 0) break
            for (i in 0 until items.length()) {
                val entry = items.optJSONObject(i) ?: continue
                val trackObj = entry.optJSONObject("item") ?: entry
                parseTidalTrackObject(trackObj)?.let { out.add(it) }
            }
            if (items.length() < limit) break
        }
        return out
    }

    private suspend fun fetchTidalPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val session = resolveTidalSession(creds) ?: return emptyList()
        val headers = buildTidalHeaders(session)
        val encodedId = urlEncode(playlistId)
        val cc = urlEncode(session.countryCode)
        val out = mutableListOf<PlatformSyncedTrack>()
        val limit = 100

        for (page in 0 until 5) {
            val offset = page * limit
            var resp = httpGet(
                "$TIDAL_API_V1/playlists/$encodedId/items?countryCode=$cc&limit=$limit&offset=$offset",
                headers,
            )
            if (resp == null || !resp.isSuccessful) {
                resp = httpGet(
                    "$TIDAL_API_V1/playlists/$encodedId/tracks?countryCode=$cc&limit=$limit&offset=$offset",
                    headers,
                )
            }
            if (resp == null || !resp.isSuccessful) break
            val root = parseJsonObjectSafe(resp.body) ?: break
            val items = root.optJSONArray("items") ?: break
            if (items.length() == 0) break
            for (i in 0 until items.length()) {
                val entry = items.optJSONObject(i) ?: continue
                val trackObj = entry.optJSONObject("item") ?: entry
                parseTidalTrackObject(trackObj)?.let { out.add(it) }
            }
            if (items.length() < limit) break
        }
        return out
    }

    private suspend fun resolveTidalDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val trackId = track.id.trim()
        if (trackId.isBlank() || !trackId.all { it.isDigit() }) return null
        val session = resolveTidalSession(creds) ?: return null
        val headers = buildTidalHeaders(session)
        val cc = urlEncode(session.countryCode)

        val qualityTiers = listOf("HI_RES_LOSSLESS", "LOSSLESS", "HIGH")
        for (quality in qualityTiers) {
            val url = "$TIDAL_API_V1/tracks/$trackId/playbackinfopostpaywall" +
                "?countryCode=$cc&audioquality=$quality&playbackmode=STREAM&assetpresentation=FULL"
            val resp = httpGet(url, headers, maxRetries = 1) ?: continue
            if (!resp.isSuccessful) continue
            val jo = parseJsonObjectSafe(resp.body) ?: continue
            val manifestMime = jo.optString("manifestMimeType")
            val manifestB64 = jo.optString("manifest")
            if (manifestB64.isBlank()) continue

            val decoded = decodeBase64ToString(manifestB64)
            if (decoded.isBlank()) continue

            val bitDepth = jo.optInt("bitDepth", if (quality == "HI_RES_LOSSLESS") 24 else 16)
            val sampleRate = jo.optInt("sampleRate", if (quality == "HI_RES_LOSSLESS") 96000 else 44100)
            val audioQuality = jo.optString("audioQuality", quality)

            if (manifestMime.contains("vnd.tidal.bts", ignoreCase = true) || decoded.trimStart().startsWith("{")) {
                val bts = parseJsonObjectSafe(decoded) ?: continue
                val encType = bts.optString("encryptionType", "NONE")
                if (!encType.equals("NONE", ignoreCase = true) && encType.isNotBlank()) {
                    continue
                }
                val urlsArr = bts.optJSONArray("urls")
                val streamUrl = urlsArr?.optString(0).orEmpty()
                if (!streamUrl.startsWith("http")) continue
                val codecs = bts.optString("codecs").lowercase(Locale.US)
                val mime = bts.optString("mimeType").lowercase(Locale.US)
                val isFlac = codecs.contains("flac") || mime.contains("flac") || audioQuality.contains("LOSSLESS", true)
                val codecLabel = when {
                    isFlac && (bitDepth >= 24 || sampleRate >= 88200) ->
                        "FLAC ${bitDepth}-bit/${sampleRate / 1000}kHz"
                    isFlac -> "FLAC 16-bit/${sampleRate / 1000}kHz"
                    else -> "AAC 320k"
                }
                val bitrateKbps = when {
                    isFlac && bitDepth >= 24 -> ((bitDepth * sampleRate * 2) / 1500).coerceAtLeast(2400)
                    isFlac -> 1411
                    else -> 320
                }
                return PlatformResolvedPlayableStream(
                    streamUrl = streamUrl,
                    headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                    codecLabel = codecLabel,
                    bitrateKbps = bitrateKbps,
                    isLossless = isFlac,
                    sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL,
                    resolvedVia = "TIDAL Official Playback ($audioQuality)",
                )
            } else if (manifestMime.contains("dash+xml", ignoreCase = true) && !decoded.contains("ContentProtection", true)) {
                val baseUrlMatch = Regex("""<BaseURL>([^<]+)</BaseURL>""").find(decoded)
                val directDashUrl = baseUrlMatch?.groupValues?.getOrNull(1)?.replace("&amp;", "&").orEmpty()
                if (directDashUrl.startsWith("http")) {
                    val isLossless = decoded.contains("flac", true) || quality.contains("LOSSLESS", true)
                    return PlatformResolvedPlayableStream(
                        streamUrl = directDashUrl,
                        headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                        codecLabel = if (isLossless) "FLAC ${bitDepth}-bit/${sampleRate / 1000}kHz" else "AAC",
                        bitrateKbps = if (isLossless) 2400 else 320,
                        isLossless = isLossless,
                        sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL,
                        resolvedVia = "TIDAL Hi-Res DASH ($audioQuality)",
                    )
                }
            }
        }
        return null
    }

    private fun parseTidalPlaylistObject(
        obj: JSONObject,
        isCollection: Boolean,
    ): PlatformSyncedPlaylist? {
        val uuid = obj.optString("uuid").trim()
        val title = obj.optString("title").trim()
        if (uuid.isBlank() || title.isBlank()) return null
        val desc = obj.optString("description").trim()
        val coverId = obj.optString("squareImage").ifBlank { obj.optString("image") }
        val coverUrl = if (coverId.isNotBlank()) formatTidalImageUrl(coverId, 640) else ""
        val trackCount = obj.optInt("numberOfTracks", 0)
        val creator = obj.optJSONObject("creator")?.optString("name").orEmpty()
            .ifBlank { if (isCollection) "TIDAL" else "My TIDAL" }
        return PlatformSyncedPlaylist(
            id = uuid,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL,
            title = title,
            description = desc,
            coverUrl = coverUrl,
            trackCount = trackCount,
            ownerName = creator,
            isLibraryCollection = isCollection,
        )
    }

    private fun parseTidalTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
        val title = obj.optString("title").trim()
        if (title.isBlank()) return null

        val version = obj.optString("version").trim()
        val fullTitle = if (version.isNotBlank() && !title.contains(version, true)) "$title ($version)" else title

        val artistsArr = obj.optJSONArray("artists")
        val artistList = mutableListOf<String>()
        if (artistsArr != null) {
            for (i in 0 until artistsArr.length()) {
                val name = artistsArr.optJSONObject(i)?.optString("name").orEmpty().trim()
                if (name.isNotBlank()) artistList.add(name)
            }
        }
        val artist = artistList.joinToString(", ")
            .ifBlank { obj.optJSONObject("artist")?.optString("name").orEmpty() }

        val albumObj = obj.optJSONObject("album")
        val albumName = albumObj?.optString("title").orEmpty()
        val albumCover = albumObj?.optString("cover").orEmpty()
        val coverUrl = if (albumCover.isNotBlank()) formatTidalImageUrl(albumCover, 640) else ""
        val durationMs = obj.optLong("duration", 0L) * 1000L
        val isrc = obj.optString("isrc").trim()

        val tags = obj.optJSONObject("mediaMetadata")?.optJSONArray("tags")
        val tagSet = mutableSetOf<String>()
        if (tags != null) {
            for (i in 0 until tags.length()) tagSet.add(tags.optString(i).uppercase(Locale.US))
        }
        val qualityRaw = obj.optString("audioQuality").uppercase(Locale.US)
        val codecHint = when {
            tagSet.contains("HIRES_LOSSLESS") || qualityRaw == "HI_RES_LOSSLESS" -> "FLAC HI_RES 24-BIT"
            tagSet.contains("DOLBY_ATMOS") -> "DOLBY_ATMOS"
            tagSet.contains("LOSSLESS") || qualityRaw == "LOSSLESS" -> "FLAC LOSSLESS"
            else -> "AAC 320K"
        }

        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.TIDAL,
            title = fullTitle,
            artist = artist,
            album = albumName,
            durationMs = durationMs,
            coverUrl = coverUrl,
            isrc = isrc,
            codecHint = codecHint,
            sourceUri = if (id.isNotBlank()) "tidal:track:$id" else "",
        )
    }

    private fun formatTidalImageUrl(imageUuid: String, sizePx: Int): String {
        if (imageUuid.startsWith("http")) return imageUuid
        val path = imageUuid.trim().replace("-", "/")
        return "https://resources.tidal.com/images/$path/${sizePx}x${sizePx}.jpg"
    }

    private fun parseJwtPayload(jwt: String): JSONObject? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        val padded = parts[1].replace('-', '+').replace('_', '/').let { s ->
            val rem = s.length % 4
            if (rem == 0) s else s + "=".repeat(4 - rem)
        }
        return parseJsonObjectSafe(decodeBase64ToString(padded))
    }

    // -------------------------------------------------------------------------
    // Qobuz Studio Authenticated Library & 24-bit Hi-Res FLAC Adapter
    // -------------------------------------------------------------------------

    private const val QOBUZ_API_BASE = "https://www.qobuz.com/api.json/0.2"
    private const val QOBUZ_WEB_ORIGIN = "https://play.qobuz.com"
    private const val QOBUZ_FALLBACK_APP_ID = "950096963"

    private fun extractQobuzUserAuthToken(creds: ResolvedPlatformCredentials): String {
        val fromCookie = extractTokenOrCookie(creds, "user_auth_token", "qobuz_token", "qobuz")
        if (fromCookie.isNotBlank() && !fromCookie.contains('{')) return fromCookie
        if (fromCookie.startsWith("{")) {
            val nested = parseJsonObjectSafe(fromCookie)?.optString("user_auth_token").orEmpty()
            if (nested.isNotBlank()) return nested
        }
        return creds.primaryToken.removePrefix("Bearer ").trim()
    }

    private suspend fun resolveQobuzAppCredentials(
        forceRefresh: Boolean = false,
    ): CachedQobuzAppCredentials {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            cachedQobuzAppCredentials?.let { cached ->
                if (now < cached.expiresAtMs && cached.appId.isNotBlank()) {
                    return cached
                }
            }
        }

        val loginHtml = httpGet("$QOBUZ_WEB_ORIGIN/login", maxRetries = 1)?.body.orEmpty()
        val bundlePath = Regex("<script\\s+src=\"(/resources/[^\"]+/bundle\\.js)\"").find(loginHtml)
            ?.groupValues?.getOrNull(1)
        if (!bundlePath.isNullOrBlank()) {
            val bundleJs = httpGet("$QOBUZ_WEB_ORIGIN$bundlePath", maxRetries = 1)?.body.orEmpty()
            if (bundleJs.isNotBlank()) {
                val appId = Regex("production:\\{api:\\{appId:\"(\\d+)\"").find(bundleJs)
                    ?.groupValues?.getOrNull(1)
                    .orEmpty()
                    .ifBlank { QOBUZ_FALLBACK_APP_ID }

                var extractedSecret = ""
                val seedMatches = Regex("""[a-z]\.initialSeed\("([^"]+)",window\.utimezone\.([a-z]+)\)""")
                    .findAll(bundleJs)
                for (seedMatch in seedMatches) {
                    val seed = seedMatch.groupValues.getOrNull(1).orEmpty()
                    val tz = seedMatch.groupValues.getOrNull(2).orEmpty()
                    if (seed.isBlank() || tz.isBlank()) continue
                    val capitalizedTz = tz.replaceFirstChar { it.uppercase(Locale.US) }
                    val infoPattern = Regex(
                        "name:\"[^\"]*/$capitalizedTz\",info:\"([^\"]+)\",extras:\"([^\"]+)\"",
                        RegexOption.IGNORE_CASE,
                    )
                    val infoMatch = infoPattern.find(bundleJs) ?: continue
                    val info = infoMatch.groupValues.getOrNull(1).orEmpty()
                    val extras = infoMatch.groupValues.getOrNull(2).orEmpty()
                    val combined = seed + info + extras
                    if (combined.length > 44) {
                        val trimmed = combined.substring(0, combined.length - 44)
                        val decoded = decodeBase64ToString(trimmed)
                        if (decoded.length in 24..64 && decoded.all { it.isLetterOrDigit() }) {
                            extractedSecret = decoded
                            break
                        }
                    }
                }

                val credsObj = CachedQobuzAppCredentials(
                    appId = appId,
                    appSecret = extractedSecret,
                    expiresAtMs = now + QOBUZ_APP_CRED_TTL_MS,
                )
                synchronized(qobuzCredsLock) {
                    cachedQobuzAppCredentials = credsObj
                }
                return credsObj
            }
        }

        val fallback = CachedQobuzAppCredentials(
            appId = QOBUZ_FALLBACK_APP_ID,
            appSecret = "",
            expiresAtMs = now + 15L * 60L * 1000L,
        )
        synchronized(qobuzCredsLock) {
            cachedQobuzAppCredentials = fallback
        }
        return fallback
    }

    private fun buildQobuzHeaders(
        userAuthToken: String,
        appId: String,
    ): Map<String, String> = mapOf(
        "X-User-Auth-Token" to userAuthToken,
        "X-App-Id" to appId,
        "Accept" to "application/json",
        "Origin" to QOBUZ_WEB_ORIGIN,
        "Referer" to "$QOBUZ_WEB_ORIGIN/",
    )

    private suspend fun syncQobuzAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val userToken = extractQobuzUserAuthToken(creds)
        if (userToken.isBlank()) return@coroutineScope null
        val appCreds = resolveQobuzAppCredentials()
        val headers = buildQobuzHeaders(userToken, appCreds.appId)

        val userDeferred = async {
            httpGet("$QOBUZ_API_BASE/user/get?app_id=${appCreds.appId}", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val playlistsDeferred = async {
            httpGet(
                "$QOBUZ_API_BASE/playlist/getUserPlaylists?app_id=${appCreds.appId}&limit=50&offset=0&extra=tracks",
                headers,
            )?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val favoritesDeferred = async {
            httpGet(
                "$QOBUZ_API_BASE/favorite/getUserFavorites?app_id=${appCreds.appId}&type=tracks&limit=100&offset=0",
                headers,
            )?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val userJson = userDeferred.await()
        val playlistsJson = playlistsDeferred.await()
        val favoritesJson = favoritesDeferred.await()

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        playlistsJson?.optJSONObject("playlists")?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseQobuzPlaylistObject(obj)?.let { playlists.add(it) }
            }
        }

        val likedTracks = mutableListOf<PlatformSyncedTrack>()
        favoritesJson?.optJSONObject("tracks")?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseQobuzTrackObject(obj)?.let { likedTracks.add(it) }
            }
        }

        if (userJson == null && playlists.isEmpty() && likedTracks.isEmpty()) {
            return@coroutineScope null
        }

        val accountName = userJson?.optString("display_name").orEmpty()
            .ifBlank { userJson?.optString("login").orEmpty() }
            .ifBlank { creds.username.ifBlank { "Qobuz Studio Listener" } }
        val avatarUrl = userJson?.optString("avatar").orEmpty()

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = emptyList(),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Qobuz Studio synced (${playlists.size} playlists, ${likedTracks.size} favorites)",
        )
    }

    private suspend fun fetchQobuzPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val userToken = extractQobuzUserAuthToken(creds)
        if (userToken.isBlank()) return emptyList()
        val appCreds = resolveQobuzAppCredentials()
        val headers = buildQobuzHeaders(userToken, appCreds.appId)

        val out = mutableListOf<PlatformSyncedTrack>()
        val limit = 150
        for (page in 0 until 4) {
            val offset = page * limit
            val url = "$QOBUZ_API_BASE/playlist/get?app_id=${appCreds.appId}" +
                "&playlist_id=${urlEncode(playlistId)}&extra=tracks&limit=$limit&offset=$offset"
            val resp = httpGet(url, headers) ?: break
            if (!resp.isSuccessful) break
            val root = parseJsonObjectSafe(resp.body) ?: break
            val items = root.optJSONObject("tracks")?.optJSONArray("items") ?: break
            if (items.length() == 0) break
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                parseQobuzTrackObject(obj)?.let { out.add(it) }
            }
            if (items.length() < limit) break
        }
        return out
    }

    private suspend fun resolveQobuzDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val trackId = track.id.trim()
        if (trackId.isBlank() || !trackId.all { it.isDigit() }) return null
        val userToken = extractQobuzUserAuthToken(creds)
        if (userToken.isBlank()) return null

        val appCreds = resolveQobuzAppCredentials()
        if (appCreds.appSecret.isBlank()) return null
        val headers = buildQobuzHeaders(userToken, appCreds.appId)

        val formatIds = listOf(27, 7, 6, 5)
        for (formatId in formatIds) {
            val ts = System.currentTimeMillis() / 1000L
            val sigRaw = "trackgetFileUrlformat_id${formatId}intentstreamtrack_id${trackId}${ts}${appCreds.appSecret}"
            val sig = md5Hex(sigRaw)
            val url = "$QOBUZ_API_BASE/track/getFileUrl" +
                "?app_id=${appCreds.appId}&track_id=$trackId&format_id=$formatId&intent=stream&request_ts=$ts&request_sig=$sig"
            val resp = httpGet(url, headers, maxRetries = 1) ?: continue
            if (!resp.isSuccessful) continue
            val jo = parseJsonObjectSafe(resp.body) ?: continue
            if (jo.optBoolean("sample", false)) continue
            val fileUrl = jo.optString("url").trim()
            if (!fileUrl.startsWith("http")) continue

            val bitDepth = jo.optInt("bit_depth", if (formatId >= 7) 24 else 16)
            val sampleRateKhz = jo.optDouble("sampling_rate", 44.1)
            val isFlac = formatId >= 6 || jo.optString("mime_type").contains("flac", true)
            val codecLabel = when {
                isFlac && bitDepth >= 24 -> "FLAC ${bitDepth}-bit/${sampleRateKhz}kHz"
                isFlac -> "FLAC 16-bit/44.1kHz"
                else -> "MP3 320k"
            }
            val bitrateKbps = when {
                formatId == 27 -> 5200
                formatId == 7 -> 3200
                formatId == 6 -> 1411
                else -> 320
            }
            return PlatformResolvedPlayableStream(
                streamUrl = fileUrl,
                headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = codecLabel,
                bitrateKbps = bitrateKbps,
                isLossless = isFlac,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ,
                resolvedVia = "Qobuz Studio Direct (format $formatId)",
            )
        }
        return null
    }

    private fun parseQobuzPlaylistObject(obj: JSONObject): PlatformSyncedPlaylist? {
        val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
        val title = obj.optString("name").trim()
        if (id.isBlank() || title.isBlank()) return null
        val desc = obj.optString("description").trim()
        val cover = obj.optJSONArray("images300")?.optString(0).orEmpty()
            .ifBlank { obj.optJSONArray("images150")?.optString(0).orEmpty() }
            .ifBlank { obj.optJSONArray("images")?.optString(0).orEmpty() }
        val count = obj.optInt("tracks_count", 0)
        val owner = obj.optJSONObject("owner")?.optString("name").orEmpty().ifBlank { "Qobuz" }

        val inlineTracks = mutableListOf<PlatformSyncedTrack>()
        obj.optJSONObject("tracks")?.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseQobuzTrackObject(it) }?.let { inlineTracks.add(it) }
            }
        }

        return PlatformSyncedPlaylist(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ,
            title = title,
            description = desc,
            coverUrl = cover,
            trackCount = max(count, inlineTracks.size),
            tracks = inlineTracks,
            ownerName = owner,
            isLibraryCollection = false,
        )
    }

    private fun parseQobuzTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
        val title = obj.optString("title").trim()
        if (title.isBlank()) return null

        val version = obj.optString("version").trim()
        val fullTitle = if (version.isNotBlank() && !title.contains(version, true)) "$title ($version)" else title

        val albumObj = obj.optJSONObject("album")
        val performer = obj.optJSONObject("performer")?.optString("name").orEmpty()
            .ifBlank { albumObj?.optJSONObject("artist")?.optString("name").orEmpty() }
        val albumTitle = albumObj?.optString("title").orEmpty()
        val imgObj = albumObj?.optJSONObject("image")
        val coverUrl = imgObj?.optString("large").orEmpty()
            .ifBlank { imgObj?.optString("small").orEmpty() }
            .ifBlank { imgObj?.optString("thumbnail").orEmpty() }
        val durationMs = obj.optLong("duration", 0L) * 1000L
        val isrc = obj.optString("isrc").trim()
        val maxBitDepth = obj.optInt("maximum_bit_depth", 16)
        val maxSampleRate = obj.optDouble("maximum_sampling_rate", 44.1)
        val isHiRes = obj.optBoolean("hires", false) || maxBitDepth >= 24 || maxSampleRate >= 88.2
        val codecHint = if (isHiRes) "FLAC HI_RES ${maxBitDepth}-BIT" else "FLAC LOSSLESS"

        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QOBUZ,
            title = fullTitle,
            artist = performer,
            album = albumTitle,
            durationMs = durationMs,
            coverUrl = coverUrl,
            isrc = isrc,
            codecHint = codecHint,
            sourceUri = if (id.isNotBlank()) "qobuz:track:$id" else "",
        )
    }

    // -------------------------------------------------------------------------
    // Deezer Authenticated GW-Light + Public API & Media Stream Adapter
    // -------------------------------------------------------------------------

    private const val DEEZER_GW_URL = "https://www.deezer.com/ajax/gw-light.php"
    private const val DEEZER_PUBLIC_API = "https://api.deezer.com"
    private const val DEEZER_MEDIA_URL = "https://media.deezer.com/v1/get_url"

    private fun extractDeezerArl(creds: ResolvedPlatformCredentials): String {
        val fromCookie = extractTokenOrCookie(creds, "arl")
        if (fromCookie.length >= 64) return fromCookie
        val clean = creds.primaryToken.trim()
        return if (clean.length >= 64 && !clean.contains(';')) clean else ""
    }

    private suspend fun resolveDeezerGwContext(
        creds: ResolvedPlatformCredentials,
        forceRefresh: Boolean = false,
    ): DeezerGwContext? {
        val arl = extractDeezerArl(creds)
        if (arl.isBlank()) return null

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            deezerContextCache[arl]?.let { (ctx, exp) ->
                if (now < exp && ctx.apiToken.isNotBlank()) return ctx
            }
        }

        val initialCookie = if (creds.cookieHeader.contains("arl=", true)) {
            creds.cookieHeader
        } else {
            "arl=$arl"
        }
        val resp = httpPostJson(
            url = "$DEEZER_GW_URL?method=deezer.getUserData&input=3&api_version=1.0&api_token=",
            jsonBody = "{}",
            headers = mapOf(
                "Cookie" to initialCookie,
                "Origin" to "https://www.deezer.com",
                "Referer" to "https://www.deezer.com/",
                "Accept" to "application/json",
            ),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null

        val root = parseJsonObjectSafe(resp.body) ?: return null
        val results = root.optJSONObject("results") ?: return null
        val user = results.optJSONObject("USER") ?: return null
        val uid = user.optString("USER_ID").ifBlank { user.optLong("USER_ID", 0L).toString() }
        if (uid.isBlank() || uid == "0") return null

        val setCookie = resp.headers["set-cookie"].orEmpty()
        val sid = Regex("""sid=([^;\s]+)""").find(setCookie)?.groupValues?.getOrNull(1).orEmpty()
        val mergedCookies = mergeCookieHeaders(
            listOf(initialCookie, if (sid.isNotBlank()) "sid=$sid" else "")
        )

        val apiToken = results.optString("checkForm").trim()
        val userName = user.optString("BLOG_NAME").ifBlank { creds.username.ifBlank { "Deezer Listener" } }
        val picHash = user.optString("USER_PICTURE")
        val avatarUrl = if (picHash.isNotBlank()) {
            "https://e-cdns-images.dzcdn.net/images/user/$picHash/250x250-000000-80-0-0.jpg"
        } else {
            ""
        }
        val options = user.optJSONObject("OPTIONS")
        val licenseToken = options?.optString("license_token").orEmpty()
        val supportsLossless = options?.optBoolean("web_lossless", false) == true ||
            options?.optBoolean("mobile_lossless", false) == true

        val ctx = DeezerGwContext(
            arl = arl,
            cookieHeader = mergedCookies,
            apiToken = apiToken,
            userId = uid,
            userName = userName,
            avatarUrl = avatarUrl,
            licenseToken = licenseToken,
            supportsLossless = supportsLossless,
        )
        deezerContextCache[arl] = ctx to (now + TOKEN_CACHE_TTL_MS)
        return ctx
    }

    private suspend fun deezerGwCall(
        ctx: DeezerGwContext,
        method: String,
        body: JSONObject,
    ): JSONObject? {
        val url = "$DEEZER_GW_URL?method=${urlEncode(method)}&input=3&api_version=1.0&api_token=${urlEncode(ctx.apiToken)}"
        val resp = httpPostJson(
            url = url,
            jsonBody = body.toString(),
            headers = mapOf(
                "Cookie" to ctx.cookieHeader,
                "Origin" to "https://www.deezer.com",
                "Referer" to "https://www.deezer.com/",
                "Accept" to "application/json",
            ),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null
        return parseJsonObjectSafe(resp.body)?.optJSONObject("results")
    }

    private suspend fun syncDeezerAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val gwCtx = resolveDeezerGwContext(creds)
        if (gwCtx != null) {
            val playlistsDeferred = async {
                fetchDeezerUserPlaylists(gwCtx)
            }
            val favoritesDeferred = async {
                deezerGwCall(
                    ctx = gwCtx,
                    method = "favorite_song.getList",
                    body = JSONObject().apply {
                        put("user_id", gwCtx.userId.toLongOrNull() ?: 0L)
                        put("start", 0)
                        put("nb", 150)
                    },
                )
            }
            val historyDeferred = async {
                deezerGwCall(
                    ctx = gwCtx,
                    method = "deezer.pageProfile",
                    body = JSONObject().apply {
                        put("user_id", gwCtx.userId)
                        put("tab", "history")
                        put("nb", 50)
                    },
                )
            }

            val playlists = playlistsDeferred.await()
            val favResults = favoritesDeferred.await()
            val historyResults = historyDeferred.await()

            val likedTracks = mutableListOf<PlatformSyncedTrack>()
            favResults?.optJSONArray("data")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { parseDeezerGwTrackObject(it) }?.let { likedTracks.add(it) }
                }
            }

            val recentTracks = mutableListOf<PlatformSyncedTrack>()
            historyResults?.optJSONObject("TAB")?.optJSONObject("history")?.optJSONArray("data")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { parseDeezerGwTrackObject(it) }?.let { recentTracks.add(it) }
                }
            }

            return@coroutineScope PlatformFullAccountSyncBundle(
                platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
                accountName = gwCtx.userName,
                avatarUrl = gwCtx.avatarUrl,
                playlists = playlists,
                likedTracks = dedupeTracks(likedTracks),
                recentlyPlayed = dedupeTracks(recentTracks),
                heavyRotationOrTop = likedTracks.take(20),
                syncedAtMs = System.currentTimeMillis(),
                hasDirectStreamCapability = true,
                statusLabel = "Deezer synced (${playlists.size} playlists, ${likedTracks.size} favorites)",
            )
        }

        val accessToken = creds.primaryToken.trim()
        val meUrl = when {
            accessToken.isNotBlank() && !accessToken.contains(';') ->
                "$DEEZER_PUBLIC_API/user/me?access_token=${urlEncode(accessToken)}"
            creds.username.isNotBlank() ->
                "$DEEZER_PUBLIC_API/user/${urlEncode(creds.username)}"
            else -> return@coroutineScope null
        }
        val meJson = httpGet(meUrl)?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
            ?: return@coroutineScope null
        if (meJson.has("error")) return@coroutineScope null
        val uid = meJson.optString("id").trim()
        if (uid.isBlank()) return@coroutineScope null

        val plUrl = "$DEEZER_PUBLIC_API/user/$uid/playlists?limit=50" +
            if (accessToken.isNotBlank() && !accessToken.contains(';')) "&access_token=${urlEncode(accessToken)}" else ""
        val trUrl = "$DEEZER_PUBLIC_API/user/$uid/tracks?limit=100" +
            if (accessToken.isNotBlank() && !accessToken.contains(';')) "&access_token=${urlEncode(accessToken)}" else ""

        val plResp = async { httpGet(plUrl)?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) } }
        val trResp = async { httpGet(trUrl)?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) } }

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        plResp.await()?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseDeezerPublicPlaylist(it) }?.let { playlists.add(it) }
            }
        }
        val likedTracks = mutableListOf<PlatformSyncedTrack>()
        trResp.await()?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseDeezerPublicTrack(it) }?.let { likedTracks.add(it) }
            }
        }

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
            accountName = meJson.optString("name").ifBlank { creds.username.ifBlank { "Deezer Listener" } },
            avatarUrl = meJson.optString("picture_medium"),
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = emptyList(),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Deezer synced (${playlists.size} playlists, ${likedTracks.size} tracks)",
        )
    }

    private suspend fun fetchDeezerUserPlaylists(ctx: DeezerGwContext): List<PlatformSyncedPlaylist> {
        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seen = linkedSetOf<String>()

        val gwProfile = deezerGwCall(
            ctx = ctx,
            method = "deezer.pageProfile",
            body = JSONObject().apply {
                put("user_id", ctx.userId)
                put("tab", "playlists")
                put("nb", 60)
            },
        )
        gwProfile?.optJSONObject("TAB")?.optJSONObject("playlists")?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("PLAYLIST_ID").trim()
                val title = obj.optString("TITLE").trim()
                if (id.isBlank() || title.isBlank() || !seen.add(id)) continue
                val pic = obj.optString("PLAYLIST_PICTURE")
                val picType = obj.optString("PICTURE_TYPE", "playlist")
                val cover = if (pic.isNotBlank()) {
                    "https://e-cdns-images.dzcdn.net/images/$picType/$pic/500x500-000000-80-0-0.jpg"
                } else {
                    ""
                }
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
                        title = title,
                        description = "",
                        coverUrl = cover,
                        trackCount = obj.optInt("NB_SONG", 0),
                        ownerName = obj.optString("PARENT_USERNAME").ifBlank { ctx.userName },
                        isLibraryCollection = obj.optBoolean("IS_LOVED_TRACK", false),
                    )
                )
            }
        }

        if (playlists.isEmpty()) {
            val pubResp = httpGet("$DEEZER_PUBLIC_API/user/${urlEncode(ctx.userId)}/playlists?limit=50")
            pubResp?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
                ?.optJSONArray("data")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val pl = arr.optJSONObject(i)?.let { parseDeezerPublicPlaylist(it) } ?: continue
                        if (seen.add(pl.id)) playlists.add(pl)
                    }
                }
        }
        return playlists
    }

    private suspend fun fetchDeezerPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val gwCtx = resolveDeezerGwContext(creds)
        if (gwCtx != null) {
            val res = deezerGwCall(
                ctx = gwCtx,
                method = "playlist.getSongs",
                body = JSONObject().apply {
                    put("playlist_id", playlistId)
                    put("start", 0)
                    put("nb", 250)
                },
            )
            val data = res?.optJSONArray("data")
            if (data != null && data.length() > 0) {
                val tracks = mutableListOf<PlatformSyncedTrack>()
                for (i in 0 until data.length()) {
                    data.optJSONObject(i)?.let { parseDeezerGwTrackObject(it) }?.let { tracks.add(it) }
                }
                if (tracks.isNotEmpty()) return tracks
            }
        }

        val resp = httpGet("$DEEZER_PUBLIC_API/playlist/${urlEncode(playlistId)}/tracks?limit=150")
            ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val data = parseJsonObjectSafe(resp.body)?.optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until data.length()) {
            data.optJSONObject(i)?.let { parseDeezerPublicTrack(it) }?.let { out.add(it) }
        }
        return out
    }

    private suspend fun resolveDeezerDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val songId = track.id.trim()
        if (songId.isBlank() || !songId.all { it.isDigit() }) return null
        val gwCtx = resolveDeezerGwContext(creds) ?: return null
        if (gwCtx.licenseToken.isBlank()) return null

        val listRes = deezerGwCall(
            ctx = gwCtx,
            method = "song.getListData",
            body = JSONObject().apply {
                put("sng_ids", JSONArray().put(songId))
            },
        ) ?: return null
        val songObj = listRes.optJSONArray("data")?.optJSONObject(0) ?: return null
        val trackToken = songObj.optString("TRACK_TOKEN").trim()
        if (trackToken.isBlank()) return null

        val formatsArr = JSONArray().apply {
            if (gwCtx.supportsLossless) {
                put(JSONObject().put("cipher", "NONE").put("format", "FLAC"))
            }
            put(JSONObject().put("cipher", "NONE").put("format", "MP3_320"))
            put(JSONObject().put("cipher", "NONE").put("format", "MP3_128"))
        }
        val mediaReq = JSONObject().apply {
            put("license_token", gwCtx.licenseToken)
            put("media", JSONArray().put(JSONObject().put("type", "FULL").put("formats", formatsArr)))
            put("track_tokens", JSONArray().put(trackToken))
        }

        val resp = httpPostJson(
            url = DEEZER_MEDIA_URL,
            jsonBody = mediaReq.toString(),
            headers = mapOf(
                "Cookie" to gwCtx.cookieHeader,
                "Accept" to "application/json",
            ),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null
        val root = parseJsonObjectSafe(resp.body) ?: return null
        val mediaArr = root.optJSONArray("data")?.optJSONObject(0)?.optJSONArray("media") ?: return null
        for (i in 0 until mediaArr.length()) {
            val mediaObj = mediaArr.optJSONObject(i) ?: continue
            val cipherType = mediaObj.optJSONObject("cipher")?.optString("type").orEmpty()
            if (cipherType.isNotBlank() && !cipherType.equals("NONE", ignoreCase = true)) {
                continue
            }
            val fmt = mediaObj.optString("format").uppercase(Locale.US)
            val sourceUrl = mediaObj.optJSONArray("sources")?.optJSONObject(0)?.optString("url").orEmpty()
            if (!sourceUrl.startsWith("http")) continue
            val isFlac = fmt.contains("FLAC")
            return PlatformResolvedPlayableStream(
                streamUrl = sourceUrl,
                headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = if (isFlac) "FLAC 16-bit" else if (fmt.contains("320")) "MP3 320k" else "MP3 128k",
                bitrateKbps = if (isFlac) 1411 else if (fmt.contains("320")) 320 else 128,
                isLossless = isFlac,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
                resolvedVia = "Deezer Direct ($fmt)",
            )
        }
        return null
    }

    private fun parseDeezerGwTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optString("SNG_ID").trim()
        val title = obj.optString("SNG_TITLE").trim()
        if (title.isBlank()) return null
        val version = obj.optString("VERSION").trim()
        val fullTitle = if (version.isNotBlank() && !title.contains(version, true)) "$title $version" else title
        val artist = obj.optString("ART_NAME").trim()
        val album = obj.optString("ALB_TITLE").trim()
        val picHash = obj.optString("ALB_PICTURE").trim()
        val cover = if (picHash.isNotBlank()) {
            "https://e-cdns-images.dzcdn.net/images/cover/$picHash/500x500-000000-80-0-0.jpg"
        } else {
            ""
        }
        val durationMs = obj.optLong("DURATION", 0L) * 1000L
        val isrc = obj.optString("ISRC").trim()
        val preview = obj.optJSONArray("MEDIA")?.optJSONObject(0)?.optString("HREF").orEmpty()
            .takeIf { it.startsWith("http") }
        val hasFlac = obj.optLong("FILESIZE_FLAC", 0L) > 0L

        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
            title = fullTitle,
            artist = artist,
            album = album,
            durationMs = durationMs,
            coverUrl = cover,
            isrc = isrc,
            previewUrl = preview,
            codecHint = if (hasFlac) "FLAC LOSSLESS" else "MP3 320K",
            sourceUri = if (id.isNotBlank()) "deezer:track:$id" else "",
        )
    }

    private fun parseDeezerPublicPlaylist(obj: JSONObject): PlatformSyncedPlaylist? {
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val cover = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }
            .ifBlank { obj.optString("picture_medium") }
        return PlatformSyncedPlaylist(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
            title = title,
            description = obj.optString("description"),
            coverUrl = cover,
            trackCount = obj.optInt("nb_tracks", 0),
            ownerName = obj.optJSONObject("creator")?.optString("name").orEmpty(),
            isLibraryCollection = obj.optBoolean("is_loved_track", false),
        )
    }

    private fun parseDeezerPublicTrack(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        if (title.isBlank()) return null
        val artist = obj.optJSONObject("artist")?.optString("name").orEmpty()
        val albumObj = obj.optJSONObject("album")
        val album = albumObj?.optString("title").orEmpty()
        val cover = albumObj?.optString("cover_xl").orEmpty()
            .ifBlank { albumObj?.optString("cover_big").orEmpty() }
            .ifBlank { albumObj?.optString("cover_medium").orEmpty() }
        val durationMs = obj.optLong("duration", 0L) * 1000L
        val preview = obj.optString("preview").takeIf { it.startsWith("http") }
        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            coverUrl = cover,
            isrc = obj.optString("isrc"),
            previewUrl = preview,
            codecHint = "FLAC LOSSLESS",
            sourceUri = if (id.isNotBlank()) "deezer:track:$id" else "",
        )
    }

    // -------------------------------------------------------------------------
    // SoundCloud Authenticated API v2 & Transcoding Stream Resolver
    // -------------------------------------------------------------------------

    private const val SOUNDCLOUD_API_V2 = "https://api-v2.soundcloud.com"
    private val scAssetScriptRegex = Regex("""https://a-v2\.sndcdn\.com/assets/[^"'\s]+\.js""")
    private val scClientIdRegex = Regex("""client_id["']?\s*[:=]\s*["']([A-Za-z0-9]{24,40})["']""")

    private fun extractSoundCloudOAuthToken(creds: ResolvedPlatformCredentials): String {
        val fromCookie = extractTokenOrCookie(creds, "oauth_token")
        if (fromCookie.isNotBlank()) return fromCookie
        return creds.primaryToken
            .removePrefix("OAuth ")
            .removePrefix("Bearer ")
            .trim()
    }

    private suspend fun resolveSoundCloudClientId(forceRefresh: Boolean = false): String? {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            cachedSoundCloudClientId?.let { cached ->
                if (now < cached.expiresAtMs && cached.value.isNotBlank()) {
                    return cached.value
                }
            }
        }

        val homeHtml = httpGet("https://soundcloud.com/discover", maxRetries = 1)?.body.orEmpty()
        if (homeHtml.isBlank()) return cachedSoundCloudClientId?.value

        val scripts = scAssetScriptRegex.findAll(homeHtml).map { it.value }.toList().asReversed()
        for (scriptUrl in scripts.take(8)) {
            val js = httpGet(scriptUrl, maxRetries = 1)?.body.orEmpty()
            val match = scClientIdRegex.find(js)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) {
                synchronized(soundCloudClientIdLock) {
                    cachedSoundCloudClientId = CachedStringValue(match, now + SOUNDCLOUD_CLIENT_ID_TTL_MS)
                }
                return match
            }
        }
        return cachedSoundCloudClientId?.value
    }

    private fun buildSoundCloudHeaders(oauthToken: String): Map<String, String> = mapOf(
        "Authorization" to "OAuth $oauthToken",
        "Accept" to "application/json",
        "Origin" to "https://soundcloud.com",
        "Referer" to "https://soundcloud.com/",
    )

    private suspend fun syncSoundCloudAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val oauth = extractSoundCloudOAuthToken(creds)
        if (oauth.isBlank()) return@coroutineScope null
        val clientId = resolveSoundCloudClientId().orEmpty()
        val cidQuery = if (clientId.isNotBlank()) "client_id=${urlEncode(clientId)}" else ""
        val headers = buildSoundCloudHeaders(oauth)

        fun appendCid(base: String): String =
            if (cidQuery.isBlank()) base else if (base.contains('?')) "$base&$cidQuery" else "$base?$cidQuery"

        val meDeferred = async {
            httpGet(appendCid("$SOUNDCLOUD_API_V2/me"), headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val likesDeferred = async {
            httpGet(appendCid("$SOUNDCLOUD_API_V2/me/track_likes?limit=100"), headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val libraryDeferred = async {
            httpGet(appendCid("$SOUNDCLOUD_API_V2/me/library/all?limit=50"), headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val historyDeferred = async {
            httpGet(appendCid("$SOUNDCLOUD_API_V2/me/play-history/tracks?limit=50"), headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val meJson = meDeferred.await()
        val likesJson = likesDeferred.await()
        val libraryJson = libraryDeferred.await()
        val historyJson = historyDeferred.await()

        val likedTracks = mutableListOf<PlatformSyncedTrack>()
        likesJson?.optJSONArray("collection")?.let { arr ->
            for (i in 0 until arr.length()) {
                val trackObj = arr.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseSoundCloudTrackObject(trackObj)?.let { likedTracks.add(it) }
            }
        }

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seenPl = linkedSetOf<String>()
        libraryJson?.optJSONArray("collection")?.let { arr ->
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val plObj = entry.optJSONObject("playlist")
                    ?: entry.optJSONObject("system_playlist")
                    ?: continue
                val pl = parseSoundCloudPlaylistObject(plObj) ?: continue
                if (seenPl.add(pl.id)) playlists.add(pl)
            }
        }

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        historyJson?.optJSONArray("collection")?.let { arr ->
            for (i in 0 until arr.length()) {
                val trackObj = arr.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseSoundCloudTrackObject(trackObj)?.let { recentTracks.add(it) }
            }
        }

        if (meJson == null && likedTracks.isEmpty() && playlists.isEmpty() && recentTracks.isEmpty()) {
            return@coroutineScope null
        }

        val accountName = meJson?.optString("full_name").orEmpty()
            .ifBlank { meJson?.optString("username").orEmpty() }
            .ifBlank { creds.username.ifBlank { "SoundCloud Listener" } }
        val avatarUrl = meJson?.optString("avatar_url").orEmpty().replace("-large.", "-t500x500.")

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "SoundCloud synced (${playlists.size} sets, ${likedTracks.size} likes)",
        )
    }

    private suspend fun fetchSoundCloudPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val oauth = extractSoundCloudOAuthToken(creds)
        if (oauth.isBlank()) return emptyList()
        val clientId = resolveSoundCloudClientId().orEmpty()
        val cidSuffix = if (clientId.isNotBlank()) "&client_id=${urlEncode(clientId)}" else ""
        val headers = buildSoundCloudHeaders(oauth)

        val resp = httpGet(
            "$SOUNDCLOUD_API_V2/playlists/${urlEncode(playlistId)}?representation=full$cidSuffix",
            headers,
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val root = parseJsonObjectSafe(resp.body) ?: return emptyList()
        val tracksArr = root.optJSONArray("tracks") ?: return emptyList()

        val hydratedById = linkedMapOf<String, PlatformSyncedTrack>()
        val orderedIds = mutableListOf<String>()
        val missingIds = mutableListOf<String>()

        for (i in 0 until tracksArr.length()) {
            val obj = tracksArr.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
            if (id.isBlank()) continue
            orderedIds.add(id)
            val parsed = parseSoundCloudTrackObject(obj)
            if (parsed != null && parsed.title.isNotBlank()) {
                hydratedById[id] = parsed
            } else {
                missingIds.add(id)
            }
        }

        if (missingIds.isNotEmpty()) {
            for (batch in missingIds.chunked(45)) {
                val idsParam = batch.joinToString(",")
                val batchResp = httpGet(
                    "$SOUNDCLOUD_API_V2/tracks?ids=$idsParam$cidSuffix",
                    headers,
                ) ?: continue
                if (!batchResp.isSuccessful) continue
                val batchArr = parseJsonArraySafe(batchResp.body) ?: continue
                for (i in 0 until batchArr.length()) {
                    val obj = batchArr.optJSONObject(i) ?: continue
                    val parsed = parseSoundCloudTrackObject(obj) ?: continue
                    hydratedById[parsed.id] = parsed
                }
            }
        }

        return orderedIds.mapNotNull { hydratedById[it] }
    }

    private suspend fun resolveSoundCloudDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val trackId = track.id.trim()
        if (trackId.isBlank() || !trackId.all { it.isDigit() }) return null
        val oauth = extractSoundCloudOAuthToken(creds)
        val clientId = resolveSoundCloudClientId().orEmpty()
        if (oauth.isBlank() && clientId.isBlank()) return null

        val headers = if (oauth.isNotBlank()) buildSoundCloudHeaders(oauth) else mapOf("Accept" to "application/json")
        val url = "$SOUNDCLOUD_API_V2/tracks/$trackId" +
            if (clientId.isNotBlank()) "?client_id=${urlEncode(clientId)}" else ""
        val resp = httpGet(url, headers, maxRetries = 1) ?: return null
        if (!resp.isSuccessful) return null
        val trackObj = parseJsonObjectSafe(resp.body) ?: return null

        val policy = trackObj.optString("policy").uppercase(Locale.US)
        if (policy == "SNIP" || policy == "BLOCK") return null

        val trackAuth = trackObj.optString("track_authorization").trim()
        val transcodings = trackObj.optJSONObject("media")?.optJSONArray("transcodings") ?: return null
        val candidates = mutableListOf<JSONObject>()
        for (i in 0 until transcodings.length()) {
            val t = transcodings.optJSONObject(i) ?: continue
            if (t.optBoolean("snipped", false)) continue
            candidates.add(t)
        }
        if (candidates.isEmpty()) return null

        candidates.sortByDescending { t ->
            val protocol = t.optJSONObject("format")?.optString("protocol").orEmpty().lowercase(Locale.US)
            val mime = t.optJSONObject("format")?.optString("mime_type").orEmpty().lowercase(Locale.US)
            val quality = t.optString("quality").lowercase(Locale.US)
            var score = 0
            if (quality == "hq") score += 40
            if (protocol == "progressive") score += 25
            if (protocol == "hls") score += 18
            if (mime.contains("mp4") || mime.contains("aac")) score += 14
            if (mime.contains("mpeg")) score += 10
            if (mime.contains("opus")) score += 8
            score
        }

        for (candidate in candidates) {
            val transUrl = candidate.optString("url").trim()
            if (!transUrl.startsWith("http")) continue
            val queryParts = mutableListOf<String>()
            if (clientId.isNotBlank()) queryParts.add("client_id=${urlEncode(clientId)}")
            if (trackAuth.isNotBlank()) queryParts.add("track_authorization=${urlEncode(trackAuth)}")
            val fullTransUrl = if (queryParts.isEmpty()) transUrl
            else if (transUrl.contains('?')) "$transUrl&${queryParts.joinToString("&")}"
            else "$transUrl?${queryParts.joinToString("&")}"

            val mediaResp = httpGet(fullTransUrl, headers, maxRetries = 1) ?: continue
            if (!mediaResp.isSuccessful) continue
            val mediaJson = parseJsonObjectSafe(mediaResp.body) ?: continue
            val streamUrl = mediaJson.optString("url").trim()
            if (!streamUrl.startsWith("http")) continue

            val protocol = candidate.optJSONObject("format")?.optString("protocol").orEmpty().uppercase(Locale.US)
            val mime = candidate.optJSONObject("format")?.optString("mime_type").orEmpty().lowercase(Locale.US)
            val isHq = candidate.optString("quality").equals("hq", ignoreCase = true)
            val codecLabel = when {
                mime.contains("mp4") || mime.contains("aac") -> if (isHq) "AAC 256k" else "AAC 128k"
                mime.contains("opus") -> "Opus 160k"
                else -> if (isHq) "MP3 256k" else "MP3 128k"
            }
            val bitrate = when {
                isHq -> 256
                mime.contains("opus") -> 160
                else -> 128
            }
            return PlatformResolvedPlayableStream(
                streamUrl = streamUrl,
                headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = "$codecLabel ($protocol)",
                bitrateKbps = bitrate,
                isLossless = false,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD,
                resolvedVia = "SoundCloud Transcoding ($protocol)",
            )
        }
        return null
    }

    private fun parseSoundCloudPlaylistObject(obj: JSONObject): PlatformSyncedPlaylist? {
        val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val cover = obj.optString("artwork_url").ifBlank {
            obj.optJSONArray("tracks")?.optJSONObject(0)?.optString("artwork_url").orEmpty()
        }.replace("-large.", "-t500x500.")
        val owner = obj.optJSONObject("user")?.optString("username").orEmpty().ifBlank { "SoundCloud" }
        val trackCount = obj.optInt("track_count", obj.optJSONArray("tracks")?.length() ?: 0)
        return PlatformSyncedPlaylist(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD,
            title = title,
            description = obj.optString("description"),
            coverUrl = cover,
            trackCount = trackCount,
            ownerName = owner,
            isLibraryCollection = obj.optBoolean("is_album", false),
        )
    }

    private fun parseSoundCloudTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optString("id").ifBlank { obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty() }
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null

        val userObj = obj.optJSONObject("user")
        val metaObj = obj.optJSONObject("publisher_metadata")
        val artist = metaObj?.optString("artist").orEmpty()
            .ifBlank { userObj?.optString("username").orEmpty() }
        val album = metaObj?.optString("album_title").orEmpty()
        val isrc = metaObj?.optString("isrc").orEmpty()
        val cover = obj.optString("artwork_url")
            .ifBlank { userObj?.optString("avatar_url").orEmpty() }
            .replace("-large.", "-t500x500.")
        val durationMs = obj.optLong("full_duration", obj.optLong("duration", 0L))

        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.SOUNDCLOUD,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            coverUrl = cover,
            isrc = isrc,
            codecHint = "AAC 256K",
            sourceUri = obj.optString("permalink_url").ifBlank { "soundcloud:track:$id" },
        )
    }

    // -------------------------------------------------------------------------
    // YouTube Music Authenticated InnerTube (SAPISIDHASH) Adapter
    // -------------------------------------------------------------------------

    private const val YTM_ORIGIN = "https://music.youtube.com"
    private const val YTM_BROWSE_URL = "https://music.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val YTM_ACCOUNT_MENU_URL = "https://music.youtube.com/youtubei/v1/account/account_menu?prettyPrint=false"
    private const val YTM_CLIENT_VERSION = "1.20250212.01.00"

    private fun resolveYouTubeMusicCookieHeader(
        context: Context,
        creds: ResolvedPlatformCredentials,
    ): String {
        val saved = YouTubePersonalLibraryClient.getSavedYouTubeMusicCookies(context)
        return mergeCookieHeaders(
            listOf(
                creds.cookieHeader,
                saved,
                if (creds.primaryToken.contains("SAPISID", true)) creds.primaryToken else "",
            )
        )
    }

    private fun extractYouTubeSapisid(cookieHeader: String): String {
        return extractCookieValue(cookieHeader, "SAPISID")
            .ifBlank { extractCookieValue(cookieHeader, "__Secure-3PAPISID") }
            .ifBlank { extractCookieValue(cookieHeader, "__Secure-1PAPISID") }
    }

    private fun buildYtmInnerTubeContext(): JSONObject {
        return JSONObject().apply {
            put(
                "client",
                JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", YTM_CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "US")
                    put("userAgent", DESKTOP_BROWSER_UA)
                },
            )
        }
    }

    private suspend fun ytmInnerTubePost(
        url: String,
        cookieHeader: String,
        extraBody: JSONObject,
    ): JSONObject? {
        val sapisid = extractYouTubeSapisid(cookieHeader)
        if (sapisid.isBlank()) return null

        val tsSec = System.currentTimeMillis() / 1000L
        val authHeader = buildString {
            append(computeSapisidHash(sapisid, YTM_ORIGIN, tsSec))
            val sap1 = extractCookieValue(cookieHeader, "__Secure-1PAPISID")
            if (sap1.isNotBlank()) {
                append(" SAPISID1PHASH ")
                append(tsSec)
                append('_')
                append(sha1Hex("$tsSec $sap1 $YTM_ORIGIN"))
            }
            val sap3 = extractCookieValue(cookieHeader, "__Secure-3PAPISID")
            if (sap3.isNotBlank()) {
                append(" SAPISID3PHASH ")
                append(tsSec)
                append('_')
                append(sha1Hex("$tsSec $sap3 $YTM_ORIGIN"))
            }
        }

        val payload = JSONObject().apply {
            put("context", buildYtmInnerTubeContext())
            val keys = extraBody.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, extraBody.get(k))
            }
        }

        val resp = httpPostJson(
            url = url,
            jsonBody = payload.toString(),
            headers = mapOf(
                "Cookie" to cookieHeader,
                "Authorization" to authHeader,
                "Origin" to YTM_ORIGIN,
                "Referer" to "$YTM_ORIGIN/",
                "X-Origin" to YTM_ORIGIN,
                "X-Goog-AuthUser" to "0",
                "X-Youtube-Client-Name" to "67",
                "X-Youtube-Client-Version" to YTM_CLIENT_VERSION,
                "Accept" to "application/json",
            ),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null
        return parseJsonObjectSafe(resp.body)
    }

    private suspend fun syncYouTubeMusicAccount(
        context: Context,
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val cookieHeader = resolveYouTubeMusicCookieHeader(context, creds)
        if (extractYouTubeSapisid(cookieHeader).isBlank()) return@coroutineScope null

        val accountDeferred = async {
            ytmInnerTubePost(YTM_ACCOUNT_MENU_URL, cookieHeader, JSONObject())
        }
        val libraryLandingDeferred = async {
            ytmInnerTubePost(
                YTM_BROWSE_URL,
                cookieHeader,
                JSONObject().put("browseId", "FEmusic_library_landing"),
            )
        }
        val likedPlaylistsDeferred = async {
            ytmInnerTubePost(
                YTM_BROWSE_URL,
                cookieHeader,
                JSONObject().put("browseId", "FEmusic_liked_playlists"),
            )
        }
        val likedVideosDeferred = async {
            ytmInnerTubePost(
                YTM_BROWSE_URL,
                cookieHeader,
                JSONObject().put("browseId", "FEmusic_liked_videos"),
            )
        }
        val historyDeferred = async {
            ytmInnerTubePost(
                YTM_BROWSE_URL,
                cookieHeader,
                JSONObject().put("browseId", "FEmusic_history"),
            )
        }
        val homeDeferred = async {
            ytmInnerTubePost(
                YTM_BROWSE_URL,
                cookieHeader,
                JSONObject().put("browseId", "FEmusic_home"),
            )
        }

        val accountJson = accountDeferred.await()
        val landingJson = libraryLandingDeferred.await()
        val likedPlJson = likedPlaylistsDeferred.await()
        val likedSongsJson = likedVideosDeferred.await()
        val historyJson = historyDeferred.await()
        val homeJson = homeDeferred.await()

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seenPl = linkedSetOf<String>()
        listOfNotNull(likedPlJson, landingJson).forEach { root ->
            extractYtmPlaylistsFromBrowse(root).forEach { pl ->
                if (seenPl.add(pl.id)) playlists.add(pl)
            }
        }

        val likedTracks = likedSongsJson?.let { extractYtmTracksFromBrowse(it) }.orEmpty()
        val recentTracks = historyJson?.let { extractYtmTracksFromBrowse(it) }.orEmpty()
        val heavyTracks = homeJson?.let { extractYtmTracksFromBrowse(it).take(35) }.orEmpty()

        if (playlists.isEmpty() && likedTracks.isEmpty() && recentTracks.isEmpty() && accountJson == null) {
            return@coroutineScope null
        }

        val (detectedName, detectedAvatar) = extractYtmAccountHeader(accountJson)
        val accountName = detectedName.ifBlank { creds.username.ifBlank { "YouTube Music" } }

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC,
            accountName = accountName,
            avatarUrl = detectedAvatar,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(heavyTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "YouTube Music synced (${playlists.size} playlists, ${likedTracks.size} liked)",
        )
    }

    private suspend fun fetchYouTubeMusicPlaylistTracks(
        context: Context,
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val cookieHeader = resolveYouTubeMusicCookieHeader(context, creds)
        if (extractYouTubeSapisid(cookieHeader).isBlank()) return emptyList()

        val browseId = when {
            playlistId.startsWith("VL") || playlistId.startsWith("FE") || playlistId.startsWith("MPRE") -> playlistId
            else -> "VL$playlistId"
        }
        val firstPage = ytmInnerTubePost(
            YTM_BROWSE_URL,
            cookieHeader,
            JSONObject().put("browseId", browseId),
        ) ?: return emptyList()

        val collected = mutableListOf<PlatformSyncedTrack>()
        collected.addAll(extractYtmTracksFromBrowse(firstPage))

        var continuation = findFirstYtmContinuationToken(firstPage)
        var pageCount = 0
        while (!continuation.isNullOrBlank() && pageCount < 4) {
            val nextUrl = "$YTM_BROWSE_URL&ctoken=${urlEncode(continuation)}&continuation=${urlEncode(continuation)}&type=next"
            val nextPage = ytmInnerTubePost(nextUrl, cookieHeader, JSONObject()) ?: break
            val nextTracks = extractYtmTracksFromBrowse(nextPage)
            if (nextTracks.isEmpty()) break
            collected.addAll(nextTracks)
            val nextToken = findFirstYtmContinuationToken(nextPage)
            continuation = if (nextToken != continuation) nextToken else null
            pageCount++
        }
        return dedupeTracks(collected)
    }

    private fun extractYtmAccountHeader(root: JSONObject?): Pair<String, String> {
        if (root == null) return "" to ""
        val headers = mutableListOf<JSONObject>()
        collectJsonNodesByKey(root, "activeAccountHeaderRenderer", headers)
        val header = headers.firstOrNull() ?: return "" to ""
        val name = extractYtmRunsText(header.optJSONObject("accountName"))
        val avatar = extractBestYtmThumbnail(header.optJSONObject("accountPhoto"))
        return name to avatar
    }

    private fun extractYtmPlaylistsFromBrowse(root: JSONObject): List<PlatformSyncedPlaylist> {
        val out = mutableListOf<PlatformSyncedPlaylist>()
        val seen = linkedSetOf<String>()
        val twoRowNodes = mutableListOf<JSONObject>()
        collectJsonNodesByKey(root, "musicTwoRowItemRenderer", twoRowNodes)

        for (node in twoRowNodes) {
            val title = extractYtmRunsText(node.optJSONObject("title")).trim()
            if (title.isBlank()) continue
            val nav = node.optJSONObject("navigationEndpoint")
            val browseEp = nav?.optJSONObject("browseEndpoint")
            val browseId = browseEp?.optString("browseId").orEmpty().trim()
            val pageType = browseEp?.optJSONObject("browseEndpointContextSupportedConfigs")
                ?.optJSONObject("browseEndpointContextMusicConfig")
                ?.optString("pageType")
                .orEmpty()
            val watchPlId = nav?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId").orEmpty().trim()

            val isPlaylist = pageType == "MUSIC_PAGE_TYPE_PLAYLIST" ||
                browseId.startsWith("VL") ||
                browseId == "FEmusic_liked_videos" ||
                watchPlId.isNotBlank()
            if (!isPlaylist) continue

            val playlistId = when {
                watchPlId.isNotBlank() -> watchPlId
                browseId.startsWith("VL") -> browseId.removePrefix("VL")
                else -> browseId
            }
            if (playlistId.isBlank() || !seen.add(playlistId)) continue

            val subtitle = extractYtmRunsText(node.optJSONObject("subtitle"))
            val cover = extractBestYtmThumbnail(
                node.optJSONObject("thumbnailRenderer")?.optJSONObject("musicThumbnailRenderer")?.optJSONObject("thumbnail")
            )
            val parsedCount = Regex("""(\d[\d,]*)\s+(?:songs?|tracks?|videos?)""", RegexOption.IGNORE_CASE)
                .find(subtitle)?.groupValues?.getOrNull(1)?.replace(",", "")?.toIntOrNull() ?: 0
            val owner = subtitle.split("•").getOrNull(1)?.trim().orEmpty().ifBlank { "YouTube Music" }

            out.add(
                PlatformSyncedPlaylist(
                    id = playlistId,
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC,
                    title = title,
                    description = subtitle,
                    coverUrl = cover,
                    trackCount = parsedCount,
                    ownerName = owner,
                    isLibraryCollection = playlistId == "LM" || playlistId.startsWith("FE"),
                )
            )
        }
        return out
    }

    private fun extractYtmTracksFromBrowse(root: JSONObject): List<PlatformSyncedTrack> {
        val out = mutableListOf<PlatformSyncedTrack>()
        val listItems = mutableListOf<JSONObject>()
        collectJsonNodesByKey(root, "musicResponsiveListItemRenderer", listItems)

        for (item in listItems) {
            val videoId = extractYtmVideoId(item)
            if (videoId.isBlank()) continue

            val flexCols = item.optJSONArray("flexColumns")
            val title = flexCols?.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.let { extractYtmRunsText(it) }
                .orEmpty()
                .trim()
            if (title.isBlank()) continue

            val subtitleRuns = flexCols?.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.optJSONArray("runs")

            var artist = ""
            var album = ""
            var durationMs = 0L

            if (subtitleRuns != null) {
                val artistParts = mutableListOf<String>()
                for (i in 0 until subtitleRuns.length()) {
                    val run = subtitleRuns.optJSONObject(i) ?: continue
                    val text = run.optString("text").trim()
                    if (text.isBlank() || text == "•" || text == "·" || text == "&" || text == ",") continue
                    val browsePageType = run.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optJSONObject("browseEndpointContextSupportedConfigs")
                        ?.optJSONObject("browseEndpointContextMusicConfig")
                        ?.optString("pageType")
                        .orEmpty()
                    when (browsePageType) {
                        "MUSIC_PAGE_TYPE_ARTIST", "MUSIC_PAGE_TYPE_USER_CHANNEL" -> artistParts.add(text)
                        "MUSIC_PAGE_TYPE_ALBUM" -> if (album.isBlank()) album = text
                        else -> {
                            val parsedDur = parseClockDurationMs(text)
                            if (parsedDur > 0L) {
                                durationMs = parsedDur
                            } else if (artistParts.isEmpty() && !text.contains("plays", true) && !text.contains("views", true)) {
                                artistParts.add(text)
                            }
                        }
                    }
                }
                artist = artistParts.joinToString(", ")
            }

            if (album.isBlank() && flexCols != null && flexCols.length() > 2) {
                val col2Text = flexCols.optJSONObject(2)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.let { extractYtmRunsText(it) }
                    .orEmpty()
                    .trim()
                if (col2Text.isNotBlank() && parseClockDurationMs(col2Text) == 0L && !col2Text.contains("plays", true)) {
                    album = col2Text
                }
            }

            if (durationMs == 0L) {
                val fixedCols = item.optJSONArray("fixedColumns")
                if (fixedCols != null) {
                    for (i in 0 until fixedCols.length()) {
                        val fixedText = fixedCols.optJSONObject(i)
                            ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                            ?.optJSONObject("text")
                            ?.let { extractYtmRunsText(it) }
                            .orEmpty()
                        val d = parseClockDurationMs(fixedText)
                        if (d > 0L) {
                            durationMs = d
                            break
                        }
                    }
                }
            }

            val cover = extractBestYtmThumbnail(
                item.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")?.optJSONObject("thumbnail")
            )

            out.add(
                PlatformSyncedTrack(
                    id = videoId,
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC,
                    title = title,
                    artist = artist.ifBlank { "YouTube Music" },
                    album = album,
                    durationMs = durationMs,
                    coverUrl = cover,
                    codecHint = "OPUS / LOSSLESS",
                    sourceUri = "https://music.youtube.com/watch?v=$videoId",
                )
            )
        }
        return out
    }

    private fun extractYtmVideoId(item: JSONObject): String {
        item.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }?.let { return it }
        item.optJSONObject("overlay")
            ?.optJSONObject("musicItemThumbnailOverlayRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        val flex0 = item.optJSONArray("flexColumns")?.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("videoId")
        if (!flex0.isNullOrBlank()) return flex0
        return ""
    }

    private fun findFirstYtmContinuationToken(root: JSONObject): String? {
        val contNodes = mutableListOf<JSONObject>()
        collectJsonNodesByKey(root, "nextContinuationData", contNodes)
        for (node in contNodes) {
            val tok = node.optString("continuation").trim()
            if (tok.isNotBlank()) return tok
        }
        val cmdNodes = mutableListOf<JSONObject>()
        collectJsonNodesByKey(root, "continuationCommand", cmdNodes)
        for (node in cmdNodes) {
            val tok = node.optString("token").trim()
            if (tok.isNotBlank()) return tok
        }
        return null
    }

    private fun collectJsonNodesByKey(
        node: Any?,
        targetKey: String,
        out: MutableList<JSONObject>,
        depth: Int = 0,
    ) {
        if (node == null || depth > 28) return
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val child = node.opt(key)
                    if (key == targetKey && child is JSONObject) {
                        out.add(child)
                    } else {
                        collectJsonNodesByKey(child, targetKey, out, depth + 1)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectJsonNodesByKey(node.opt(i), targetKey, out, depth + 1)
                }
            }
        }
    }

    private fun extractYtmRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString()
    }

    private fun extractBestYtmThumbnail(thumbObj: JSONObject?): String {
        val arr = thumbObj?.optJSONArray("thumbnails") ?: return ""
        var bestUrl = ""
        var bestWidth = -1
        for (i in 0 until arr.length()) {
            val entry = arr.optJSONObject(i) ?: continue
            val url = entry.optString("url").trim()
            val w = entry.optInt("width", 0)
            if (url.startsWith("http") && w >= bestWidth) {
                bestWidth = w
                bestUrl = url
            }
        }
        if (bestUrl.contains("lh3.googleusercontent.com") && bestUrl.contains("=w")) {
            return bestUrl.replace(Regex("=w\\d+-h\\d+[^\\s]*"), "=w544-h544-l90-rj")
        }
        return bestUrl
    }

    private fun parseClockDurationMs(raw: String): Long {
        val cleaned = raw.trim()
        if (!cleaned.matches(Regex("""^\d{1,2}:\d{2}(:\d{2})?$"""))) return 0L
        val parts = cleaned.split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1000L
            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
            else -> 0L
        }
    }

    // -------------------------------------------------------------------------
    // NetEase Cloud Music Authenticated Library & FLAC Stream Adapter
    // -------------------------------------------------------------------------

    private const val NETEASE_API_BASE = "https://music.163.com/api"

    private fun buildNetEaseHeaders(creds: ResolvedPlatformCredentials): Map<String, String> {
        val musicU = extractTokenOrCookie(creds, "MUSIC_U")
        val baseCookie = mergeCookieHeaders(
            listOf(
                "os=pc; appver=2.10.13",
                creds.cookieHeader,
                if (musicU.isNotBlank()) "MUSIC_U=$musicU" else "",
            )
        )
        return mapOf(
            "Cookie" to baseCookie,
            "Referer" to "https://music.163.com/",
            "Origin" to "https://music.163.com",
            "Accept" to "application/json",
        )
    }

    private suspend fun syncNetEaseAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val musicU = extractTokenOrCookie(creds, "MUSIC_U")
        if (musicU.isBlank()) return@coroutineScope null
        val headers = buildNetEaseHeaders(creds)

        val accountResp = httpPostForm(
            url = "$NETEASE_API_BASE/nuser/account/get",
            formParams = emptyMap(),
            headers = headers,
        ) ?: return@coroutineScope null
        val accountRoot = parseJsonObjectSafe(accountResp.body) ?: return@coroutineScope null
        val profile = accountRoot.optJSONObject("profile")
        val accountObj = accountRoot.optJSONObject("account")
        val uid = profile?.optLong("userId", 0L)?.takeIf { it > 0L }
            ?: accountObj?.optLong("id", 0L)?.takeIf { it > 0L }
            ?: return@coroutineScope null

        val playlistsDeferred = async {
            httpPostForm(
                url = "$NETEASE_API_BASE/user/playlist",
                formParams = mapOf(
                    "uid" to uid.toString(),
                    "limit" to "60",
                    "offset" to "0",
                ),
                headers = headers,
            )?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val recentRecordDeferred = async {
            httpPostForm(
                url = "$NETEASE_API_BASE/v1/play/record",
                formParams = mapOf("uid" to uid.toString(), "type" to "1"),
                headers = headers,
            )?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val allTimeRecordDeferred = async {
            httpPostForm(
                url = "$NETEASE_API_BASE/v1/play/record",
                formParams = mapOf("uid" to uid.toString(), "type" to "0"),
                headers = headers,
            )?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val playlistsJson = playlistsDeferred.await()
        val recentJson = recentRecordDeferred.await()
        val allTimeJson = allTimeRecordDeferred.await()

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        var favoritePlaylistId = ""
        playlistsJson?.optJSONArray("playlist")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optLong("id", 0L).takeIf { it > 0L }?.toString().orEmpty()
                val title = obj.optString("name").trim()
                if (id.isBlank() || title.isBlank()) continue
                val specialType = obj.optInt("specialType", 0)
                if (specialType == 5 && favoritePlaylistId.isBlank()) {
                    favoritePlaylistId = id
                }
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE,
                        title = title,
                        description = obj.optString("description"),
                        coverUrl = obj.optString("coverImgUrl").replace("http://", "https://"),
                        trackCount = obj.optInt("trackCount", 0),
                        ownerName = obj.optJSONObject("creator")?.optString("nickname").orEmpty(),
                        isLibraryCollection = specialType == 5,
                    )
                )
            }
        }

        val likedTracks = if (favoritePlaylistId.isNotBlank()) {
            fetchNetEasePlaylistTracks(creds, favoritePlaylistId).take(120)
        } else {
            emptyList()
        }

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        recentJson?.optJSONArray("weekData")?.let { arr ->
            for (i in 0 until arr.length()) {
                val song = arr.optJSONObject(i)?.optJSONObject("song") ?: continue
                parseNetEaseTrackObject(song)?.let { recentTracks.add(it) }
            }
        }

        val topTracks = mutableListOf<PlatformSyncedTrack>()
        allTimeJson?.optJSONArray("allData")?.let { arr ->
            for (i in 0 until min(arr.length(), 40)) {
                val song = arr.optJSONObject(i)?.optJSONObject("song") ?: continue
                parseNetEaseTrackObject(song)?.let { topTracks.add(it) }
            }
        }

        val accountName = profile?.optString("nickname").orEmpty()
            .ifBlank { creds.username.ifBlank { "NetEase Listener" } }
        val avatarUrl = profile?.optString("avatarUrl").orEmpty().replace("http://", "https://")

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(topTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "NetEase synced (${playlists.size} playlists, ${likedTracks.size} liked)",
        )
    }

    private suspend fun fetchNetEasePlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val headers = buildNetEaseHeaders(creds)
        val resp = httpPostForm(
            url = "$NETEASE_API_BASE/v6/playlist/detail",
            formParams = mapOf("id" to playlistId, "n" to "200", "s" to "0"),
            headers = headers,
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val pl = parseJsonObjectSafe(resp.body)?.optJSONObject("playlist") ?: return emptyList()

        val tracksById = linkedMapOf<String, PlatformSyncedTrack>()
        pl.optJSONArray("tracks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i)?.let { parseNetEaseTrackObject(it) } ?: continue
                tracksById[t.id] = t
            }
        }

        val trackIdsArr = pl.optJSONArray("trackIds")
        val allIds = mutableListOf<String>()
        val missingIds = mutableListOf<String>()
        if (trackIdsArr != null) {
            for (i in 0 until min(trackIdsArr.length(), 250)) {
                val id = trackIdsArr.optJSONObject(i)?.optLong("id", 0L)?.takeIf { it > 0L }?.toString() ?: continue
                allIds.add(id)
                if (!tracksById.containsKey(id)) missingIds.add(id)
            }
        }

        if (missingIds.isNotEmpty()) {
            for (chunk in missingIds.chunked(100)) {
                val cParam = JSONArray().apply {
                    chunk.forEach { put(JSONObject().put("id", it.toLongOrNull() ?: 0L)) }
                }.toString()
                val detailResp = httpPostForm(
                    url = "$NETEASE_API_BASE/v3/song/detail",
                    formParams = mapOf("c" to cParam),
                    headers = headers,
                ) ?: continue
                if (!detailResp.isSuccessful) continue
                parseJsonObjectSafe(detailResp.body)?.optJSONArray("songs")?.let { songs ->
                    for (i in 0 until songs.length()) {
                        val t = songs.optJSONObject(i)?.let { parseNetEaseTrackObject(it) } ?: continue
                        tracksById[t.id] = t
                    }
                }
            }
        }

        return if (allIds.isNotEmpty()) {
            allIds.mapNotNull { tracksById[it] }
        } else {
            tracksById.values.toList()
        }
    }

    private suspend fun resolveNetEaseDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val songId = track.id.trim()
        if (songId.isBlank() || !songId.all { it.isDigit() }) return null
        val headers = buildNetEaseHeaders(creds)

        val levels = listOf("hires", "lossless", "exhigh")
        for (level in levels) {
            val resp = httpPostForm(
                url = "$NETEASE_API_BASE/song/enhance/player/url/v1",
                formParams = mapOf(
                    "ids" to "[$songId]",
                    "level" to level,
                    "encodeType" to "flac",
                ),
                headers = headers,
                maxRetries = 1,
            ) ?: continue
            if (!resp.isSuccessful) continue
            val item = parseJsonObjectSafe(resp.body)?.optJSONArray("data")?.optJSONObject(0) ?: continue
            if (!item.isNull("freeTrialInfo") && item.optJSONObject("freeTrialInfo") != null) {
                continue
            }
            val rawUrl = item.optString("url").trim().replace("http://", "https://")
            if (!rawUrl.startsWith("http")) continue
            val brKbps = (item.optInt("br", 320_000) / 1000).coerceAtLeast(128)
            val type = item.optString("type").uppercase(Locale.US)
            val isFlac = type == "FLAC" || level == "hires" || level == "lossless"
            val codecLabel = when {
                level == "hires" && isFlac -> "FLAC Hi-Res"
                isFlac -> "FLAC Lossless"
                else -> "$type ${brKbps}k"
            }
            return PlatformResolvedPlayableStream(
                streamUrl = rawUrl,
                headers = mapOf("Referer" to "https://music.163.com/", "User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = codecLabel,
                bitrateKbps = brKbps,
                isLossless = isFlac,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE,
                resolvedVia = "NetEase Direct ($level)",
            )
        }
        return null
    }

    private fun parseNetEaseTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val id = obj.optLong("id", 0L).takeIf { it > 0L }?.toString() ?: return null
        val title = obj.optString("name").trim()
        if (title.isBlank()) return null

        val arArr = obj.optJSONArray("ar") ?: obj.optJSONArray("artists")
        val artists = mutableListOf<String>()
        if (arArr != null) {
            for (i in 0 until arArr.length()) {
                val n = arArr.optJSONObject(i)?.optString("name").orEmpty().trim()
                if (n.isNotBlank()) artists.add(n)
            }
        }
        val alObj = obj.optJSONObject("al") ?: obj.optJSONObject("album")
        val albumName = alObj?.optString("name").orEmpty()
        val cover = alObj?.optString("picUrl").orEmpty().replace("http://", "https://")
        val durationMs = obj.optLong("dt", obj.optLong("duration", 0L))
        val hasHr = obj.optJSONObject("hr") != null
        val hasSq = obj.optJSONObject("sq") != null

        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NETEASE,
            title = title,
            artist = artists.joinToString(", "),
            album = albumName,
            durationMs = durationMs,
            coverUrl = cover,
            codecHint = when {
                hasHr -> "FLAC HI_RES 24-BIT"
                hasSq -> "FLAC LOSSLESS"
                else -> "MP3 320K"
            },
            sourceUri = "netease:song:$id",
        )
    }

    // -------------------------------------------------------------------------
    // QQ Music Authenticated Library & VKey FLAC/MP3 Stream Adapter
    // -------------------------------------------------------------------------

    private const val QQ_MUSICU_URL = "https://u.y.qq.com/cgi-bin/musicu.fcg"

    private fun extractQqUinAndKey(creds: ResolvedPlatformCredentials): Pair<String, String> {
        val rawUin = extractCookieValue(creds.cookieHeader, "uin")
            .ifBlank { extractCookieValue(creds.cookieHeader, "p_uin") }
            .ifBlank { extractCookieValue(creds.cookieHeader, "wxuin") }
            .ifBlank { extractCookieValue(creds.primaryToken, "uin") }
            .trim()
        val numericUin = rawUin.trimStart('o', 'O', '0').ifBlank { rawUin }
        val key = extractTokenOrCookie(creds, "qm_keyst", "qqmusic_key", "p_skey")
        return numericUin to key
    }

    private fun buildQqMusicHeaders(creds: ResolvedPlatformCredentials): Map<String, String> = mapOf(
        "Cookie" to creds.cookieHeader.ifBlank { creds.primaryToken },
        "Referer" to "https://y.qq.com/",
        "Origin" to "https://y.qq.com",
        "Accept" to "application/json",
    )

    private fun computeQqGtk(key: String): Int {
        var hash = 5381
        for (ch in key) {
            hash += (hash shl 5) + ch.code
        }
        return hash and 0x7fffffff
    }

    private suspend fun syncQqMusicAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val (uin, qmKey) = extractQqUinAndKey(creds)
        if (uin.isBlank() || qmKey.isBlank()) return@coroutineScope null
        val headers = buildQqMusicHeaders(creds)
        val gtk = computeQqGtk(qmKey)

        val profileUrl = "https://c.y.qq.com/rsc/fcgi-bin/fcg_get_profile_homepage.fcg" +
            "?g_tk=$gtk&format=json&inCharset=utf8&outCharset=utf-8&cid=205360838&ct=20&userid=$uin&reqfrom=1&reqtype=0"
        val profileResp = httpGet(profileUrl, headers)
        val profileRoot = profileResp?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        val profileData = profileRoot?.optJSONObject("data")

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seenPl = linkedSetOf<String>()
        var favoriteDissId = ""

        profileData?.optJSONArray("mydiss")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("dissid").ifBlank { obj.optLong("dissid", 0L).takeIf { it > 0L }?.toString().orEmpty() }
                val title = obj.optString("title").trim()
                if (id.isBlank() || title.isBlank() || !seenPl.add(id)) continue
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC,
                        title = title,
                        description = obj.optString("subtitle"),
                        coverUrl = obj.optString("picurl").replace("http://", "https://"),
                        trackCount = Regex("""\d+""").find(obj.optString("subtitle"))?.value?.toIntOrNull() ?: 0,
                        ownerName = profileData.optJSONObject("creator")?.optString("nick").orEmpty(),
                        isLibraryCollection = false,
                    )
                )
            }
        }

        profileData?.optJSONArray("mymusic")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                if (obj.optInt("type", 0) == 1 && favoriteDissId.isBlank()) {
                    favoriteDissId = id
                }
                if (seenPl.add(id)) {
                    playlists.add(
                        PlatformSyncedPlaylist(
                            id = id,
                            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC,
                            title = title,
                            description = obj.optString("subtitle"),
                            coverUrl = obj.optString("laypic").ifBlank { obj.optString("picurl") }.replace("http://", "https://"),
                            trackCount = obj.optString("num0").toIntOrNull() ?: 0,
                            ownerName = "QQ Music",
                            isLibraryCollection = true,
                        )
                    )
                }
            }
        }

        val likedTracks = if (favoriteDissId.isNotBlank()) {
            fetchQqMusicPlaylistTracks(creds, favoriteDissId).take(120)
        } else {
            emptyList()
        }

        val creator = profileData?.optJSONObject("creator")
        if (creator == null && playlists.isEmpty() && likedTracks.isEmpty()) {
            return@coroutineScope null
        }

        val accountName = creator?.optString("nick").orEmpty()
            .ifBlank { creds.username.ifBlank { "QQ Music ($uin)" } }
        val avatarUrl = creator?.optString("headpic").orEmpty().replace("http://", "https://")

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC,
            accountName = accountName,
            avatarUrl = avatarUrl,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = emptyList(),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "QQ Music synced (${playlists.size} playlists, ${likedTracks.size} liked)",
        )
    }

    private suspend fun fetchQqMusicPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val headers = buildQqMusicHeaders(creds)
        val url = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg" +
            "?type=1&json=1&utf8=1&onlysong=0&new_format=1&disstid=${urlEncode(playlistId)}&format=json&inCharset=utf8&outCharset=utf-8"
        val resp = httpGet(url, headers) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val cleaned = resp.body.trim().removePrefix("jsonCallback(").removeSuffix(")")
        val root = parseJsonObjectSafe(cleaned) ?: return emptyList()
        val songList = root.optJSONArray("cdlist")?.optJSONObject(0)?.optJSONArray("songlist") ?: return emptyList()

        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until songList.length()) {
            songList.optJSONObject(i)?.let { parseQqMusicTrackObject(it) }?.let { out.add(it) }
        }
        return out
    }

    private suspend fun resolveQqMusicDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val songMid = track.id.trim()
        if (songMid.isBlank()) return null
        val (uin, qmKey) = extractQqUinAndKey(creds)
        if (uin.isBlank() || qmKey.isBlank()) return null
        val headers = buildQqMusicHeaders(creds)

        val candidates = listOf(
            Triple("F000$songMid.flac", "FLAC Lossless", 1411),
            Triple("M800$songMid.mp3", "MP3 320k", 320),
            Triple("M500$songMid.mp3", "MP3 128k", 128),
        )
        for ((fileName, codecLabel, bitrateKbps) in candidates) {
            val reqJson = JSONObject().apply {
                put(
                    "comm",
                    JSONObject().apply {
                        put("uin", uin)
                        put("authst", qmKey)
                        put("ct", 24)
                        put("cv", 0)
                        put("format", "json")
                    },
                )
                put(
                    "req_vkey",
                    JSONObject().apply {
                        put("module", "vkey.GetVkeyServer")
                        put("method", "CgiGetVkey")
                        put(
                            "param",
                            JSONObject().apply {
                                put("guid", "1429839143")
                                put("songmid", JSONArray().put(songMid))
                                put("songtype", JSONArray().put(0))
                                put("filename", JSONArray().put(fileName))
                                put("uin", uin)
                                put("loginflag", 1)
                                put("platform", "20")
                            },
                        )
                    },
                )
            }
            val resp = httpPostJson(QQ_MUSICU_URL, reqJson.toString(), headers, maxRetries = 1) ?: continue
            if (!resp.isSuccessful) continue
            val vkeyData = parseJsonObjectSafe(resp.body)
                ?.optJSONObject("req_vkey")
                ?.optJSONObject("data") ?: continue
            val purl = vkeyData.optJSONArray("midurlinfo")?.optJSONObject(0)?.optString("purl").orEmpty().trim()
            if (purl.isBlank()) continue
            val sip = vkeyData.optJSONArray("sip")?.optString(0).orEmpty().ifBlank { "https://ws.stream.qqmusic.qq.com/" }
            val fullUrl = (sip.trimEnd('/') + "/" + purl.trimStart('/')).replace("http://", "https://")
            if (!fullUrl.startsWith("http")) continue
            val isFlac = fileName.endsWith(".flac", ignoreCase = true)
            return PlatformResolvedPlayableStream(
                streamUrl = fullUrl,
                headers = mapOf("Referer" to "https://y.qq.com/", "User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = codecLabel,
                bitrateKbps = bitrateKbps,
                isLossless = isFlac,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC,
                resolvedVia = "QQ Music Direct VKey",
            )
        }
        return null
    }

    private fun parseQqMusicTrackObject(obj: JSONObject): PlatformSyncedTrack? {
        val mid = obj.optString("mid").ifBlank { obj.optString("songmid") }.trim()
        val title = obj.optString("title").ifBlank { obj.optString("name") }.ifBlank { obj.optString("songname") }.trim()
        if (title.isBlank()) return null

        val singerArr = obj.optJSONArray("singer")
        val singers = mutableListOf<String>()
        if (singerArr != null) {
            for (i in 0 until singerArr.length()) {
                val n = singerArr.optJSONObject(i)?.optString("name").orEmpty().trim()
                if (n.isNotBlank()) singers.add(n)
            }
        }
        val albumObj = obj.optJSONObject("album")
        val albumName = albumObj?.optString("name").orEmpty().ifBlank { obj.optString("albumname") }
        val albumMid = albumObj?.optString("mid").orEmpty().ifBlank { obj.optString("albummid") }
        val cover = if (albumMid.isNotBlank()) {
            "https://y.gtimg.cn/music/photo_new/T002R500x500M000$albumMid.jpg"
        } else {
            ""
        }
        val durationMs = obj.optLong("interval", 0L) * 1000L
        val fileObj = obj.optJSONObject("file")
        val hasFlac = (fileObj?.optLong("size_flac", 0L) ?: 0L) > 0L

        return PlatformSyncedTrack(
            id = mid.ifBlank { obj.optString("id") },
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.QQ_MUSIC,
            title = title,
            artist = singers.joinToString(", "),
            album = albumName,
            durationMs = durationMs,
            coverUrl = cover,
            codecHint = if (hasFlac) "FLAC LOSSLESS" else "MP3 320K",
            sourceUri = if (mid.isNotBlank()) "qqmusic:song:$mid" else "",
        )
    }

    // -------------------------------------------------------------------------
    // Last.fm Official REST API Adapter (Recent, Loved & Top Tracks)
    // -------------------------------------------------------------------------

    private const val LASTFM_API_BASE = "https://ws.audioscrobbler.com/2.0/"
    private const val LASTFM_PUBLIC_KEY = "b25b959554ed76058ac220b7b2e0a026"

    private suspend fun syncLastFmAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val user = creds.username.trim()
        if (user.isBlank()) return@coroutineScope null
        val apiKey = creds.primaryToken.trim().takeIf { it.length in 24..40 && !it.contains(';') }
            ?: LASTFM_PUBLIC_KEY
        val encUser = urlEncode(user)

        val infoDeferred = async {
            httpGet("$LASTFM_API_BASE?method=user.getinfo&user=$encUser&api_key=$apiKey&format=json")
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val recentDeferred = async {
            httpGet("$LASTFM_API_BASE?method=user.getrecenttracks&user=$encUser&api_key=$apiKey&format=json&limit=50&extended=1")
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val lovedDeferred = async {
            httpGet("$LASTFM_API_BASE?method=user.getlovedtracks&user=$encUser&api_key=$apiKey&format=json&limit=100")
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val topDeferred = async {
            httpGet("$LASTFM_API_BASE?method=user.gettoptracks&user=$encUser&api_key=$apiKey&period=1month&format=json&limit=50")
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val infoJson = infoDeferred.await()
        val recentJson = recentDeferred.await()
        val lovedJson = lovedDeferred.await()
        val topJson = topDeferred.await()

        val recentTracks = parseLastFmTrackList(recentJson?.optJSONObject("recenttracks")?.opt("track"))
        val lovedTracks = parseLastFmTrackList(lovedJson?.optJSONObject("lovedtracks")?.opt("track"))
        val topTracks = parseLastFmTrackList(topJson?.optJSONObject("toptracks")?.opt("track"))

        if (infoJson == null && recentTracks.isEmpty() && lovedTracks.isEmpty() && topTracks.isEmpty()) {
            return@coroutineScope null
        }

        val userObj = infoJson?.optJSONObject("user")
        val displayName = userObj?.optString("realname").orEmpty()
            .ifBlank { userObj?.optString("name").orEmpty() }
            .ifBlank { user }
        val avatar = extractLastFmBestImage(userObj?.optJSONArray("image"))

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM,
            accountName = displayName,
            avatarUrl = avatar,
            playlists = emptyList(),
            likedTracks = dedupeTracks(lovedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(topTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Last.fm synced (${recentTracks.size} recent, ${lovedTracks.size} loved)",
        )
    }

    private fun parseLastFmTrackList(rawNode: Any?): List<PlatformSyncedTrack> {
        val list = mutableListOf<JSONObject>()
        when (rawNode) {
            is JSONArray -> {
                for (i in 0 until rawNode.length()) rawNode.optJSONObject(i)?.let { list.add(it) }
            }
            is JSONObject -> list.add(rawNode)
        }
        val out = mutableListOf<PlatformSyncedTrack>()
        for (obj in list) {
            val title = obj.optString("name").trim()
            if (title.isBlank()) continue
            val artistNode = obj.opt("artist")
            val artist = when (artistNode) {
                is JSONObject -> artistNode.optString("name").ifBlank { artistNode.optString("#text") }
                is String -> artistNode
                else -> ""
            }.trim()
            val albumNode = obj.opt("album")
            val album = when (albumNode) {
                is JSONObject -> albumNode.optString("#text").ifBlank { albumNode.optString("title") }
                is String -> albumNode
                else -> ""
            }.trim()
            val mbid = obj.optString("mbid").trim()
            val cover = extractLastFmBestImage(obj.optJSONArray("image"))
            val durationMs = obj.optString("duration").toLongOrNull()?.let { d ->
                if (d > 10_000L) d else d * 1000L
            } ?: 0L
            val url = obj.optString("url")

            out.add(
                PlatformSyncedTrack(
                    id = mbid.ifBlank { "${artist.lowercase(Locale.ROOT)}_${title.lowercase(Locale.ROOT)}" },
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    coverUrl = cover,
                    codecHint = "LOSSLESS",
                    sourceUri = url,
                )
            )
        }
        return out
    }

    private fun extractLastFmBestImage(arr: JSONArray?): String {
        if (arr == null) return ""
        var best = ""
        for (i in 0 until arr.length()) {
            val url = arr.optJSONObject(i)?.optString("#text").orEmpty().trim()
            if (url.startsWith("http") && !url.contains("2a96cbd8b46e442fc41c2b86b821562f")) {
                best = url
            }
        }
        return best
    }

    // -------------------------------------------------------------------------
    // ListenBrainz Official REST API Adapter (Listens, Feedback & JSPF Playlists)
    // -------------------------------------------------------------------------

    private const val LISTENBRAINZ_API_BASE = "https://api.listenbrainz.org/1"

    private suspend fun syncListenBrainzAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val token = creds.primaryToken.removePrefix("Token ").trim()
        val headers = if (token.isNotBlank() && !token.contains(';')) {
            mapOf("Authorization" to "Token $token", "Accept" to "application/json")
        } else {
            mapOf("Accept" to "application/json")
        }

        var user = creds.username.trim()
        if ((user.isBlank() || user.contains("Listener", true)) && token.isNotBlank()) {
            val validResp = httpGet("$LISTENBRAINZ_API_BASE/validate-token", headers)
            val validUser = validResp?.takeIf { it.isSuccessful }
                ?.let { parseJsonObjectSafe(it.body) }
                ?.optString("user_name")
                .orEmpty()
                .trim()
            if (validUser.isNotBlank()) user = validUser
        }
        if (user.isBlank()) return@coroutineScope null
        val encUser = urlEncode(user)

        val listensDeferred = async {
            httpGet("$LISTENBRAINZ_API_BASE/user/$encUser/listens?count=50", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val playlistsDeferred = async {
            httpGet("$LISTENBRAINZ_API_BASE/user/$encUser/playlists?count=40", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val createdForDeferred = async {
            httpGet("$LISTENBRAINZ_API_BASE/user/$encUser/playlists/createdfor?count=20", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val topDeferred = async {
            httpGet("$LISTENBRAINZ_API_BASE/stats/user/$encUser/recordings?range=month&count=40", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val feedbackDeferred = async {
            httpGet("$LISTENBRAINZ_API_BASE/feedback/user/$encUser/get-feedback?score=1&count=80&metadata=true", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val listensJson = listensDeferred.await()
        val playlistsJson = playlistsDeferred.await()
        val createdForJson = createdForDeferred.await()
        val topJson = topDeferred.await()
        val feedbackJson = feedbackDeferred.await()

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        listensJson?.optJSONObject("payload")?.optJSONArray("listens")?.let { arr ->
            for (i in 0 until arr.length()) {
                val meta = arr.optJSONObject(i)?.optJSONObject("track_metadata") ?: continue
                parseListenBrainzTrackMeta(meta)?.let { recentTracks.add(it) }
            }
        }

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        val seenPl = linkedSetOf<String>()
        listOf(playlistsJson to false, createdForJson to true).forEach { (root, isAuto) ->
            root?.optJSONArray("playlists")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val plObj = arr.optJSONObject(i)?.optJSONObject("playlist") ?: continue
                    val identifier = plObj.optString("identifier").trim()
                    val mbid = identifier.substringAfterLast('/').trim()
                    val title = plObj.optString("title").trim()
                    if (mbid.isBlank() || title.isBlank() || !seenPl.add(mbid)) continue
                    playlists.add(
                        PlatformSyncedPlaylist(
                            id = mbid,
                            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ,
                            title = title,
                            description = plObj.optString("annotation").replace(Regex("<[^>]+>"), "").trim(),
                            coverUrl = "",
                            trackCount = plObj.optJSONArray("track")?.length() ?: 0,
                            ownerName = plObj.optString("creator").ifBlank { user },
                            isLibraryCollection = isAuto,
                        )
                    )
                }
            }
        }

        val topTracks = mutableListOf<PlatformSyncedTrack>()
        topJson?.optJSONObject("payload")?.optJSONArray("recordings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val rec = arr.optJSONObject(i) ?: continue
                val title = rec.optString("track_name").trim()
                if (title.isBlank()) continue
                val artist = rec.optString("artist_name").trim()
                val album = rec.optString("release_name").trim()
                val mbid = rec.optString("recording_mbid").trim()
                val caaRelease = rec.optString("caa_release_mbid").trim()
                val caaId = rec.optLong("caa_id", 0L)
                val cover = if (caaRelease.isNotBlank() && caaId > 0L) {
                    "https://coverartarchive.org/release/$caaRelease/$caaId-500.jpg"
                } else {
                    ""
                }
                topTracks.add(
                    PlatformSyncedTrack(
                        id = mbid.ifBlank { "${artist}_$title" },
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ,
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = 0L,
                        coverUrl = cover,
                        codecHint = "LOSSLESS",
                        sourceUri = if (mbid.isNotBlank()) "https://musicbrainz.org/recording/$mbid" else "",
                    )
                )
            }
        }

        val lovedTracks = mutableListOf<PlatformSyncedTrack>()
        feedbackJson?.optJSONArray("feedback")?.let { arr ->
            for (i in 0 until arr.length()) {
                val fb = arr.optJSONObject(i) ?: continue
                val meta = fb.optJSONObject("track_metadata") ?: continue
                parseListenBrainzTrackMeta(meta, fb.optString("recording_mbid"))?.let { lovedTracks.add(it) }
            }
        }

        if (recentTracks.isEmpty() && playlists.isEmpty() && topTracks.isEmpty() && lovedTracks.isEmpty()) {
            return@coroutineScope null
        }

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ,
            accountName = user,
            playlists = playlists,
            likedTracks = dedupeTracks(lovedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = dedupeTracks(topTracks),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "ListenBrainz synced (${recentTracks.size} listens, ${playlists.size} playlists)",
        )
    }

    private suspend fun fetchListenBrainzPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistMbid: String,
    ): List<PlatformSyncedTrack> {
        val token = creds.primaryToken.removePrefix("Token ").trim()
        val headers = if (token.isNotBlank() && !token.contains(';')) {
            mapOf("Authorization" to "Token $token", "Accept" to "application/json")
        } else {
            mapOf("Accept" to "application/json")
        }
        val resp = httpGet("$LISTENBRAINZ_API_BASE/playlist/${urlEncode(playlistMbid)}", headers)
            ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val trackArr = parseJsonObjectSafe(resp.body)
            ?.optJSONObject("playlist")
            ?.optJSONArray("track") ?: return emptyList()

        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until trackArr.length()) {
            val t = trackArr.optJSONObject(i) ?: continue
            val title = t.optString("title").trim()
            if (title.isBlank()) continue
            val artist = t.optString("creator").trim()
            val album = t.optString("album").trim()
            val durationMs = t.optLong("duration", 0L)
            val idUri = t.optJSONArray("identifier")?.optString(0).orEmpty()
            val mbid = idUri.substringAfterLast('/').trim()
            val ext = t.optJSONObject("extension")?.optJSONObject("https://musicbrainz.org/doc/jspf#track")
            val caaRelease = ext?.optJSONObject("additional_metadata")?.optString("caa_release_mbid").orEmpty()
            val caaId = ext?.optJSONObject("additional_metadata")?.optLong("caa_id", 0L) ?: 0L
            val cover = if (caaRelease.isNotBlank() && caaId > 0L) {
                "https://coverartarchive.org/release/$caaRelease/$caaId-500.jpg"
            } else {
                ""
            }
            out.add(
                PlatformSyncedTrack(
                    id = mbid.ifBlank { "${artist}_$title" },
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    coverUrl = cover,
                    codecHint = "LOSSLESS",
                    sourceUri = idUri,
                )
            )
        }
        return out
    }

    private fun parseListenBrainzTrackMeta(
        meta: JSONObject,
        fallbackMbid: String = "",
    ): PlatformSyncedTrack? {
        val title = meta.optString("track_name").trim()
        if (title.isBlank()) return null
        val artist = meta.optString("artist_name").trim()
        val album = meta.optString("release_name").trim()
        val add = meta.optJSONObject("additional_info")
        val mbidMapping = meta.optJSONObject("mbid_mapping")
        val mbid = fallbackMbid.ifBlank {
            mbidMapping?.optString("recording_mbid").orEmpty()
                .ifBlank { add?.optString("recording_mbid").orEmpty() }
        }
        val isrc = add?.optString("isrc").orEmpty()
        val durationMs = add?.optLong("duration_ms", 0L)?.takeIf { it > 0L }
            ?: (add?.optLong("duration", 0L)?.times(1000L) ?: 0L)
        val caaRelease = mbidMapping?.optString("caa_release_mbid").orEmpty()
        val caaId = mbidMapping?.optLong("caa_id", 0L) ?: 0L
        val cover = if (caaRelease.isNotBlank() && caaId > 0L) {
            "https://coverartarchive.org/release/$caaRelease/$caaId-500.jpg"
        } else {
            ""
        }
        return PlatformSyncedTrack(
            id = mbid.ifBlank { "${artist.lowercase(Locale.ROOT)}_${title.lowercase(Locale.ROOT)}" },
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            coverUrl = cover,
            isrc = isrc,
            codecHint = "LOSSLESS",
            sourceUri = if (mbid.isNotBlank()) "https://musicbrainz.org/recording/$mbid" else "",
        )
    }

    // -------------------------------------------------------------------------
    // JioSaavn Session & Catalog Adapter
    // -------------------------------------------------------------------------

    private const val JIOSAAVN_API = "https://www.jiosaavn.com/api.php"

    private suspend fun syncJioSaavnAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? {
        val headers = mapOf(
            "Cookie" to creds.cookieHeader.ifBlank { creds.primaryToken },
            "Referer" to "https://www.jiosaavn.com/",
            "User-Agent" to MOBILE_BROWSER_UA,
        )
        val resp = httpGet(
            "$JIOSAAVN_API?__call=user.getProfile&_format=json&_marker=0&api_version=4&ctx=web6dot0",
            headers,
        ) ?: return null
        if (!resp.isSuccessful) return null
        val root = parseJsonObjectSafe(resp.body) ?: return null
        val name = root.optString("firstname").ifBlank { root.optString("username") }
            .ifBlank { creds.username.ifBlank { "JioSaavn Listener" } }

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        root.optJSONArray("playlists")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("listid") }
                val title = obj.optString("title").ifBlank { obj.optString("listname") }
                if (id.isBlank() || title.isBlank()) continue
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN,
                        title = title,
                        description = obj.optString("subtitle"),
                        coverUrl = obj.optString("image").replace("150x150", "500x500"),
                        trackCount = obj.optInt("count", 0),
                        ownerName = name,
                    )
                )
            }
        }

        return PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN,
            accountName = name,
            playlists = playlists,
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "JioSaavn synced (${playlists.size} playlists)",
        )
    }

    private suspend fun fetchJioSaavnPlaylistTracks(playlistId: String): List<PlatformSyncedTrack> {
        val resp = httpGet(
            "$JIOSAAVN_API?__call=playlist.getDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&listid=${urlEncode(playlistId)}",
            mapOf("Referer" to "https://www.jiosaavn.com/", "User-Agent" to MOBILE_BROWSER_UA),
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val songs = parseJsonObjectSafe(resp.body)?.optJSONArray("list") ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until songs.length()) {
            val s = songs.optJSONObject(i) ?: continue
            val id = s.optString("id").trim()
            val title = s.optString("title").trim()
            if (id.isBlank() || title.isBlank()) continue
            val more = s.optJSONObject("more_info")
            val artist = more?.optJSONObject("artistMap")?.optJSONArray("primary_artists")
                ?.let { arr ->
                    (0 until arr.length()).mapNotNull { idx ->
                        arr.optJSONObject(idx)?.optString("name")?.takeIf { it.isNotBlank() }
                    }.joinToString(", ")
                }.orEmpty().ifBlank { s.optString("subtitle") }
            val album = more?.optString("album").orEmpty()
            val durationMs = (more?.optString("duration")?.toLongOrNull() ?: 0L) * 1000L
            val cover = s.optString("image").replace("150x150", "500x500")
            val preview = more?.optString("vlink").orEmpty().takeIf { it.startsWith("http") }
            out.add(
                PlatformSyncedTrack(
                    id = id,
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    coverUrl = cover,
                    previewUrl = preview,
                    codecHint = "AAC 320K",
                    sourceUri = s.optString("perma_url"),
                )
            )
        }
        return out
    }

    private suspend fun resolveJioSaavnDirectStream(
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val resp = httpGet(
            "$JIOSAAVN_API?__call=song.getDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&pids=${urlEncode(track.id)}",
            mapOf("Referer" to "https://www.jiosaavn.com/"),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null
        val song = parseJsonObjectSafe(resp.body)?.optJSONArray("songs")?.optJSONObject(0) ?: return null
        val direct = song.optJSONObject("more_info")?.optString("media_url").orEmpty()
        if (direct.startsWith("http")) {
            return PlatformResolvedPlayableStream(
                streamUrl = direct,
                headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
                codecLabel = "AAC 320k",
                bitrateKbps = 320,
                isLossless = false,
                sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.JIOSAAVN,
                resolvedVia = "JioSaavn Direct",
            )
        }
        return null
    }

    // -------------------------------------------------------------------------
    // Self-Hosted Media Servers (OpenSubsonic / Navidrome, Jellyfin, Plex, ABS)
    // -------------------------------------------------------------------------

    private fun buildSubsonicAuthQuery(creds: ResolvedPlatformCredentials): String {
        val saltBytes = ByteArray(8)
        secureRandom.nextBytes(saltBytes)
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        val token = md5Hex("${creds.primaryToken}$salt")
        return "u=${urlEncode(creds.username)}&t=$token&s=$salt&v=1.16.1&c=BOUNZE&f=json"
    }

    private suspend fun syncOpenSubsonicAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val base = creds.serverUrl.trimEnd('/')
        if (!base.startsWith("http") || creds.username.isBlank()) return@coroutineScope null
        val authQ = buildSubsonicAuthQuery(creds)

        val plDeferred = async {
            httpGet("$base/rest/getPlaylists.view?$authQ")?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val starredDeferred = async {
            httpGet("$base/rest/getStarred2.view?$authQ")?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val randomDeferred = async {
            httpGet("$base/rest/getRandomSongs.view?$authQ&size=40")?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val plRoot = plDeferred.await()?.optJSONObject("subsonic-response")
        val starredRoot = starredDeferred.await()?.optJSONObject("subsonic-response")
        val randomRoot = randomDeferred.await()?.optJSONObject("subsonic-response")

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        plRoot?.optJSONObject("playlists")?.optJSONArray("playlist")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val coverId = obj.optString("coverArt")
                val coverUrl = if (coverId.isNotBlank()) {
                    "$base/rest/getCoverArt.view?id=${urlEncode(coverId)}&size=500&$authQ"
                } else {
                    ""
                }
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME,
                        title = name,
                        description = obj.optString("comment"),
                        coverUrl = coverUrl,
                        trackCount = obj.optInt("songCount", 0),
                        ownerName = obj.optString("owner").ifBlank { creds.username },
                    )
                )
            }
        }

        val likedTracks = mutableListOf<PlatformSyncedTrack>()
        starredRoot?.optJSONObject("starred2")?.optJSONArray("song")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseSubsonicSongObject(it, base, authQ) }?.let { likedTracks.add(it) }
            }
        }

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        randomRoot?.optJSONObject("randomSongs")?.optJSONArray("song")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseSubsonicSongObject(it, base, authQ) }?.let { recentTracks.add(it) }
            }
        }

        if (plRoot == null && starredRoot == null) return@coroutineScope null

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME,
            accountName = creds.username,
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "OpenSubsonic synced (${playlists.size} playlists, ${likedTracks.size} starred)",
        )
    }

    private suspend fun fetchOpenSubsonicPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val base = creds.serverUrl.trimEnd('/')
        if (!base.startsWith("http")) return emptyList()
        val authQ = buildSubsonicAuthQuery(creds)
        val resp = httpGet("$base/rest/getPlaylist.view?id=${urlEncode(playlistId)}&$authQ") ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val entries = parseJsonObjectSafe(resp.body)
            ?.optJSONObject("subsonic-response")
            ?.optJSONObject("playlist")
            ?.optJSONArray("entry") ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until entries.length()) {
            entries.optJSONObject(i)?.let { parseSubsonicSongObject(it, base, authQ) }?.let { out.add(it) }
        }
        return out
    }

    private fun resolveOpenSubsonicDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val base = creds.serverUrl.trimEnd('/')
        if (!base.startsWith("http") || track.id.isBlank()) return null
        val authQ = buildSubsonicAuthQuery(creds)
        val streamUrl = "$base/rest/stream.view?id=${urlEncode(track.id)}&format=raw&$authQ"
        return PlatformResolvedPlayableStream(
            streamUrl = streamUrl,
            headers = mapOf("User-Agent" to DESKTOP_BROWSER_UA),
            codecLabel = track.codecHint.ifBlank { "Server Lossless" },
            bitrateKbps = inferBitrateFromCodecHint(track.codecHint),
            isLossless = isLosslessHint(track.codecHint),
            sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME,
            resolvedVia = "OpenSubsonic Direct Raw Stream",
        )
    }

    private fun parseSubsonicSongObject(
        obj: JSONObject,
        baseUrl: String,
        authQuery: String,
    ): PlatformSyncedTrack? {
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val coverId = obj.optString("coverArt")
        val cover = if (coverId.isNotBlank()) {
            "$baseUrl/rest/getCoverArt.view?id=${urlEncode(coverId)}&size=500&$authQuery"
        } else {
            ""
        }
        val suffix = obj.optString("suffix").uppercase(Locale.US)
        val bitRate = obj.optInt("bitRate", 0)
        val codecHint = when {
            suffix == "FLAC" || suffix == "ALAC" || suffix == "WAV" -> "$suffix LOSSLESS"
            bitRate > 0 -> "${suffix.ifBlank { "AUDIO" }} ${bitRate}K"
            else -> "LOSSLESS"
        }
        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.NAVIDROME,
            title = title,
            artist = obj.optString("artist"),
            album = obj.optString("album"),
            durationMs = obj.optLong("duration", 0L) * 1000L,
            coverUrl = cover,
            directStreamUrl = "$baseUrl/rest/stream.view?id=${urlEncode(id)}&format=raw&$authQuery",
            codecHint = codecHint,
            sourceUri = "subsonic:song:$id",
        )
    }

    private suspend fun syncJellyfinAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? = coroutineScope {
        val base = creds.serverUrl.trimEnd('/')
        val apiKey = creds.primaryToken.trim()
        if (!base.startsWith("http") || apiKey.isBlank()) return@coroutineScope null
        val headers = mapOf(
            "X-Emby-Token" to apiKey,
            "Accept" to "application/json",
        )

        val usersResp = httpGet("$base/Users", headers)?.takeIf { it.isSuccessful }?.let { parseJsonArraySafe(it.body) }
        val userObj = if (usersResp != null && usersResp.length() > 0) {
            (0 until usersResp.length()).mapNotNull { usersResp.optJSONObject(it) }
                .firstOrNull { it.optString("Name").equals(creds.username, ignoreCase = true) }
                ?: usersResp.optJSONObject(0)
        } else {
            httpGet("$base/Users/Me", headers)?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val uid = userObj?.optString("Id").orEmpty().trim()
        if (uid.isBlank()) return@coroutineScope null

        val plDeferred = async {
            httpGet("$base/Users/$uid/Items?IncludeItemTypes=Playlist&Recursive=true&Limit=50", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val favDeferred = async {
            httpGet("$base/Users/$uid/Items?IncludeItemTypes=Audio&Filters=IsFavorite&Recursive=true&Limit=100", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }
        val recentDeferred = async {
            httpGet("$base/Users/$uid/Items?IncludeItemTypes=Audio&SortBy=DatePlayed&SortOrder=Descending&Recursive=true&Limit=50", headers)
                ?.takeIf { it.isSuccessful }?.let { parseJsonObjectSafe(it.body) }
        }

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        plDeferred.await()?.optJSONArray("Items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("Id").trim()
                val title = obj.optString("Name").trim()
                if (id.isBlank() || title.isBlank()) continue
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN,
                        title = title,
                        description = obj.optString("Overview"),
                        coverUrl = "$base/Items/$id/Images/Primary?maxWidth=500&api_key=${urlEncode(apiKey)}",
                        trackCount = obj.optInt("ChildCount", 0),
                        ownerName = userObj?.optString("Name").orEmpty(),
                    )
                )
            }
        }

        val likedTracks = mutableListOf<PlatformSyncedTrack>()
        favDeferred.await()?.optJSONArray("Items")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseJellyfinAudioItem(it, base, apiKey) }?.let { likedTracks.add(it) }
            }
        }

        val recentTracks = mutableListOf<PlatformSyncedTrack>()
        recentDeferred.await()?.optJSONArray("Items")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseJellyfinAudioItem(it, base, apiKey) }?.let { recentTracks.add(it) }
            }
        }

        PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN,
            accountName = userObj?.optString("Name").orEmpty().ifBlank { creds.username.ifBlank { "Jellyfin" } },
            playlists = playlists,
            likedTracks = dedupeTracks(likedTracks),
            recentlyPlayed = dedupeTracks(recentTracks),
            heavyRotationOrTop = likedTracks.take(20),
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Jellyfin synced (${playlists.size} playlists, ${likedTracks.size} favorites)",
        )
    }

    private suspend fun fetchJellyfinPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val base = creds.serverUrl.trimEnd('/')
        val apiKey = creds.primaryToken.trim()
        if (!base.startsWith("http") || apiKey.isBlank()) return emptyList()
        val resp = httpGet(
            "$base/Playlists/${urlEncode(playlistId)}/Items?Limit=200",
            mapOf("X-Emby-Token" to apiKey, "Accept" to "application/json"),
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val items = parseJsonObjectSafe(resp.body)?.optJSONArray("Items") ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until items.length()) {
            items.optJSONObject(i)?.let { parseJellyfinAudioItem(it, base, apiKey) }?.let { out.add(it) }
        }
        return out
    }

    private fun resolveJellyfinDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val base = creds.serverUrl.trimEnd('/')
        val apiKey = creds.primaryToken.trim()
        if (!base.startsWith("http") || apiKey.isBlank() || track.id.isBlank()) return null
        return PlatformResolvedPlayableStream(
            streamUrl = "$base/Audio/${urlEncode(track.id)}/stream?static=true&api_key=${urlEncode(apiKey)}",
            headers = mapOf("X-Emby-Token" to apiKey, "User-Agent" to DESKTOP_BROWSER_UA),
            codecLabel = track.codecHint.ifBlank { "Jellyfin Direct" },
            bitrateKbps = inferBitrateFromCodecHint(track.codecHint),
            isLossless = isLosslessHint(track.codecHint),
            sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN,
            resolvedVia = "Jellyfin Static Direct Stream",
        )
    }

    private fun parseJellyfinAudioItem(
        obj: JSONObject,
        baseUrl: String,
        apiKey: String,
    ): PlatformSyncedTrack? {
        val id = obj.optString("Id").trim()
        val title = obj.optString("Name").trim()
        if (id.isBlank() || title.isBlank()) return null
        val artistsArr = obj.optJSONArray("Artists")
        val artist = if (artistsArr != null && artistsArr.length() > 0) {
            (0 until artistsArr.length()).mapNotNull { artistsArr.optString(it).takeIf { s -> s.isNotBlank() } }
                .joinToString(", ")
        } else {
            obj.optString("AlbumArtist")
        }
        val albumId = obj.optString("AlbumId").ifBlank { id }
        val durationMs = obj.optLong("RunTimeTicks", 0L) / 10_000L
        return PlatformSyncedTrack(
            id = id,
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.JELLYFIN,
            title = title,
            artist = artist,
            album = obj.optString("Album"),
            durationMs = durationMs,
            coverUrl = "$baseUrl/Items/$albumId/Images/Primary?maxWidth=500&api_key=${urlEncode(apiKey)}",
            directStreamUrl = "$baseUrl/Audio/${urlEncode(id)}/stream?static=true&api_key=${urlEncode(apiKey)}",
            codecHint = "FLAC LOSSLESS",
            sourceUri = "jellyfin:audio:$id",
        )
    }

    private suspend fun syncPlexAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? {
        val base = creds.serverUrl.trimEnd('/')
        val token = creds.primaryToken.trim()
        if (!base.startsWith("http") || token.isBlank()) return null
        val headers = mapOf("X-Plex-Token" to token, "Accept" to "application/json")
        val plResp = httpGet("$base/playlists?playlistType=audio", headers) ?: return null
        if (!plResp.isSuccessful) return null
        val metadata = parseJsonObjectSafe(plResp.body)
            ?.optJSONObject("MediaContainer")
            ?.optJSONArray("Metadata")

        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        if (metadata != null) {
            for (i in 0 until metadata.length()) {
                val obj = metadata.optJSONObject(i) ?: continue
                val id = obj.optString("ratingKey").trim()
                val title = obj.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                val thumb = obj.optString("composite").ifBlank { obj.optString("thumb") }
                val cover = if (thumb.startsWith("/")) "$base$thumb?X-Plex-Token=${urlEncode(token)}" else thumb
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX,
                        title = title,
                        description = obj.optString("summary"),
                        coverUrl = cover,
                        trackCount = obj.optInt("leafCount", 0),
                        ownerName = creds.username.ifBlank { "Plex" },
                    )
                )
            }
        }

        return PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX,
            accountName = creds.username.ifBlank { "Plex Server" },
            playlists = playlists,
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Plex synced (${playlists.size} playlists)",
        )
    }

    private suspend fun fetchPlexPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val base = creds.serverUrl.trimEnd('/')
        val token = creds.primaryToken.trim()
        if (!base.startsWith("http") || token.isBlank()) return emptyList()
        val resp = httpGet(
            "$base/playlists/${urlEncode(playlistId)}/items",
            mapOf("X-Plex-Token" to token, "Accept" to "application/json"),
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val items = parseJsonObjectSafe(resp.body)?.optJSONObject("MediaContainer")?.optJSONArray("Metadata")
            ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val id = obj.optString("ratingKey").trim()
            val title = obj.optString("title").trim()
            if (id.isBlank() || title.isBlank()) continue
            val partKey = obj.optJSONArray("Media")?.optJSONObject(0)
                ?.optJSONArray("Part")?.optJSONObject(0)?.optString("key").orEmpty()
            val direct = if (partKey.startsWith("/")) "$base$partKey?X-Plex-Token=${urlEncode(token)}" else null
            val thumb = obj.optString("thumb").ifBlank { obj.optString("parentThumb") }
            val cover = if (thumb.startsWith("/")) "$base$thumb?X-Plex-Token=${urlEncode(token)}" else thumb
            out.add(
                PlatformSyncedTrack(
                    id = id,
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX,
                    title = title,
                    artist = obj.optString("grandparentTitle").ifBlank { obj.optString("originalTitle") },
                    album = obj.optString("parentTitle"),
                    durationMs = obj.optLong("duration", 0L),
                    coverUrl = cover,
                    directStreamUrl = direct,
                    codecHint = "FLAC LOSSLESS",
                    sourceUri = "plex:track:$id",
                )
            )
        }
        return out
    }

    private fun resolvePlexDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val direct = track.directStreamUrl?.takeIf { it.startsWith("http") } ?: return null
        return PlatformResolvedPlayableStream(
            streamUrl = direct,
            headers = mapOf("X-Plex-Token" to creds.primaryToken, "User-Agent" to DESKTOP_BROWSER_UA),
            codecLabel = track.codecHint.ifBlank { "Plex Direct" },
            bitrateKbps = inferBitrateFromCodecHint(track.codecHint),
            isLossless = isLosslessHint(track.codecHint),
            sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.PLEX,
            resolvedVia = "Plex Direct Part Stream",
        )
    }

    private suspend fun syncAudiobookshelfAccount(
        creds: ResolvedPlatformCredentials,
    ): PlatformFullAccountSyncBundle? {
        val base = creds.serverUrl.trimEnd('/')
        val token = creds.primaryToken.trim()
        if (!base.startsWith("http") || token.isBlank()) return null
        val headers = mapOf("Authorization" to "Bearer $token", "Accept" to "application/json")
        val plResp = httpGet("$base/api/playlists", headers) ?: return null
        if (!plResp.isSuccessful) return null
        val arr = parseJsonObjectSafe(plResp.body)?.optJSONArray("playlists")
        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                playlists.add(
                    PlatformSyncedPlaylist(
                        id = id,
                        platform = BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF,
                        title = name,
                        description = obj.optString("description"),
                        coverUrl = "",
                        trackCount = obj.optJSONArray("items")?.length() ?: 0,
                        ownerName = creds.username.ifBlank { "Audiobookshelf" },
                    )
                )
            }
        }
        return PlatformFullAccountSyncBundle(
            platform = BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF,
            accountName = creds.username.ifBlank { "Audiobookshelf" },
            playlists = playlists,
            syncedAtMs = System.currentTimeMillis(),
            hasDirectStreamCapability = true,
            statusLabel = "Audiobookshelf synced (${playlists.size} playlists)",
        )
    }

    private suspend fun fetchAudiobookshelfPlaylistTracks(
        creds: ResolvedPlatformCredentials,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val base = creds.serverUrl.trimEnd('/')
        val token = creds.primaryToken.trim()
        if (!base.startsWith("http") || token.isBlank()) return emptyList()
        val resp = httpGet(
            "$base/api/playlists/${urlEncode(playlistId)}",
            mapOf("Authorization" to "Bearer $token", "Accept" to "application/json"),
        ) ?: return emptyList()
        if (!resp.isSuccessful) return emptyList()
        val items = parseJsonObjectSafe(resp.body)?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<PlatformSyncedTrack>()
        for (i in 0 until items.length()) {
            val libItem = items.optJSONObject(i)?.optJSONObject("libraryItem") ?: continue
            val id = libItem.optString("id").trim()
            val media = libItem.optJSONObject("media")
            val meta = media?.optJSONObject("metadata")
            val title = meta?.optString("title").orEmpty().trim()
            if (id.isBlank() || title.isBlank()) continue
            val author = meta?.optString("authorName").orEmpty()
            val durationMs = (media?.optDouble("duration", 0.0)?.toLong() ?: 0L) * 1000L
            out.add(
                PlatformSyncedTrack(
                    id = id,
                    platform = BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF,
                    title = title,
                    artist = author,
                    album = meta?.optString("seriesName").orEmpty(),
                    durationMs = durationMs,
                    coverUrl = "$base/api/items/$id/cover?token=${urlEncode(token)}",
                    codecHint = "AAC",
                    sourceUri = "audiobookshelf:item:$id",
                )
            )
        }
        return out
    }

    private suspend fun resolveAudiobookshelfDirectStream(
        creds: ResolvedPlatformCredentials,
        track: PlatformSyncedTrack,
    ): PlatformResolvedPlayableStream? {
        val base = creds.serverUrl.trimEnd('/')
        val token = creds.primaryToken.trim()
        if (!base.startsWith("http") || token.isBlank() || track.id.isBlank()) return null
        val resp = httpGet(
            "$base/api/items/${urlEncode(track.id)}",
            mapOf("Authorization" to "Bearer $token", "Accept" to "application/json"),
            maxRetries = 1,
        ) ?: return null
        if (!resp.isSuccessful) return null
        val ino = parseJsonObjectSafe(resp.body)
            ?.optJSONObject("media")
            ?.optJSONArray("audioFiles")
            ?.optJSONObject(0)
            ?.optString("ino")
            .orEmpty()
        if (ino.isBlank()) return null
        return PlatformResolvedPlayableStream(
            streamUrl = "$base/api/items/${urlEncode(track.id)}/file/${urlEncode(ino)}",
            headers = mapOf("Authorization" to "Bearer $token", "User-Agent" to DESKTOP_BROWSER_UA),
            codecLabel = "Audiobookshelf Direct",
            bitrateKbps = 256,
            isLossless = false,
            sourcePlatform = BounzeMultiPlatformSyncEngine.SyncPlatform.AUDIOBOOKSHELF,
            resolvedVia = "Audiobookshelf Direct Audio",
        )
    }

    // -------------------------------------------------------------------------
    // Persistent Disk Cache Serialization (bounze_platform_full_sync_v1)
    // -------------------------------------------------------------------------

    private fun persistSingleBundle(
        context: Context,
        bundle: PlatformFullAccountSyncBundle,
    ) {
        runCatching {
            val json = serializeBundle(bundle).toString()
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BUNDLE_PREFIX + bundle.platform.id, json)
                .apply()
        }
    }

    private fun loadSingleCachedBundle(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ): PlatformFullAccountSyncBundle? {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BUNDLE_PREFIX + platform.id, null) ?: return null
        return runCatching { deserializeBundle(JSONObject(raw), platform) }.getOrNull()
    }

    private fun persistPlaylistTracks(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        playlistId: String,
        tracks: List<PlatformSyncedTrack>,
    ) {
        runCatching {
            val arr = JSONArray()
            tracks.take(250).forEach { arr.put(serializeTrack(it)) }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("${KEY_PLAYLIST_PREFIX}${platform.id}_$playlistId", arr.toString())
                .apply()
        }
    }

    private fun loadPersistedPlaylistTracks(
        context: Context,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
        playlistId: String,
    ): List<PlatformSyncedTrack> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("${KEY_PLAYLIST_PREFIX}${platform.id}_$playlistId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<PlatformSyncedTrack>(arr.length())
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { deserializeTrack(it, platform) }?.let { out.add(it) }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun serializeBundle(bundle: PlatformFullAccountSyncBundle): JSONObject {
        return JSONObject().apply {
            put("platform", bundle.platform.id)
            put("accountName", bundle.accountName)
            put("avatarUrl", bundle.avatarUrl)
            put("syncedAtMs", bundle.syncedAtMs)
            put("hasDirectStreamCapability", bundle.hasDirectStreamCapability)
            put("statusLabel", bundle.statusLabel)
            put(
                "playlists",
                JSONArray().apply {
                    bundle.playlists.take(120).forEach { put(serializePlaylist(it)) }
                },
            )
            put(
                "likedTracks",
                JSONArray().apply {
                    bundle.likedTracks.take(200).forEach { put(serializeTrack(it)) }
                },
            )
            put(
                "recentlyPlayed",
                JSONArray().apply {
                    bundle.recentlyPlayed.take(100).forEach { put(serializeTrack(it)) }
                },
            )
            put(
                "heavyRotationOrTop",
                JSONArray().apply {
                    bundle.heavyRotationOrTop.take(100).forEach { put(serializeTrack(it)) }
                },
            )
        }
    }

    private fun deserializeBundle(
        jo: JSONObject,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ): PlatformFullAccountSyncBundle {
        fun parseTracks(arr: JSONArray?): List<PlatformSyncedTrack> {
            if (arr == null) return emptyList()
            val out = ArrayList<PlatformSyncedTrack>(arr.length())
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { deserializeTrack(it, platform) }?.let { out.add(it) }
            }
            return out
        }

        val playlistsArr = jo.optJSONArray("playlists")
        val playlists = mutableListOf<PlatformSyncedPlaylist>()
        if (playlistsArr != null) {
            for (i in 0 until playlistsArr.length()) {
                playlistsArr.optJSONObject(i)?.let { deserializePlaylist(it, platform) }?.let { playlists.add(it) }
            }
        }

        return PlatformFullAccountSyncBundle(
            platform = platform,
            accountName = jo.optString("accountName", platform.displayName),
            avatarUrl = jo.optString("avatarUrl"),
            playlists = playlists,
            likedTracks = parseTracks(jo.optJSONArray("likedTracks")),
            recentlyPlayed = parseTracks(jo.optJSONArray("recentlyPlayed")),
            heavyRotationOrTop = parseTracks(jo.optJSONArray("heavyRotationOrTop")),
            syncedAtMs = jo.optLong("syncedAtMs", 0L),
            hasDirectStreamCapability = jo.optBoolean("hasDirectStreamCapability", false),
            statusLabel = jo.optString("statusLabel", "Synced"),
        )
    }

    private fun serializePlaylist(pl: PlatformSyncedPlaylist): JSONObject {
        return JSONObject().apply {
            put("id", pl.id)
            put("title", pl.title)
            put("description", pl.description)
            put("coverUrl", pl.coverUrl)
            put("trackCount", pl.trackCount)
            put("ownerName", pl.ownerName)
            put("isLibraryCollection", pl.isLibraryCollection)
            if (pl.tracks.isNotEmpty()) {
                put(
                    "tracks",
                    JSONArray().apply {
                        pl.tracks.take(100).forEach { put(serializeTrack(it)) }
                    },
                )
            }
        }
    }

    private fun deserializePlaylist(
        jo: JSONObject,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ): PlatformSyncedPlaylist? {
        val id = jo.optString("id").trim()
        val title = jo.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val tracksArr = jo.optJSONArray("tracks")
        val tracks = mutableListOf<PlatformSyncedTrack>()
        if (tracksArr != null) {
            for (i in 0 until tracksArr.length()) {
                tracksArr.optJSONObject(i)?.let { deserializeTrack(it, platform) }?.let { tracks.add(it) }
            }
        }
        return PlatformSyncedPlaylist(
            id = id,
            platform = platform,
            title = title,
            description = jo.optString("description"),
            coverUrl = jo.optString("coverUrl"),
            trackCount = jo.optInt("trackCount", tracks.size),
            tracks = tracks,
            ownerName = jo.optString("ownerName"),
            isLibraryCollection = jo.optBoolean("isLibraryCollection", false),
        )
    }

    private fun serializeTrack(t: PlatformSyncedTrack): JSONObject {
        return JSONObject().apply {
            put("id", t.id)
            put("title", t.title)
            put("artist", t.artist)
            put("album", t.album)
            put("durationMs", t.durationMs)
            put("coverUrl", t.coverUrl)
            if (t.isrc.isNotBlank()) put("isrc", t.isrc)
            if (!t.directStreamUrl.isNullOrBlank()) put("directStreamUrl", t.directStreamUrl)
            if (!t.previewUrl.isNullOrBlank()) put("previewUrl", t.previewUrl)
            put("codecHint", t.codecHint)
            if (t.sourceUri.isNotBlank()) put("sourceUri", t.sourceUri)
        }
    }

    private fun deserializeTrack(
        jo: JSONObject,
        platform: BounzeMultiPlatformSyncEngine.SyncPlatform,
    ): PlatformSyncedTrack? {
        val title = jo.optString("title").trim()
        if (title.isBlank()) return null
        return PlatformSyncedTrack(
            id = jo.optString("id"),
            platform = platform,
            title = title,
            artist = jo.optString("artist"),
            album = jo.optString("album"),
            durationMs = jo.optLong("durationMs", 0L),
            coverUrl = jo.optString("coverUrl"),
            isrc = jo.optString("isrc"),
            directStreamUrl = jo.optString("directStreamUrl").takeIf { it.isNotBlank() },
            previewUrl = jo.optString("previewUrl").takeIf { it.isNotBlank() },
            codecHint = jo.optString("codecHint", "LOSSLESS"),
            sourceUri = jo.optString("sourceUri"),
        )
    }
}
