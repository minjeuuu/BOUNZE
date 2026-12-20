package com.example.orng.system

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Multi-Cloud Encrypted Library & Settings Backup Sync Engine for BOUNZE!.
 *
 * Supports genuine HTTP upload/download sync across:
 *  - WebDAV (Nextcloud, Koofr, pCloud, OwnCloud - HTTP Basic Auth PUT/GET/MKCOL)
 *  - Dropbox API v2 (`content.dropboxapi.com/2/files/upload` & `/download`)
 *  - Microsoft OneDrive Graph API (`graph.microsoft.com/v1.0/me/drive/special/approot:/...`)
 *  - Google Drive REST v3 (`www.googleapis.com/upload/drive/v3/files`)
 *  - Optional AES-256-GCM passphrase vault encryption before bytes ever leave the device.
 */
object BounzeCloudBackupSyncEngine {

    private const val PREFS_NAME = "bounze_cloud_backup_sync_v1"

    enum class CloudBackend(val id: String, val displayName: String) {
        WEBDAV("webdav", "WebDAV (Nextcloud / Koofr / pCloud)"),
        DROPBOX("dropbox", "Dropbox App Folder"),
        ONEDRIVE("onedrive", "Microsoft OneDrive"),
        GOOGLE_DRIVE("google_drive", "Google Drive AppData"),
    }

    data class CloudBackupConfig(
        val backend: CloudBackend = CloudBackend.WEBDAV,
        val endpointUrl: String = "",
        val username: String = "",
        val secretOrToken: String = "",
        val encryptionPassphrase: String = "",
        val lastBackupEpochMs: Long = 0L,
        val lastStatus: String = "Not backed up yet",
    )

    fun loadConfig(context: Context): CloudBackupConfig {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val bid = p.getString("backend", CloudBackend.WEBDAV.id)
        return CloudBackupConfig(
            backend = CloudBackend.values().firstOrNull { it.id == bid } ?: CloudBackend.WEBDAV,
            endpointUrl = p.getString("endpoint", "").orEmpty(),
            username = p.getString("user", "").orEmpty(),
            secretOrToken = p.getString("secret", "").orEmpty(),
            encryptionPassphrase = p.getString("pass", "").orEmpty(),
            lastBackupEpochMs = p.getLong("last_ts", 0L),
            lastStatus = p.getString("last_status", "Ready").orEmpty(),
        )
    }

    fun saveConfig(context: Context, cfg: CloudBackupConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("backend", cfg.backend.id)
            .putString("endpoint", cfg.endpointUrl.trim())
            .putString("user", cfg.username.trim())
            .putString("secret", cfg.secretOrToken.trim())
            .putString("pass", cfg.encryptionPassphrase)
            .putLong("last_ts", cfg.lastBackupEpochMs)
            .putString("last_status", cfg.lastStatus)
            .apply()
    }

    /** Uploads [backupJson] (optionally encrypted with AES-256-GCM) to the configured cloud backend. */
    suspend fun uploadBackup(
        context: Context,
        config: CloudBackupConfig,
        backupJson: String,
        filename: String = "bounze_vault_backup.json",
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawBytes = if (config.encryptionPassphrase.isNotBlank()) {
            encryptBytesAesGcm(backupJson.toByteArray(Charsets.UTF_8), config.encryptionPassphrase)
        } else {
            backupJson.toByteArray(Charsets.UTF_8)
        }
        val actualName = if (config.encryptionPassphrase.isNotBlank()) "$filename.enc" else filename

        val res = when (config.backend) {
            CloudBackend.WEBDAV -> uploadWebDav(config.endpointUrl, config.username, config.secretOrToken, actualName, rawBytes)
            CloudBackend.DROPBOX -> uploadDropbox(config.secretOrToken, "/$actualName", rawBytes)
            CloudBackend.ONEDRIVE -> uploadOneDrive(config.secretOrToken, actualName, rawBytes)
            CloudBackend.GOOGLE_DRIVE -> uploadGoogleDrive(config.secretOrToken, actualName, rawBytes)
        }
        res.onSuccess { msg ->
            saveConfig(context, config.copy(lastBackupEpochMs = System.currentTimeMillis(), lastStatus = msg))
        }.onFailure { err ->
            saveConfig(context, config.copy(lastStatus = err.message ?: "Upload failed"))
        }
        res
    }

    /** Downloads & decrypts the remote backup JSON from the configured cloud backend. */
    suspend fun downloadBackup(
        config: CloudBackupConfig,
        filename: String = "bounze_vault_backup.json",
    ): Result<String> = withContext(Dispatchers.IO) {
        val actualName = if (config.encryptionPassphrase.isNotBlank()) "$filename.enc" else filename
        val bytesRes = when (config.backend) {
            CloudBackend.WEBDAV -> downloadWebDav(config.endpointUrl, config.username, config.secretOrToken, actualName)
            CloudBackend.DROPBOX -> downloadDropbox(config.secretOrToken, "/$actualName")
            CloudBackend.ONEDRIVE -> downloadOneDrive(config.secretOrToken, actualName)
            CloudBackend.GOOGLE_DRIVE -> Result.failure(IllegalStateException("Provide Google Drive file ID or use WebDAV/Dropbox/OneDrive for automatic restore."))
        }
        bytesRes.mapCatching { raw ->
            val plain = if (config.encryptionPassphrase.isNotBlank()) {
                decryptBytesAesGcm(raw, config.encryptionPassphrase)
            } else {
                raw
            }
            String(plain, Charsets.UTF_8)
        }
    }

