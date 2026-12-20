package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Multi-Provider Neural & AI Lyric Translation Engine for BOUNZE!.
 *
 * Supports:
 *  - DeepL Free & Pro API (`api-free.deepl.com` / `api.deepl.com`)
 *  - Mistral AI (`api.mistral.ai/v1/chat/completions`)
 *  - OpenRouter (`openrouter.ai/api/v1/chat/completions` - 100+ LLMs incl. free tiers)
 *  - LibreTranslate (public + custom self-hosted mirror URL)
 *  - Lingva Translate (`lingva.ml` / `lingva.lunar.icu` keyless mirrors)
 *  - MyMemory Translated (`api.mymemory.translated.net`)
 *
 * Every batch call preserves exact line-for-line indices so synced LRC timestamps never drift.
 */
object BounzeAiTranslationProvidersEngine {

    private const val PREFS_NAME = "bounze_ai_translation_providers_v1"

    enum class TranslationProvider(
        val id: String,
        val displayName: String,
        val requiresApiKey: Boolean,
        val defaultEndpoint: String,
    ) {
        AUTO_FREE_CASCADE("auto_free", "Auto Keyless Cascade (Lingva + MyMemory + Libre)", false, ""),
        DEEPL("deepl", "DeepL Neural API", true, "https://api-free.deepl.com/v2/translate"),
        MISTRAL("mistral", "Mistral AI Lyrics Translator", true, "https://api.mistral.ai/v1/chat/completions"),
        OPENROUTER("openrouter", "OpenRouter Multi-LLM", true, "https://openrouter.ai/api/v1/chat/completions"),
        LIBRETRANSLATE("libretranslate", "LibreTranslate (Public / Self-Host)", false, "https://libretranslate.com/translate"),
        LINGVA("lingva", "Lingva Translate Mirrors", false, "https://lingva.ml/api/v1"),
        MYMEMORY("mymemory", "MyMemory Translation API", false, "https://api.mymemory.translated.net/get"),
    }

    data class ProviderConfig(
        val activeProvider: TranslationProvider = TranslationProvider.AUTO_FREE_CASCADE,
        val deepLApiKey: String = "",
        val mistralApiKey: String = "",
        val openRouterApiKey: String = "",
        val openRouterModel: String = "meta-llama/llama-3.1-8b-instruct:free",
        val libreTranslateUrl: String = "https://libretranslate.com/translate",
        val libreTranslateApiKey: String = "",
    )

    fun loadConfig(context: Context): ProviderConfig {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val provId = p.getString("provider", TranslationProvider.AUTO_FREE_CASCADE.id)
        return ProviderConfig(
            activeProvider = TranslationProvider.values().firstOrNull { it.id == provId } ?: TranslationProvider.AUTO_FREE_CASCADE,
            deepLApiKey = p.getString("deepl_key", "").orEmpty(),
            mistralApiKey = p.getString("mistral_key", "").orEmpty(),
            openRouterApiKey = p.getString("openrouter_key", "").orEmpty(),
            openRouterModel = p.getString("openrouter_model", "meta-llama/llama-3.1-8b-instruct:free").orEmpty(),
            libreTranslateUrl = p.getString("libre_url", "https://libretranslate.com/translate").orEmpty(),
            libreTranslateApiKey = p.getString("libre_key", "").orEmpty(),
        )
    }

    fun saveConfig(context: Context, cfg: ProviderConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("provider", cfg.activeProvider.id)
            .putString("deepl_key", cfg.deepLApiKey.trim())
            .putString("mistral_key", cfg.mistralApiKey.trim())
            .putString("openrouter_key", cfg.openRouterApiKey.trim())
            .putString("openrouter_model", cfg.openRouterModel.trim())
            .putString("libre_url", cfg.libreTranslateUrl.trim())
            .putString("libre_key", cfg.libreTranslateApiKey.trim())
            .apply()
    }

