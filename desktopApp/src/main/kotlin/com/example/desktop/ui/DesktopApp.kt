package com.example.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.vm.DesktopAppState
import com.example.desktop.vm.DesktopSection
import com.example.ui.components.AppLogo
import com.example.ui.theme.AiRoleplayTheme

@Composable
fun DesktopApp(state: DesktopAppState) {
    val settings by state.settings.collectAsState()
    val section by state.selectedSection.collectAsState()
    val statusBanner by state.statusBanner.collectAsState()
    val errorBanner by state.errorBanner.collectAsState()
    val isEn = settings.appLanguage.equals("en", ignoreCase = true)

    AiRoleplayTheme(
        themeMode = settings.themeMode,
        accentColor = Color(settings.accentColorLong)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Desktop Navigation Rail
                DesktopNavRail(
                    selected = section,
                    isEn = isEn,
                    onSelect = { state.selectSection(it) }
                )

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Main Content Area
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Transient error / status banners
                    if (!errorBanner.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(errorBanner.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { state.clearError() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else if (!statusBanner.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(statusBanner.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { state.clearStatus() }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (section) {
                            DesktopSection.CHATS -> ChatsWorkspace(state, isEn)
                            DesktopSection.PERSONAS -> PersonasScreen(state, isEn)
                            DesktopSection.PROVIDERS -> ProvidersScreen(state, isEn)
                            DesktopSection.VAULT -> VaultRagScreen(state, isEn)
                            DesktopSection.DEBUG -> DebugConsoleScreen(state, isEn)
                            DesktopSection.SETTINGS -> SettingsScreen(state, isEn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopNavRail(
    selected: DesktopSection,
    isEn: Boolean,
    onSelect: (DesktopSection) -> Unit
) {
    Column(
        modifier = Modifier
            .width(78.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppLogo(size = 40.dp)
        Text(
            text = "KMP",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))

        RailNavItem(
            icon = Icons.Default.ChatBubbleOutline,
            label = if (isEn) "Chats" else "Чаты",
            active = selected == DesktopSection.CHATS,
            onClick = { onSelect(DesktopSection.CHATS) }
        )
        RailNavItem(
            icon = Icons.Default.PersonOutline,
            label = if (isEn) "Personas" else "Персоны",
            active = selected == DesktopSection.PERSONAS,
            onClick = { onSelect(DesktopSection.PERSONAS) }
        )
        RailNavItem(
            icon = Icons.Default.Hub,
            label = if (isEn) "API" else "Модели",
            active = selected == DesktopSection.PROVIDERS,
            onClick = { onSelect(DesktopSection.PROVIDERS) }
        )
        RailNavItem(
            icon = Icons.Default.LibraryBooks,
            label = if (isEn) "RAG" else "База",
            active = selected == DesktopSection.VAULT,
            onClick = { onSelect(DesktopSection.VAULT) }
        )
        RailNavItem(
            icon = Icons.Default.BugReport,
            label = if (isEn) "Debug" else "Логи",
            active = selected == DesktopSection.DEBUG,
            onClick = { onSelect(DesktopSection.DEBUG) }
        )

        Spacer(Modifier.weight(1f))

        RailNavItem(
            icon = Icons.Default.Settings,
            label = if (isEn) "Settings" else "Настр.",
            active = selected == DesktopSection.SETTINGS,
            onClick = { onSelect(DesktopSection.SETTINGS) }
        )
    }
}

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bg = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val fg = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.width(64.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = fg,
                maxLines = 1
            )
        }
    }
}
