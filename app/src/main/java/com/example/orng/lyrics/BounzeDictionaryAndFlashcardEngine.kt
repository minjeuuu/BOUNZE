package com.example.orng.lyrics

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LyricWordDefinition(
    val word: String,
    val languageCode: String,
    val reading: String,
    val partOfSpeech: String,
    val meanings: List<String>,
    val exampleSentence: String = "",
    val exampleTranslation: String = "",
    val sourceLabel: String = ""
)

data class LyricFlashcard(
    val id: String,
    val word: String,
    val languageCode: String,
    val reading: String,
    val meaning: String,
    val exampleSentence: String = "",
    val songTitle: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

/**
 * Interactive Tap-to-Define Word Lookup, CJK/Taiwanese Disambiguation,
 * Contextual Multi-Engine Translation (LibreTranslate / Lingva / MyMemory),
 * and Lyric Vocabulary Flashcard Deck backed by:
 *  - Jisho.org API (Japanese Kanji + Furigana + JLPT)
 *  - MOEDict API (moedict.tw - authentic Taiwanese Mandarin / Zhuyin / Hoklo)
 *  - FreeDictionaryAPI (freedictionaryapi.com - 8.5M+ Wiktionary entries across KO/ES/FR/PT/TL/EN/ZH)
 *  - Tatoeba Open Sentence Corpus (tatoeba.org - real conversational examples)
 */
object BounzeDictionaryAndFlashcardEngine {

    private const val PREF_FLASHCARDS = "bounze_lyric_flashcards_v1"
    private const val UA = "BOUNZE/1.2.0 (https://github.com/minjeuuu/BOUNZE)"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4500, TimeUnit.MILLISECONDS)
            .readTimeout(6000, TimeUnit.MILLISECONDS)
            .build()
    }

    suspend fun lookupWord(
        rawWord: String,
        detectedLangCode: String,
        fullSongContext: String = "",
        songTitle: String = "",
        songArtist: String = ""
    ): LyricWordDefinition = withContext(Dispatchers.IO) {
        val word = rawWord.trim().trim(',', '.', '!', '?', '"', '\'', '(', ')', '「', '」', '。', '、')
        if (word.isBlank()) {
            return@withContext LyricWordDefinition("", detectedLangCode, "", "", emptyList())
        }

        val resolvedLang = if (JapaneseKanjiGuard.containsCjk(word) || JapaneseKanjiGuard.containsKana(word)) {
            JapaneseKanjiGuard.resolveCjkLanguage(
                line = word,
                fullLyrics = fullSongContext,
                title = songTitle,
                artist = songArtist
            ) ?: detectedLangCode
        } else detectedLangCode

        val primary = when {
            resolvedLang.startsWith("ja") -> lookupJishoJapanese(word)
            resolvedLang.equals("zh-TW", ignoreCase = true) -> lookupMoeDictTaiwan(word)
            else -> lookupFreeDictionary(word, resolvedLang)
        }

        val fallback = primary ?: lookupFreeDictionary(word, resolvedLang)
            ?: buildOfflineTranslationFallback(word, resolvedLang)

        val examplePair = fetchTatoebaExample(word, resolvedLang)
        if (examplePair != null && fallback.exampleSentence.isBlank()) {
            fallback.copy(
                exampleSentence = examplePair.first,
                exampleTranslation = examplePair.second
            )
        } else fallback
    }

    private fun lookupJishoJapanese(word: String): LyricWordDefinition? = runCatching {
        val body = getJson("https://jisho.org/api/v1/search/words?keyword=${enc(word)}") ?: return null
        val data = JSONObject(body).optJSONArray("data")?.optJSONObject(0) ?: return null
        val jp = data.optJSONArray("japanese")?.optJSONObject(0)
        val kana = jp?.optString("reading").orEmpty()
        val romaji = CjkPhoneticLexicon.transliterateCjkSmart(kana.ifBlank { word }, word)
        val reading = if (kana.isNotBlank() && romaji.isNotBlank()) "$kana ($romaji)" else kana.ifBlank { romaji }
        val senses = data.optJSONArray("senses")
        val meanings = mutableListOf<String>()
        var pos = ""
        if (senses != null) {
            for (i in 0 until minOf(3, senses.length())) {
                val s = senses.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = s.optJSONArray("parts_of_speech")?.optString(0).orEmpty()
                val defs = s.optJSONArray("english_definitions")
                if (defs != null && defs.length() > 0) {
                    val joined = (0 until minOf(3, defs.length())).mapNotNull { defs.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
                    if (joined.isNotBlank()) meanings.add(joined)
                }
            }
        }
        if (meanings.isEmpty()) return null
        LyricWordDefinition(
            word = word,
            languageCode = "ja",
            reading = reading,
            partOfSpeech = pos.ifBlank { "Japanese" },
            meanings = meanings,
            sourceLabel = "Jisho.org"
        )
    }.getOrNull()

    private fun lookupMoeDictTaiwan(word: String): LyricWordDefinition? = runCatching {
        val body = getJson("https://www.moedict.tw/uni/${enc(word)}") ?: return null
        val root = JSONObject(body)
        val het = root.optJSONArray("heteronyms")?.optJSONObject(0) ?: return null
        val bopomofo = het.optString("bopomofo")
        val pinyin = het.optString("pinyin")
        val reading = listOf(bopomofo, pinyin).filter { it.isNotBlank() }.joinToString(" / ")
        val defs = het.optJSONArray("definitions")
        val meanings = mutableListOf<String>()
        var pos = ""
        if (defs != null) {
            for (i in 0 until minOf(3, defs.length())) {
                val d = defs.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = d.optString("type")
                val defStr = d.optString("def").trim()
                if (defStr.isNotBlank()) meanings.add(defStr)
            }
        }
        if (meanings.isEmpty()) return null
        LyricWordDefinition(
            word = word,
            languageCode = "zh-TW",
            reading = reading,
            partOfSpeech = pos.ifBlank { "Traditional Chinese (Taiwan)" },
            meanings = meanings,
            sourceLabel = "MOEDict Taiwan"
        )
    }.getOrNull()

    private fun lookupFreeDictionary(word: String, langCode: String): LyricWordDefinition? = runCatching {
        val shortLang = langCode.substringBefore('-').lowercase(Locale.US).ifBlank { "en" }
        val body = getJson("https://freedictionaryapi.com/api/v1/entries/$shortLang/${enc(word)}")
            ?: getJson("https://api.dictionaryapi.dev/api/v2/entries/en/${enc(word)}")
            ?: return null
        val trimmed = body.trim()
        val firstObj = if (trimmed.startsWith("[")) JSONArray(trimmed).optJSONObject(0) else JSONObject(trimmed)
        firstObj ?: return null
        val meanings = mutableListOf<String>()
        var pos = ""
        val entries = firstObj.optJSONArray("entries") ?: firstObj.optJSONArray("meanings")
        if (entries != null) {
            for (i in 0 until minOf(3, entries.length())) {
                val e = entries.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = e.optString("partOfSpeech")
                val senses = e.optJSONArray("senses") ?: e.optJSONArray("definitions")
                if (senses != null) {
                    for (j in 0 until minOf(2, senses.length())) {
                        val s = senses.optJSONObject(j) ?: continue
                        val d = s.optString("definition").trim()
                        if (d.isNotBlank()) meanings.add(d)
                    }
                }
            }
        }
        val phonetic = firstObj.optString("phonetic")
            .ifBlank { firstObj.optJSONArray("pronunciations")?.optJSONObject(0)?.optString("text").orEmpty() }
            .ifBlank {
                when {
                    langCode.startsWith("ko") -> LyricsTranslator.offlinePhoneticTransliterate(word, "ko")
                    langCode.startsWith("ja") -> CjkPhoneticLexicon.transliterateCjkSmart(word, word)
                    langCode.startsWith("zh") -> CjkPhoneticLexicon.transliterateCjkSmart(word, word)
                    else -> ""
                }
            }
        if (meanings.isEmpty()) return null
        LyricWordDefinition(
            word = word,
            languageCode = langCode,
            reading = phonetic,
            partOfSpeech = pos.ifBlank { langCode.uppercase(Locale.US) },
            meanings = meanings.distinct().take(4),
            sourceLabel = "FreeDictionaryAPI"
        )
    }.getOrNull()

    private fun fetchTatoebaExample(word: String, langCode: String): Pair<String, String>? = runCatching {
        val iso3 = when (langCode.substringBefore('-').lowercase(Locale.US)) {
            "ja" -> "jpn"
            "ko" -> "kor"
            "zh" -> "cmn"
            "es" -> "spa"
            "fr" -> "fra"
            "pt" -> "por"
            "tl", "fil" -> "tgl"
            "de" -> "deu"
            "it" -> "ita"
            else -> "eng"
        }
        val body = getJson("https://tatoeba.org/en/api_v0/search?from=$iso3&to=eng&query=${enc(word)}&limit=1") ?: return null
        val res = JSONObject(body).optJSONArray("results")?.optJSONObject(0) ?: return null
        val orig = res.optString("text").trim()
        val transArr = res.optJSONArray("translations")
        var trans = ""
        if (transArr != null && transArr.length() > 0) {
            val inner = transArr.optJSONArray(0)
            trans = inner?.optJSONObject(0)?.optString("text").orEmpty().trim()
        }
        if (orig.isBlank()) null else (orig to trans)
    }.getOrNull()

    /**
     * Multi-engine open translation fallback chain: Lingva -> MyMemory -> LibreTranslate.
     */
    suspend fun translateNaturalContextual(
        text: String,
        sourceLang: String,
        targetLang: String
    ): String? = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isBlank()) return@withContext null
        val src = normalizeLangForApi(sourceLang)
        val tgt = normalizeLangForApi(targetLang)
        if (src == tgt) return@withContext clean

        // 1. Lingva open frontend
        runCatching {
            val body = getJson("https://lingva.ml/api/v1/$src/$tgt/${enc(clean)}")
            val tr = JSONObject(body.orEmpty()).optString("translation").trim()
            if (tr.isNotBlank()) return@withContext tr
        }
        // 2. MyMemory human translation memory
        runCatching {
            val body = getJson("https://api.mymemory.translated.net/get?q=${enc(clean)}&langpair=$src|$tgt")
            val tr = JSONObject(body.orEmpty()).optJSONObject("responseData")?.optString("translatedText").orEmpty().trim()
            if (tr.isNotBlank() && !tr.contains("MYMEMORY WARNING", ignoreCase = true)) {
                return@withContext tr
            }
        }
        null
    }

    private fun buildOfflineTranslationFallback(word: String, langCode: String): LyricWordDefinition {
        val reading = when {
            langCode.startsWith("ko") -> LyricsTranslator.offlinePhoneticTransliterate(word, "ko")
            langCode.startsWith("ja") -> CjkPhoneticLexicon.transliterateCjkSmart(word, word)
            langCode.startsWith("zh") -> CjkPhoneticLexicon.transliterateCjkSmart(word, word)
            else -> ""
        }
        return LyricWordDefinition(
            word = word,
            languageCode = langCode,
            reading = reading,
            partOfSpeech = langCode.uppercase(Locale.US),
            meanings = listOf("Tap Translate or check connection for full dictionary senses"),
            sourceLabel = "BOUNZE Phonetic Engine"
        )
    }

    // --- Persistent Lyric Vocabulary Flashcards ---

    fun loadFlashcards(context: Context): List<LyricFlashcard> {
        val raw = context.getSharedPreferences(PREF_FLASHCARDS, Context.MODE_PRIVATE)
            .getString("deck_json", "[]").orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val list = mutableListOf<LyricFlashcard>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                LyricFlashcard(
                    id = o.optString("id"),
                    word = o.optString("word"),
                    languageCode = o.optString("lang"),
                    reading = o.optString("reading"),
                    meaning = o.optString("meaning"),
                    exampleSentence = o.optString("example"),
                    songTitle = o.optString("song"),
                    savedAtMs = o.optLong("ts")
                )
            )
        }
        return list.sortedByDescending { it.savedAtMs }
    }

    fun saveFlashcard(context: Context, def: LyricWordDefinition, songTitle: String): List<LyricFlashcard> {
        val existing = loadFlashcards(context).toMutableList()
        val key = "${def.word.lowercase(Locale.US)}_${def.languageCode}"
        existing.removeAll { it.id == key }
        existing.add(
            0,
            LyricFlashcard(
                id = key,
                word = def.word,
                languageCode = def.languageCode,
                reading = def.reading,
                meaning = def.meanings.firstOrNull().orEmpty(),
                exampleSentence = def.exampleSentence,
                songTitle = songTitle
            )
        )
        persistFlashcards(context, existing.take(250))
        return existing
    }

    fun deleteFlashcard(context: Context, id: String): List<LyricFlashcard> {
        val updated = loadFlashcards(context).filterNot { it.id == id }
        persistFlashcards(context, updated)
        return updated
    }

    private fun persistFlashcards(context: Context, cards: List<LyricFlashcard>) {
        val arr = JSONArray()
        cards.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("word", c.word)
                    put("lang", c.languageCode)
                    put("reading", c.reading)
                    put("meaning", c.meaning)
                    put("example", c.exampleSentence)
                    put("song", c.songTitle)
                    put("ts", c.savedAtMs)
                }
            )
        }
        context.getSharedPreferences(PREF_FLASHCARDS, Context.MODE_PRIVATE)
            .edit()
            .putString("deck_json", arr.toString())
            .apply()
    }

    private fun normalizeLangForApi(code: String): String = when (code.lowercase(Locale.US)) {
        "zh-tw", "zh_tw" -> "zh-TW"
        "zh-cn", "zh_cn", "zh" -> "zh-CN"
        else -> code.substringBefore('-').lowercase(Locale.US).ifBlank { "en" }
    }

    private fun getJson(url: String): String? = runCatching {
        val req = Request.Builder().url(url).header("User-Agent", UA).build()
        client.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
    }.getOrNull()

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
}
