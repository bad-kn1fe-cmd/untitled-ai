package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.datastore.UserSettings
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object AccountRepository {

    private const val AVATAR_FILE_NAME = "account_avatar.jpg"
    private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val DRIVE_SYNC_FILE_NAME = "untitled_sync.json"

    private val httpClient by lazy { OkHttpClient() }

    sealed class DriveAuthOutcome {
        data class Token(val accessToken: String) : DriveAuthOutcome()
        data class NeedsConsent(val result: AuthorizationResult) : DriveAuthOutcome()
    }

    fun isFirebaseAvailable(context: Context): Boolean {
        return try {
            if (FirebaseApp.getApps(context).isNotEmpty()) true
            else FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun getAuth(context: Context): FirebaseAuth? {
        if (!isFirebaseAvailable(context)) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveLocalAvatar(
        context: Context,
        sourceUri: Uri,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, AVATAR_FILE_NAME)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Не удалось открыть выбранное изображение"))

            val path = destFile.absolutePath
            onUpdateSettings(currentSettings.copy(accountAvatarPath = path))
            Result.success(path)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeLocalAvatar(
        context: Context,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(context.filesDir, AVATAR_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
            onUpdateSettings(currentSettings.copy(accountAvatarPath = ""))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogleIdToken(
        context: Context,
        idToken: String,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<UserSettings> = withContext(Dispatchers.IO) {
        val auth = getAuth(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase не настроен (нет google-services.json)"))
        try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user
                ?: return@withContext Result.failure(IllegalStateException("Не удалось получить данные пользователя Google"))

            val updated = currentSettings.copy(
                accountUid = user.uid,
                accountEmail = user.email.orEmpty(),
                accountDisplayName = user.displayName ?: currentSettings.accountDisplayName.ifBlank {
                    user.email?.substringBefore("@").orEmpty()
                }
            )
            onUpdateSettings(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestDriveAppDataAuth(activity: Activity): Result<DriveAuthOutcome> = withContext(Dispatchers.IO) {
        try {
            val authRequest = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(activity).authorize(authRequest).await()
            if (result.hasResolution()) {
                Result.success(DriveAuthOutcome.NeedsConsent(result))
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    Result.failure(IllegalStateException("Не удалось получить токен Google Drive"))
                } else {
                    Result.success(DriveAuthOutcome.Token(token))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun extractDriveTokenFromIntent(activity: Activity, data: Intent?): Result<String> {
        return try {
            val result = Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                Result.failure(IllegalStateException("Доступ к Google Drive отменён"))
            } else {
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncWithDriveAppData(
        accessToken: String,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<UserSettings> = withContext(Dispatchers.IO) {
        try {
            val existingFileId = findAppDataFileId(accessToken, DRIVE_SYNC_FILE_NAME)
            val now = System.currentTimeMillis()
            var mergedName = currentSettings.accountDisplayName

            if (existingFileId != null) {
                val remoteJsonStr = downloadFileContent(accessToken, existingFileId)
                if (!remoteJsonStr.isNullOrBlank()) {
                    val remoteJson = JSONObject(remoteJsonStr)
                    val remoteUpdatedAt = remoteJson.optLong("updatedAt", 0L)
                    val remoteName = remoteJson.optString("displayName", "")
                    if (mergedName.isBlank() || (remoteUpdatedAt > currentSettings.accountLastSyncAt && remoteName.isNotBlank())) {
                        mergedName = remoteName
                    }
                }
            }

            val payload = JSONObject().apply {
                put("uid", currentSettings.accountUid)
                put("email", currentSettings.accountEmail)
                put("displayName", mergedName)
                put("updatedAt", now)
            }.toString()

            if (existingFileId == null) {
                createAppDataFile(accessToken, DRIVE_SYNC_FILE_NAME, payload)
            } else {
                updateAppDataFile(accessToken, existingFileId, payload)
            }

            val updated = currentSettings.copy(
                accountDisplayName = mergedName,
                accountLastSyncAt = now
            )
            onUpdateSettings(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findAppDataFileId(accessToken: String, fileName: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files" +
            "?spaces=appDataFolder" +
            "&q=name%3D%27$fileName%27%20and%20trashed%3Dfalse" +
            "&fields=files(id,name,modifiedTime)"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Google Drive API (${response.code}): $body")
            }
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).getString("id")
        }
    }

    private fun downloadFileContent(accessToken: String, fileId: String): String? {
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    private fun createAppDataFile(accessToken: String, fileName: String, jsonContent: String) {
        val metadata = JSONObject().apply {
            put("name", fileName)
            put("parents", org.json.JSONArray().put("appDataFolder"))
        }.toString()

        val multipartBody = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(
                metadata.toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .addPart(
                jsonContent.toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string().orEmpty()
                throw IllegalStateException("Ошибка создания файла в Google Drive (${response.code}): $err")
            }
        }
    }

    private fun updateAppDataFile(accessToken: String, fileId: String, jsonContent: String) {
        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media")
            .addHeader("Authorization", "Bearer $accessToken")
            .patch(jsonContent.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string().orEmpty()
                throw IllegalStateException("Ошибка обновления файла в Google Drive (${response.code}): $err")
            }
        }
    }

    private fun deleteAppDataFile(accessToken: String, fileId: String) {
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .addHeader("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        httpClient.newCall(request).execute().close()
    }

    suspend fun updateDisplayName(
        context: Context,
        newName: String,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<UserSettings> = withContext(Dispatchers.IO) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Имя не может быть пустым"))
        }
        try {
            val user = getAuth(context)?.currentUser
            if (user != null) {
                val req = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                user.updateProfile(req).await()
            }
            val updated = currentSettings.copy(accountDisplayName = cleanName)
            onUpdateSettings(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut(
        context: Context,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<UserSettings> = withContext(Dispatchers.IO) {
        try {
            getAuth(context)?.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
                GoogleSignIn.getClient(context, gso).signOut().await()
            }
            val updated = currentSettings.copy(
                accountUid = "",
                accountEmail = "",
                accountLastSyncAt = 0L
            )
            onUpdateSettings(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(
        activity: Activity,
        onUpdateSettings: (UserSettings) -> Unit,
        currentSettings: UserSettings
    ): Result<UserSettings> = withContext(Dispatchers.IO) {
        try {
            // Если есть доступ к Google Drive appDataFolder — удалим скрытый файл
            val tokenResult = requestDriveAppDataAuth(activity).getOrNull()
            if (tokenResult is DriveAuthOutcome.Token) {
                runCatching {
                    val fileId = findAppDataFileId(tokenResult.accessToken, DRIVE_SYNC_FILE_NAME)
                    if (fileId != null) {
                        deleteAppDataFile(tokenResult.accessToken, fileId)
                    }
                }
            }

            getAuth(activity)?.currentUser?.delete()?.await()

            val avatarFile = File(activity.filesDir, AVATAR_FILE_NAME)
            if (avatarFile.exists()) {
                avatarFile.delete()
            }
            val updated = currentSettings.copy(
                accountUid = "",
                accountEmail = "",
                accountDisplayName = "",
                accountAvatarPath = "",
                accountLastSyncAt = 0L
            )
            onUpdateSettings(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
