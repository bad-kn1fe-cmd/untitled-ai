package com.example.ui.screens.personas

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.UserPersonaEntity
import com.example.ui.components.AppAsyncImage
import com.example.ui.components.AvatarImage
import com.example.ui.studio.studioElement

@Composable
fun UserPersonaScreen(
    personas: List<UserPersonaEntity>,
    activePersona: UserPersonaEntity?,
    onSavePersona: (UserPersonaEntity) -> Unit,
    onSelectPersona: (Long) -> Unit,
    onDeletePersona: (UserPersonaEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPersona by remember { mutableStateOf<UserPersonaEntity?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)

    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f
    val screenBg = if (isLight) Color(0xFFF2F2F7) else colorScheme.background
    val cardBg = if (isLight) Color.White else colorScheme.surface
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else colorScheme.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = colorScheme.primary
    val accentTextColor = if (isLight && rawPrimary.luminance() > 0.34f) {
        lerp(rawPrimary, Color(0xFF09090B), 0.60f)
    } else {
        rawPrimary
    }
    val accentFillColor = if (isLight && rawPrimary.luminance() > 0.38f) {
        lerp(rawPrimary, Color(0xFF18181B), 0.54f)
    } else {
        rawPrimary
    }
    val onAccentFillColor = if (accentFillColor.luminance() > 0.42f) Color(0xFF09090B) else Color.White

    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusBarTop + 60.dp

    val openNewPersonaEditor = {
        editingPersona = UserPersonaEntity(
            name = "",
            avatarUri = "drawable://avatar_app_dark",
            age = 22,
            gender = if (isEn) "Male" else "Мужской",
            isSelected = personas.isEmpty()
        )
        isCreatingNew = true
    }

    Surface(
        color = screenBg,
        contentColor = primaryLabel,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle atmospheric glow from the top in theme accent
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(
                                accentFillColor.copy(alpha = if (isLight) 0.08f else 0.10f),
                                accentFillColor.copy(alpha = if (isLight) 0.03f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 1.15f
                        )
                        onDrawBehind { drawRect(glowBrush) }
                    }
            )

            if (personas.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = headerHeightDp, bottom = 100.dp + navBarBottom)
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(accentFillColor.copy(alpha = if (isLight) 0.12f else 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Face,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = accentTextColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isEn) "No personas yet" else "Пока нет персон",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryLabel
                        )
                        Text(
                            text = if (isEn) "Add your name and style so characters know who they are talking to." else "Добавь имя и пару деталей — персонажи будут учитывать их в диалоге.",
                            fontSize = 13.5.sp,
                            color = secondaryLabel,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = openNewPersonaEditor,
                            shape = CircleShape,
                            color = accentFillColor
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = onAccentFillColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Create persona" else "Создать персону",
                                    color = onAccentFillColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = headerHeightDp + 8.dp,
                        bottom = 128.dp + navBarBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(personas, key = { it.id }) { persona ->
                        val isActive = persona.isSelected || (activePersona?.id == persona.id)
                        UserPersonaCard(
                            persona = persona,
                            isActive = isActive,
                            isLight = isLight,
                            cardBg = cardBg,
                            hairlineBorder = hairlineBorder,
                            primaryLabel = primaryLabel,
                            secondaryLabel = secondaryLabel,
                            accentTextColor = accentTextColor,
                            accentFillColor = accentFillColor,
                            onAccentFillColor = onAccentFillColor,
                            onSelect = { onSelectPersona(persona.id) },
                            onEdit = {
                                editingPersona = persona
                                isCreatingNew = false
                            },
                            onDelete = { onDeletePersona(persona) },
                            canDelete = personas.size > 1
                        )
                    }

                    item(key = "personas_indie_footer") {
                        Text(
                            text = if (isEn) {
                                "Your persona defines who you are in every story — name, look, and character."
                            } else {
                                "Персона — твоё альтер эго: от её имени, внешности и характера строится каждый диалог."
                            },
                            color = secondaryLabel.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Floating header matching VaultHub & Chats tabs (measured before statusBarsPadding)
            val edgeFadeBrush = remember(screenBg) {
                Brush.verticalGradient(
                    colors = listOf(screenBg, screenBg.copy(alpha = 0.92f), Color.Transparent)
                )
            }
            Row(
                modifier = Modifier
                    .studioElement("personas_top_bar")
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(edgeFadeBrush)
                    .onGloballyPositioned { coords ->
                        if (coords.size.height > 0 && coords.size.height != headerHeightPx) {
                            headerHeightPx = coords.size.height
                        }
                    }
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = cardBg.copy(alpha = if (isLight) 0.90f else 0.86f),
                        border = BorderStroke(0.75.dp, hairlineBorder),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBackIosNew,
                                contentDescription = if (isEn) "Back" else "Назад",
                                tint = primaryLabel,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isEn) "Personas" else "Персоны",
                        color = primaryLabel,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                }

                Surface(
                    onClick = openNewPersonaEditor,
                    shape = CircleShape,
                    color = accentFillColor,
                    modifier = Modifier
                        .studioElement("personas_add_btn")
                        .size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isEn) "Create Persona" else "Создать персону",
                            tint = onAccentFillColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    editingPersona?.let { personaToEdit ->
        UserPersonaEditorDialog(
            persona = personaToEdit,
            isNew = isCreatingNew,
            onDismiss = { editingPersona = null },
            onSave = { updated ->
                onSavePersona(updated)
                editingPersona = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UserPersonaCard(
    persona: UserPersonaEntity,
    isActive: Boolean,
    isLight: Boolean,
    cardBg: Color,
    hairlineBorder: Color,
    primaryLabel: Color,
    secondaryLabel: Color,
    accentTextColor: Color,
    accentFillColor: Color,
    onAccentFillColor: Color,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean,
    modifier: Modifier = Modifier
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    var showMenu by remember { mutableStateOf(false) }

    val hasArt = persona.avatarUri.isNotBlank() && !persona.avatarUri.startsWith("drawable://")

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(
                width = if (isActive) 1.dp else 0.5.dp,
                color = if (isActive) accentFillColor.copy(alpha = 0.55f) else hairlineBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .combinedClickable(
                    onClick = onSelect,
                    onLongClick = { showMenu = true }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Warm atmospheric artwork glow from persona avatar on the left + crisp scrim under text
                if (hasArt) {
                    AppAsyncImage(
                        model = persona.avatarUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = if (isLight) 0.35f else 0.55f }
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(18.dp)
                                } else Modifier
                            )
                    )
                    val scrim = if (isLight) Color.White else lerp(cardBg, Color.Black, 0.12f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.00f to scrim.copy(alpha = if (isLight) 0.45f else 0.28f),
                                    0.32f to scrim.copy(alpha = if (isLight) 0.88f else 0.78f),
                                    1.00f to scrim.copy(alpha = if (isLight) 0.96f else 0.90f)
                                )
                            )
                    )
                } else if (isActive) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accentFillColor.copy(alpha = if (isLight) 0.10f else 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .border(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) accentFillColor else hairlineBorder,
                                shape = CircleShape
                            )
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarImage(
                            uri = persona.avatarUri,
                            contentDescription = persona.name,
                            size = 50.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = persona.name.ifBlank { if (isEn) "Unnamed" else "Без имени" },
                                color = primaryLabel,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            if (isActive) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentFillColor
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = onAccentFillColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isEn) "Active" else "Активна",
                                            color = onAccentFillColor,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val meta = buildList {
                            add(if (isEn) "${persona.age} y/o" else "${persona.age} лет")
                            if (persona.gender.isNotBlank()) add(persona.gender)
                        }.joinToString(" · ")

                        Text(
                            text = meta,
                            color = accentTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )

                        val summary = persona.shortDescription.ifBlank {
                            listOfNotNull(
                                persona.appearance.takeIf { it.isNotBlank() },
                                persona.personality.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                        }
                        if (summary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = summary,
                                color = secondaryLabel,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = if (isEn) "Actions" else "Действия",
                            tint = secondaryLabel,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = cardBg.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(0.75.dp, hairlineBorder)
        ) {
            if (!isActive) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isEn) "Set active" else "Сделать активной",
                            color = primaryLabel,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = accentTextColor,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onSelect()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEn) "Edit" else "Редактировать",
                        color = primaryLabel,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = secondaryLabel,
                        modifier = Modifier.size(19.dp)
                    )
                },
                onClick = {
                    showMenu = false
                    onEdit()
                },
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            if (canDelete) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isEn) "Delete" else "Удалить",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onDelete()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
fun UserPersonaEditorDialog(
    persona: UserPersonaEntity,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserPersonaEntity) -> Unit
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    var name by remember { mutableStateOf(persona.name) }
    var avatarUri by remember { mutableStateOf(persona.avatarUri) }
    var age by remember { mutableIntStateOf(persona.age) }
    var gender by remember { mutableStateOf(persona.gender) }
    var shortDescription by remember { mutableStateOf(persona.shortDescription) }
    var appearance by remember { mutableStateOf(persona.appearance) }
    var personality by remember { mutableStateOf(persona.personality) }
    var habits by remember { mutableStateOf(persona.habits) }
    var likes by remember { mutableStateOf(persona.likes) }
    var dislikes by remember { mutableStateOf(persona.dislikes) }
    var isSelected by remember { mutableStateOf(persona.isSelected) }

    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
    val fieldShape = RoundedCornerShape(16.dp)

    val context = androidx.compose.ui.platform.LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val base64 = com.example.util.ImageStorageHelper.uriToBase64(context, uri)
            avatarUri = base64 ?: uri.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colorScheme.surface,
            border = BorderStroke(0.75.dp, hairline),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNew) {
                            if (isEn) "New Persona" else "Новая персона"
                        } else {
                            if (isEn) "Edit Persona" else "Редактирование"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isEn) "Close" else "Закрыть",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Identity Header Preview
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.55f else 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            AvatarImage(uri = avatarUri, contentDescription = name, size = 60.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name.trim().ifBlank { if (isEn) "Traveler" else "Странник" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildList {
                                        add(if (isEn) "$age y/o" else "$age лет")
                                        if (gender.isNotBlank()) add(gender.trim())
                                    }.joinToString(" · "),
                                    fontSize = 12.sp,
                                    color = colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    onClick = { photoPickerLauncher.launch("image/*") },
                                    shape = CircleShape,
                                    color = colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoLibrary,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (isEn) "Change photo" else "Выбрать фото",
                                            color = colorScheme.primary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isEn) "Name" else "Имя") },
                        placeholder = { Text(if (isEn) "e.g. Alex, Rain" else "Например: Александр, Рейн") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = fieldShape
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = age.toString(),
                            onValueChange = { age = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 20 },
                            label = { Text(if (isEn) "Age" else "Возраст") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = fieldShape
                        )

                        OutlinedTextField(
                            value = gender,
                            onValueChange = { gender = it },
                            label = { Text(if (isEn) "Gender" else "Пол") },
                            placeholder = { Text(if (isEn) "Male/Female" else "Муж/Жен") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = fieldShape
                        )
                    }

                    OutlinedTextField(
                        value = shortDescription,
                        onValueChange = { shortDescription = it },
                        label = { Text(if (isEn) "Role / Short description" else "Роль / Краткое описание") },
                        placeholder = { Text(if (isEn) "e.g. Architecture student, wanderer" else "Например: Студент, напарник, странник") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = appearance,
                        onValueChange = { appearance = it },
                        label = { Text(if (isEn) "Appearance" else "Внешность") },
                        placeholder = { Text(if (isEn) "Height, hair & eye color, clothes..." else "Рост, волосы, глаза, стиль одежды...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = personality,
                        onValueChange = { personality = it },
                        label = { Text(if (isEn) "Personality" else "Характер") },
                        placeholder = { Text(if (isEn) "Calm, sarcastic, caring..." else "Спокойный, саркастичный, заботливый...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = habits,
                        onValueChange = { habits = it },
                        label = { Text(if (isEn) "Habits & quirks" else "Привычки и детали") },
                        placeholder = { Text(if (isEn) "Coffee in the morning..." else "Кофе по утрам, крутит кольцо...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = likes,
                        onValueChange = { likes = it },
                        label = { Text(if (isEn) "Likes" else "Что любит") },
                        placeholder = { Text(if (isEn) "Music, rain, books..." else "Музыка, дождь, книги...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = dislikes,
                        onValueChange = { dislikes = it },
                        label = { Text(if (isEn) "Dislikes" else "Что не любит") },
                        placeholder = { Text(if (isEn) "Loud noise, cold..." else "Шум, холод...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = fieldShape
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.45f else 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isSelected = !isSelected }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (isEn) "Set as default persona" else "Использовать по умолчанию",
                                fontSize = 14.sp,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = isSelected,
                                onCheckedChange = { isSelected = it }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = CircleShape
                    ) {
                        Text(if (isEn) "Cancel" else "Отмена")
                    }

                    Button(
                        onClick = {
                            val defaultName = if (isEn) "Traveler" else "Странник"
                            val saved = persona.copy(
                                name = name.trim().ifBlank { defaultName },
                                avatarUri = avatarUri,
                                age = age.coerceIn(1, 999),
                                gender = gender.trim(),
                                shortDescription = shortDescription.trim(),
                                appearance = appearance.trim(),
                                personality = personality.trim(),
                                habits = habits.trim(),
                                likes = likes.trim(),
                                dislikes = dislikes.trim(),
                                isSelected = isSelected
                            )
                            onSave(saved)
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        )
                    ) {
                        Text(if (isEn) "Save" else "Сохранить", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
