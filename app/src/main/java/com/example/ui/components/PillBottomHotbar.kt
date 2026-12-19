package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.animateFloatAsState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

import com.example.data.datastore.UserSettings
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

data class HotbarItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun PillNavigationHotbar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    uiVariant: String = "vault_hub",
    hapticsEnabled: Boolean = true,
    animationMode: String = "spring",
    showVerityButton: Boolean = false,
    onOpenVerityGame: () -> Unit = {},
    showSnowCap: Boolean = false,
    userSettings: UserSettings? = null,
    backdrop: Backdrop? = LocalLiquidBackdrop.current
) {
    val context = LocalContext.current

    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val isLiquidGlass = userSettings?.liquidGlassEnabled == true && backdrop != null
    val glassStyle = userSettings?.let { rememberLiquidGlassStyle(it) }

    val items = remember(uiVariant, isEn) {
        if (uiVariant == "vault_hub") {
            listOf(
                HotbarItem(
                    route = "vault_general",
                    title = if (isEn) "Hub" else "Общее",
                    icon = Icons.Outlined.GridView
                ),
                HotbarItem(
                    route = "vault_chats",
                    title = if (isEn) "Chats" else "Чаты",
                    icon = Icons.Outlined.ChatBubbleOutline
                ),
                HotbarItem(
                    route = "personas",
                    title = if (isEn) "Personas" else "Персоны",
                    icon = Icons.Outlined.Person
                ),
                HotbarItem(
                    route = "providers",
                    title = if (isEn) "AI Keys" else "ИИ Ключи",
                    icon = Icons.Outlined.Key
                ),
                HotbarItem(
                    route = "settings",
                    title = if (isEn) "Settings" else "Настройки",
                    icon = Icons.Outlined.Settings
                )
            )
        } else {
            listOf(
                HotbarItem(
                    route = "characters",
                    title = if (isEn) "Chats" else "Чаты",
                    icon = Icons.Outlined.ChatBubbleOutline
                ),
                HotbarItem(
                    route = "personas",
                    title = if (isEn) "Personas" else "Персоны",
                    icon = Icons.Outlined.Person
                ),
                HotbarItem(
                    route = "providers",
                    title = if (isEn) "AI Keys" else "ИИ Ключи",
                    icon = Icons.Outlined.Key
                ),
                HotbarItem(
                    route = "settings",
                    title = if (isEn) "Settings" else "Настройки",
                    icon = Icons.Outlined.Settings
                )
            )
        }
    }

    if (isLiquidGlass && userSettings != null && glassStyle != null && backdrop != null) {
        LiquidGlassDraggableHotbar(
            items = items,
            currentRoute = currentRoute,
            onNavigate = onNavigate,
            userSettings = userSettings,
            glassStyle = glassStyle,
            backdrop = backdrop,
            hapticsEnabled = hapticsEnabled,
            showVerityButton = showVerityButton,
            onOpenVerityGame = onOpenVerityGame,
            showSnowCap = showSnowCap,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val hotbarShape = RoundedCornerShape(28.dp)
        val containerModifier = Modifier
            .wrapContentWidth()
            .height(56.dp)

        Box(contentAlignment = Alignment.Center) {
        Surface(
            shape = hotbarShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 10.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(
                width = 1.2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ),
            modifier = containerModifier
        ) {
            val density = LocalDensity.current
            val itemPositions = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

            val selectedIndex = remember(items, currentRoute) {
                val idx = items.indexOfFirst { it.route == currentRoute }
                if (idx >= 0) idx else 0
            }

            val targetCoords = itemPositions[selectedIndex]
            val targetLeftPx = targetCoords?.first ?: 0f
            val targetWidthPx = targetCoords?.second ?: 0f

            val animatedLeftPx by animateFloatAsState(
                targetValue = targetLeftPx,
                animationSpec = if (animationMode == "instant") androidx.compose.animation.core.snap() else spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "pillFloatLeft"
            )

            val animatedWidthPx by animateFloatAsState(
                targetValue = targetWidthPx,
                animationSpec = if (animationMode == "instant") androidx.compose.animation.core.snap() else spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "pillFloatWidth"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // Floating sliding pill indicator that smoothly glides underneath tabs
                if (animatedWidthPx > 0f) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = animatedLeftPx
                            }
                            .width(with(density) { animatedWidthPx.toDp() })
                            .height(44.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(22.dp),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            )
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(22.dp)
                            )
                    )
                }

                Row(
                    modifier = Modifier.wrapContentWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = currentRoute == item.route

                        val unselectedColor = if (isLiquidGlass && glassStyle != null) {
                            glassStyle.subtitleColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else unselectedColor,
                            animationSpec = if (animationMode == "instant") androidx.compose.animation.core.snap() else spring(stiffness = Spring.StiffnessMediumLow),
                            label = "pillContentColor"
                        )

                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .onGloballyPositioned { coordinates ->
                                    val pos = coordinates.positionInParent()
                                    val widthPx = coordinates.size.width.toFloat()
                                    itemPositions[index] = Pair(pos.x, widthPx)
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        HapticHelper.performLightHaptic(context, hapticsEnabled)
                                        onNavigate(item.route)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = if (isSelected) 14.dp else 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )

                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.title,
                                        color = contentColor,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showVerityButton,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    color = Color(0xFFEAB308).copy(alpha = 0.22f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    HapticHelper.performLightHaptic(context, hapticsEnabled)
                                    onOpenVerityGame()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.verity_normal),
                                contentDescription = "Игра Верити",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
        if (showSnowCap) {
            HotbarSnowCap(
                isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f,
                modifier = Modifier.matchParentSize()
            )
        }
        }
    }
}

