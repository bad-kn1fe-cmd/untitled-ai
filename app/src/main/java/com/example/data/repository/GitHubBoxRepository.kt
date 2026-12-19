package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.data.local.entity.CharacterEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GitHubDeviceCodeResponse(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresIn: Int,
    val interval: Int
)

data class GitHubAccountStatus(
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val hasRepoReadAccess: Boolean,
    val hasRepoWriteAccess: Boolean,
    val defaultBranch: String,
    val statusMessage: String
)

data class GitHubPublishResult(
    val commitSha: String,
    val commitUrl: String,
    val totalCharactersCount: Int
)

data class BoxJsonValidationResult(
    val isValid: Boolean,
    val isRepaired: Boolean,
    val version: String,
    val declaredCount: String,
    val actualCount: Int,
    val warnings: List<String>,
    val errors: List<String>,
    val formattedJson: String
)

data class RemoteBoxCharacterSummary(
    val index: Int,
    val name: String,
    val author: String,
    val shortDescription: String
)

data class RemotePetBoxData(
    val ver: String,
    val petsCount: Int,
    val pets: Map<String, String>,
    val sha: String?,
    val rawJson: String?
)

class GitHubBoxRepository(private val context: Context) {

    companion object {
        const val TARGET_OWNER = "bad-kn1fe-cmd"
        const val TARGET_REPO = "box-of-untitledAI"
        const val TARGET_FILE_PATH = "box.json"
        const val PETS_DIR_PATH = "pets"
        const val PET_BOX_FILE_PATH = "pets/pet-box.json"
        const val REPO_HTML_URL = "https://github.com/$TARGET_OWNER/$TARGET_REPO"
        const val BOX_JSON_HTML_URL = "$REPO_HTML_URL/blob/main/$TARGET_FILE_PATH"
        const val CLASSIC_TOKEN_BROWSER_URL =
            "https://github.com/settings/tokens/new?description=UntitledAI%20Developer&scopes=repo"
        const val FINE_GRAINED_TOKEN_BROWSER_URL =
            "https://github.com/settings/personal-access-tokens/new"
        const val NEW_OAUTH_APP_URL = "https://github.com/settings/applications/new"

        fun repoHtmlUrl(owner: String, repo: String): String =
            "https://github.com/${owner.ifBlank { TARGET_OWNER }}/${repo.ifBlank { TARGET_REPO }}"

        fun boxJsonHtmlUrl(owner: String, repo: String, branch: String = "main"): String =
            "${repoHtmlUrl(owner, repo)}/blob/${branch.ifBlank { "main" }}/$TARGET_FILE_PATH"

        /**
         * Safely appends a character card JSONObject into existing box.json content without
         * overwriting previous characters and validates the resulting JSON output.
         */
        fun insertCharacterIntoBoxJson(
            existingBoxJson: String?,
            characterCardObj: JSONObject
        ): Result<Pair<String, Int>> {
            return modifyBoxCharactersList(existingBoxJson, createIfMissing = true) { list ->
                list.put(characterCardObj)
            }
        }

        fun replaceCharacterInBoxJson(
            existingBoxJson: String?,
            index: Int,
            characterCardObj: JSONObject
        ): Result<Pair<String, Int>> {
            return modifyBoxCharactersList(existingBoxJson, createIfMissing = false) { list ->
                if (index < 0 || index >= list.length()) {
                    throw IndexOutOfBoundsException("Индекс персонажа $index вне диапазона (0..${list.length() - 1})")
                }
                val rebuilt = JSONArray()
                for (i in 0 until list.length()) {
                    rebuilt.put(if (i == index) characterCardObj else list.get(i))
                }
                while (list.length() > 0) list.remove(list.length() - 1)
                for (i in 0 until rebuilt.length()) list.put(rebuilt.get(i))
            }
        }

        fun removeCharacterFromBoxJson(
            existingBoxJson: String?,
            index: Int
        ): Result<Pair<String, Int>> {
            return modifyBoxCharactersList(existingBoxJson, createIfMissing = false) { list ->
                if (index < 0 || index >= list.length()) {
                    throw IndexOutOfBoundsException("Индекс персонажа $index вне диапазона (0..${list.length() - 1})")
                }
                list.remove(index)
            }
        }

        private fun modifyBoxCharactersList(
            existingBoxJson: String?,
            createIfMissing: Boolean,
            mutator: (JSONArray) -> Unit
        ): Result<Pair<String, Int>> {
            return try {
                val root: JSONObject = if (existingBoxJson.isNullOrBlank()) {
                    if (!createIfMissing) {
                        throw IllegalStateException("box.json пуст или не найден")
                    }
                    JSONObject().apply {
                        put("info", JSONObject().apply {
                            put("ver", "1.0.0")
                            put("character_number", "0")
                        })
                        put("characters_list", JSONArray())
                    }
                } else {
                    BoxJsonParser.parseOrRepairRoot(existingBoxJson)
                        ?: throw IllegalStateException("Существующий box.json повреждён и не содержит распознаваемой структуры")
                }

                if (!root.has("characters_list")) {
                    throw IllegalStateException("В существующем box.json отсутствует characters_list")
                }

                val existingInfo = root.optJSONObject("info") ?: JSONObject()
                val ver = existingInfo.optString("ver", "1.0.0").ifBlank { "1.0.0" }

                val existingList = root.optJSONArray("characters_list") ?: JSONArray()
                val updatedList = JSONArray()
                for (i in 0 until existingList.length()) {
                    updatedList.put(existingList.get(i))
                }
                mutator(updatedList)

                val updatedInfo = JSONObject(existingInfo.toString())
                updatedInfo.put("ver", ver)
                updatedInfo.put("character_number", updatedList.length().toString())

                root.put("info", updatedInfo)
                root.put("characters_list", updatedList)

                val serialized = root.toString(2)
                val verified = JSONObject(serialized)
                val verifiedCount = verified.getJSONArray("characters_list").length()
                Result.success(serialized to verifiedCount)
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        "Ошибка формирования валидного box.json (старые данные не перезаписаны): ${e.message}",
                        e
                    )
                )
            }
        }

        fun validateBoxJson(rawJson: String): BoxJsonValidationResult {
            val warnings = mutableListOf<String>()
            val errors = mutableListOf<String>()
            var isRepaired = false

            val parsedDirect: JSONObject? = try {
                JSONObject(rawJson)
            } catch (e: Exception) {
                errors.add("Синтаксическая ошибка JSON: ${e.message}")
                null
            }

            val root: JSONObject? = parsedDirect ?: run {
                val repaired = BoxJsonParser.parseOrRepairRoot(rawJson)
                if (repaired != null) {
                    isRepaired = true
                    warnings.add("JSON был автоматически восстановлен через BoxJsonParser")
                }
                repaired
            }

            if (root == null) {
                return BoxJsonValidationResult(
                    isValid = false,
                    isRepaired = false,
                    version = "-",
                    declaredCount = "-",
                    actualCount = 0,
                    warnings = warnings,
                    errors = errors.ifEmpty { listOf("Не удалось распознать структуру box.json") },
                    formattedJson = rawJson
                )
            }

            val info = root.optJSONObject("info")
            if (info == null) {
                warnings.add("Отсутствует объект 'info'")
            }
            val ver = info?.optString("ver", "")?.ifBlank { "-" } ?: "-"
            val declaredCount = info?.optString("character_number", "")?.ifBlank { "-" } ?: "-"
            val list = root.optJSONArray("characters_list")
            if (list == null) {
                errors.add("Отсутствует массив 'characters_list'")
            }
            val actualCount = list?.length() ?: 0
            if (declaredCount != "-" && declaredCount.toIntOrNull() != actualCount) {
                warnings.add("character_number ($declaredCount) не совпадает с фактическим количеством ($actualCount)")
            }
            if (list != null) {
                for (i in 0 until list.length()) {
                    val card = list.optJSONObject(i)
                    if (card == null) {
                        errors.add("Элемент #$i не является JSONObject")
                        continue
                    }
                    val data = card.optJSONObject("data") ?: card
                    val name = data.optString("name", "").trim()
                    if (name.isBlank()) {
                        warnings.add("Карточка #$i не имеет поля 'name'")
                    }
                }
            }

            return BoxJsonValidationResult(
                isValid = errors.isEmpty(),
                isRepaired = isRepaired,
                version = ver,
                declaredCount = declaredCount,
                actualCount = actualCount,
                warnings = warnings,
                errors = errors,
                formattedJson = root.toString(2)
            )
        }

        fun upsertPetInPetBoxJson(
            existingPetBoxJson: String?,
            petId: String,
            imageUrl: String
        ): Result<Pair<String, Int>> {
            return try {
                val cleanId = petId.trim()
                if (cleanId.isBlank()) throw IllegalArgumentException("ID питомца не может быть пустым")
                val root = if (existingPetBoxJson.isNullOrBlank()) {
                    JSONObject().apply {
                        put("ver", "1.0.0")
                        put("pets_count", 0)
                        put("pets", JSONObject())
                    }
                } else {
                    JSONObject(existingPetBoxJson)
                }
                val petsObj = root.optJSONObject("pets") ?: JSONObject()
                petsObj.put(cleanId, imageUrl.trim())
                root.put("ver", root.optString("ver", "1.0.0").ifBlank { "1.0.0" })
                root.put("pets_count", petsObj.length())
                root.put("pets", petsObj)
                val serialized = root.toString(2)
                Result.success(serialized to petsObj.length())
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Ошибка обновления pet-box.json: ${e.message}", e))
            }
        }

        fun removePetFromPetBoxJson(
            existingPetBoxJson: String,
            petId: String
        ): Result<Pair<String, Int>> {
            return try {
                val root = JSONObject(existingPetBoxJson)
                val petsObj = root.optJSONObject("pets") ?: JSONObject()
                if (!petsObj.has(petId)) {
                    throw IllegalArgumentException("Питомец '$petId' не найден в pet-box.json")
                }
                petsObj.remove(petId)
                root.put("ver", root.optString("ver", "1.0.0").ifBlank { "1.0.0" })
                root.put("pets_count", petsObj.length())
                root.put("pets", petsObj)
                val serialized = root.toString(2)
                Result.success(serialized to petsObj.length())
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Ошибка удаления из pet-box.json: ${e.message}", e))
            }
        }
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun requestDeviceCode(clientId: String): Result<GitHubDeviceCodeResponse> = withContext(Dispatchers.IO) {
        val cleanClientId = clientId.trim()
        if (cleanClientId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Укажите GitHub OAuth Client ID"))
        }
        try {
            val body = FormBody.Builder()
                .add("client_id", cleanClientId)
                .add("scope", "repo")
                .build()
            val req = Request.Builder()
                .url("https://github.com/login/device/code")
                .post(body)
                .header("Accept", "application/json")
                .header("User-Agent", "UntitledAI-App/1.0")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("GitHub вернул HTTP ${resp.code}: ${extractGitHubError(text)}")
                    )
                }
                val json = JSONObject(text)
                if (json.has("error")) {
                    val desc = json.optString("error_description", json.optString("error"))
                    return@withContext Result.failure(IOException(desc))
                }
                val deviceCode = json.optString("device_code", "")
                val userCode = json.optString("user_code", "")
                val verificationUri = json.optString("verification_uri", "https://github.com/login/device")
                val expiresIn = json.optInt("expires_in", 900)
                val interval = json.optInt("interval", 5).coerceAtLeast(5)
                if (deviceCode.isBlank() || userCode.isBlank()) {
                    return@withContext Result.failure(IOException("Некорректный ответ GitHub Device Flow"))
                }
                Result.success(
                    GitHubDeviceCodeResponse(
                        deviceCode = deviceCode,
                        userCode = userCode,
                        verificationUri = verificationUri,
                        expiresIn = expiresIn,
                        interval = interval
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pollDeviceAccessToken(
        clientId: String,
        deviceCode: String,
        intervalSeconds: Int,
        expiresInSeconds: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanClientId = clientId.trim()
        var currentInterval = intervalSeconds.coerceAtLeast(5)
        val deadlineMs = System.currentTimeMillis() + expiresInSeconds.coerceAtLeast(60) * 1000L

        while (System.currentTimeMillis() < deadlineMs) {
            delay(currentInterval * 1000L)
            try {
                val body = FormBody.Builder()
                    .add("client_id", cleanClientId)
                    .add("device_code", deviceCode)
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .build()
                val req = Request.Builder()
                    .url("https://github.com/login/oauth/access_token")
                    .post(body)
                    .header("Accept", "application/json")
                    .header("User-Agent", "UntitledAI-App/1.0")
                    .build()

                val stepResult: Pair<String?, String?> = httpClient.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IOException("HTTP ${resp.code}: $text"))
                    }
                    val json = JSONObject(text)
                    val accessToken = json.optString("access_token", "")
                    if (accessToken.isNotBlank()) {
                        accessToken to null
                    } else {
                        val err = json.optString("error", "")
                        if (err == "slow_down") {
                            val serverInterval = json.optInt("interval", currentInterval + 5)
                            currentInterval = maxOf(currentInterval + 5, serverInterval)
                        }
                        null to err
                    }
                }
                if (stepResult.first != null) {
                    return@withContext Result.success(stepResult.first!!)
                }
                when (stepResult.second) {
                    "authorization_pending", "slow_down" -> Unit
                    "expired_token" -> return@withContext Result.failure(IOException("Время ожидания кода истекло"))
                    "access_denied" -> return@withContext Result.failure(IOException("Авторизация отменена пользователем"))
                    else -> return@withContext Result.failure(
                        IOException("Ошибка OAuth: ${stepResult.second ?: "неизвестная ошибка"}")
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withContext Result.failure(e)
            }
        }
        Result.failure(IOException("Время ожидания авторизации истекло"))
    }

    suspend fun verifyAccountAndRepoAccess(
        token: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO
    ): Result<GitHubAccountStatus> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Токен GitHub не указан"))
        }
        try {
            val userReq = githubApiRequest("https://api.github.com/user", cleanToken).build()
            val (login, displayName, avatarUrl, scopesHeader) = httpClient.newCall(userReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    return@withContext Result.failure(IOException("Неверный или истёкший токен GitHub (401)"))
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Ошибка проверки аккаунта (${resp.code}): ${extractGitHubError(text)}")
                    )
                }
                val json = JSONObject(text)
                val userLogin = json.optString("login", "").trim()
                if (userLogin.isBlank()) {
                    return@withContext Result.failure(IOException("Не удалось получить логин аккаунта GitHub"))
                }
                val name = json.optString("name", "").trim().ifBlank { userLogin }
                val avatar = json.optString("avatar_url", "").trim()
                val scopes = resp.header("X-OAuth-Scopes")
                UserInfoResult(userLogin, name, avatar, scopes)
            }

            val repoReq = githubApiRequest("https://api.github.com/repos/$owner/$repo", cleanToken).build()
            httpClient.newCall(repoReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (resp.code == 404 || resp.code == 403) {
                    return@withContext Result.success(
                        GitHubAccountStatus(
                            username = login,
                            displayName = displayName,
                            avatarUrl = avatarUrl,
                            hasRepoReadAccess = false,
                            hasRepoWriteAccess = false,
                            defaultBranch = "main",
                            statusMessage = "У аккаунта @$login или этого токена нет доступа к $owner/$repo (HTTP ${resp.code})."
                        )
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Ошибка проверки репозитория (${resp.code}): ${extractGitHubError(text)}")
                    )
                }
                val repoJson = JSONObject(text)
                val defaultBranch = repoJson.optString("default_branch", "main").ifBlank { "main" }
                val perms = repoJson.optJSONObject("permissions")
                val canPush = perms?.optBoolean("push", false) == true ||
                    perms?.optBoolean("admin", false) == true ||
                    perms?.optBoolean("maintain", false) == true

                val oauthScopes = scopesHeader
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                val hasScopePermission = oauthScopes == null ||
                    oauthScopes.contains("repo") ||
                    oauthScopes.contains("public_repo")

                val finalWriteAccess = canPush && hasScopePermission
                val statusMsg = when {
                    finalWriteAccess ->
                        "Доступ на редактирование $owner/$repo подтверждён (ветка $defaultBranch)."
                    !canPush ->
                        "Аккаунт @$login видит репозиторий $owner/$repo, но не имеет прав на запись (push/collaborator)."
                    else ->
                        "У токена отсутствует право 'repo' (или 'public_repo') для редактирования файлов."
                }
                Result.success(
                    GitHubAccountStatus(
                        username = login,
                        displayName = displayName,
                        avatarUrl = avatarUrl,
                        hasRepoReadAccess = true,
                        hasRepoWriteAccess = finalWriteAccess,
                        defaultBranch = defaultBranch,
                        statusMessage = statusMsg
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishCharacterToBoxJson(
        token: String,
        character: CharacterEntity,
        commitMessage: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = "",
        onProgress: (String) -> Unit = {}
    ): Result<GitHubPublishResult> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Не выполнен вход в GitHub"))
        }

        onProgress("Проверка прав доступа к репозиторию $owner/$repo...")
        val accessStatus = verifyAccountAndRepoAccess(cleanToken, owner, repo).getOrElse {
            return@withContext Result.failure(it)
        }
        if (!accessStatus.hasRepoWriteAccess) {
            return@withContext Result.failure(IllegalStateException(accessStatus.statusMessage))
        }

        val branch = targetBranch.trim().ifBlank { accessStatus.defaultBranch.ifBlank { "main" } }

        onProgress("Подготовка полей и изображений в Base64...")
        val cardObj = CharacterSerializer.exportToJsonObjectAsync(character, context)
        val finalMessage = commitMessage.trim().ifBlank { "Add character: ${character.name.trim()}" }

        mutateBoxJsonOnGitHub(
            token = cleanToken,
            owner = owner,
            repo = repo,
            branch = branch,
            commitMessage = finalMessage,
            onProgress = onProgress
        ) { existingContent ->
            insertCharacterIntoBoxJson(existingContent, cardObj)
        }
    }

    suspend fun updateCharacterInBoxJson(
        token: String,
        index: Int,
        character: CharacterEntity,
        commitMessage: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = "",
        onProgress: (String) -> Unit = {}
    ): Result<GitHubPublishResult> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Не выполнен вход в GitHub"))
        }
        onProgress("Проверка прав доступа к $owner/$repo...")
        val accessStatus = verifyAccountAndRepoAccess(cleanToken, owner, repo).getOrElse {
            return@withContext Result.failure(it)
        }
        if (!accessStatus.hasRepoWriteAccess) {
            return@withContext Result.failure(IllegalStateException(accessStatus.statusMessage))
        }
        val branch = targetBranch.trim().ifBlank { accessStatus.defaultBranch.ifBlank { "main" } }
        onProgress("Подготовка обновлённой карточки в Base64...")
        val cardObj = CharacterSerializer.exportToJsonObjectAsync(character, context)
        val finalMessage = commitMessage.trim().ifBlank { "Update character: ${character.name.trim()}" }

        mutateBoxJsonOnGitHub(
            token = cleanToken,
            owner = owner,
            repo = repo,
            branch = branch,
            commitMessage = finalMessage,
            onProgress = onProgress
        ) { existingContent ->
            replaceCharacterInBoxJson(existingContent, index, cardObj)
        }
    }

    suspend fun deleteCharacterFromBoxJson(
        token: String,
        index: Int,
        characterName: String,
        commitMessage: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = "",
        onProgress: (String) -> Unit = {}
    ): Result<GitHubPublishResult> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Не выполнен вход в GitHub"))
        }
        onProgress("Проверка прав доступа к $owner/$repo...")
        val accessStatus = verifyAccountAndRepoAccess(cleanToken, owner, repo).getOrElse {
            return@withContext Result.failure(it)
        }
        if (!accessStatus.hasRepoWriteAccess) {
            return@withContext Result.failure(IllegalStateException(accessStatus.statusMessage))
        }
        val branch = targetBranch.trim().ifBlank { accessStatus.defaultBranch.ifBlank { "main" } }
        val finalMessage = commitMessage.trim().ifBlank { "Delete character: $characterName" }

        mutateBoxJsonOnGitHub(
            token = cleanToken,
            owner = owner,
            repo = repo,
            branch = branch,
            commitMessage = finalMessage,
            onProgress = onProgress
        ) { existingContent ->
            removeCharacterFromBoxJson(existingContent, index)
        }
    }

    suspend fun fetchAndValidateBoxJson(
        token: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = ""
    ): Result<BoxJsonValidationResult> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val branch = targetBranch.trim().ifBlank { "main" }
        val fileState = fetchRemoteFile(token.trim(), owner, repo, TARGET_FILE_PATH, branch).getOrElse {
            return@withContext Result.failure(it)
        }
        val content = fileState.content
        if (content.isNullOrBlank()) {
            return@withContext Result.failure(IOException("Файл $TARGET_FILE_PATH не найден в $owner/$repo ($branch)"))
        }
        Result.success(validateBoxJson(content))
    }

    suspend fun fetchBoxCharactersList(
        token: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = ""
    ): Result<List<RemoteBoxCharacterSummary>> = withContext(Dispatchers.IO) {
        val validation = fetchAndValidateBoxJson(token, targetOwner, targetRepo, targetBranch).getOrElse {
            return@withContext Result.failure(it)
        }
        val root = JSONObject(validation.formattedJson)
        val arr = root.optJSONArray("characters_list") ?: JSONArray()
        val list = mutableListOf<RemoteBoxCharacterSummary>()
        for (i in 0 until arr.length()) {
            val card = arr.optJSONObject(i) ?: continue
            val data = card.optJSONObject("data") ?: card
            list.add(
                RemoteBoxCharacterSummary(
                    index = i,
                    name = data.optString("name", "Без имени (#$i)").ifBlank { "Без имени (#$i)" },
                    author = data.optString("author", "Unknown").ifBlank { "Unknown" },
                    shortDescription = data.optString("short_description", data.optString("description", "")).take(120)
                )
            )
        }
        Result.success(list)
    }

    suspend fun fetchRemotePetBox(
        token: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = ""
    ): Result<RemotePetBoxData> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val branch = targetBranch.trim().ifBlank { "main" }
        val fileState = fetchRemoteFile(token.trim(), owner, repo, PET_BOX_FILE_PATH, branch).getOrElse {
            return@withContext Result.failure(it)
        }
        val content = fileState.content
        if (content.isNullOrBlank()) {
            return@withContext Result.success(
                RemotePetBoxData(ver = "1.0.0", petsCount = 0, pets = emptyMap(), sha = null, rawJson = null)
            )
        }
        try {
            val root = JSONObject(content)
            val ver = root.optString("ver", "1.0.0").ifBlank { "1.0.0" }
            val petsObj = root.optJSONObject("pets") ?: JSONObject()
            val map = linkedMapOf<String, String>()
            val keys = petsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = petsObj.optString(key, "")
            }
            Result.success(
                RemotePetBoxData(
                    ver = ver,
                    petsCount = root.optInt("pets_count", map.size),
                    pets = map,
                    sha = fileState.sha,
                    rawJson = content
                )
            )
        } catch (e: Exception) {
            Result.failure(IOException("Ошибка парсинга $PET_BOX_FILE_PATH: ${e.message}", e))
        }
    }

    suspend fun uploadOrUpdatePet(
        token: String,
        petId: String,
        pngBytes: ByteArray,
        fileName: String,
        commitMessage: String,
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = "",
        onProgress: (String) -> Unit = {}
    ): Result<RemotePetBoxData> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        val cleanPetId = petId.trim()
        if (cleanToken.isBlank()) return@withContext Result.failure(IllegalStateException("Не выполнен вход в GitHub"))
        if (cleanPetId.isBlank()) return@withContext Result.failure(IllegalArgumentException("Укажите имя/ID питомца"))
        if (pngBytes.isEmpty()) return@withContext Result.failure(IllegalArgumentException("PNG файл пустой"))

        onProgress("Проверка прав доступа к $owner/$repo...")
        val accessStatus = verifyAccountAndRepoAccess(cleanToken, owner, repo).getOrElse {
            return@withContext Result.failure(it)
        }
        if (!accessStatus.hasRepoWriteAccess) {
            return@withContext Result.failure(IllegalStateException(accessStatus.statusMessage))
        }
        val branch = targetBranch.trim().ifBlank { accessStatus.defaultBranch.ifBlank { "main" } }
        val safeFileName = fileName.trim()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".png", ignoreCase = true)) it else "${it.ifBlank { cleanPetId }}.png" }
        val pngPath = "$PETS_DIR_PATH/$safeFileName"

        onProgress("Проверка существующего файла $pngPath...")
        val existingPng = fetchRemoteFile(cleanToken, owner, repo, pngPath, branch).getOrElse {
            return@withContext Result.failure(it)
        }

        onProgress("Загрузка $pngPath в GitHub ($branch)...")
        commitFileBytes(
            token = cleanToken,
            owner = owner,
            repo = repo,
            path = pngPath,
            branch = branch,
            bytes = pngBytes,
            message = commitMessage.trim().ifBlank { "Upload pet image: $safeFileName" },
            sha = existingPng.sha
        ).getOrElse {
            return@withContext Result.failure(it)
        }

        val rawImageUrl = "https://raw.githubusercontent.com/$owner/$repo/$branch/$pngPath"

        onProgress("Обновление $PET_BOX_FILE_PATH...")
        val existingBox = fetchRemoteFile(cleanToken, owner, repo, PET_BOX_FILE_PATH, branch).getOrElse {
            return@withContext Result.failure(it)
        }
        val (updatedJson, _) = upsertPetInPetBoxJson(existingBox.content, cleanPetId, rawImageUrl).getOrElse {
            return@withContext Result.failure(it)
        }
        commitFileBytes(
            token = cleanToken,
            owner = owner,
            repo = repo,
            path = PET_BOX_FILE_PATH,
            branch = branch,
            bytes = updatedJson.toByteArray(Charsets.UTF_8),
            message = commitMessage.trim().ifBlank { "Update pet-box.json: $cleanPetId" },
            sha = existingBox.sha
        ).getOrElse {
            return@withContext Result.failure(it)
        }

        fetchRemotePetBox(cleanToken, owner, repo, branch)
    }

    suspend fun deletePet(
        token: String,
        petId: String,
        deletePngFile: Boolean = true,
        commitMessage: String = "",
        targetOwner: String = TARGET_OWNER,
        targetRepo: String = TARGET_REPO,
        targetBranch: String = "",
        onProgress: (String) -> Unit = {}
    ): Result<RemotePetBoxData> = withContext(Dispatchers.IO) {
        val owner = targetOwner.trim().ifBlank { TARGET_OWNER }
        val repo = targetRepo.trim().ifBlank { TARGET_REPO }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) return@withContext Result.failure(IllegalStateException("Не выполнен вход в GitHub"))

        onProgress("Проверка прав доступа к $owner/$repo...")
        val accessStatus = verifyAccountAndRepoAccess(cleanToken, owner, repo).getOrElse {
            return@withContext Result.failure(it)
        }
        if (!accessStatus.hasRepoWriteAccess) {
            return@withContext Result.failure(IllegalStateException(accessStatus.statusMessage))
        }
        val branch = targetBranch.trim().ifBlank { accessStatus.defaultBranch.ifBlank { "main" } }

        onProgress("Чтение $PET_BOX_FILE_PATH...")
        val existingBox = fetchRemoteFile(cleanToken, owner, repo, PET_BOX_FILE_PATH, branch).getOrElse {
            return@withContext Result.failure(it)
        }
        val content = existingBox.content ?: return@withContext Result.failure(IOException("$PET_BOX_FILE_PATH не найден"))
        val oldImageUrl = JSONObject(content).optJSONObject("pets")?.optString(petId, "").orEmpty()

        val (updatedJson, _) = removePetFromPetBoxJson(content, petId).getOrElse {
            return@withContext Result.failure(it)
        }

        onProgress("Сохранение обновлённого $PET_BOX_FILE_PATH...")
        commitFileBytes(
            token = cleanToken,
            owner = owner,
            repo = repo,
            path = PET_BOX_FILE_PATH,
            branch = branch,
            bytes = updatedJson.toByteArray(Charsets.UTF_8),
            message = commitMessage.trim().ifBlank { "Remove pet: $petId" },
            sha = existingBox.sha
        ).getOrElse {
            return@withContext Result.failure(it)
        }

        if (deletePngFile && oldImageUrl.contains("/$PETS_DIR_PATH/")) {
            val fileName = oldImageUrl.substringAfterLast("/").substringBefore("?")
            if (fileName.isNotBlank() && fileName.endsWith(".png", ignoreCase = true)) {
                val pngPath = "$PETS_DIR_PATH/$fileName"
                onProgress("Удаление файла $pngPath...")
                val pngState = fetchRemoteFile(cleanToken, owner, repo, pngPath, branch).getOrNull()
                if (pngState?.sha != null) {
                    deleteRemoteFile(
                        token = cleanToken,
                        owner = owner,
                        repo = repo,
                        path = pngPath,
                        branch = branch,
                        sha = pngState.sha,
                        message = commitMessage.trim().ifBlank { "Delete pet file: $fileName" }
                    )
                }
            }
        }

        fetchRemotePetBox(cleanToken, owner, repo, branch)
    }

    private fun mutateBoxJsonOnGitHub(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        commitMessage: String,
        onProgress: (String) -> Unit,
        transform: (String?) -> Result<Pair<String, Int>>
    ): Result<GitHubPublishResult> {
        val htmlUrl = boxJsonHtmlUrl(owner, repo, branch)
        for (attempt in 1..2) {
            try {
                onProgress(
                    if (attempt == 1) "Загрузка текущего box.json с GitHub..."
                    else "Конфликт версий, повторная синхронизация box.json..."
                )
                val existing = fetchRemoteFile(token, owner, repo, TARGET_FILE_PATH, branch).getOrElse {
                    return Result.failure(it)
                }

                onProgress("Обновление и валидация box.json...")
                val (updatedJson, totalCount) = transform(existing.content).getOrElse {
                    return Result.failure(it)
                }

                onProgress("Отправка коммита в GitHub ($owner/$repo @ $branch)...")
                val encodedContent = Base64.encodeToString(
                    updatedJson.toByteArray(Charsets.UTF_8),
                    Base64.NO_WRAP
                )
                val payload = JSONObject().apply {
                    put("message", commitMessage)
                    put("content", encodedContent)
                    put("branch", branch)
                    if (!existing.sha.isNullOrBlank()) {
                        put("sha", existing.sha)
                    }
                }

                val putReq = githubApiRequest(
                    "https://api.github.com/repos/$owner/$repo/contents/$TARGET_FILE_PATH",
                    token
                )
                    .put(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                val retryConflict = httpClient.newCall(putReq).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (resp.code == 409 && attempt == 1) {
                        return@use true
                    }
                    if (!resp.isSuccessful) {
                        return Result.failure(
                            IOException("Не удалось обновить box.json (HTTP ${resp.code}): ${extractGitHubError(respText)}")
                        )
                    }
                    val respJson = JSONObject(respText)
                    val commitObj = respJson.optJSONObject("commit")
                    val commitSha = commitObj?.optString("sha", "").orEmpty()
                    val commitUrl = commitObj?.optString("html_url", htmlUrl)?.ifBlank { htmlUrl } ?: htmlUrl
                    return Result.success(
                        GitHubPublishResult(
                            commitSha = commitSha,
                            commitUrl = commitUrl,
                            totalCharactersCount = totalCount
                        )
                    )
                }
                if (!retryConflict) break
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        return Result.failure(IOException("Не удалось обновить box.json из-за конфликта версий в GitHub"))
    }

    private data class RemoteFileState(
        val sha: String?,
        val content: String?
    )

    private fun fetchRemoteFile(
        token: String,
        owner: String,
        repo: String,
        path: String,
        branch: String
    ): Result<RemoteFileState> {
        val url = "https://api.github.com/repos/$owner/$repo/contents/$path?ref=$branch"
        val req = if (token.isNotBlank()) githubApiRequest(url, token).build() else Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "UntitledAI-App/1.0")
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (resp.code == 404) {
                return@use Result.success(RemoteFileState(sha = null, content = null))
            }
            if (!resp.isSuccessful) {
                return@use Result.failure(
                    IOException("Ошибка чтения $path (HTTP ${resp.code}): ${extractGitHubError(text)}")
                )
            }
            val json = JSONObject(text)
            val sha = json.optString("sha", "").ifBlank { null }
            val encoding = json.optString("encoding", "")
            val rawBase64 = json.optString("content", "")

            val contentText: String? = if (encoding == "base64" && rawBase64.isNotBlank()) {
                val decoded = Base64.decode(rawBase64.replace("\n", "").replace("\r", ""), Base64.DEFAULT)
                String(decoded, Charsets.UTF_8)
            } else if (sha != null) {
                fetchBlobRawUtf8(token, owner, repo, sha).getOrElse {
                    return@use Result.failure(it)
                }
            } else {
                null
            }
            Result.success(RemoteFileState(sha = sha, content = contentText))
        }
    }

    private fun commitFileBytes(
        token: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
        bytes: ByteArray,
        message: String,
        sha: String?
    ): Result<String> {
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("message", message)
            put("content", encoded)
            put("branch", branch)
            if (!sha.isNullOrBlank()) {
                put("sha", sha)
            }
        }
        val req = githubApiRequest("https://api.github.com/repos/$owner/$repo/contents/$path", token)
            .put(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            val respText = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Result.failure(IOException("Ошибка коммита $path (HTTP ${resp.code}): ${extractGitHubError(respText)}"))
            } else {
                val commitSha = JSONObject(respText).optJSONObject("commit")?.optString("sha", "").orEmpty()
                Result.success(commitSha)
            }
        }
    }

    private fun deleteRemoteFile(
        token: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
        sha: String,
        message: String
    ): Result<Unit> {
        val payload = JSONObject().apply {
            put("message", message)
            put("sha", sha)
            put("branch", branch)
        }
        val req = githubApiRequest("https://api.github.com/repos/$owner/$repo/contents/$path", token)
            .delete(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val respText = resp.body?.string().orEmpty()
                Result.failure(IOException("Ошибка удаления $path (HTTP ${resp.code}): ${extractGitHubError(respText)}"))
            } else {
                Result.success(Unit)
            }
        }
    }

    private fun fetchBlobRawUtf8(token: String, owner: String, repo: String, sha: String): Result<String> {
        val builder = Request.Builder()
            .url("https://api.github.com/repos/$owner/$repo/git/blobs/$sha")
            .header("Accept", "application/vnd.github.raw+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "UntitledAI-App/1.0")
        if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        return httpClient.newCall(builder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Result.failure(IOException("Ошибка загрузки большого файла (HTTP ${resp.code}): ${extractGitHubError(text)}"))
            } else {
                Result.success(text)
            }
        }
    }

    private fun githubApiRequest(url: String, token: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "UntitledAI-App/1.0")
    }

    private fun extractGitHubError(body: String): String {
        return try {
            val obj = JSONObject(body)
            obj.optString("message", body).ifBlank { body }
        } catch (_: Exception) {
            body.take(220)
        }
    }

    private data class UserInfoResult(
        val login: String,
        val displayName: String,
        val avatarUrl: String,
        val scopesHeader: String?
    )
}
