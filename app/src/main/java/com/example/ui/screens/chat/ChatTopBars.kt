package com.example.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.UserPersonaEntity
import com.example.ui.components.AvatarImage
import com.example.ui.components.ChatCustomIcons
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.liquidGlassBackdrop

@Composable
private fun LiquidGlassTopBarContainer(
    userSettings: UserSettings?,
    content: @Composable (effectiveContainerColor: Color) -> Unit
) {
    val backdrop = LocalLiquidBackdrop.current
    val isLiquid = userSettings?.liquidGlassEnabled == true && backdrop != null
    if (isLiquid && userSettings != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassBackdrop(
                    userSettings = userSettings,
                    shape = RoundedCornerShape(0.dp),
                    backdrop = backdrop,
                    blurScale = 0.9f,
                    refractionScale = 0.45f,
                    enableShadow = false
                )
        ) {
            content(Color.Transparent)
        }
    } else {
        content(Color.Unspecified)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DeepSeekTopBar(
    glassBg: Color,
    glassContentColor: Color,
    onBack: () -> Unit,
    onMenuClick: () -> Unit,
    onNewChatClick: () -> Unit,
    userSettings: UserSettings? = null
) {
    LiquidGlassTopBarContainer(userSettings) { overrideBg ->
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (overrideBg == Color.Transparent) Color.Transparent else glassBg,
            navigationIconContentColor = glassContentColor,
            actionIconContentColor = glassContentColor
        ),
        title = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = onMenuClick,
                        onDoubleClick = onMenuClick
                    )
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                ChatCustomIcons.TwoLines(color = glassContentColor.copy(alpha = 0.90f))
            }
        },
        actions = {
            IconButton(onClick = onNewChatClick) {
                Icon(
                    imageVector = Icons.Outlined.Create,
                    contentDescription = "New Chat",
                    tint = glassContentColor.copy(alpha = 0.86f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Menu",
                    tint = glassContentColor.copy(alpha = 0.86f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GeminiTopBar(
    glassBg: Color,
    glassContentColor: Color,
    onBack: () -> Unit,
    onMenuClick: () -> Unit,
    onPenClick: () -> Unit = onMenuClick,
    onPersonaClick: () -> Unit,
    onOpenProviderPicker: () -> Unit,
    activeProviderName: String,
    effectivePersona: UserPersonaEntity?,
    userSettings: UserSettings? = null
) {
    LiquidGlassTopBarContainer(userSettings) { overrideBg ->
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (overrideBg == Color.Transparent) Color.Transparent else glassBg,
            titleContentColor = glassContentColor,
            navigationIconContentColor = glassContentColor,
            actionIconContentColor = glassContentColor
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { onOpenProviderPicker() },
                        onLongClick = onMenuClick,
                        onDoubleClick = onMenuClick
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = activeProviderName.ifBlank { "Gemini" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = glassContentColor
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = glassContentColor.copy(alpha = 0.75f)
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                // Two horizontal parallel lines matching Gemini screenshot
                ChatCustomIcons.TwoLines(color = glassContentColor)
            }
        },
        actions = {
            IconButton(onClick = onPenClick) {
                // Sparkle stylus / pen icon matching Gemini screenshot
                ChatCustomIcons.GeminiPenSparkle(color = glassContentColor)
            }
            IconButton(onClick = onPersonaClick) {
                if (!effectivePersona?.avatarUri.isNullOrBlank()) {
                    AvatarImage(
                        uri = effectivePersona!!.avatarUri,
                        size = 32.dp,
                        modifier = Modifier.clip(CircleShape),
                        contentDescription = null,
                        frameUri = ""
                    )
                } else {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = "Persona",
                        modifier = Modifier.size(28.dp),
                        tint = glassContentColor.copy(alpha = 0.86f)
                    )
                }
            }
        }
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CharacterAiTopBar(
    character: CharacterEntity,
    glassBg: Color,
    glassContentColor: Color,
    onBack: () -> Unit,
    onMenuClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPersonaClick: () -> Unit,
    effectivePersona: UserPersonaEntity?,
    userSettings: UserSettings? = null
) {
    LiquidGlassTopBarContainer(userSettings) { overrideBg ->
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (overrideBg == Color.Transparent) Color.Transparent else glassBg,
            titleContentColor = glassContentColor,
            navigationIconContentColor = glassContentColor,
            actionIconContentColor = glassContentColor
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = { onPersonaClick() },
                        onLongClick = onMenuClick,
                        onDoubleClick = onMenuClick
                    )
            ) {
                if (character.avatarUri.isNotBlank()) {
                    AvatarImage(
                        uri = character.avatarUri,
                        size = 36.dp,
                        modifier = Modifier.clip(CircleShape),
                        contentDescription = null,
                        frameUri = ""
                    )
                } else {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                        tint = glassContentColor.copy(alpha = 0.86f)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = character.uiName.ifBlank { "имя бота" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = glassContentColor
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "Back",
                    tint = glassContentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        actions = {
            IconButton(onClick = onHistoryClick) {
                // Tilted book with ribbon bookmark icon
                ChatCustomIcons.CaiBook(color = glassContentColor.copy(alpha = 0.88f))
            }
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Menu",
                    tint = glassContentColor.copy(alpha = 0.88f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun JanitorAiTopBar(
    character: CharacterEntity,
    glassBg: Color,
    glassContentColor: Color,
    onBack: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenProviderPicker: () -> Unit,
    userSettings: UserSettings? = null
) {
    LiquidGlassTopBarContainer(userSettings) { overrideBg ->
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (overrideBg == Color.Transparent) Color.Transparent else glassBg,
            titleContentColor = glassContentColor,
            navigationIconContentColor = glassContentColor,
            actionIconContentColor = glassContentColor
        ),
        title = {
            Text(
                text = character.uiName.ifBlank { "имя бота" },
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = glassContentColor,
                modifier = Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = onMenuClick,
                    onDoubleClick = onMenuClick
                )
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = glassContentColor, modifier = Modifier.size(28.dp))
            }
        },
        actions = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(CircleShape)
                    .clickable { onOpenProviderPicker() }
            ) {
                Text(
                    text = "untitled",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Menu",
                    tint = glassContentColor.copy(alpha = 0.88f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    )
    }
}
