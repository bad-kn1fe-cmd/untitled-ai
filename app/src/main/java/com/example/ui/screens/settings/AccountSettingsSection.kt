package com.example.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import coil.compose.rememberAsyncImagePainter
import com.example.data.datastore.UserSettings
import com.example.data.repository.AccountRepository
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AccountSettingsSection(
    settings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit,
    isEn: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSignedIn = settings.accountUid.isNotBlank()
    val firebaseReady = remember { AccountRepository.isFirebaseAvailable(context) }

    var isBusy by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var pendingSyncSettings by remember { mutableStateOf<UserSettings?>(null) }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val activity = context.findActivity() ?: return@rememberLauncherForActivityResult
        val targetSettings = pendingSyncSettings ?: settings
        pendingSyncSettings = null
        scope.launch {
            isBusy = true
            val tokenRes = AccountRepository.extractDriveTokenFromIntent(activity, activityResult.data)
            tokenRes.onSuccess { token ->
                val syncRes = AccountRepository.syncWithDriveAppData(token, onUpdateSettings, targetSettings)
                syncRes.onSuccess {
                    statusError = null
                    Toast.makeText(
                        context,
                        if (isEn) "Synced with Google Drive" else "Синхронизировано с Google Диском",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    statusError = it.localizedMessage ?: it.message
                }
            }.onFailure {
                statusError = it.localizedMessage ?: it.message
            }
            isBusy = false
        }
    }

    fun triggerDriveSync(current: UserSettings) {
        val activity = context.findActivity() ?: return
        scope.launch {
            isBusy = true
            statusError = null
            val authRes = AccountRepository.requestDriveAppDataAuth(activity)
            authRes.onSuccess { outcome ->
                when (outcome) {
                    is AccountRepository.DriveAuthOutcome.Token -> {
                        val syncRes = AccountRepository.syncWithDriveAppData(
                            outcome.accessToken, onUpdateSettings, current
                        )
                        syncRes.onSuccess {
                            Toast.makeText(
                                context,
                                if (isEn) "Synced with Google Drive" else "Синхронизировано с Google Диском",
                                Toast.LENGTH_SHORT
                            ).show()
                        }.onFailure {
                            statusError = it.localizedMessage ?: it.message
                        }
                        isBusy = false
                    }
                    is AccountRepository.DriveAuthOutcome.NeedsConsent -> {
                        val pendingIntent = outcome.result.pendingIntent
                        if (pendingIntent != null) {
                            pendingSyncSettings = current
                            driveConsentLauncher.launch(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        } else {
                            isBusy = false
                            statusError = if (isEn) "Drive consent required" else "Требуется разрешение для Google Диска"
                        }
                    }
                }
            }.onFailure {
                isBusy = false
                statusError = it.localizedMessage ?: it.message
            }
        }
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                val res = AccountRepository.saveLocalAvatar(context, uri, onUpdateSettings, settings)
                isBusy = false
                res.onFailure {
                    Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cs = MaterialTheme.colorScheme
    val isLight = cs.background.luminance() > 0.5f
    val cardBg = if (isLight) Color.White else cs.surface
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else cs.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = cs.primary
    val accentFill = if (isLight && rawPrimary.luminance() > 0.38f) lerp(rawPrimary, Color(0xFF18181B), 0.54f) else rawPrimary
    val onAccentFill = if (accentFill.luminance() > 0.42f) Color(0xFF09090B) else Color.White

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = cardBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                        .clickable { avatarPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    val avatarFile = remember(settings.accountAvatarPath) {
                        if (settings.accountAvatarPath.isNotBlank()) File(settings.accountAvatarPath) else null
                    }
                    if (avatarFile != null && avatarFile.exists()) {
                        Image(
                            painter = rememberAsyncImagePainter(avatarFile),
                            contentDescription = "Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.accountDisplayName.ifBlank {
                            if (isEn) "Local Guest" else "Локальный гость"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isSignedIn) {
                            settings.accountEmail
                        } else {
                            if (isEn) "Not signed in (optional)" else "Вход не выполнен (необязательно)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isSignedIn) {
                        val syncText = if (settings.accountLastSyncAt > 0L) {
                            val fmt = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
                            val timeStr = fmt.format(Date(settings.accountLastSyncAt))
                            if (isEn) "Drive synced: $timeStr" else "Google Диск: $timeStr"
                        } else {
                            if (isEn) "Drive not synced yet" else "Скрытая папка Диска ещё не синхр."
                        }
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (settings.accountAvatarPath.isNotBlank()) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                AccountRepository.removeLocalAvatar(context, onUpdateSettings, settings)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = if (isEn) "Remove avatar" else "Удалить аватар"
                        )
                    }
                }
            }
        }

        if (!firebaseReady) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = if (isEn) {
                            "Firebase is not configured yet (add google-services.json). Local avatar and name still work offline."
                        } else {
                            "Firebase ещё не настроен (добавь google-services.json). Локальная аватарка и имя уже работают оффлайн."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (!statusError.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                )
            ) {
                Text(
                    text = statusError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

    val legacyGoogleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        scope.launch {
            isBusy = true
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(activityResult.data)
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (idToken.isNullOrBlank()) {
                    statusError = if (isEn) {
                        "Google did not return an ID token. Check Web Client ID and SHA-1/SHA-256 in Firebase Console."
                    } else {
                        "Google не вернул ID-токен. Проверь Web Client ID и SHA-1/SHA-256 в Firebase Console."
                    }
                } else {
                    val res = AccountRepository.signInWithGoogleIdToken(
                        context, idToken, onUpdateSettings, settings
                    )
                    res.onSuccess { updated ->
                        statusError = null
                        if (updated.accountAutoSyncEnabled) {
                            triggerDriveSync(updated)
                        }
                    }.onFailure {
                        statusError = it.localizedMessage ?: it.message
                    }
                }
            } catch (e: ApiException) {
                statusError = when (e.statusCode) {
                    CommonStatusCodes.CANCELED, 12501 -> if (isEn) "Sign-in cancelled" else "Вход отменён"
                    CommonStatusCodes.DEVELOPER_ERROR, 10 -> if (isEn) {
                        "Firebase SHA-1/SHA-256 mismatch (code 10). Add this build's SHA-1 & SHA-256 to Firebase Console and update google-services.json."
                    } else {
                        "Ошибка конфигурации Firebase (код 10): не совпадает SHA-1/SHA-256 подписи APK. Добавь SHA-1 и SHA-256 в Firebase Console и обнови google-services.json."
                    }
                    else -> if (isEn) "Google Sign-In error (${e.statusCode}): ${e.localizedMessage}" else "Ошибка Google-входа (код ${e.statusCode}): ${e.localizedMessage}"
                }
            } catch (e: Exception) {
                statusError = e.localizedMessage ?: e.message
            } finally {
                isBusy = false
            }
        }
    }

    if (!isSignedIn) {
            Button(
                onClick = {
                    val activity = context.findActivity()
                    if (activity == null) {
                        statusError = if (isEn) "Unable to find Activity for sign-in" else "Не удалось получить Activity для входа"
                        return@Button
                    }
                    scope.launch {
                        isBusy = true
                        statusError = null
                        try {
                            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
                            val webClientId = if (resId != 0) context.getString(resId) else ""
                            if (webClientId.isBlank()) {
                                statusError = if (isEn) {
                                    "Enable Google Sign-In in Firebase Console first"
                                } else {
                                    "Включи Google в Firebase Console → Authentication → Sign-in method и обнови google-services.json"
                                }
                                isBusy = false
                            } else {
                                try {
                                    val googleIdOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(webClientId)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(googleIdOption)
                                        .build()
                                    val credentialManager = CredentialManager.create(activity)
                                    val result = credentialManager.getCredential(activity, request)
                                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                                    val res = AccountRepository.signInWithGoogleIdToken(
                                        context, googleIdTokenCredential.idToken, onUpdateSettings, settings
                                    )
                                    res.onSuccess { updated ->
                                        if (updated.accountAutoSyncEnabled) {
                                            triggerDriveSync(updated)
                                        }
                                    }.onFailure {
                                        statusError = it.localizedMessage ?: it.message
                                    }
                                    isBusy = false
                                } catch (_: GetCredentialCancellationException) {
                                    statusError = if (isEn) "Sign-in cancelled" else "Вход отменён"
                                    isBusy = false
                                } catch (_: GetCredentialException) {
                                    // Fallback to classic GoogleSignIn when CredentialManager fails (e.g. NoCredentialException / OEM Play Services quirks)
                                    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                        .requestIdToken(webClientId)
                                        .requestEmail()
                                        .build()
                                    val signInClient = GoogleSignIn.getClient(activity, gso)
                                    legacyGoogleSignInLauncher.launch(signInClient.signInIntent)
                                }
                            }
                        } catch (e: Exception) {
                            statusError = e.localizedMessage ?: e.message
                            isBusy = false
                        }
                    }
                },
                enabled = !isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccentFill)
                } else {
                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Sign in with Google" else "Войти через Google")
            }

            Text(
                text = if (isEn) {
                    "Optional: stores sync data in a hidden app folder on your Google Drive (appDataFolder)."
                } else {
                    "Необязательно: при входе создаётся скрытая папка приложения на твоём Google Диске для синхронизации между устройствами."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { showEditNameDialog = true },
                shape = CircleShape,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Change local name" else "Изменить локальное имя", color = primaryLabel)
            }
        } else {
            Button(
                onClick = { triggerDriveSync(settings) },
                enabled = !isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccentFill)
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Sync with Google Drive" else "Синхронизировать с Google Диском")
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Auto-sync" else "Автосинхронизация",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = primaryLabel
                        )
                        Text(
                            text = if (isEn) "Sync with Drive appDataFolder on sign in" else "Синхронизировать скрытую папку Диска при входе",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryLabel
                        )
                    }
                    Switch(
                        checked = settings.accountAutoSyncEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings(settings.copy(accountAutoSyncEnabled = checked))
                        }
                    )
                }
            }

            OutlinedButton(
                onClick = { showEditNameDialog = true },
                enabled = !isBusy,
                shape = CircleShape,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Change display name" else "Изменить имя", color = primaryLabel)
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        isBusy = true
                        AccountRepository.signOut(context, onUpdateSettings, settings)
                        isBusy = false
                    }
                },
                enabled = !isBusy,
                shape = CircleShape,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Sign out" else "Выйти из аккаунта", color = primaryLabel)
            }

            Button(
                onClick = { showDeleteConfirmDialog = true },
                enabled = !isBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Delete account" else "Удалить аккаунт")
            }
        }
    }

    if (showEditNameDialog) {
        var newName by remember { mutableStateOf(settings.accountDisplayName) }
        Dialog(
            onDismissRequest = { if (!isBusy) showEditNameDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isEn) "Display name" else "Имя профиля",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryLabel
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(if (isEn) "Name" else "Имя") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { showEditNameDialog = false },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Cancel" else "Отмена", color = primaryLabel)
                        }
                        Button(
                            enabled = !isBusy && newName.isNotBlank(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    val res = AccountRepository.updateDisplayName(context, newName, onUpdateSettings, settings)
                                    isBusy = false
                                    res.onSuccess {
                                        showEditNameDialog = false
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Save" else "Сохранить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        Dialog(
            onDismissRequest = { if (!isBusy) showDeleteConfirmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isEn) "Delete account?" else "Удалить аккаунт?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryLabel
                    )
                    Text(
                        text = if (isEn) {
                            "This will delete your sync file in Google Drive appDataFolder, Firebase account, and local profile data. Local chats and characters remain."
                        } else {
                            "Файл синхронизации в скрытой папке Google Диска, аккаунт Firebase и локальные данные профиля будут удалены. Локальные чаты и персонажи останутся."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryLabel
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = { showDeleteConfirmDialog = false },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Cancel" else "Отмена", color = primaryLabel)
                        }
                        Button(
                            enabled = !isBusy,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            onClick = {
                                val activity = context as? Activity ?: return@Button
                                scope.launch {
                                    isBusy = true
                                    val res = AccountRepository.deleteAccount(activity, onUpdateSettings, settings)
                                    isBusy = false
                                    res.onSuccess {
                                        showDeleteConfirmDialog = false
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Error", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Delete" else "Удалить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
