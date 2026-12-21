package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CharacterEntity
import com.example.desktop.DesktopAppController
import com.example.desktop.resources.Res
import com.example.desktop.resources.untitled_logo_default
import com.example.desktop.theme.UntitledDesktopTheme
import org.jetbrains.compose.resources.painterResource

enum class DesktopRoute {
    VAULT,
    CHAT,
    CHARACTER_EDITOR,
    PROVIDERS,
    LOREBOOKS,
    PERSONAS,
    STORIES,
    STORE,
    BACKUP,
    SETTINGS
}

@Composable
fun UntitledDesktopApp(controller: DesktopAppController) {
    val settings by controller.settings.collectAsState()
    val toast by controller.toast.collectAsState()
    val strings = remember(settings.language) { DesktopStrings(settings.language) }

    var route by remember { mutableStateOf(DesktopRoute.VAULT) }
    var editingCharacter by remember { mutableStateOf<CharacterEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        val msg = toast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            controller.clearToast()
        }
    }

    UntitledDesktopTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset,
        fontFamilyId = settings.fontFamily
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                // Sidebar Navigation
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.width(if (settings.sidebarExpanded) 210.dp else 72.dp).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Brand Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp)
                                .clickable { controller.updateSettings { it.copy(sidebarExpanded = !it.sidebarExpanded) } }
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.untitled_logo_default),
                                contentDescription = "Untitled AI",
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                            )
                            if (settings.sidebarExpanded) {
                                Column {
                                    Text("Untitled AI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text("KMP Desktop", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        NavItem(Icons.Outlined.GridView, strings.navVault, route == DesktopRoute.VAULT, settings.sidebarExpanded) { route = DesktopRoute.VAULT }
                        NavItem(Icons.Outlined.Forum, strings.navChat, route == DesktopRoute.CHAT, settings.sidebarExpanded) { route = DesktopRoute.CHAT }
                        NavItem(Icons.Outlined.Dns, strings.navProviders, route == DesktopRoute.PROVIDERS, settings.sidebarExpanded) { route = DesktopRoute.PROVIDERS }
                        NavItem(Icons.Outlined.MenuBook, strings.navLorebooks, route == DesktopRoute.LOREBOOKS, settings.sidebarExpanded) { route = DesktopRoute.LOREBOOKS }
                        NavItem(Icons.Outlined.Badge, strings.navPersonas, route == DesktopRoute.PERSONAS, settings.sidebarExpanded) { route = DesktopRoute.PERSONAS }
                        NavItem(Icons.Outlined.AutoStories, strings.navStories, route == DesktopRoute.STORIES, settings.sidebarExpanded) { route = DesktopRoute.STORIES }
                        NavItem(Icons.Outlined.Storefront, strings.navStore, route == DesktopRoute.STORE, settings.sidebarExpanded) { route = DesktopRoute.STORE }

                        Spacer(Modifier.weight(1f))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        NavItem(Icons.Outlined.Backup, strings.navBackup, route == DesktopRoute.BACKUP, settings.sidebarExpanded) { route = DesktopRoute.BACKUP }
                        NavItem(Icons.Outlined.Settings, strings.navSettings, route == DesktopRoute.SETTINGS, settings.sidebarExpanded) { route = DesktopRoute.SETTINGS }
                    }
                }

                // Active screen content
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (route) {
                        DesktopRoute.VAULT -> VaultCharactersScreen(
                            controller = controller,
                            strings = strings,
                            onOpenChat = { route = DesktopRoute.CHAT },
                            onEditCharacter = { ch ->
                                editingCharacter = ch
                                route = DesktopRoute.CHARACTER_EDITOR
                            }
                        )
                        DesktopRoute.CHAT -> ChatWorkspaceScreen(
                            controller = controller,
                            strings = strings,
                            onEditCharacter = { ch ->
                                editingCharacter = ch
                                route = DesktopRoute.CHARACTER_EDITOR
                            }
                        )
                        DesktopRoute.CHARACTER_EDITOR -> CharacterEditorScreen(
                            controller = controller,
                            strings = strings,
                            initial = editingCharacter,
                            onBack = { route = DesktopRoute.VAULT },
                            onSavedAndChat = { route = DesktopRoute.CHAT }
                        )
                        DesktopRoute.PROVIDERS -> ProvidersScreen(controller, strings)
                        DesktopRoute.LOREBOOKS -> LorebooksScreen(controller, strings)
                        DesktopRoute.PERSONAS -> PersonasScreen(controller, strings)
                        DesktopRoute.STORIES -> StoriesScreen(controller, strings)
                        DesktopRoute.STORE -> BoxStoreScreen(controller, strings)
                        DesktopRoute.BACKUP -> BackupScreen(controller, strings)
                        DesktopRoute.SETTINGS -> SettingsScreen(controller, strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            if (expanded) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