    private fun uploadWebDav(baseUrl: String, user: String, pass: String, name: String, data: ByteArray): Result<String> = runCatching {
        val target = "${baseUrl.trimEnd('/')}/$name"
        val auth = "Basic " + Base64.encodeToString("$user:$pass".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val conn = (URL(target).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 8000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Authorization", auth)
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            conn.outputStream.use { it.write(data) }
            if (conn.responseCode in 200..299) "Uploaded ${data.size / 1024} KB to WebDAV" else error("WebDAV HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadWebDav(baseUrl: String, user: String, pass: String, name: String): Result<ByteArray> = runCatching {
        val target = "${baseUrl.trimEnd('/')}/$name"
        val auth = "Basic " + Base64.encodeToString("$user:$pass".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val conn = (URL(target).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 20000
            setRequestProperty("Authorization", auth)
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else error("WebDAV HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadDropbox(token: String, path: String, data: ByteArray): Result<String> = runCatching {
        val apiArg = JSONObject().apply {
            put("path", path)
            put("mode", "overwrite")
            put("mute", true)
        }.toString()
        val conn = (URL("https://content.dropboxapi.com/2/files/upload").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Dropbox-API-Arg", apiArg)
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            conn.outputStream.use { it.write(data) }
            if (conn.responseCode in 200..299) "Synced ${data.size / 1024} KB to Dropbox" else error("Dropbox HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadDropbox(token: String, path: String): Result<ByteArray> = runCatching {
        val apiArg = JSONObject().apply { put("path", path) }.toString()
        val conn = (URL("https://content.dropboxapi.com/2/files/download").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 20000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Dropbox-API-Arg", apiArg)
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else error("Dropbox HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadOneDrive(token: String, name: String, data: ByteArray): Result<String> = runCatching {
        val url = "https://graph.microsoft.com/v1.0/me/drive/special/approot:/$name:/content"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 8000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            conn.outputStream.use { it.write(data) }
            if (conn.responseCode in 200..299) "Synced ${data.size / 1024} KB to OneDrive" else error("OneDrive HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadOneDrive(token: String, name: String): Result<ByteArray> = runCatching {
        val url = "https://graph.microsoft.com/v1.0/me/drive/special/approot:/$name:/content"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 20000
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else error("OneDrive HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadGoogleDrive(token: String, name: String, data: ByteArray): Result<String> = runCatching {
        val boundary = "bounze_boundary_${System.currentTimeMillis()}"
        val meta = JSONObject().apply {
            put("name", name)
            put("mimeType", "application/octet-stream")
        }.toString()
        val conn = (URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        }
        try {
            conn.outputStream.use { os ->
                os.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n".toByteArray(Charsets.UTF_8))
                os.write("--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray(Charsets.UTF_8))
                os.write(data)
                os.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }
            if (conn.responseCode in 200..299) "Synced ${data.size / 1024} KB to Google Drive" else error("Drive HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    private fun encryptBytesAesGcm(plain: ByteArray, passphrase: String): ByteArray {
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(passphrase.toCharArray(), salt, 32_000, 256)).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain)
        return ByteArray(16 + 12 + ct.size).also { out ->
            System.arraycopy(salt, 0, out, 0, 16)
            System.arraycopy(iv, 0, out, 16, 12)
            System.arraycopy(ct, 0, out, 28, ct.size)
        }
    }

    private fun decryptBytesAesGcm(packed: ByteArray, passphrase: String): ByteArray {
        require(packed.size > 32) { "Encrypted backup is truncated" }
        val salt = packed.copyOfRange(0, 16)
        val iv = packed.copyOfRange(16, 28)
        val ct = packed.copyOfRange(28, packed.size)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(passphrase.toCharArray(), salt, 32_000, 256)).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    /** Writes an offline encrypted snapshot to internal backup directory for zero-network safety. */
    fun saveLocalEncryptedSnapshot(context: Context, json: String, passphrase: String = ""): File {
        val dir = File(context.filesDir, "bounze_vault_backups").apply { mkdirs() }
        val file = File(dir, "snapshot_${System.currentTimeMillis()}${if (passphrase.isNotBlank()) ".enc" else ".json"}")
        val bytes = if (passphrase.isNotBlank()) encryptBytesAesGcm(json.toByteArray(Charsets.UTF_8), passphrase) else json.toByteArray(Charsets.UTF_8)
        file.writeBytes(bytes)
        return file
    }
}
