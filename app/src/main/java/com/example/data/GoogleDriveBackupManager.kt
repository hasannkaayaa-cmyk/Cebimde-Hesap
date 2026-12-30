package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface DriveAuthState {
    data class Authorized(val accessToken: String) : DriveAuthState
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthState
    data class Error(val message: String) : DriveAuthState
}

enum class PendingDriveOperation {
    BACKUP,
    RESTORE
}

object GoogleDriveBackupManager {
    private const val BACKUP_FILE_NAME = "cebimde_hesap_yedek.json"
    private val DRIVE_SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/drive.appdata"),
        Scope("https://www.googleapis.com/auth/drive.file")
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun authorizeDrive(activity: Activity): DriveAuthState = withContext(Dispatchers.IO) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(DRIVE_SCOPES)
                .build()
            val result = Identity.getAuthorizationClient(activity).authorize(request).await()
            if (result.hasResolution()) {
                val pi = result.pendingIntent
                if (pi != null) {
                    DriveAuthState.NeedsConsent(pi)
                } else {
                    DriveAuthState.Error("Google Drive izin penceresi açılamadı.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthState.Authorized(token)
                } else {
                    DriveAuthState.Error("Google Drive erişim anahtarı alınamadı.")
                }
            }
        } catch (e: Exception) {
            DriveAuthState.Error(e.localizedMessage ?: "Google Drive yetkilendirmesi başarısız.")
        }
    }

    fun extractTokenFromResult(context: Context, data: Intent?): Result<String> {
        return try {
            if (data == null) return Result.failure(IllegalStateException("Google Drive izni iptal edildi."))
            val authResult = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                Result.failure(IllegalStateException("Google Drive erişim anahtarı alınamadı."))
            } else {
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadBackupJson(accessToken: String, jsonPayload: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existingId = findExistingBackupFileId(accessToken)
            val metadataJson = JSONObject().apply {
                put("name", BACKUP_FILE_NAME)
                put("mimeType", "application/json")
                if (existingId == null) {
                    put("parents", org.json.JSONArray(listOf("appDataFolder")))
                }
            }.toString()

            val multipartBody = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .addPart(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val url = if (existingId != null) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=multipart"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")

            val req = if (existingId != null) {
                reqBuilder.patch(multipartBody).build()
            } else {
                reqBuilder.post(multipartBody).build()
            }

            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Drive yükleme hatası (${resp.code}): $bodyStr")
                    )
                }
                val fileId = runCatching { JSONObject(bodyStr).optString("id") }.getOrDefault("")
                Result.success(fileId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadLatestBackupJson(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileId = findExistingBackupFileId(accessToken)
                ?: return@withContext Result.failure(IllegalStateException("Google Drive'da kayıtlı yedek bulunamadı."))

            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Drive yedek okuma hatası (${resp.code})")
                    )
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findExistingBackupFileId(accessToken: String): String? {
        val queryUrl = "https://www.googleapis.com/drive/v3/files" +
            "?spaces=appDataFolder" +
            "&q=name%3D%27$BACKUP_FILE_NAME%27+and+trashed%3Dfalse" +
            "&orderBy=modifiedTime+desc" +
            "&fields=files(id,name,modifiedTime)"
        val req = Request.Builder()
            .url(queryUrl)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
    }
}