    /**
     * Translates [lines] preserving 1-to-1 line count using the configured provider with automatic
     * keyless fallback if a configured API returns an error or quota limit.
     */
    suspend fun translateLinesBatch(
        lines: List<String>,
        targetLangCode: String,
        sourceLangCode: String = "auto",
        config: ProviderConfig = ProviderConfig(),
    ): List<String> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext emptyList()
        if (BounzeUltimateMusicAndLyricsProvidersHub.airGapModeEnabled) return@withContext lines

        val tgt = targetLangCode.trim().lowercase(Locale.US).ifBlank { "en" }
        val src = sourceLangCode.trim().lowercase(Locale.US).ifBlank { "auto" }

        val primary: List<String>? = when (config.activeProvider) {
            TranslationProvider.DEEPL -> if (config.deepLApiKey.isNotBlank()) translateViaDeepL(lines, tgt, config.deepLApiKey) else null
            TranslationProvider.MISTRAL -> if (config.mistralApiKey.isNotBlank()) translateViaLlmChat(
                endpoint = TranslationProvider.MISTRAL.defaultEndpoint,
                apiKey = config.mistralApiKey,
                model = "mistral-small-latest",
                lines = lines,
                targetLang = tgt,
            ) else null
            TranslationProvider.OPENROUTER -> if (config.openRouterApiKey.isNotBlank()) translateViaLlmChat(
                endpoint = TranslationProvider.OPENROUTER.defaultEndpoint,
                apiKey = config.openRouterApiKey,
                model = config.openRouterModel.ifBlank { "meta-llama/llama-3.1-8b-instruct:free" },
                lines = lines,
                targetLang = tgt,
                extraHeaders = mapOf("HTTP-Referer" to "https://minjeuuu.github.io/BOUNZE/", "X-Title" to "BOUNZE!"),
            ) else null
            TranslationProvider.LIBRETRANSLATE -> translateViaLibreTranslate(lines, src, tgt, config.libreTranslateUrl, config.libreTranslateApiKey)
            TranslationProvider.LINGVA -> translateViaLingva(lines, src, tgt)
            TranslationProvider.MYMEMORY -> translateViaMyMemory(lines, src, tgt)
            TranslationProvider.AUTO_FREE_CASCADE -> null
        }

        if (primary != null && primary.size == lines.size) return@withContext primary

        // Keyless resilient cascade: Lingva mirrors -> LibreTranslate -> MyMemory
        translateViaLingva(lines, src, tgt)?.takeIf { it.size == lines.size }?.let { return@withContext it }
        translateViaLibreTranslate(lines, src, tgt, config.libreTranslateUrl, config.libreTranslateApiKey)
            ?.takeIf { it.size == lines.size }
            ?.let { return@withContext it }
        translateViaMyMemory(lines, src, tgt)?.takeIf { it.size == lines.size }?.let { return@withContext it }