@Composable
private fun LiquidGlassDraggableHotbar(
    items: List<HotbarItem>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    userSettings: UserSettings,
    glassStyle: LiquidGlassStyle,
    backdrop: Backdrop,
    hapticsEnabled: Boolean,
    showVerityButton: Boolean,
    onOpenVerityGame: () -> Unit,
    showSnowCap: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val tabsCount = items.size.coerceAtLeast(1)
    val maxIndex = (tabsCount - 1).coerceAtLeast(0)

    val selectedIndex = remember(items, currentRoute) {
        val idx = items.indexOfFirst { it.route == currentRoute }
        if (idx >= 0) idx else 0
    }

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnNavigate by rememberUpdatedState(onNavigate)
    val latestItems by rememberUpdatedState(items)

    val isLightTheme = glassStyle.isLight
    val rawPrimary = MaterialTheme.colorScheme.primary
    val accentColor = if (isLightTheme && rawPrimary.luminance() > 0.32f) {
        androidx.compose.ui.graphics.lerp(rawPrimary, Color(0xFF1E1B4B), 0.58f)
    } else {
        rawPrimary
    }
    val glassAlpha = userSettings.glassAlpha.coerceIn(0.15f, 0.95f)
    val baseContainerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = (0.34f * glassAlpha).coerceIn(0.14f, 0.55f))
    } else {
        Color(0xFF141820).copy(alpha = (0.40f * glassAlpha).coerceIn(0.18f, 0.62f))
    }
    val baseTabColor = if (isLightTheme) Color(0xFF151922) else Color(0xFFF3F6FA)

    val coroutineScope = rememberCoroutineScope()
    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)
    val touchSlopPx = with(density) { 5.dp.toPx() }

    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var downPositionX by remember { mutableFloatStateOf(0f) }
    var accumulatedDragX by remember { mutableFloatStateOf(0f) }
    var snappedFollowStarted by remember { mutableFloatStateOf(0f) }

    val dampedDragAnimation = remember(coroutineScope, tabsCount) {
        DampedDragAnimation(
            animationScope = coroutineScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..maxIndex.toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.44f,
            onDragStarted = { position ->
                downPositionX = position.x
                accumulatedDragX = 0f
                snappedFollowStarted = 0f
            },
            onDragStopped = {
                val targetIndex = if (accumulatedDragX > touchSlopPx) {
                    targetValue.roundToInt().coerceIn(0, maxIndex)
                } else {
                    val safeWidth = barWidthPx.coerceAtLeast(1f)
                    val ratio = if (isLtr) downPositionX / safeWidth else 1f - (downPositionX / safeWidth)
                    (ratio * tabsCount).toInt().coerceIn(0, maxIndex)
                }
                animateToValue(targetIndex.toFloat())
                if (targetIndex != latestSelectedIndex && targetIndex in latestItems.indices) {
                    HapticHelper.performLightHaptic(context, hapticsEnabled)
                    latestOnNavigate(latestItems[targetIndex].route)
                }
            },
            onDrag = { size, dragAmount ->
                accumulatedDragX += abs(dragAmount.x)
                val safeWidth = size.width.toFloat().coerceAtLeast(1f)
                val tabPx = (safeWidth / tabsCount.toFloat()).coerceAtLeast(1f)
                if (accumulatedDragX > touchSlopPx && snappedFollowStarted == 0f) {
                    snappedFollowStarted = 1f
                    // If the finger started outside the current thumb, bring the magnified glass bubble under the finger smoothly
                    val fingerSlot = (if (isLtr) downPositionX / tabPx else (safeWidth - downPositionX) / tabPx) - 0.5f
                    if (abs(fingerSlot - targetValue) > 0.75f) {
                        animateToValue(fingerSlot.coerceIn(0f, maxIndex.toFloat()))
                    }
                }
                val dir = if (isLtr) 1f else -1f
                updateValue(
                    (targetValue + (dragAmount.x / tabPx) * dir).coerceIn(0f, maxIndex.toFloat())
                )
            }
        )
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex in 0..maxIndex) {
            dampedDragAnimation.animateToValue(selectedIndex.toFloat())
        }
    }

    val interactiveHighlight = remember(coroutineScope, tabsCount) {
        InteractiveHighlight(
            animationScope = coroutineScope,
            position = { size, _ ->
                val tabW = size.width / tabsCount.toFloat().coerceAtLeast(1f)
                Offset(
                    if (isLtr) (dampedDragAnimation.value + 0.5f) * tabW
                    else size.width - (dampedDragAnimation.value + 0.5f) * tabW,
                    size.height / 2f
                )
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = true)
                .widthIn(max = 460.dp)
                .height(62.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier),
            contentAlignment = Alignment.CenterStart
        ) {
            val innerPadding = 4.dp
            val rowWidthDp = (maxWidth - innerPadding * 2).coerceAtLeast(1.dp)
            val tabWidthDp = rowWidthDp / tabsCount
            val tabWidthPx = with(density) { tabWidthDp.toPx() }
            val barShape = CircleShape

            // Layer 1: Floating Liquid Glass outer capsule + crisp neutral tabs
            Row(
                modifier = Modifier
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { barShape },
                        effects = {
                            if (!glassStyle.isBalancedQuality) vibrancy()
                            blur(glassStyle.blurRadiusDp.dp.toPx().coerceAtLeast(4f))
                            lens(
                                refractionHeight = (glassStyle.refractionHeightDp.dp.toPx() * 0.85f).coerceAtLeast(5f),
                                refractionAmount = (glassStyle.refractionAmountDp.dp.toPx() * 0.85f).coerceAtLeast(8f),
                                chromaticAberration = !glassStyle.isBalancedQuality && glassStyle.chromaticAberration && dampedDragAnimation.pressProgress > 0.05f
                            )
                        },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(baseContainerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .height(60.dp)
                    .fillMaxWidth()
                    .padding(horizontal = innerPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val restingProgress = (1f - dampedDragAnimation.pressProgress).coerceIn(0f, 1f)
                    val iconTint = if (isSelected) {
                        androidx.compose.ui.graphics.lerp(baseTabColor, accentColor, restingProgress * 0.85f)
                    } else {
                        baseTabColor.copy(alpha = 0.78f)
                    }
                    LiquidHotbarTabContent(
                        item = item,
                        tint = iconTint,
                        scaleProvider = {
                            lerp(1f, 1.1f, if (isSelected) restingProgress * 0.4f else 0f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Layer 2: Invisible offscreen backdrop capturing enlarged accent-tinted tabs so the glass thumb refracts & magnifies them
            Row(
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { barShape },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            if (!glassStyle.isBalancedQuality) vibrancy()
                            blur(glassStyle.blurRadiusDp.dp.toPx().coerceAtLeast(4f))
                            if (progress > 0.02f) {
                                lens(
                                    refractionHeight = 18.dp.toPx() * progress,
                                    refractionAmount = 18.dp.toPx() * progress,
                                    chromaticAberration = !glassStyle.isBalancedQuality && glassStyle.chromaticAberration
                                )
                            }
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress)
                        },
                        onDrawSurface = { drawRect(baseContainerColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .height(54.dp)
                    .fillMaxWidth()
                    .padding(horizontal = innerPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    LiquidHotbarTabContent(
                        item = item,
                        tint = accentColor,
                        scaleProvider = {
                            lerp(1f, 1.24f, dampedDragAnimation.pressProgress)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Layer 3: Draggable & magnifying Liquid Glass droplet thumb that balloons and refracts tabs underneath it
            Box(
                modifier = Modifier
                    .padding(horizontal = innerPadding)
                    .graphicsLayer {
                        val value = dampedDragAnimation.value
                        translationX = if (isLtr) {
                            value * tabWidthPx
                        } else {
                            (tabsCount - 1 - value) * tabWidthPx
                        }
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { barShape },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            lens(
                                refractionHeight = (2.dp.toPx() + 10.dp.toPx() * progress),
                                refractionAmount = (4.dp.toPx() + 14.dp.toPx() * progress),
                                depthEffect = !glassStyle.isBalancedQuality || progress > 0.05f,
                                chromaticAberration = progress > 0.05f
                            )
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = (0.35f + 0.65f * progress).coerceIn(0f, 1f))
                        },
                        shadow = {
                            val progress = dampedDragAnimation.pressProgress
                            if (progress > 0.02f && !glassStyle.isBalancedQuality) Shadow(alpha = progress) else null
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            if (progress > 0.02f && !glassStyle.isBalancedQuality) {
                                InnerShadow(
                                    radius = 8.dp * progress,
                                    alpha = progress
                                )
                            } else null
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val vel = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (vel * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (vel * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                color = if (isLightTheme) Color.Black.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.12f),
                                alpha = 1f - progress
                            )
                            drawRect(
                                color = accentColor.copy(alpha = if (isLightTheme) 0.13f else 0.16f),
                                alpha = (1f - progress) * 0.9f
                            )
                            drawRect(
                                color = if (isLightTheme) Color.White.copy(alpha = 0.18f * (1f - progress) + 0.14f * progress) else Color.Black.copy(alpha = 0.06f * progress),
                                blendMode = if (isLightTheme) BlendMode.Plus else BlendMode.SrcOver
                            )
                        }
                    )
                    .height(52.dp)
                    .width(tabWidthDp)
            )

            if (showSnowCap) {
                HotbarSnowCap(
                    isLightTheme = isLightTheme,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                            scaleX = scale
                            scaleY = scale
                        }
                )
            }
        }

        AnimatedVisibility(
            visible = showVerityButton,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .liquidGlassBackdrop(
                        userSettings = userSettings,
                        shape = CircleShape,
                        backdrop = backdrop,
                        enableShadow = true,
                        enableInnerShadow = true
                    )
                    .clip(CircleShape)
                    .clickable {
                        HapticHelper.performLightHaptic(context, hapticsEnabled)
                        onOpenVerityGame()
                    },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.verity_normal),
                    contentDescription = "Игра Верити",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun LiquidHotbarTabContent(
    item: HotbarItem,
    tint: Color,
    scaleProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .graphicsLayer {
                val scale = scaleProvider()
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HotbarSnowCap(
    isLightTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 40f || h <= 16f) return@Canvas

        val radius = (h * 0.5f).coerceAtMost(w * 0.5f)
        // Snow slides off slopes steeper than ~48° on curved capsule shoulders
        val maxSlopeSin = 0.74f
        val shoulderSpan = radius * maxSlopeSin
        val xMin = (radius - shoulderSpan).coerceAtLeast(1f)
        val xMax = (w - radius + shoulderSpan).coerceAtMost(w - 1f)
        val span = (xMax - xMin).coerceAtLeast(1f)

        val maxDrift = 4.2.dp.toPx()
        val maxInnerOverlap = 1.6.dp.toPx()
        val steps = 96

        fun pillRimY(x: Float): Float {
            val dx = when {
                x < radius -> radius - x
                x > w - radius -> x - (w - radius)
                else -> 0f
            }
            if (dx <= 0f) return 0f
            val dy = sqrt((radius * radius - dx * dx).coerceAtLeast(0f))
            return radius - dy
        }

        fun slopeTaper(x: Float): Float {
            val dx = when {
                x < radius -> radius - x
                x > w - radius -> x - (w - radius)
                else -> 0f
            }
            if (dx <= 0f) return 1f
            val u = (dx / shoulderSpan).coerceIn(0f, 1f)
            return (1f - u * u).pow(1.45f)
        }

        val topPoints = ArrayList<Offset>(steps + 1)
        val bottomPoints = ArrayList<Offset>(steps + 1)

        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = xMin + span * t
            val rimY = pillRimY(x)
            val taper = slopeTaper(x)
            val ripple = 0.55f +
                0.24f * sin(t * 22f) +
                0.14f * sin(t * 46f + 1.1f) +
                0.07f * cos(t * 82f)
            val driftH = (maxDrift * taper * ripple).coerceAtLeast(0f)
            val overlap = maxInnerOverlap * taper.pow(0.6f)
            topPoints.add(Offset(x, rimY - driftH))
            bottomPoints.add(Offset(x, rimY + overlap))
        }

        val path = Path().apply {
            moveTo(topPoints.first().x, topPoints.first().y)
            for (i in 1 until topPoints.size) {
                lineTo(topPoints[i].x, topPoints[i].y)
            }
            for (i in bottomPoints.indices.reversed()) {
                lineTo(bottomPoints[i].x, bottomPoints[i].y)
            }
            close()
        }

        val shoulderDrop = radius * (1f - sqrt(1f - maxSlopeSin * maxSlopeSin))
        val snowBrush = Brush.verticalGradient(
            colors = if (isLightTheme) {
                listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.98f),
                    Color(0xFFD6E6FA).copy(alpha = 0.92f)
                )
            } else {
                listOf(
                    Color(0xFFF6FAFF).copy(alpha = 0.96f),
                    Color(0xFFCDE0F8).copy(alpha = 0.88f)
                )
            },
            startY = -maxDrift,
            endY = shoulderDrop + maxInnerOverlap
        )
        drawPath(path = path, brush = snowBrush)

        drawPath(
            path = path,
            color = if (isLightTheme) Color(0xFF8AAAD4).copy(alpha = 0.55f) else Color(0xFFA8C6EC).copy(alpha = 0.34f),
            style = Stroke(width = 0.75.dp.toPx())
        )
    }
}
