package com.example.bounze.core.integration

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

data class HostBreakerState(
    val host: String,
    val consecutiveFailures: Int = 0,
    val openUntilMs: Long = 0L
)

data class CachedResponseEntry(
    val value: String?,
    val expiresAtMs: Long,
    val isNegative404: Boolean
)

object BounzeNetworkCircuitBreaker {

    private const val POSITIVE_TTL_MS = 30L * 24L * 60L * 60L * 1000L
    private const val NEGATIVE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private const val BASE_OPEN_MS = 15L * 60L * 1000L
    private const val MAX_OPEN_MS = 6L * 60L * 60L * 1000L

    private val airGapEnabled = AtomicBoolean(false)
    private val hostBreakers = ConcurrentHashMap<String, HostBreakerState>()
    private val disabledProviders = ConcurrentHashMap.newKeySet<String>()
    private val customMirrors = ConcurrentHashMap<String, String>()
    private val responseCache = ConcurrentHashMap<String, CachedResponseEntry>()

    @Volatile
    var proxyHost: String? = null

    @Volatile
    var proxyPort: Int? = null

    fun setAirGapMode(enabled: Boolean) {
        airGapEnabled.set(enabled)
    }

    fun isAirGapMode(): Boolean = airGapEnabled.get()

    fun setProviderEnabled(providerId: String, enabled: Boolean) {
        if (enabled) disabledProviders.remove(providerId) else disabledProviders.add(providerId)
    }

    fun isProviderEnabled(providerId: String): Boolean = !disabledProviders.contains(providerId)

    fun setCustomMirror(providerId: String, baseUrl: String?) {
        if (baseUrl.isNullOrBlank()) customMirrors.remove(providerId)
        else customMirrors[providerId] = baseUrl.trimEnd('/')
    }

    fun resolveBaseUrl(provider: ProviderEndpoint): String =
        customMirrors[provider.id] ?: provider.baseUrl

    fun canRequestHost(host: String, providerId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (airGapEnabled.get()) return false
        if (!isProviderEnabled(providerId)) return false
        val state = hostBreakers[host] ?: return true
        return nowMs >= state.openUntilMs
    }

    fun recordSuccess(host: String) {
        hostBreakers.remove(host)
    }

    fun recordFailure(host: String, statusCode: Int, nowMs: Long = System.currentTimeMillis()) {
        if (statusCode != 429 && statusCode != 403 && statusCode < 500) return
        val current = hostBreakers[host] ?: HostBreakerState(host)
        val failures = current.consecutiveFailures + 1
        val openUntil = if (failures >= 3) {
            val multiplier = 1L shl min(failures - 3, 5)
            val duration = min(BASE_OPEN_MS * multiplier, MAX_OPEN_MS)
            nowMs + duration
        } else {
            0L
        }
        hostBreakers[host] = HostBreakerState(host, failures, openUntil)
    }

    fun resetAllBreakers() {
        hostBreakers.clear()
    }

    fun snapshotBreakers(): List<HostBreakerState> = hostBreakers.values.sortedBy { it.host }

    fun putPositiveCache(cacheKey: String, payload: String, nowMs: Long = System.currentTimeMillis()) {
        responseCache[cacheKey] = CachedResponseEntry(payload, nowMs + POSITIVE_TTL_MS, false)
    }

    fun putNegative404Cache(cacheKey: String, nowMs: Long = System.currentTimeMillis()) {
        responseCache[cacheKey] = CachedResponseEntry(null, nowMs + NEGATIVE_TTL_MS, true)
    }

    fun getCached(cacheKey: String, nowMs: Long = System.currentTimeMillis()): CachedResponseEntry? {
        val entry = responseCache[cacheKey] ?: return null
        if (nowMs >= entry.expiresAtMs) {
            responseCache.remove(cacheKey)
            return null
        }
        return entry
    }
}