        lines
    }

    private fun translateViaDeepL(lines: List<String>, targetLang: String, apiKey: String): List<String>? = runCatching {
        val isFree = apiKey.endsWith(":fx")
        val endpoint = if (isFree) "https://api-free.deepl.com/v2/translate" else "https://api.deepl.com/v2/translate"
        val deepLang = when (targetLang.lowercase(Locale.US)) {
            "en" -> "EN"
            "pt", "pt-br" -> "PT-BR"
            "zh", "zh-cn" -> "ZH-HANS"
            "zh-tw", "zh-hk" -> "ZH-HANT"
            else -> targetLang.substringBefore('-').uppercase(Locale.US)
        }
        val body = JSONObject().apply {
            put("text", JSONArray(lines))
            put("target_lang", deepLang)
            put("preserve_formatting", true)
        }.toString()
        val raw = httpPostJson(endpoint, body, mapOf("Authorization" to "DeepL-Auth-Key $apiKey")) ?: return null
        val arr = JSONObject(raw).optJSONArray("translations") ?: return null
        if (arr.length() != lines.size) return null
        List(arr.length()) { i -> arr.optJSONObject(i)?.optString("text", lines[i]) ?: lines[i] }
    }.getOrNull()

    private fun translateViaLlmChat(
        endpoint: String,
        apiKey: String,
        model: String,
        lines: List<String>,
        targetLang: String,
        extraHeaders: Map<String, String> = emptyMap(),
    ): List<String>? = runCatching {
        val numbered = lines.mapIndexed { idx, s -> "${idx + 1}|$s" }.joinToString("\n")
        val prompt = "Translate these song lyric lines naturally into ISO language '$targetLang'. " +
            "Return ONLY a JSON array of exactly ${lines.size} translated strings in matching order, with zero commentary.\n$numbered"
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    },
                ),
            )
        }.toString()
        val headers = linkedMapOf("Authorization" to "Bearer $apiKey").apply { putAll(extraHeaders) }
        val raw = httpPostJson(endpoint, payload, headers) ?: return null
        val content = JSONObject(raw)
            .optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            .orEmpty()
            .trim()
        val start = content.indexOf('[')
        val end = content.lastIndexOf(']')
        if (start < 0 || end <= start) return null
        val arr = JSONArray(content.substring(start, end + 1))
        if (arr.length() != lines.size) return null
        List(arr.length()) { i -> arr.optString(i, lines[i]).trim() }
    }.getOrNull()

    private fun translateViaLibreTranslate(
        lines: List<String>,
        sourceLang: String,
        targetLang: String,
        endpoint: String,
        apiKey: String,
    ): List<String>? = runCatching {
        val joined = lines.joinToString("\n")
        val payload = JSONObject().apply {
            put("q", joined)
            put("source", sourceLang.substringBefore('-').ifBlank { "auto" })
            put("target", targetLang.substringBefore('-').ifBlank { "en" })
            put("format", "text")
            if (apiKey.isNotBlank()) put("api_key", apiKey)
        }.toString()
        val raw = httpPostJson(endpoint.ifBlank { "https://libretranslate.com/translate" }, payload) ?: return null
        val translated = JSONObject(raw).optString("translatedText")
        val split = translated.split('\n')
        if (split.size == lines.size) split else null
    }.getOrNull()

    private fun translateViaLingva(lines: List<String>, sourceLang: String, targetLang: String): List<String>? {
        val mirrors = listOf("https://lingva.ml", "https://lingva.lunar.icu", "https://translate.plausibility.cloud")
        val joined = lines.joinToString("\n")
        val src = sourceLang.substringBefore('-').ifBlank { "auto" }
        val tgt = targetLang.substringBefore('-').ifBlank { "en" }
        val enc = URLEncoder.encode(joined, "UTF-8").replace("+", "%20")
        for (host in mirrors) {
            val res = runCatching {
                val raw = BounzeUltimateMusicAndLyricsProvidersHub.cachedHttpGet("$host/api/v1/$src/$tgt/$enc") ?: return@runCatching null
                val tr = JSONObject(raw).optString("translation")
                val parts = tr.split('\n')
                if (parts.size == lines.size) parts else null
            }.getOrNull()
            if (res != null) return res
        }
        return null
    }

    private fun translateViaMyMemory(lines: List<String>, sourceLang: String, targetLang: String): List<String>? = runCatching {
        val joined = lines.joinToString("\n").take(480)
        val src = if (sourceLang == "auto") "autodetect" else sourceLang.substringBefore('-')
        val tgt = targetLang.substringBefore('-')
        val url = "https://api.mymemory.translated.net/get?q=${URLEncoder.encode(joined, "UTF-8")}&langpair=$src|$tgt"
        val raw = BounzeUltimateMusicAndLyricsProvidersHub.cachedHttpGet(url) ?: return null
        val tr = JSONObject(raw).optJSONObject("responseData")?.optString("translatedText").orEmpty()
        val parts = tr.split('\n')
        if (parts.size == lines.size) parts else null
    }.getOrNull()

    private fun httpPostJson(urlStr: String, jsonBody: String, headers: Map<String, String> = emptyMap()): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 7000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", BounzeUltimateMusicAndLyricsProvidersHub.BOUNZE_USER_AGENT)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
