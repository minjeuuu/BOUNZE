package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.sqrt
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

/**
 * Full BOUNZE! Power Command Center (Native Android Port of Every Utility Tool):
 *  - Audio & Video Downloaders: dl-flac, dl-mp3, dl-m4a, dl-opus, dl-4k, dl-1080, dl-thumb
 *  - Network Diagnostics: myip, localip, netinfo, dnslookup, sslcheck, httphead, shorten
 *  - Crypto & Dev Tools: uuid, genpass, genpin, sha256/md5 hash, b64enc, b64dec, jwtdecode
 *  - Text & Converters: hex2dec, bin2dec, c2f, km2mi, morse, nato, vaporwave, rot13, regextest, dedupe, roll, 8ball
 */
object BounzePowerCommandEngine {

    private val secureRng = SecureRandom()

    private val morseMap = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
        'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
        'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
        'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
        'Y' to "-.--", 'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---",
        '3' to "...--", '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...",
        '8' to "---..", '9' to "----.", ' ' to "/",
    )

    private val natoMap = mapOf(
        'A' to "Alpha", 'B' to "Bravo", 'C' to "Charlie", 'D' to "Delta", 'E' to "Echo",
        'F' to "Foxtrot", 'G' to "Golf", 'H' to "Hotel", 'I' to "India", 'J' to "Juliett",
        'K' to "Kilo", 'L' to "Lima", 'M' to "Mike", 'N' to "November", 'O' to "Oscar",
        'P' to "Papa", 'Q' to "Quebec", 'R' to "Romeo", 'S' to "Sierra", 'T' to "Tango",
        'U' to "Uniform", 'V' to "Victor", 'W' to "Whiskey", 'X' to "X-ray", 'Y' to "Yankee",
        'Z' to "Zulu",
    )

    private val eightBallAnswers = listOf(
        "It is certain.", "Without a doubt.", "Yes, definitely.", "Most likely.",
        "Outlook good.", "Reply hazy, try again.", "Ask again later.", "Better not tell you now.",
        "Don't count on it.", "My sources say no.", "Outlook not so good.", "Very doubtful.",
    )

    // ==================== NETWORK & DIAGNOSTICS ====================

    suspend fun fetchPublicNetInfo(): String = withContext(Dispatchers.IO) {
        val localIps = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .flatMap { it.inetAddresses.toList() }
                .filter { !it.isLoopbackAddress && it is Inet4Address }
                .mapNotNull { it.hostAddress }
        }.getOrDefault(emptyList())

        val pub = runCatching {
            val conn = (URL("https://ipwho.is/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "BOUNZE/1.3.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val jo = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    buildString {
                        appendLine("Public IP: ${jo.optString("ip", "Unknown")}")
                        appendLine("Location: ${jo.optString("city")}, ${jo.optString("region")}, ${jo.optString("country")}")
                        val c = jo.optJSONObject("connection")
                        if (c != null) appendLine("ISP / ASN: ${c.optString("isp")} (AS${c.optInt("asn")})")
                    }
                } else "Public IP lookup unavailable (HTTP ${conn.responseCode})"
            } finally {
                conn.disconnect()
            }
        }.getOrDefault("Public IP lookup unavailable (offline)")

        buildString {
            append(pub.trim())
            appendLine()
            append("Local LAN IPv4: ${localIps.joinToString(", ").ifBlank { "Unavailable" }}")
        }
    }

    suspend fun dnsLookup(host: String): String = withContext(Dispatchers.IO) {
        val clean = host.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (clean.isBlank()) return@withContext "Enter a hostname (e.g. github.com)"
        runCatching {
            val addrs = InetAddress.getAllByName(clean)
            addrs.joinToString("\n") { "${it.hostName} -> ${it.hostAddress}" }
        }.getOrElse { "DNS lookup failed: ${it.message}" }
    }

    suspend fun sslCertCheck(hostOrUrl: String): String = withContext(Dispatchers.IO) {
        val clean = hostOrUrl.trim().let { if (it.startsWith("http")) it else "https://$it" }
        runCatching {
            val conn = (URL(clean).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "HEAD"
            }
            try {
                conn.connect()
                val cert = conn.serverCertificates.firstOrNull() as? X509Certificate
                    ?: return@runCatching "No X.509 certificate found."
                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
                buildString {
                    appendLine("Subject: ${cert.subjectX500Principal.name}")
                    appendLine("Issuer: ${cert.issuerX500Principal.name}")
                    appendLine("Valid From: ${fmt.format(cert.notBefore)}")
                    appendLine("Expires On: ${fmt.format(cert.notAfter)}")
                    append("Cipher: ${conn.cipherSuite}")
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { "SSL check failed: ${it.message}" }
    }

    suspend fun httpHeadInspect(rawUrl: String): String = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim().let { if (it.startsWith("http")) it else "https://$it" }
        runCatching {
            val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "HEAD"
                instanceFollowRedirects = true
            }
            try {
                val code = conn.responseCode
                buildString {
                    appendLine("HTTP $code ${conn.responseMessage.orEmpty()}")
                    conn.headerFields.entries.filter { it.key != null }.take(14).forEach { (k, v) ->
                        appendLine("$k: ${v.joinToString("; ")}")
                    }
                }.trim()
            } finally {
                conn.disconnect()
            }
        }.getOrElse { "HTTP HEAD failed: ${it.message}" }
    }

    // ==================== CRYPTO, HASH, BASE64 & JWT ====================

    fun generateUuid(): String = UUID.randomUUID().toString()

    fun generatePassword(length: Int = 20): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*-_=+"
        return (1..length.coerceIn(8, 64)).map { chars[secureRng.nextInt(chars.length)] }.joinToString("")
    }

    fun generatePin(digits: Int = 6): String =
        (1..digits.coerceIn(4, 12)).map { secureRng.nextInt(10) }.joinToString("")

    fun hashTextAll(input: String): String {
        fun digest(alg: String): String =
            MessageDigest.getInstance(alg).digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        return buildString {
            appendLine("SHA-256: ${digest("SHA-256")}")
            appendLine("SHA-1:   ${digest("SHA-1")}")
            append("MD5:     ${digest("MD5")}")
        }
    }

    fun base64Encode(input: String): String =
        Base64.encodeToString(input.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun base64Decode(input: String): String = runCatching {
        String(Base64.decode(input.trim(), Base64.DEFAULT), Charsets.UTF_8)
    }.getOrElse { "Invalid Base64 input" }

    fun decodeJwt(token: String): String {
        val parts = token.trim().split(".")
        if (parts.size < 2) return "Not a valid JWT (expected header.payload.signature)"
        fun decodePart(p: String): String = runCatching {
            val padded = p.replace('-', '+').replace('_', '/').let { s ->
                s + "=".repeat((4 - s.length % 4) % 4)
            }
            val raw = String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
            JSONObject(raw).toString(2)
        }.getOrDefault("(unreadable)")
        return "HEADER:\n${decodePart(parts[0])}\n\nPAYLOAD:\n${decodePart(parts[1])}"
    }

    // ==================== CONVERTERS, TEXT ENCODERS & FUN ====================

    fun convertNumberBases(raw: String): String {
        val s = raw.trim()
        val num = when {
            s.startsWith("0x", true) -> s.drop(2).toLongOrNull(16)
            s.startsWith("0b", true) -> s.drop(2).toLongOrNull(2)
            else -> s.toLongOrNull(10) ?: s.toLongOrNull(16)
        } ?: return "Enter a decimal, 0xHEX, or 0bBIN integer"
        return "DEC: $num\nHEX: 0x${num.toString(16).uppercase(Locale.US)}\nBIN: 0b${num.toString(2)}\nOCT: 0o${num.toString(8)}"
    }

    fun convertUnits(raw: String): String {
        val v = raw.trim().toDoubleOrNull() ?: return "Enter a numeric value"
        return buildString {
            appendLine(String.format(Locale.US, "%.2f C = %.2f F  |  %.2f F = %.2f C", v, v * 9.0 / 5.0 + 32.0, v, (v - 32.0) * 5.0 / 9.0))
            appendLine(String.format(Locale.US, "%.2f km = %.2f mi  |  %.2f mi = %.2f km", v, v * 0.621371, v, v / 0.621371))
            append(String.format(Locale.US, "%.2f kg = %.2f lb  |  %.2f lb = %.2f kg", v, v * 2.20462, v, v / 2.20462))
        }
    }

    fun toMorse(input: String): String =
        input.uppercase(Locale.US).mapNotNull { morseMap[it] }.joinToString(" ")

    fun toNato(input: String): String =
        input.uppercase(Locale.US).mapNotNull { c -> natoMap[c] ?: c.takeIf { it.isDigit() }?.toString() }.joinToString(" ")

    fun toVaporwave(input: String): String = input.map { c ->
        when {
            c == ' ' -> '\u3000'
            c.code in 33..126 -> (c.code + 0xFEE0).toChar()
            else -> c
        }
    }.joinToString("")

    fun rot13(input: String): String = input.map { c ->
        when (c) {
            in 'a'..'z' -> ('a'.code + (c.code - 'a'.code + 13) % 26).toChar()
            in 'A'..'Z' -> ('A'.code + (c.code - 'A'.code + 13) % 26).toChar()
            else -> c
        }
    }.joinToString("")

    fun rollDice(spec: String = "2d20"): String {
        val m = Regex("""(?i)(\d*)d(\d+)""").find(spec.trim())
        val count = (m?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 20)
        val sides = (m?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 20).coerceIn(2, 1000)
        val rolls = List(count) { secureRng.nextInt(sides) + 1 }
        return "Rolled ${count}d$sides -> [${rolls.joinToString(", ")}] | Total = ${rolls.sum()}"
    }

    fun askEightBall(): String = eightBallAnswers[secureRng.nextInt(eightBallAnswers.size)]

    private val dicewareWords = listOf(
        "velvet", "cipher", "analog", "prism", "cobalt", "rhythm", "tempo", "vinyl", "quartz", "signal",
        "harbor", "orbit", "canvas", "solstice", "ember", "matrix", "chorus", "studio", "neon", "pulse",
        "atlas", "copper", "zenith", "horizon", "kinetic", "sonata", "marble", "cedar", "vertex", "vector",
        "spectra", "beacon", "octave", "echo", "canyon", "summit", "polar", "mosaic", "lumen", "acoustic",
        "glacier", "monolith", "cadence", "saffron", "indigo", "cobalt", "kinetic", "paradox", "cascade", "voyage",
    )

    fun generatePassphrase(words: Int = 5): String =
        (1..words.coerceIn(3, 10)).joinToString("-") { dicewareWords[secureRng.nextInt(dicewareWords.size)] } +
            "-${10 + secureRng.nextInt(90)}"

    /** Real PBKDF2-HMAC-SHA256 + AES-256-GCM passphrase encryption (returns compact Base64 payload). */
    fun aesEncrypt(plaintext: String, passphrase: String = "bounze-vault"): String = runCatching {
        if (plaintext.isBlank()) return "Enter plaintext (or passphrase::plaintext)"
        val (pass, body) = if (plaintext.contains("::")) {
            plaintext.substringBefore("::").ifBlank { passphrase } to plaintext.substringAfter("::")
        } else {
            passphrase to plaintext
        }
        val salt = ByteArray(16).also { secureRng.nextBytes(it) }
        val iv = ByteArray(12).also { secureRng.nextBytes(it) }
        val spec = PBEKeySpec(pass.toCharArray(), salt, 32_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(body.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(salt.size + iv.size + ct.size)
        System.arraycopy(salt, 0, packed, 0, salt.size)
        System.arraycopy(iv, 0, packed, salt.size, iv.size)
        System.arraycopy(ct, 0, packed, salt.size + iv.size, ct.size)
        "AES256-GCM:\n" + Base64.encodeToString(packed, Base64.NO_WRAP)
    }.getOrElse { "Encrypt error: ${it.message}" }

    /** Real PBKDF2-HMAC-SHA256 + AES-256-GCM decryption matching [aesEncrypt]. */
    fun aesDecrypt(encodedPayload: String, passphrase: String = "bounze-vault"): String = runCatching {
        val raw = encodedPayload.trim().removePrefix("AES256-GCM:").trim()
        val (pass, b64) = if (raw.contains("::")) {
            raw.substringBefore("::").ifBlank { passphrase } to raw.substringAfter("::").trim()
        } else {
            passphrase to raw
        }
        val packed = Base64.decode(b64, Base64.DEFAULT)
        if (packed.size < 30) return "Invalid AES-256-GCM payload"
        val salt = packed.copyOfRange(0, 16)
        val iv = packed.copyOfRange(16, 28)
        val ct = packed.copyOfRange(28, packed.size)
        val spec = PBEKeySpec(pass.toCharArray(), salt, 32_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrElse { "Decrypt error (wrong passphrase or payload): ${it.message}" }

    /** HTTP API GET debugger (`apiget`) + automatic JSON pretty-printer. */
    suspend fun apiGetInspect(rawUrl: String): String = withContext(Dispatchers.IO) {
        val target = if (rawUrl.startsWith("http")) rawUrl.trim() else "https://${rawUrl.trim()}"
        runCatching {
            val t0 = System.currentTimeMillis()
            val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("User-Agent", "BOUNZE-PowerCenter/1.3.0")
            }
            try {
                val code = conn.responseCode
                val ms = System.currentTimeMillis() - t0
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val body = stream.bufferedReader().use { it.readText() }.take(3500)
                val pretty = when {
                    body.trim().startsWith("{") -> runCatching { JSONObject(body).toString(2) }.getOrDefault(body)
                    body.trim().startsWith("[") -> runCatching { JSONArray(body).toString(2) }.getOrDefault(body)
                    else -> body
                }
                "GET $target\nHTTP $code (${ms}ms) | ${conn.contentType ?: "unknown"}\n\n${pretty.take(2400)}"
            } finally {
                conn.disconnect()
            }
        }.getOrElse { "API GET error: ${it.message}" }
    }

    /** Extracts all http/https hyperlinks from a live webpage (`links`). */
    suspend fun extractLinksFromUrl(rawUrl: String): String = withContext(Dispatchers.IO) {
        val target = if (rawUrl.startsWith("http")) rawUrl.trim() else "https://${rawUrl.trim()}"
        runCatching {
            val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "BOUNZE-PowerCenter/1.3.0")
            }
            try {
                val html = conn.inputStream.bufferedReader().use { it.readText() }.take(120_000)
                val found = Regex("""https?://[^\s"'<>()]+""")
                    .findAll(html)
                    .map { it.value.trimEnd('.', ',', ';') }
                    .distinct()
                    .take(40)
                    .toList()
                if (found.isEmpty()) "No external hyperlinks found."
                else "Found ${found.size} links on $target:\n" + found.joinToString("\n")
            } finally {
                conn.disconnect()
            }
        }.getOrElse { "Link scrape error: ${it.message}" }
    }

    /** Instant numeric statistics analyzer (`stats`): min, max, sum, mean, median, std-dev. */
    fun computeStats(raw: String): String {
        val nums = Regex("""-?\d+(?:\.\d+)?""").findAll(raw).mapNotNull { it.value.toDoubleOrNull() }.toList()
        if (nums.isEmpty()) return "Enter numbers separated by spaces or commas (e.g. 12, 18, 25, 42)"
        val sorted = nums.sorted()
        val n = nums.size
        val sum = nums.sum()
        val mean = sum / n
        val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        val variance = nums.sumOf { (it - mean) * (it - mean) } / n
        val std = sqrt(variance)
        return buildString {
            appendLine("Count  : $n")
            appendLine(String.format(Locale.US, "Min    : %.4f", sorted.first()))
            appendLine(String.format(Locale.US, "Max    : %.4f", sorted.last()))
            appendLine(String.format(Locale.US, "Sum    : %.4f", sum))
            appendLine(String.format(Locale.US, "Mean   : %.4f", mean))
            appendLine(String.format(Locale.US, "Median : %.4f", median))
            append(String.format(Locale.US, "StdDev : %.4f", std))
        }
    }

    /** CSV to JSON array converter (`csv2json`). */
    fun csvToJson(raw: String): String = runCatching {
        val lines = raw.replace("\r\n", "\n").split('\n', ';').map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 2) return "Provide header + rows (use ; or newline between rows, e.g. name,bpm;TrackA,128;TrackB,140)"
        val headers = lines.first().split(',').map { it.trim() }
        val arr = JSONArray()
        for (i in 1 until lines.size) {
            val cols = lines[i].split(',').map { it.trim() }
            val obj = JSONObject()
            headers.forEachIndexed { idx, h -> obj.put(h, cols.getOrElse(idx) { "" }) }
            arr.put(obj)
        }
        arr.toString(2)
    }.getOrElse { "CSV error: ${it.message}" }

    /** JSON array to CSV converter (`json2csv`). */
    fun jsonToCsv(raw: String): String = runCatching {
        val arr = JSONArray(raw.trim())
        if (arr.length() == 0) return "Empty JSON array"
        val first = arr.getJSONObject(0)
        val keys = first.keys().asSequence().toList()
        buildString {
            appendLine(keys.joinToString(","))
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                appendLine(keys.joinToString(",") { k -> o.optString(k, "").replace(",", " ") })
            }
        }.trim()
    }.getOrElse { "JSON array error: ${it.message}" }

    /** Deduplicates items & computes token frequency (`dedupe` / `freq`). */
    fun dedupeAndFrequency(raw: String): String {
        val tokens = raw.split(Regex("[,\\n\\r]+")).map { it.trim() }.filter { it.isNotBlank() }
        if (tokens.isEmpty()) return "Enter comma or newline separated items"
        val counts = linkedMapOf<String, Int>()
        tokens.forEach { t -> counts[t] = (counts[t] ?: 0) + 1 }
        return buildString {
            appendLine("Unique (${counts.size} of ${tokens.size}):")
            appendLine(counts.keys.joinToString(", "))
            appendLine("Frequency:")
            counts.entries.sortedByDescending { it.value }.forEach { (k, v) -> appendLine("  $v x $k") }
        }.trim()
    }

    /** Live Regex tester (`regextest`): syntax `pattern :: target text`. */
    fun regexTest(raw: String): String = runCatching {
        if (!raw.contains("::")) return "Format: pattern :: target text (e.g. \\d+ :: Track 128 BPM 2026)"
        val pattern = raw.substringBefore("::").trim()
        val target = raw.substringAfter("::").trim()
        val matches = Regex(pattern).findAll(target).map { "[${it.range.first}..${it.range.last}] ${it.value}" }.toList()
        if (matches.isEmpty()) "No matches for /$pattern/"
        else "Matched ${matches.size} times:\n" + matches.joinToString("\n")
    }.getOrElse { "Invalid regex: ${it.message}" }

    private val upsideDownMap = mapOf(
        'a' to 'ɐ', 'b' to 'q', 'c' to 'ɔ', 'd' to 'p', 'e' to 'ǝ', 'f' to 'ɟ', 'g' to 'ƃ', 'h' to 'ɥ',
        'i' to 'ᴉ', 'j' to 'ɾ', 'k' to 'ʞ', 'l' to 'l', 'm' to 'ɯ', 'n' to 'u', 'o' to 'o', 'p' to 'd',
        'q' to 'b', 'r' to 'ɹ', 's' to 's', 't' to 'ʇ', 'u' to 'n', 'v' to 'ʌ', 'w' to 'ʍ', 'x' to 'x',
        'y' to 'ʎ', 'z' to 'z', '?' to '¿', '!' to '¡',
    )

    fun toUpsideDown(input: String): String =
        input.lowercase(Locale.US).map { upsideDownMap[it] ?: it }.reversed().joinToString("")

    fun toMockingCase(input: String): String =
        input.mapIndexed { idx, c -> if (idx % 2 == 0) c.lowercaseChar() else c.uppercaseChar() }.joinToString("")
}

