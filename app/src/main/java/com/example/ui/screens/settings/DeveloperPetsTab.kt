package com.example.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.data.repository.GitHubBoxRepository
import com.example.data.repository.RemotePetBoxData
import com.example.ui.components.AvatarImage
import com.example.util.PetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DeveloperPetsTab(
    settings: UserSettings,
    githubBoxRepository: GitHubBoxRepository,
    isEn: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var petBoxData by remember { mutableStateOf<RemotePetBoxData?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var actionProgress by remember { mutableStateOf<String?>(null) }

    var showUploadDialog by remember { mutableStateOf(false) }
    var editingPetId by remember { mutableStateOf("") }
    var editingFileName by remember { mutableStateOf("") }
    var editingCommitMsg by remember { mutableStateOf("") }
    var selectedPngUri by remember { mutableStateOf<Uri?>(null) }

    var petToDelete by remember { mutableStateOf<String?>(null) }
    var deletePngToo by remember { mutableStateOf(true) }

    val pngPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedPngUri = uri
            if (editingFileName.isBlank() && editingPetId.isNotBlank()) {
                editingFileName = "${editingPetId.trim().lowercase()}_classic.png"
            }
        }
    }

    val loadPetsList: () -> Unit = {
        if (!isLoading) {
            isLoading = true
            scope.launch {
                val res = githubBoxRepository.fetchRemotePetBox(
                    token = settings.githubAccessToken,
                    targetOwner = settings.githubTargetOwner,
                    targetRepo = settings.githubTargetRepo,
                    targetBranch = settings.githubTargetBranch
                )
                isLoading = false
                if (res.isSuccess) {
                    petBoxData = res.getOrThrow()
                } else {
                    Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Pets Manager (pets/pet-box.json)" else "Питомцы (pets/pet-box.json)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${settings.githubTargetOwner}/${settings.githubTargetRepo}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = loadPetsList,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(if (isLoading) "..." else if (isEn) "Load" else "Загрузить", fontSize = 11.sp)
                }
            }

            if (!settings.githubRepoWriteAccess) {
                Text(
                    text = if (isEn) {
                        "Sign in to GitHub with write access to upload, update, or delete pets."
                    } else {
                        "Для загрузки, обновления и удаления питомцев нужен вход в GitHub и права записи в репозиторий."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Button(
                    onClick = {
                        editingPetId = ""
                        editingFileName = ""
                        editingCommitMsg = "Add pet"
                        selectedPngUri = null
                        showUploadDialog = true
                    },
                    enabled = actionProgress == null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEn) "Upload New Pet PNG" else "Загрузить нового питомца (.png)")
                }
            }

            if (actionProgress != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(actionProgress!!, style = MaterialTheme.typography.bodySmall)
                }
            }

            petBoxData?.let { data ->
                Text(
                    text = "ver: ${data.ver} • pets_count: ${data.petsCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                data.pets.forEach { (petId, imageUrl) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                AvatarImage(
                                    uri = imageUrl,
                                    contentDescription = petId,
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = petId,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = imageUrl.substringAfterLast("/"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (settings.githubRepoWriteAccess) {
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingPetId = petId
                                            editingFileName = imageUrl.substringAfterLast("/").substringBefore("?").ifBlank { "${petId}_classic.png" }
                                            editingCommitMsg = "Update pet: $petId"
                                            selectedPngUri = null
                                            showUploadDialog = true
                                        },
                                        enabled = actionProgress == null
                                    ) {
                                        Icon(Icons.Default.Update, contentDescription = "Update", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { petToDelete = petId },
                                        enabled = actionProgress == null
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            title = {
                Text(
                    text = if (editingPetId.isBlank()) "Загрузить питомца" else "Обновить питомца «$editingPetId»",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editingPetId,
                        onValueChange = { editingPetId = it },
                        label = { Text("Имя / ID питомца (напр. akira)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editingFileName,
                        onValueChange = { editingFileName = it },
                        label = { Text("Имя файла в pets/ (напр. akira_classic.png)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { pngPickerLauncher.launch("image/png") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedPngUri == null) "Выбрать PNG файл" else "PNG выбран ✓")
                    }
                    OutlinedTextField(
                        value = editingCommitMsg,
                        onValueChange = { editingCommitMsg = it },
                        label = { Text("Commit message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = selectedPngUri ?: return@Button
                        val petId = editingPetId.trim()
                        val fileName = editingFileName.trim().ifBlank { "${petId}_classic.png" }
                        val commitMsg = editingCommitMsg.trim()
                        showUploadDialog = false
                        actionProgress = "Чтение PNG..."
                        scope.launch {
                            val pngBytes = withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            }
                            if (pngBytes == null || pngBytes.isEmpty()) {
                                actionProgress = null
                                Toast.makeText(context, "Не удалось прочитать PNG", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val res = githubBoxRepository.uploadOrUpdatePet(
                                token = settings.githubAccessToken,
                                petId = petId,
                                pngBytes = pngBytes,
                                fileName = fileName,
                                commitMessage = commitMsg,
                                targetOwner = settings.githubTargetOwner,
                                targetRepo = settings.githubTargetRepo,
                                targetBranch = settings.githubTargetBranch,
                                onProgress = { actionProgress = it }
                            )
                            actionProgress = null
                            if (res.isSuccess) {
                                petBoxData = res.getOrThrow()
                                PetManager.invalidateCache()
                                PetManager.fetchPetCatalog(force = true)
                                Toast.makeText(context, "Питомец «$petId» сохранён в GitHub!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = editingPetId.isNotBlank() && selectedPngUri != null
                ) {
                    Text("Загрузить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUploadDialog = false }) { Text("Отмена") }
            }
        )
    }

    petToDelete?.let { idToRemove ->
        AlertDialog(
            onDismissRequest = { petToDelete = null },
            title = { Text("Удалить питомца «$idToRemove»?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Удалит запись из pets/pet-box.json.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = deletePngToo, onCheckedChange = { deletePngToo = it })
                        Text("Удалить также PNG-файл из pets/", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val delFile = deletePngToo
                        petToDelete = null
                        actionProgress = "Удаление $idToRemove..."
                        scope.launch {
                            val res = githubBoxRepository.deletePet(
                                token = settings.githubAccessToken,
                                petId = idToRemove,
                                deletePngFile = delFile,
                                commitMessage = "Remove pet: $idToRemove",
                                targetOwner = settings.githubTargetOwner,
                                targetRepo = settings.githubTargetRepo,
                                targetBranch = settings.githubTargetBranch,
                                onProgress = { actionProgress = it }
                            )
                            actionProgress = null
                            if (res.isSuccess) {
                                petBoxData = res.getOrThrow()
                                PetManager.invalidateCache()
                                PetManager.fetchPetCatalog(force = true)
                                Toast.makeText(context, "Питомец «$idToRemove» удалён", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { petToDelete = null }) { Text("Отмена") }
            }
        )
    }
}
