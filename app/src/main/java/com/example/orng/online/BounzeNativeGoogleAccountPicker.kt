package com.example.orng.online

import android.app.Activity
import android.content.Intent
import android.util.Base64
import androidx.activity.result.IntentSenderRequest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class NativeGoogleAccountResult(
    val idToken: String,
    val email: String,
    val displayName: String?,
    val profilePictureUri: String?,
    val rawNonce: String
)

sealed class NativeYouTubeAuthOutcome {
    data class Granted(val accessToken: String, val grantedScopes: List<String>) : NativeYouTubeAuthOutcome()
    data class NeedsResolution(val intentSenderRequest: IntentSenderRequest) : NativeYouTubeAuthOutcome()
    data class Failed(val message: String) : NativeYouTubeAuthOutcome()
}

data class SupabaseIdTokenSession(
    val accessToken: String,
    val refreshToken: String,
    val userEmail: String?,
    val userId: String?
)

object BounzeNativeGoogleAccountPicker {

    const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"

    suspend fun pickSavedDeviceGoogleAccount(
        activity: Activity,
        webClientId: String,
        preferOneTapFirst: Boolean = true
    ): Result<NativeGoogleAccountResult> {
        if (webClientId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing Google Web Client ID"))
        }
        val manager = CredentialManager.create(activity)
        val rawNonce = generateRawNonce()
        val hashedNonce = sha256Hex(rawNonce)

        if (preferOneTapFirst) {
            val oneTapOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
                .build()
            val oneTapRequest = GetCredentialRequest.Builder()
                .addCredentialOption(oneTapOption)
                .build()

            val firstAttempt = runCatching {
                val response = manager.getCredential(activity, oneTapRequest)
                parseGoogleCredential(response.credential, rawNonce)
            }
            if (firstAttempt.isSuccess) return firstAttempt
            if (firstAttempt.exceptionOrNull() !is NoCredentialException) {
                val fallback = launchSignInWithGoogleSheet(activity, manager, webClientId, rawNonce, hashedNonce)
                if (fallback.isSuccess) return fallback
                return firstAttempt
            }
        }

        return launchSignInWithGoogleSheet(activity, manager, webClientId, rawNonce, hashedNonce)
    }

    private suspend fun launchSignInWithGoogleSheet(
        activity: Activity,
        manager: CredentialManager,
        webClientId: String,
        rawNonce: String,
        hashedNonce: String
    ): Result<NativeGoogleAccountResult> = runCatching {
        val siwgOption = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(hashedNonce)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(siwgOption)
            .build()
        val response = manager.getCredential(activity, request)
        parseGoogleCredential(response.credential, rawNonce)
    }

    private fun parseGoogleCredential(
        credential: Credential,
        rawNonce: String
    ): NativeGoogleAccountResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            return NativeGoogleAccountResult(
                idToken = googleCred.idToken,
                email = googleCred.id,
                displayName = googleCred.displayName,
                profilePictureUri = googleCred.profilePictureUri?.toString(),
                rawNonce = rawNonce
            )
        }
        throw IllegalStateException("Unexpected credential type returned by Credential Manager")
    }

    suspend fun clearSavedAccountSelection(activity: Activity) {
        runCatching {
            CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    suspend fun requestYouTubeReadOnlyToken(
        activity: Activity,
        scopes: List<String> = listOf(YOUTUBE_READONLY_SCOPE)
    ): NativeYouTubeAuthOutcome {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes.map { Scope(it) })
            .build()

        return try {
            val result = suspendCancellableCoroutine<AuthorizationResult> { cont ->
                Identity.getAuthorizationClient(activity)
                    .authorize(request)
                    .addOnSuccessListener { authResult ->
                        if (cont.isActive) cont.resume(authResult)
                    }
                    .addOnFailureListener { err ->
                        if (cont.isActive) cont.resumeWithException(err)
                    }
            }
            if (result.hasResolution()) {
                val pending = result.pendingIntent
                if (pending != null) {
                    NativeYouTubeAuthOutcome.NeedsResolution(
                        IntentSenderRequest.Builder(pending.intentSender).build()
                    )
                } else {
                    NativeYouTubeAuthOutcome.Failed("Missing Google consent intent")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    NativeYouTubeAuthOutcome.Granted(token, result.grantedScopes.orEmpty())
                } else {
                    NativeYouTubeAuthOutcome.Failed("Google returned an empty YouTube access token")
                }
            }
        } catch (e: Exception) {
            NativeYouTubeAuthOutcome.Failed(e.message ?: "Google authorization failed")
        }
    }

    fun parseYouTubeResolutionResult(activity: Activity, resultData: Intent?): NativeYouTubeAuthOutcome {
        if (resultData == null) {
            return NativeYouTubeAuthOutcome.Failed("Authorization canceled")
        }
        return try {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(resultData)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                NativeYouTubeAuthOutcome.Granted(token, authResult.grantedScopes.orEmpty())
            } else {
                NativeYouTubeAuthOutcome.Failed("YouTube permission was not granted")
            }
        } catch (e: Exception) {
            NativeYouTubeAuthOutcome.Failed(e.message ?: "Failed to parse authorization response")
        }
    }

    suspend fun exchangeGoogleIdTokenWithSupabase(
        supabaseUrl: String,
        supabaseAnonKey: String,
        idToken: String,
        rawNonce: String? = null
    ): Result<SupabaseIdTokenSession> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = "${supabaseUrl.trimEnd('/')}/auth/v1/token?grant_type=id_token"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 10000
                doOutput = true
                setRequestProperty("apikey", supabaseAnonKey)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val payload = JSONObject().apply {
                    put("provider", "google")
                    put("id_token", idToken)
                    if (!rawNonce.isNullOrBlank()) put("nonce", rawNonce)
                }
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Supabase token exchange failed (${conn.responseCode}): $body")
                }
                val json = JSONObject(body)
                val userObj = json.optJSONObject("user")
                SupabaseIdTokenSession(
                    accessToken = json.optString("access_token"),
                    refreshToken = json.optString("refresh_token"),
                    userEmail = userObj?.optString("email"),
                    userId = userObj?.optString("id")
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun generateRawNonce(): String {
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
