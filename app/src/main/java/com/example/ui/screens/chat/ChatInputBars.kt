package com.example.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.UserPersonaEntity
import com.example.ui.components.AvatarImage
import com.example.ui.components.ChatCustomIcons
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.liquidGlassBackdrop
import com.example.ui.components.rememberLiquidGlassStyle

@Composable
fun DeepSeekInputBar(
    inputText: TextFieldValue,
    onInputTextChange: (TextFieldValue) -> Unit,
    activeProviderName: String,
    reasoningLevelName: String,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onProviderClick: () -> Unit,
    onReasoningClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isAITyping: Boolean,
    onStopGeneration: () -> Unit,
    userSettings: UserSettings? = null
) {
    val backdrop = LocalLiquidBackdrop.current
    val isLiquid = userSettings?.liquidGlassEnabled == true && backdrop != null
    val glassStyle = userSettings?.let { rememberLiquidGlassStyle(it) }
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f || glassStyle?.isLight == true
    val primaryText = if (isLiquid && glassStyle != null) glassStyle.contentColor else colorScheme.onSurface
    val secondaryText = if (isLiquid && glassStyle != null) glassStyle.subtitleColor else colorScheme.onSurfaceVariant
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
    val capsuleShape = RoundedCornerShape(26.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .then(
                if (isLiquid && userSettings != null) {
                    Modifier.liquidGlassBackdrop(
                        userSettings = userSettings,
                        shape = capsuleShape,
                        backdrop = backdrop,
                        enableShadow = true
                    )
                } else Modifier
            ),
        shape = capsuleShape,
        color = if (isLiquid) Color.Transparent else colorScheme.surface.copy(alpha = 0.96f),
        border = if (isLiquid) null else BorderStroke(0.5.dp, hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputTextChange,
                placeholder = {
                    Text(
                        text = "Сообщение...",
                        fontSize = 15.sp,
                        color = secondaryText.copy(alpha = 0.78f)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp, max = 108.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText,
                    cursorColor = colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Theme-unified iOS-style subtle capsule chips (no hardcoded blue neon)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.72f else 0.60f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onReasoningClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChatCustomIcons.DeepSeekAtom(
                                size = 14.dp,
                                color = secondaryText
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = reasoningLevelName.ifBlank { "Рассуждение" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = primaryText.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primary.copy(alpha = if (isLight) 0.14f else 0.16f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onProviderClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChatCustomIcons.GeminiSpark(
                                size = 12.dp,
                                color = colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activeProviderName.ifBlank { "AI" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Right action buttons: clean attach + circular send/voice/stop
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onAttachClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Прикрепить",
                            tint = secondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    when {
                        isAITyping -> {
                            Surface(
                                onClick = onStopGeneration,
                                shape = CircleShape,
                                color = colorScheme.errorContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Стоп",
                                        tint = colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        inputText.text.isNotBlank() -> {
                            Surface(
                                onClick = onSend,
                                shape = CircleShape,
                                color = colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Отправить",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            IconButton(
                                onClick = onVoiceClick,
                                modifier = Modifier.size(34.dp)
                            ) {
                                ChatCustomIcons.DeepSeekVoice(
                                    size = 21.dp,
                                    color = primaryText.copy(alpha = 0.85f)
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
fun GeminiInputBar(
    character: CharacterEntity,
    inputText: TextFieldValue,
    onInputTextChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isAITyping: Boolean,
    onStopGeneration: () -> Unit,
    userSettings: UserSettings? = null
) {
    val backdrop = LocalLiquidBackdrop.current
    val isLiquid = userSettings?.liquidGlassEnabled == true && backdrop != null
    val glassStyle = userSettings?.let { rememberLiquidGlassStyle(it) }
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f || glassStyle?.isLight == true
    val primaryText = if (isLiquid && glassStyle != null) glassStyle.contentColor else colorScheme.onSurface
    val secondaryText = if (isLiquid && glassStyle != null) glassStyle.subtitleColor else colorScheme.onSurfaceVariant
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .then(
                if (isLiquid && userSettings != null) {
                    Modifier.liquidGlassBackdrop(
                        userSettings = userSettings,
                        shape = CircleShape,
                        backdrop = backdrop,
                        enableShadow = true
                    )
                } else Modifier
            ),
        shape = CircleShape,
        color = if (isLiquid) Color.Transparent else colorScheme.surface.copy(alpha = 0.96f),
        border = if (isLiquid) null else BorderStroke(0.5.dp, hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onAttachClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add",
                    tint = secondaryText,
                    modifier = Modifier.size(22.dp)
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = onInputTextChange,
                placeholder = {
                    Text(
                        text = "Спросить ${character.uiName.ifBlank { "имя бота" }}",
                        fontSize = 15.sp,
                        color = secondaryText.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp, max = 100.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText,
                    cursorColor = colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.width(4.dp))

            when {
                isAITyping -> {
                    Surface(
                        onClick = onStopGeneration,
                        shape = CircleShape,
                        color = colorScheme.errorContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop",
                                tint = colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                inputText.text.isNotBlank() -> {
                    Surface(
                        onClick = onSend,
                        shape = CircleShape,
                        color = colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Send",
                                tint = colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                else -> {
                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MicNone,
                            contentDescription = "Voice",
                            tint = primaryText.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterAiInputBar(
    inputText: TextFieldValue,
    onInputTextChange: (TextFieldValue) -> Unit,
    effectivePersona: UserPersonaEntity?,
    onPersonaClick: () -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onVoiceClick: () -> Unit,
    isAITyping: Boolean,
    onStopGeneration: () -> Unit,
    useMaterial3: Boolean,
    userSettings: UserSettings? = null
) {
    val backdrop = LocalLiquidBackdrop.current
    val isLiquid = userSettings?.liquidGlassEnabled == true && backdrop != null
    val glassStyle = userSettings?.let { rememberLiquidGlassStyle(it) }
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f || glassStyle?.isLight == true
    val primaryText = if (isLiquid && glassStyle != null) glassStyle.contentColor else colorScheme.onSurface
    val secondaryText = if (isLiquid && glassStyle != null) glassStyle.subtitleColor else colorScheme.onSurfaceVariant
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
    val caiShape = RoundedCornerShape(26.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Main Input Pill Capsule (keeps full Liquid Glass)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (isLiquid && userSettings != null) {
                            Modifier.liquidGlassBackdrop(
                                userSettings = userSettings,
                                shape = caiShape,
                                backdrop = backdrop,
                                enableShadow = true
                            )
                        } else Modifier
                    ),
                shape = caiShape,
                color = if (isLiquid) Color.Transparent else colorScheme.surface.copy(alpha = 0.96f),
                border = if (isLiquid) null else BorderStroke(0.5.dp, hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp, end = 6.dp)
                            .clip(CircleShape)
                            .clickable { onPersonaClick() }
                    ) {
                        if (!effectivePersona?.avatarUri.isNullOrBlank()) {
                            AvatarImage(
                                uri = effectivePersona!!.avatarUri,
                                size = 30.dp,
                                modifier = Modifier.clip(CircleShape),
                                contentDescription = null,
                                frameUri = ""
                            )
                        } else {
                            Icon(
                                Icons.Outlined.AccountCircle,
                                contentDescription = "Persona",
                                modifier = Modifier.size(28.dp),
                                tint = secondaryText
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = onInputTextChange,
                        placeholder = {
                            Text(
                                text = "Сообщение...",
                                fontSize = 14.5.sp,
                                color = secondaryText.copy(alpha = 0.78f)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp, max = 96.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = primaryText,
                            unfocusedTextColor = primaryText,
                            cursorColor = colorScheme.primary
                        )
                    )

                    IconButton(
                        onClick = onAttachClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = "Photo",
                            tint = secondaryText,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Default.MicNone,
                            contentDescription = "Mic",
                            tint = secondaryText,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Round Send Action Button (Liquid Glass in glass mode, clean accent when active)
            val hasText = inputText.text.isNotBlank()
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .then(
                        if (isLiquid && userSettings != null && !hasText && !isAITyping) {
                            Modifier.liquidGlassBackdrop(
                                userSettings = userSettings,
                                shape = CircleShape,
                                backdrop = backdrop,
                                enableShadow = true
                            )
                        } else Modifier
                    )
                    .clip(CircleShape)
                    .clickable {
                        if (isAITyping) onStopGeneration() else onSend()
                    },
                shape = CircleShape,
                color = when {
                    isAITyping -> colorScheme.errorContainer
                    hasText -> colorScheme.primary
                    isLiquid -> Color.Transparent
                    else -> colorScheme.surface.copy(alpha = 0.96f)
                },
                border = if (isLiquid || hasText || isAITyping) null else BorderStroke(0.5.dp, hairline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        isAITyping -> Icon(
                            Icons.Rounded.Stop,
                            contentDescription = "Stop",
                            tint = colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        hasText -> Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Send",
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        else -> ChatCustomIcons.CaiDoubleChevron(
                            size = 18.dp,
                            color = primaryText.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JanitorAiInputBar(
    inputText: TextFieldValue,
    onInputTextChange: (TextFieldValue) -> Unit,
    reasoningLevelName: String,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onReasoningClick: () -> Unit,
    isAITyping: Boolean,
    onStopGeneration: () -> Unit,
    userSettings: UserSettings? = null
) {
    val backdrop = LocalLiquidBackdrop.current
    val isLiquid = userSettings?.liquidGlassEnabled == true && backdrop != null
    val glassStyle = userSettings?.let { rememberLiquidGlassStyle(it) }
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f || glassStyle?.isLight == true
    val primaryText = if (isLiquid && glassStyle != null) glassStyle.contentColor else colorScheme.onSurface
    val secondaryText = if (isLiquid && glassStyle != null) glassStyle.subtitleColor else colorScheme.onSurfaceVariant
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
    val janitorShape = RoundedCornerShape(26.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left (+) button (keeps full Liquid Glass)
        Surface(
            modifier = Modifier
                .size(42.dp)
                .then(
                    if (isLiquid && userSettings != null) {
                        Modifier.liquidGlassBackdrop(
                            userSettings = userSettings,
                            shape = CircleShape,
                            backdrop = backdrop,
                            enableShadow = true
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .clickable { onAttachClick() },
            shape = CircleShape,
            color = if (isLiquid) Color.Transparent else colorScheme.surface.copy(alpha = 0.96f),
            border = if (isLiquid) null else BorderStroke(0.5.dp, hairline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Add",
                    tint = primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Center Input capsule (keeps full Liquid Glass)
        Surface(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (isLiquid && userSettings != null) {
                        Modifier.liquidGlassBackdrop(
                            userSettings = userSettings,
                            shape = janitorShape,
                            backdrop = backdrop,
                            enableShadow = true
                        )
                    } else Modifier
                ),
            shape = janitorShape,
            color = if (isLiquid) Color.Transparent else colorScheme.surface.copy(alpha = 0.96f),
            border = if (isLiquid) null else BorderStroke(0.5.dp, hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    placeholder = {
                        Text(
                            text = "Сообщение...",
                            fontSize = 14.5.sp,
                            color = secondaryText.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp, max = 96.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText,
                        cursorColor = colorScheme.primary
                    )
                )

                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onReasoningClick() },
                    shape = CircleShape,
                    color = colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.72f else 0.60f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ChatCustomIcons.JanitorGauge(
                            size = 18.dp,
                            color = primaryText.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right Send / Stop button in theme accent
        Surface(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable {
                    if (isAITyping) onStopGeneration() else onSend()
                },
            shape = CircleShape,
            color = if (isAITyping) colorScheme.errorContainer else colorScheme.primary
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isAITyping) {
                    Icon(
                        Icons.Rounded.Stop,
                        contentDescription = "Stop",
                        tint = colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Send",
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
