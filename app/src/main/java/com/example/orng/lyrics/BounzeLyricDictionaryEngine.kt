package com.example.orng.lyrics

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BounzyMood
import com.example.orng.ui.BrutalModalTopHeader
import com.example.orng.ui.OrngBackdrop
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class QuickLyricWordDefinition(
    val headword: String,
    val reading: String = "",
    val partOfSpeech: String = "",
    val languageBadge: String = "EN",
    val sourceName: String = "",
    val definitions: List<String> = emptyList(),
    val exampleSentences: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val jlptLevel: String = ""
)

data class QuickLyricVocabFlashcard(
    val id: String = UUID.randomUUID().toString(),
    val word: String,
    val reading: String,
    val definition: String,
    val languageBadge: String,
    val sourceTrack: String,
    val masteryBox: Int = 1,
    val savedAtMs: Long = System.currentTimeMillis()
)

object BounzeLyricDictionaryEngine {

    private const val PREF_NAME = "bounze_lyric_flashcards_v1"
    private const val UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val definitionCache = ConcurrentHashMap<String, QuickLyricWordDefinition>()
    private val _flashcards = MutableStateFlow<List<QuickLyricVocabFlashcard>>(emptyList())
    val flashcards: StateFlow<List<QuickLyricVocabFlashcard>> = _flashcards.asStateFlow()