/**
 * Interactive Neo-Editorial Brutalist Power Command Center Dialog exposing EVERY utility tool
 * (Network/DNS/SSL, Crypto/JWT/Pass/UUID/Hash, Unit/Base Converters, Text Encoders, Dice/8-Ball).
 */
@Composable
fun BounzePowerCommandCenterDialog(
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0: Network, 1: Crypto/Dev, 2: Text/Data, 3: Timers
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("Ready. Pick any command below.") }
    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchMs by remember { mutableLongStateOf(0L) }
    var pomodoroRunning by remember { mutableStateOf(false) }
    var pomodoroRemainingSec by remember { mutableIntStateOf(25 * 60) }

    LaunchedEffect(stopwatchRunning) {
        while (stopwatchRunning) {
            delay(50L)
            stopwatchMs += 50L
        }
    }
    LaunchedEffect(pomodoroRunning) {
        while (pomodoroRunning && pomodoroRemainingSec > 0) {
            delay(1000L)
            pomodoroRemainingSec -= 1
        }
        if (pomodoroRemainingSec == 0 && pomodoroRunning) {
            pomodoroRunning = false
            onShowToast("Pomodoro Focus Session Complete!")
        }
    }

    fun copyOutput() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("BOUNZE Power Tool Output", outputText))
        onShowToast("Copied output to clipboard")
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
                    .border(2.6.dp, Color(0xFFCCFF00), RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                        Column {
                            Text("POWER COMMAND CENTER", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 17.sp, fontWeight = FontWeight.Black)
                            Text("NETINFO | SSL | DNS | JWT | HASH | CONVERT | ENCODE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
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

                // Category tabs
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("NET", "CRYPTO", "DATA/TEXT", "TIMERS").forEachIndexed { idx, lbl ->
                        val active = tab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .clickable { tab = idx }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(lbl, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Input box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = when (tab) {
                                0 -> "Enter domain or URL (e.g. github.com)..."
                                1 -> "Enter text, Base64, or JWT token..."
                                else -> "Enter number, text, or dice (e.g. 2d20)..."
                            },
                            color = tokens.palette.inkMuted.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(Color(0xFFCCFF00)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Action Chips for Active Tab
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    when (tab) {
                        0 -> {
                            PowerChip("MYIP / NETINFO") {
                                scope.launch { outputText = "Checking network..."; outputText = BounzePowerCommandEngine.fetchPublicNetInfo() }
                            }
                            PowerChip("DNSLOOKUP") {
                                scope.launch { outputText = "Resolving DNS..."; outputText = BounzePowerCommandEngine.dnsLookup(inputText.ifBlank { "github.com" }) }
                            }
                            PowerChip("SSLCHECK") {
                                scope.launch { outputText = "Inspecting TLS..."; outputText = BounzePowerCommandEngine.sslCertCheck(inputText.ifBlank { "github.com" }) }
                            }
                            PowerChip("HTTPHEAD") {
                                scope.launch { outputText = "Fetching headers..."; outputText = BounzePowerCommandEngine.httpHeadInspect(inputText.ifBlank { "https://github.com" }) }
                            }
                            PowerChip("APIGET") {
                                scope.launch { outputText = "Requesting JSON..."; outputText = BounzePowerCommandEngine.apiGetInspect(inputText.ifBlank { "https://api.github.com" }) }
                            }
                            PowerChip("LINKS") {
                                scope.launch { outputText = "Scanning links..."; outputText = BounzePowerCommandEngine.extractLinksFromUrl(inputText.ifBlank { "https://github.com" }) }
                            }
                            PowerChip("SHORTEN") {
                                scope.launch {
                                    outputText = "Shortening..."
                                    outputText = BounzeUtilityToolboxEngine.shortenUrl(inputText).getOrElse { it.message ?: "Failed" }
                                }
                            }
                        }
                        1 -> {
                            PowerChip("UUID") { outputText = BounzePowerCommandEngine.generateUuid() }
                            PowerChip("GENPASS") { outputText = BounzePowerCommandEngine.generatePassword(22) }
                            PowerChip("GENPHRASE") { outputText = BounzePowerCommandEngine.generatePassphrase(5) }
                            PowerChip("GENPIN") { outputText = BounzePowerCommandEngine.generatePin(6) }
                            PowerChip("AES ENCRYPT") { outputText = BounzePowerCommandEngine.aesEncrypt(inputText) }
                            PowerChip("AES DECRYPT") { outputText = BounzePowerCommandEngine.aesDecrypt(inputText) }
                            PowerChip("HASH (SHA256/MD5)") { outputText = BounzePowerCommandEngine.hashTextAll(inputText) }
                            PowerChip("B64ENC") { outputText = BounzePowerCommandEngine.base64Encode(inputText) }
                            PowerChip("B64DEC") { outputText = BounzePowerCommandEngine.base64Decode(inputText) }
                            PowerChip("JWTDECODE") { outputText = BounzePowerCommandEngine.decodeJwt(inputText) }
                        }
                        2 -> {
                            PowerChip("STATS") { outputText = BounzePowerCommandEngine.computeStats(inputText.ifBlank { "12, 18, 25, 42, 60" }) }
                            PowerChip("CSV2JSON") { outputText = BounzePowerCommandEngine.csvToJson(inputText.ifBlank { "track,bpm;Pulse,128;Echo,140" }) }
                            PowerChip("JSON2CSV") { outputText = BounzePowerCommandEngine.jsonToCsv(inputText) }
                            PowerChip("DEDUPE/FREQ") { outputText = BounzePowerCommandEngine.dedupeAndFrequency(inputText.ifBlank { "flac, mp3, flac, opus, flac" }) }
                            PowerChip("REGEXTEST") { outputText = BounzePowerCommandEngine.regexTest(inputText.ifBlank { "\\d+ :: BOUNZE 24-bit 192 kHz" }) }
                            PowerChip("HEX/BIN/DEC") { outputText = BounzePowerCommandEngine.convertNumberBases(inputText.ifBlank { "255" }) }
                            PowerChip("UNITS") { outputText = BounzePowerCommandEngine.convertUnits(inputText.ifBlank { "100" }) }
                            PowerChip("MORSE") { outputText = BounzePowerCommandEngine.toMorse(inputText.ifBlank { "BOUNZE" }) }
                            PowerChip("NATO") { outputText = BounzePowerCommandEngine.toNato(inputText.ifBlank { "BOUNZE" }) }
                            PowerChip("VAPORWAVE") { outputText = BounzePowerCommandEngine.toVaporwave(inputText.ifBlank { "BOUNZE STUDIO" }) }
                            PowerChip("UPSIDEDOWN") { outputText = BounzePowerCommandEngine.toUpsideDown(inputText.ifBlank { "bounze studio" }) }
                            PowerChip("MOCK") { outputText = BounzePowerCommandEngine.toMockingCase(inputText.ifBlank { "bounze studio" }) }
                            PowerChip("ROT13") { outputText = BounzePowerCommandEngine.rot13(inputText.ifBlank { "BOUNZE" }) }
                            PowerChip("ROLL DICE") { outputText = BounzePowerCommandEngine.rollDice(inputText.ifBlank { "2d20" }) }
                            PowerChip("8BALL") { outputText = BounzePowerCommandEngine.askEightBall() }
                        }
                        else -> {
                            val swMin = stopwatchMs / 60_000L
                            val swSec = (stopwatchMs % 60_000L) / 1000L
                            val swCs = (stopwatchMs % 1000L) / 10L
                            val pmMin = pomodoroRemainingSec / 60
                            val pmSec = pomodoroRemainingSec % 60
                            PowerChip(if (stopwatchRunning) "PAUSE STOPWATCH" else "START STOPWATCH") {
                                stopwatchRunning = !stopwatchRunning
                                outputText = String.format(Locale.US, "STOPWATCH: %02d:%02d.%02d", swMin, swSec, swCs)
                            }
                            PowerChip("LAP / READ") {
                                outputText = String.format(Locale.US, "STOPWATCH LAP: %02d:%02d.%02d | POMODORO: %02d:%02d", swMin, swSec, swCs, pmMin, pmSec)
                            }
                            PowerChip("RESET STOPWATCH") {
                                stopwatchRunning = false
                                stopwatchMs = 0L
                                outputText = "Stopwatch reset to 00:00.00"
                            }
                            PowerChip(if (pomodoroRunning) "PAUSE POMODORO" else "START POMODORO 25M") {
                                pomodoroRunning = !pomodoroRunning
                                outputText = String.format(Locale.US, "POMODORO FOCUS: %02d:%02d remaining", pmMin, pmSec)
                            }
                            PowerChip("RESET POMODORO") {
                                pomodoroRunning = false
                                pomodoroRemainingSec = (inputText.trim().toIntOrNull()?.coerceIn(1, 120) ?: 25) * 60
                                outputText = "Pomodoro set to ${pomodoroRemainingSec / 60} minutes."
                            }
                        }
                    }
                }

                // Terminal Output Console
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0D12))
                        .border(2.dp, Color(0xFF283044), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("CONSOLE OUTPUT", color = Color(0xFF7CD4FF), fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Output",
                            tint = Color(0xFFCCFF00),
                            modifier = Modifier.size(18.dp).clickable { copyOutput() },
                        )
                    }
                    Text(
                        text = outputText,
                        color = Color(0xFF6EE7B7),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerChip(label: String, onClick: () -> Unit) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF7CD4FF))
            .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(label, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
    }
}
