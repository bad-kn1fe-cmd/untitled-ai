package com.example.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.util.AppLogCollector
import com.example.util.PluginManager
import com.example.util.ULuaEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DeveloperPluginsTab(isEn: Boolean) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val plugins by PluginManager.installedPlugins.collectAsState()
    val execLogs by ULuaEngine.executionLogs.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DevCardSurface {
            Text(
                text = if (isEn) "Installed Plugins & Permissions" else "Плагины: разрешения и стейт",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (plugins.isEmpty()) {
                Text(
                    text = if (isEn) "No plugins installed." else "Плагины не найдены.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                plugins.forEach { plugin ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (plugin.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${plugin.name} (${plugin.id})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "v${plugin.version} • ${if (plugin.isEnabled) "ENABLED" else "DISABLED"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (plugin.isEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        PluginManager.resetPluginState(plugin.id)
                                        Toast.makeText(context, "Стейт [${plugin.id}] сброшен", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isEn) "Reset State" else "Сбросить стейт", fontSize = 11.sp)
                                }
                            }

                            val perms = plugin.permissions.ifEmpty { setOf("NONE") }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                perms.forEach { perm ->
                                    val isSensitive = perm == "NET" || perm == "DB"
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSensitive) Color(0xFFF59E0B).copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSensitive) Color(0xFFF59E0B).copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        )
                                    ) {
                                        Text(
                                            text = perm,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSensitive) Color(0xFFD97706) else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Plugin Execution Log Console
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Plugin Execution Log (${execLogs.size})" else "Лог выполнения плагинов (${execLogs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = {
                        val txt = execLogs.joinToString("\n") { entry ->
                            "[${entry.pluginId}] ${entry.action} (${entry.durationMs}ms) ok=${entry.success} ret=${entry.returnValue} err=${entry.error ?: "-"}"
                        }
                        clipboard.setText(AnnotatedString(txt))
                        Toast.makeText(context, "Лог плагинов скопирован", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                    }
                    IconButton(onClick = { ULuaEngine.clearExecutionLogs() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear")
                    }
                }
            }

            if (execLogs.isEmpty()) {
                Text(
                    text = if (isEn) "No plugin executions recorded yet." else "Пока нет записей выполнения плагинов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
                execLogs.take(40).forEach { entry ->
                    val accent = if (entry.success) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "[${entry.pluginId}] ${entry.action}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${entry.durationMs}ms • ${timeFmt.format(Date(entry.timestampMs))}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.returnValue.isNotBlank()) {
                                Text(
                                    text = "→ ${entry.returnValue}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!entry.error.isNullOrBlank()) {
                                Text(
                                    text = "❌ ${entry.error}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeveloperLogsAndDataTab(
    settings: UserSettings,
    isEn: Boolean,
    onClearBoxCache: () -> Unit,
    onReindexAllRag: suspend (onProgress: (String) -> Unit) -> Result<Int>
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val logs by AppLogCollector.logs.collectAsState()
    val lastCrash by AppLogCollector.lastCrash.collectAsState()

    var snapshot by remember { mutableStateOf(AppLogCollector.getDiagnosticsSnapshot(context)) }
    var ragProgress by remember { mutableStateOf<String?>(null) }
    var exportedSettingsJson by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Build & Memory Info
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Build, RAM & Storage" else "Сборка, память и хранилище",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { snapshot = AppLogCollector.getDiagnosticsSnapshot(context) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }

            val infoText = buildString {
                appendLine("App Version:  ${snapshot.versionName} (code ${snapshot.versionCode}) [${snapshot.buildType}]")
                appendLine("JVM Heap RAM: ${snapshot.heapUsedMb} MB / ${snapshot.heapMaxMb} MB")
                appendLine("System RAM:   ${snapshot.systemAvailRamMb} MB free / ${snapshot.systemTotalRamMb} MB total")
                appendLine("Room DB:      ${AppLogCollector.formatBytes(snapshot.roomDbBytes)}")
                appendLine("Total Cache:  ${AppLogCollector.formatBytes(snapshot.cacheBytes)} (Images: ${AppLogCollector.formatBytes(snapshot.imageCacheBytes)})")
            }.trimEnd()

            SelectionContainer {
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    fontSize = 11.5.sp
                )
            }
        }

        // 2. Targeted Cleanup & Exports
        DevCardSurface {
            Text(
                text = if (isEn) "Targeted Cleanup & Export" else "Точечная очистка и экспорт",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val freed = AppLogCollector.clearImageCaches(context)
                        snapshot = AppLogCollector.getDiagnosticsSnapshot(context)
                        Toast.makeText(context, "Кэш картинок очищен (${AppLogCollector.formatBytes(freed)})", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isEn) "Clear Image Cache" else "Кэш картинок", fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = {
                        onClearBoxCache()
                        Toast.makeText(context, "Кэш box.json и питомцев очищен", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isEn) "Clear box.json" else "Кэш box.json", fontSize = 11.5.sp)
                }
            }

            Button(
                onClick = {
                    if (ragProgress != null) return@Button
                    ragProgress = "Запуск переиндексации..."
                    scope.launch {
                        val res = onReindexAllRag { step -> ragProgress = step }
                        ragProgress = null
                        if (res.isSuccess) {
                            Toast.makeText(context, "Переиндексировано персонажей: ${res.getOrThrow()}", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Ошибка RAG: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = ragProgress == null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(ragProgress ?: if (isEn) "Reindex All RAG Embeddings" else "Переиндексировать RAG-эмбеддинги")
            }

            OutlinedButton(
                onClick = {
                    exportedSettingsJson = AppLogCollector.exportUserSettingsJson(settings, maskSecrets = true)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isEn) "Export UserSettings JSON" else "Экспорт UserSettings в JSON")
            }
        }

        // 3. Last Crash (if any)
        if (!lastCrash.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Last Crash Report" else "Последний краш",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Row {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(lastCrash!!))
                                Toast.makeText(context, "Краш-лог скопирован", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                            }
                            IconButton(onClick = { AppLogCollector.clearLastCrash() }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    }
                    SelectionContainer {
                        Text(
                            text = lastCrash!!.take(2500),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // 4. In-app Log Viewer (last ~500 lines)
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "App Logs (${logs.size}/500)" else "Логи приложения (${logs.size}/500)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(AppLogCollector.getFormattedLogsText()))
                        Toast.makeText(context, "Логи скопированы в буфер!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy logs")
                    }
                    IconButton(onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, AppLogCollector.getFormattedLogsText())
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Logs"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share logs")
                    }
                    IconButton(onClick = { AppLogCollector.clearLogs() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 340.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = if (logs.isEmpty()) "Логов пока нет." else logs.asReversed().joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        fontSize = 10.sp,
                        modifier = Modifier
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    }

    exportedSettingsJson?.let { jsonStr ->
        AlertDialog(
            onDismissRequest = { exportedSettingsJson = null },
            title = { Text("UserSettings JSON", fontWeight = FontWeight.Bold) },
            text = {
                SelectionContainer {
                    Text(
                        text = jsonStr,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        fontSize = 10.5.sp,
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(jsonStr))
                    Toast.makeText(context, "UserSettings JSON скопирован!", Toast.LENGTH_SHORT).show()
                }) {
                    Text(if (isEn) "Copy" else "Копировать")
                }
            },
            dismissButton = {
                TextButton(onClick = { exportedSettingsJson = null }) {
                    Text(if (isEn) "Close" else "Закрыть")
                }
            }
        )
    }
}