    fun loadFlashcards(context: Context) {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("cards_json", "[]")
            .orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val word = o.optString("word").trim()
                if (word.isBlank()) continue
                add(
                    QuickLyricVocabFlashcard(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        word = word,
                        reading = o.optString("reading"),
                        definition = o.optString("definition"),
                        languageBadge = o.optString("lang", "EN"),
                        sourceTrack = o.optString("track"),
                        masteryBox = o.optInt("box", 1).coerceIn(1, 5),
                        savedAtMs = o.optLong("ts", System.currentTimeMillis())
                    )
                )
            }
        }
        _flashcards.value = parsed
    }

    fun saveFlashcard(context: Context, def: QuickLyricWordDefinition, sourceTrack: String) {
        val existing = _flashcards.value
        if (existing.any { it.word.equals(def.headword, ignoreCase = true) }) return
        val next = listOf(
            QuickLyricVocabFlashcard(
                word = def.headword,
                reading = def.reading,
                definition = def.definitions.firstOrNull().orEmpty(),
                languageBadge = def.languageBadge,
                sourceTrack = sourceTrack
            )
        ) + existing
        _flashcards.value = next.take(300)
        persistFlashcards(context, _flashcards.value)
    }

    fun advanceFlashcardMastery(context: Context, id: String) {
        val next = _flashcards.value.map { c ->
            if (c.id == id) c.copy(masteryBox = if (c.masteryBox >= 5) 1 else c.masteryBox + 1) else c
        }
        _flashcards.value = next
        persistFlashcards(context, next)
    }

    fun removeFlashcard(context: Context, id: String) {
        val next = _flashcards.value.filterNot { it.id == id }
        _flashcards.value = next
        persistFlashcards(context, next)
    }

    private fun persistFlashcards(context: Context, list: List<QuickLyricVocabFlashcard>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("word", c.word)
                    put("reading", c.reading)
                    put("definition", c.definition)
                    put("lang", c.languageBadge)
                    put("track", c.sourceTrack)
                    put("box", c.masteryBox)
                    put("ts", c.savedAtMs)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("cards_json", arr.toString())
            .apply()
    }

    fun tokenizeLyricLine(line: String): List<String> {
        val clean = line.replace(Regex("""[^\p{L}\p{N}'\-]+"""), " ").trim()
        if (clean.isBlank()) return emptyList()
        val rawTokens = clean.split(Regex("""\s+""")).filter { it.isNotBlank() }
        // For CJK strings without spaces, also offer natural 2-to-4 char word chunks alongside full phrase
        val out = LinkedHashSet<String>()
        rawTokens.forEach { tok ->
            out.add(tok)
            if (tok.length > 4 && tok.any { isCjk(it) }) {
                var i = 0
                while (i < tok.length) {
                    val end = (i + 2).coerceAtMost(tok.length)
                    val seg = tok.substring(i, end)
                    if (seg.isNotBlank()) out.add(seg)
                    i += 2
                }
            }
        }
        return out.take(18)
    }

    suspend fun lookupWord(rawWord: String): QuickLyricWordDefinition? = withContext(Dispatchers.IO) {
        val clean = rawWord.trim().trim(',', '.', '!', '?', '"', '\'', '(', ')', '[', ']')
        if (clean.isBlank()) return@withContext null
        val key = clean.lowercase(Locale.US)
        definitionCache[key]?.let { return@withContext it }

        val hasKana = clean.any { it in '\u3040'..'\u30FF' }
        val hasHangul = clean.any { it in '\uAC00'..'\uD7A3' || it in '\u1100'..'\u11FF' }
        val hasHanzi = clean.any { it in '\u4E00'..'\u9FFF' }

        val result: QuickLyricWordDefinition? = coroutineScope {
            val tatoebaDef = async { fetchTatoebaExamples(clean) }
            val primary: QuickLyricWordDefinition? = when {
                hasKana -> fetchJisho(clean) ?: fetchWiktionary(clean, "JA")
                hasHanzi -> fetchMoedict(clean) ?: fetchJisho(clean) ?: fetchWiktionary(clean, "ZH")
                hasHangul -> fetchWiktionary(clean, "KO")
                else -> fetchFreeDictionary(clean) ?: fetchWiktionary(clean, "MULTI")
            }
            val examples = tatoebaDef.await()
            primary?.copy(
                exampleSentences = (primary.exampleSentences + examples).distinct().take(4)
            )
        }
        if (result != null) {
            definitionCache[key] = result
        }
        result
    }

    private fun fetchFreeDictionary(word: String): QuickLyricWordDefinition? = runCatching {
        val body = httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/${enc(word)}") ?: return@runCatching null
        val arr = JSONArray(body)
        val first = arr.optJSONObject(0) ?: return@runCatching null
        val phonetic = first.optString("phonetic").ifBlank {
            first.optJSONArray("phonetics")?.optJSONObject(0)?.optString("text").orEmpty()
        }
        val meanings = first.optJSONArray("meanings")
        val defs = mutableListOf<String>()
        val syns = mutableListOf<String>()
        val examples = mutableListOf<String>()
        var pos = ""
        if (meanings != null) {
            for (i in 0 until meanings.length()) {
                val m = meanings.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = m.optString("partOfSpeech")
                val dArr = m.optJSONArray("definitions") ?: continue
                for (j in 0 until dArr.length().coerceAtMost(3)) {
                    val dObj = dArr.optJSONObject(j) ?: continue
                    val defTxt = dObj.optString("definition").trim()
                    if (defTxt.isNotBlank()) defs.add(defTxt)
                    val exTxt = dObj.optString("example").trim()
                    if (exTxt.isNotBlank()) examples.add(exTxt)
                }
                val sArr = m.optJSONArray("synonyms")
                if (sArr != null) {
                    for (k in 0 until sArr.length().coerceAtMost(5)) {
                        val s = sArr.optString(k).trim()
                        if (s.isNotBlank()) syns.add(s)
                    }
                }
            }
        }
        if (defs.isEmpty()) return@runCatching null
        QuickLyricWordDefinition(
            headword = first.optString("word").ifBlank { word },
            reading = phonetic,
            partOfSpeech = pos,
            languageBadge = "EN",
            sourceName = "Free Dictionary",
            definitions = defs.take(5),
            exampleSentences = examples.take(3),
            synonyms = syns.distinct().take(6)
        )
    }.getOrNull()

    private fun fetchJisho(word: String): QuickLyricWordDefinition? = runCatching {
        val body = httpGet("https://jisho.org/api/v1/search/words?keyword=${enc(word)}") ?: return@runCatching null
        val data = JSONObject(body).optJSONArray("data") ?: return@runCatching null
        val first = data.optJSONObject(0) ?: return@runCatching null
        val jp = first.optJSONArray("japanese")?.optJSONObject(0)
        val head = jp?.optString("word").orEmpty().ifBlank { jp?.optString("reading").orEmpty().ifBlank { word } }
        val reading = jp?.optString("reading").orEmpty()
        val jlpt = first.optJSONArray("jlpt")?.optString(0).orEmpty().uppercase(Locale.US)
        val senses = first.optJSONArray("senses")
        val defs = mutableListOf<String>()
        var pos = ""
        if (senses != null) {
            for (i in 0 until senses.length().coerceAtMost(4)) {
                val s = senses.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = s.optJSONArray("parts_of_speech")?.optString(0).orEmpty()
                val eng = s.optJSONArray("english_definitions") ?: continue
                val line = (0 until eng.length()).mapNotNull { eng.optString(it).takeIf { x -> x.isNotBlank() } }.joinToString("; ")
                if (line.isNotBlank()) defs.add(line)
            }
        }
        if (defs.isEmpty()) return@runCatching null
        QuickLyricWordDefinition(
            headword = head,
            reading = reading,
            partOfSpeech = pos,
            languageBadge = "JA",
            sourceName = "Jisho.org",
            definitions = defs,
            jlptLevel = jlpt
        )
    }.getOrNull()

    private fun fetchMoedict(word: String): QuickLyricWordDefinition? = runCatching {
        val body = httpGet("https://www.moedict.tw/uni/${enc(word)}") ?: return@runCatching null
        val root = JSONObject(body)
        val heteronyms = root.optJSONArray("heteronyms") ?: return@runCatching null
        val firstHet = heteronyms.optJSONObject(0) ?: return@runCatching null
        val bopomofo = firstHet.optString("bopomofo").trim()
        val pinyin = firstHet.optString("pinyin").trim()
        val reading = listOf(pinyin, bopomofo).filter { it.isNotBlank() }.joinToString(" | ")
        val defArr = firstHet.optJSONArray("definitions")
        val defs = mutableListOf<String>()
        val examples = mutableListOf<String>()
        var pos = ""
        if (defArr != null) {
            for (i in 0 until defArr.length().coerceAtMost(4)) {
                val d = defArr.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = d.optString("type")
                val txt = d.optString("def").trim()
                if (txt.isNotBlank()) defs.add(txt)
                val exArr = d.optJSONArray("example")
                if (exArr != null && exArr.length() > 0) {
                    val ex = exArr.optString(0).trim()
                    if (ex.isNotBlank()) examples.add(ex)
                }
            }
        }
        if (defs.isEmpty()) return@runCatching null
        QuickLyricWordDefinition(
            headword = root.optString("title").ifBlank { word },
            reading = reading,
            partOfSpeech = pos,
            languageBadge = "ZH-TW",
            sourceName = "MOEDict Taiwan",
            definitions = defs,
            exampleSentences = examples.take(3)
        )
    }.getOrNull()

    private fun fetchWiktionary(word: String, langHint: String): QuickLyricWordDefinition? = runCatching {
        val body = httpGet("https://en.wiktionary.org/api/rest_v1/page/definition/${enc(word)}") ?: return@runCatching null
        val root = JSONObject(body)
        val keys = root.keys()
        val defs = mutableListOf<String>()
        var langBadge = langHint
        var pos = ""
        while (keys.hasNext()) {
            val k = keys.next()
            val arr = root.optJSONArray(k) ?: continue
            if (arr.length() == 0) continue
            if (langBadge == "MULTI") langBadge = k.uppercase(Locale.US)
            for (i in 0 until arr.length().coerceAtMost(2)) {
                val entry = arr.optJSONObject(i) ?: continue
                if (pos.isBlank()) pos = entry.optString("partOfSpeech")
                val dArr = entry.optJSONArray("definitions") ?: continue
                for (j in 0 until dArr.length().coerceAtMost(3)) {
                    val rawDef = dArr.optJSONObject(j)?.optString("definition").orEmpty()
                    val clean = rawDef.replace(Regex("""<[^>]+>"""), "").replace("&quot;", "\"").replace("&amp;", "&").trim()
                    if (clean.isNotBlank()) defs.add(clean)
                }
            }
            if (defs.size >= 4) break
        }
        if (defs.isEmpty()) return@runCatching null
        QuickLyricWordDefinition(
            headword = word,
            partOfSpeech = pos,
            languageBadge = langBadge,
            sourceName = "Wiktionary",
            definitions = defs.take(5)
        )
    }.getOrNull()

    private fun fetchTatoebaExamples(word: String): List<String> = runCatching {
        val body = httpGet("https://tatoeba.org/en/api_v0/search?from=und&query=${enc(word)}&limit=3") ?: return@runCatching emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until results.length().coerceAtMost(3)) {
                val txt = results.optJSONObject(i)?.optString("text")?.trim().orEmpty()
                if (txt.isNotBlank()) add(txt)
            }
        }
    }.getOrDefault(emptyList())

    private fun isCjk(ch: Char): Boolean =
        ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF'

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder().url(url).header("User-Agent", UA).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeLyricDictionaryDialog(
    activeLyricLine: String,
    trackLabel: String,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val flashcards by BounzeLyricDictionaryEngine.flashcards.collectAsState()
    val wordTokens = remember(activeLyricLine) { BounzeLyricDictionaryEngine.tokenizeLyricLine(activeLyricLine) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = LOOKUP | 1 = FLASHCARDS
    var query by remember(activeLyricLine) { mutableStateOf(wordTokens.firstOrNull().orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var definition by remember { mutableStateOf<QuickLyricWordDefinition?>(null) }

    LaunchedEffect(Unit) {
        BounzeLyricDictionaryEngine.loadFlashcards(context)
    }

    fun runLookup(word: String) {
        val clean = word.trim()
        if (clean.isBlank()) return
        query = clean
        loading = true
        scope.launch {
            definition = BounzeLyricDictionaryEngine.lookupWord(clean)
            loading = false
        }
    }

    LaunchedEffect(activeLyricLine) {
        wordTokens.firstOrNull()?.let { runLookup(it) }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = "LYRIC DICTIONARY & DECK",
                    subtitle = "JISHO | MOEDICT | FREE DICTIONARY | TATOEBA",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.WINK_GUIDE
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DEFINE WORDS", "FLASHCARDS (${flashcards.size})").forEachIndexed { idx, lbl ->
                            val sel = activeTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable { activeTab = idx }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = if (sel) Color(0xFF111111) else tokens.palette.ink)
                            }
                        }
                    }

                    if (activeTab == 0) {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (wordTokens.isNotEmpty()) {
                                Text(
                                    text = "TAP ANY WORD FROM ACTIVE LYRIC",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.inkMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    wordTokens.forEach { w ->
                                        val active = query.equals(w, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (active) Color(0xFFFFD84D) else tokens.palette.surface)
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                                .clickable { runLookup(w) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(w, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = if (active) Color(0xFF111111) else tokens.palette.ink)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = { Text("Search any lyric word...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                                        .clickable { runLookup(query) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Lookup", tint = Color(0xFF111111))
                                }
                            }

                            if (loading) {
                                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = tokens.palette.accent)
                                }
                            } else {
                                val def = definition
                                if (def != null) {
                                    val isSaved = flashcards.any { it.word.equals(def.headword, ignoreCase = true) }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = def.headword,
                                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                val sub = listOfNotNull(
                                                    def.reading.takeIf { it.isNotBlank() },
                                                    def.partOfSpeech.takeIf { it.isNotBlank() },
                                                    def.jlptLevel.takeIf { it.isNotBlank() }
                                                ).joinToString(" | ")
                                                if (sub.isNotBlank()) {
                                                    Text(sub, style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.accent)
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isSaved) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        BounzeLyricDictionaryEngine.saveFlashcard(context, def, trackLabel)
                                                        onShowToast("Saved '${def.headword}' to Flashcards")
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                                    contentDescription = "Save Flashcard",
                                                    tint = Color(0xFF111111),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    if (isSaved) "SAVED" else "SAVE CARD",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                        def.definitions.forEachIndexed { idx, meaning ->
                                            Text(
                                                text = "${idx + 1}. $meaning",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.palette.ink
                                            )
                                        }
                                        if (def.exampleSentences.isNotEmpty()) {
                                            Text("EXAMPLES", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                                            def.exampleSentences.forEach { ex ->
                                                Text(
                                                    text = ex,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.palette.ink,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(tokens.palette.surface2)
                                                        .padding(8.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Source: ${def.sourceName} (${def.languageBadge})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                } else if (query.isNotBlank()) {
                                    Text("No dictionary entry found for '$query'. Try another word.", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (flashcards.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                        .padding(18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(32.dp))
                                        Text("No saved lyric flashcards yet. Look up a word and tap SAVE CARD.", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                                    }
                                }
                            } else {
                                flashcards.forEach { card ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                            .clickable { BounzeLyricDictionaryEngine.advanceFlashcardMastery(context, card.id) }
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${card.word}${if (card.reading.isNotBlank()) " (${card.reading})" else ""}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${card.languageBadge} | BOX ${card.masteryBox}/5 | ${card.sourceTrack}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                    color = tokens.palette.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete Card",
                                                tint = tokens.palette.inkMuted,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable { BounzeLyricDictionaryEngine.removeFlashcard(context, card.id) }
                                            )
                                        }
                                        Text(card.definition, style = MaterialTheme.typography.bodySmall, color = tokens.palette.ink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
