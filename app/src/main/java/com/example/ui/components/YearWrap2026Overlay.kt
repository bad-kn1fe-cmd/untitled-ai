package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.YearWrap2026Stats
import com.example.util.YearWrapStatsCollector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class YearWrapStage {
    TRAPDOOR_IDLE,
    GNOME_FALLING,
    GNOME_DIALOGUE,
    GNOME_REVEAL_CARDS,
    CURTAINS_CLOSING,
    PRESENTATION,
    CURTAINS_OPENING
}

@Composable
fun YearWrapReplayButton(
    appLanguage: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = appLanguage == "en"
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colorScheme.surface.copy(alpha = if (isLight) 0.90f else 0.86f),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
        ),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HistoryEdu,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isEn) "2026" else "Итоги 2026",
                color = colorScheme.onSurface,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun YearWrap2026Overlay(
    stats: YearWrap2026Stats?,
    appLanguage: String,
    startDirectlyWithCurtains: Boolean,
    onRefreshStats: () -> Unit = {},
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isEn = appLanguage == "en"
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsagePermission by remember {
        mutableStateOf(YearWrapStatsCollector.hasUsageStatsPermission(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePermission = YearWrapStatsCollector.hasUsageStatsPermission(context)
                onRefreshStats()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var stage by remember(startDirectlyWithCurtains) {
        mutableStateOf(
            if (startDirectlyWithCurtains) YearWrapStage.CURTAINS_CLOSING
            else YearWrapStage.TRAPDOOR_IDLE
        )
    }

    // Физические параметры анимаций
    val trapdoorOpen = remember { Animatable(0f) }
    val gnomeFallY = remember { Animatable(-280f) }
    val gnomeReveal = remember { Animatable(0f) }
    val curtainClose = remember { Animatable(0f) }
    var curtainDragLagPx by remember { mutableFloatStateOf(0f) }
    var curtainSwayAmp by remember { mutableFloatStateOf(0f) }
    var dialogueStep by remember { mutableIntStateOf(0) }

    // Непрерывная фаза для дрожи, пота, колыхания ткани
    val infiniteTransition = rememberInfiniteTransition(label = "year_wrap_loop")
    val continuousTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI * 100).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(100_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )
    val sweatProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweat"
    )

    // Дрожание люка в покое (периодическое постукивание изнутри)
    val trapdoorShakePx = if (stage == YearWrapStage.TRAPDOOR_IDLE) {
        val cycle = (continuousTime * 1.4f) % 6.0f
        if (cycle < 0.7f) sin(continuousTime * 42f) * 3.5f else 0f
    } else 0f

    // Управление переходами стадий
    LaunchedEffect(stage) {
        when (stage) {
            YearWrapStage.GNOME_FALLING -> {
                HapticHelper.performLightHaptic(context, true)
                launch {
                    trapdoorOpen.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.45f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                gnomeFallY.snapTo(-320f)
                gnomeFallY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.50f,
                        stiffness = 220f
                    )
                )
                HapticHelper.performSuccessHaptic(context, true)
                dialogueStep = 0
                stage = YearWrapStage.GNOME_DIALOGUE
            }

            YearWrapStage.GNOME_REVEAL_CARDS -> {
                HapticHelper.performLightHaptic(context, true)
                gnomeReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = Spring.StiffnessLow
                    )
                )
                delay(1100L)
                stage = YearWrapStage.CURTAINS_CLOSING
            }

            YearWrapStage.CURTAINS_CLOSING -> {
                // Тяжёлое закрытие занавесов к центру с инерцией ткани
                curtainClose.snapTo(0f)
                var prevVal = 0f
                curtainClose.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
                ) {
                    val delta = value - prevVal
                    prevVal = value
                    // Нижний край отстаёт от верхнего пропорционально скорости
                    curtainDragLagPx = (-delta * 2600f).coerceIn(-120f, 120f)
                }
                // Затухающее колыхание при смыкании в центре
                curtainDragLagPx = 0f
                curtainSwayAmp = 26f
                delay(280L)
                stage = YearWrapStage.PRESENTATION
            }

            YearWrapStage.PRESENTATION -> {
                // Раздвигаем занавесы в узкие боковые кулисы, открывая сцену презентации
                var prevVal = curtainClose.value
                curtainClose.animateTo(
                    targetValue = 0.06f,
                    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
                ) {
                    val delta = value - prevVal
                    prevVal = value
                    curtainDragLagPx = (-delta * 1800f).coerceIn(-90f, 90f)
                    curtainSwayAmp = 14f * (1f - value)
                }
                curtainDragLagPx = 0f
                curtainSwayAmp = 3f
            }

            YearWrapStage.CURTAINS_OPENING -> {
                // Сначала слегка колыхнуться и полностью открыться за края экрана
                curtainSwayAmp = 18f
                var prevVal = curtainClose.value
                curtainClose.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                ) {
                    val delta = value - prevVal
                    prevVal = value
                    curtainDragLagPx = (-delta * 2200f).coerceIn(-110f, 110f)
                }
                curtainDragLagPx = 0f
                curtainSwayAmp = 0f
                onFinished()
            }

            else -> Unit
        }
    }

    BackHandler(enabled = stage != YearWrapStage.TRAPDOOR_IDLE) {
        when (stage) {
            YearWrapStage.PRESENTATION -> stage = YearWrapStage.CURTAINS_OPENING
            YearWrapStage.GNOME_FALLING,
            YearWrapStage.GNOME_DIALOGUE,
            YearWrapStage.GNOME_REVEAL_CARDS -> stage = YearWrapStage.CURTAINS_OPENING
            else -> Unit
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Затемнение фона во время сцены с гномиком
        AnimatedVisibility(
            visible = stage == YearWrapStage.GNOME_FALLING ||
                stage == YearWrapStage.GNOME_DIALOGUE ||
                stage == YearWrapStage.GNOME_REVEAL_CARDS,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (stage == YearWrapStage.GNOME_DIALOGUE) {
                            if (dialogueStep == 0) {
                                dialogueStep = 1
                            } else {
                                stage = YearWrapStage.GNOME_REVEAL_CARDS
                            }
                        }
                    }
            )
        }

        // 2. Сцена самой презентации (видна под/между занавесами)
        val showPresentationBg = stage == YearWrapStage.PRESENTATION ||
            stage == YearWrapStage.CURTAINS_OPENING ||
            (stage == YearWrapStage.CURTAINS_CLOSING && curtainClose.value > 0.92f)

        if (showPresentationBg) {
            val presAlpha = if (stage == YearWrapStage.CURTAINS_OPENING) {
                (curtainClose.value / 0.06f).coerceIn(0f, 1f)
            } else 1f

            Box(modifier = Modifier.fillMaxSize().alpha(presAlpha)) {
                YearWrapPresentationContent(
                    stats = stats,
                    appLanguage = appLanguage,
                    continuousTime = continuousTime,
                    hasUsagePermission = hasUsagePermission,
                    onRequestUsagePermission = {
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    onFinish = {
                        stage = YearWrapStage.CURTAINS_OPENING
                    }
                )
            }
        }

        // 3. Люк-ловушка в верхней части экрана
        val showTrapdoor = stage == YearWrapStage.TRAPDOOR_IDLE ||
            stage == YearWrapStage.GNOME_FALLING ||
            stage == YearWrapStage.GNOME_DIALOGUE ||
            stage == YearWrapStage.GNOME_REVEAL_CARDS

        if (showTrapdoor) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 132.dp, height = 56.dp)
                        .clickable(
                            enabled = stage == YearWrapStage.TRAPDOOR_IDLE,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            stage = YearWrapStage.GNOME_FALLING
                        }
                ) {
                    TrapdoorCanvas(
                        openProgress = trapdoorOpen.value,
                        shakeOffsetPx = trapdoorShakePx,
                        glowPulse = glowPulse,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (stage == YearWrapStage.TRAPDOOR_IDLE) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = Color(0xFF1F1612).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFFFFD166).copy(alpha = 0.45f + 0.35f * glowPulse))
                    ) {
                        Text(
                            text = if (isEn) "Something's inside... tap!" else "Там кто-то скребётся... нажми!",
                            color = Color(0xFFFFE6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // 4. Запуганный гномик и его реплики
        val showGnome = stage == YearWrapStage.GNOME_FALLING ||
            stage == YearWrapStage.GNOME_DIALOGUE ||
            stage == YearWrapStage.GNOME_REVEAL_CARDS ||
            (stage == YearWrapStage.CURTAINS_CLOSING && curtainClose.value < 0.92f)

        if (showGnome) {
            val fallPx = with(density) { gnomeFallY.value.dp.toPx() }
            val hatLagY = (-gnomeFallY.velocity * 0.04f).coerceIn(-25f, 25f)
            val hatLagX = sin(continuousTime * 9f) * 3.5f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, fallPx.roundToInt()) }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    // Речевой пузырь над гномиком
                    AnimatedVisibility(
                        visible = stage == YearWrapStage.GNOME_DIALOGUE || stage == YearWrapStage.GNOME_REVEAL_CARDS,
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut()
                    ) {
                        val bubbleText = when {
                            stage == YearWrapStage.GNOME_REVEAL_CARDS ->
                                if (isEn) "T-ta-da!.. Your 2026 Year in Review!"
                                else "Т-та-да!.. Вот твои Итоги 2026 года!"
                            dialogueStep == 0 ->
                                if (isEn) "A-a-ah!! Don't hit me! I was just fixing wires in the ceiling... Please don't uninstall the app!"
                                else "А-а-ай!! Не бей меня! Я просто чинил провода в потолке... Пожалуйста, не удаляй приложение!"
                            else ->
                                if (isEn) "W-wait... you're not mad? Phew... Then as a gift, I'll show you your 2026 Year Wrap! Just don't laugh, okay?.."
                                else "Погоди... ты не сердишься? Фух... Тогда я в подарок покажу тебе твои Итоги года 2026! Только не смейся, ладно?.."
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1F1A28),
                            border = BorderStroke(1.5.dp, Color(0xFFFFD166).copy(alpha = 0.6f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .clickable {
                                    if (stage == YearWrapStage.GNOME_DIALOGUE) {
                                        if (dialogueStep == 0) dialogueStep = 1
                                        else stage = YearWrapStage.GNOME_REVEAL_CARDS
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = bubbleText,
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (stage == YearWrapStage.GNOME_DIALOGUE) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isEn) "Tap to continue →" else "Нажми, чтобы ответить →",
                                        color = Color(0xFFFFD166),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ScaredGnomeCanvas(
                        tremblePhase = continuousTime,
                        trembleAmount = if (stage == YearWrapStage.GNOME_REVEAL_CARDS) 0.25f else 1f,
                        hatLagX = hatLagX,
                        hatLagY = hatLagY,
                        revealProgress = gnomeReveal.value,
                        sweatProgress = sweatProgress,
                        modifier = Modifier.size(280.dp)
                    )
                }
            }
        }

        // 5. Цирковые бархатные занавесы (поверх всего во время закрытия/открытия/кулис)
        if (curtainClose.value > 0.005f || stage == YearWrapStage.CURTAINS_CLOSING || stage == YearWrapStage.CURTAINS_OPENING) {
            CircusCurtainsCanvas(
                closeProgress = curtainClose.value,
                dragLagPx = curtainDragLagPx,
                swayPhase = continuousTime,
                swayAmplitude = curtainSwayAmp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private data class YearWrapSlide(
    val badge: String,
    val title: String,
    val bigValue: String,
    val subtitle: String,
    val remark: String,
    val details: List<Pair<String, String>>,
    val accentColor: Color,
    val isConclusion: Boolean = false
)

@Composable
fun YearWrapPresentationContent(
    stats: YearWrap2026Stats?,
    appLanguage: String,
    continuousTime: Float,
    hasUsagePermission: Boolean,
    onRequestUsagePermission: () -> Unit,
    onFinish: () -> Unit
) {
    val isEn = appLanguage == "en"
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f
    val slides = remember(stats, isEn, colorScheme.primary) { buildSlides(stats, isEn, colorScheme.primary) }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Subtle atmospheric glow matching main app theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colorScheme.primary.copy(alpha = if (isLight) 0.12f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 1.1f
                )
            )
            val w = size.width
            val h = size.height
            for (i in 0 until 18) {
                val fx = ((i * 137.5f) % 100f) / 100f * w
                val fy = (((i * 73.1f + continuousTime * (8f + i % 6)) % 100f) / 100f) * h
                val alpha = 0.06f + 0.10f * abs(sin(continuousTime * 1.2f + i))
                drawCircle(
                    color = colorScheme.primary.copy(alpha = alpha),
                    radius = (1.6f + (i % 3) * 0.9f),
                    center = Offset(fx, fy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Minimal stories-style progress bars + close button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    slides.forEachIndexed { index, _ ->
                        val active = index <= pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) colorScheme.primary
                                    else colorScheme.onSurface.copy(alpha = 0.16f)
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    onClick = onFinish,
                    shape = CircleShape,
                    color = colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Pager with theme-unified slide cards
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = slides[page]
                YearWrapSlideCard(
                    slide = slide,
                    isEn = isEn,
                    showUsagePermissionHint = page == 0 && !hasUsagePermission,
                    onRequestUsagePermission = onRequestUsagePermission,
                    onNext = {
                        if (page < slides.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(page + 1) }
                        } else {
                            onFinish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun YearWrapSlideCard(
    slide: YearWrapSlide,
    isEn: Boolean,
    showUsagePermissionHint: Boolean = false,
    onRequestUsagePermission: () -> Unit = {},
    onNext: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLight = colorScheme.background.luminance() > 0.5f
    val hairline = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surface,
            border = BorderStroke(0.75.dp, hairline),
            shadowElevation = if (isLight) 4.dp else 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = slide.badge,
                        color = colorScheme.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = slide.title,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = slide.bigValue,
                    color = colorScheme.onSurface,
                    fontSize = if (slide.bigValue.length > 14) 26.sp else 38.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 42.sp
                )

                if (slide.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = slide.subtitle,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Remark card in soft theme surfaceVariant
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceVariant.copy(alpha = if (isLight) 0.7f else 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = slide.remark,
                        color = colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                if (slide.details.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        slide.details.forEach { (label, value) ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = label,
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = value,
                                    color = colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (showUsagePermissionHint) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onRequestUsagePermission) {
                        Text(
                            text = if (isEn) "Grant Usage Access for exact Android hours"
                            else "Разрешить доступ к статистике Android для точных часов",
                            color = colorScheme.primary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = if (slide.isConclusion) {
                            if (isEn) "Done" else "Готово"
                        } else {
                            if (isEn) "Next" else "Дальше"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    if (!slide.isConclusion) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun buildSlides(
    stats: YearWrap2026Stats?,
    isEn: Boolean,
    primaryColor: Color
): List<YearWrapSlide> {
    if (stats == null) {
        return listOf(
            YearWrapSlide(
                badge = "2026",
                title = if (isEn) "Untitled 2026" else "Итоги Untitled 2026",
                bigValue = "2026",
                subtitle = "",
                remark = if (isEn) "Loading your story..." else "Собираем твои приключения...",
                details = emptyList(),
        accentColor = primaryColor,
        isConclusion = true
    )
    )
}

    val hours = stats.estimatedMinutesInApp / 60
    val mins = stats.estimatedMinutesInApp % 60
    val timeBig = if (hours > 0) {
        if (isEn) "${hours}h ${mins}m" else "${hours} ч ${mins} мин"
    } else {
        if (isEn) "${mins} min" else "${mins} мин"
    }

    val timeRemark = when {
        hours >= 20 -> if (isEn) "You traded sleep for Untitled..." else "Ты променял сон ради Untitled..."
        hours >= 5 -> if (isEn) "Solid streak. Reality clearly loses to these chats." else "Солидный стаж. Реальность явно проигрывает этим диалогам."
        else -> if (isEn) "Just warming up? 2027 is gonna be huge." else "Только разогреваешься? В 2027 ждём настоящий марафон."
    }

    val lang = if (isEn) "en" else "ru"
    val firstAppearStr = YearWrapStatsCollector.formatDateTime(stats.firstInstallTimeMs, lang)
    val lastUpdateStr = YearWrapStatsCollector.formatDateTime(stats.lastUpdateTimeMs, lang)
    val lastActiveStr = YearWrapStatsCollector.formatDateTime(stats.lastActiveTimeMs, lang)

    val slide1 = YearWrapSlide(
        badge = if (isEn) "TIME IN APP" else "ВРЕМЯ В ПРИЛОЖЕНИИ",
        title = if (isEn) "Total time spent together" else "Проведено в Untitled",
        bigValue = timeBig,
        subtitle = if (stats.isUsageStatsExact) {
            if (isEn) "Exact Android UsageStats" else "Точные данные Android UsageStats"
        } else {
            if (isEn) "Estimated by active chat sessions" else "По твоим активным сессиям в чатах"
        },
        remark = timeRemark,
        details = listOf(
            (if (isEn) "Days since install" else "Дней с установки") to "${stats.daysSinceInstall}",
            (if (isEn) "Last seen" else "Последний заход") to lastActiveStr
        ),
        accentColor = primaryColor
    )

    val slide2 = YearWrapSlide(
        badge = if (isEn) "TIMELINE" else "ХРОНОЛОГИЯ",
        title = if (isEn) "First appearance & updates" else "Первое появление и апдейты",
        bigValue = YearWrapStatsCollector.formatDate(stats.firstInstallTimeMs, lang),
        subtitle = if (isEn) "Version ${stats.versionName} (build ${stats.versionCode})" else "Версия ${stats.versionName} (сборка ${stats.versionCode})",
        remark = if (isEn) "Look how far we've come since day one."
        else "С тобой с этого самого дня. Сколько всего уже пережили вместе.",
        details = listOf(
            (if (isEn) "First install" else "Первое появление") to firstAppearStr,
            (if (isEn) "Last update" else "Последнее обновление") to lastUpdateStr
        ),
        accentColor = primaryColor
    )

    val pagesEquivalent = (stats.totalCharsWritten / 1800L).coerceAtLeast(if (stats.totalCharsWritten > 0) 1 else 0)
    val slide3 = YearWrapSlide(
        badge = if (isEn) "DIALOGUES" else "ДИАЛОГИ И МИРЫ",
        title = if (isEn) "Messages exchanged" else "Сообщений в 2026",
        bigValue = "${stats.totalMessages}",
        subtitle = if (isEn) "${stats.userMessages} yours • ${stats.botMessages} replies"
        else "${stats.userMessages} твоих • ${stats.botMessages} ответов",
        remark = if (pagesEquivalent >= 10) {
            if (isEn) "You typed ~$pagesEquivalent book pages. Tolstoy is sweating."
            else "Ты написал текста примерно на $pagesEquivalent книжных страниц. Толстой нервно курит."
        } else {
            if (isEn) "Every great story starts with a single message."
            else "Любая великая история начинается с одного сообщения."
        },
        details = listOf(
            (if (isEn) "Characters / Chats" else "Персонажи / Чаты") to "${stats.totalCharacters} / ${stats.totalChats}",
            (if (isEn) "Stories / Comics" else "Истории / Комиксы") to "${stats.totalStories} / ${stats.totalComics}",
            (if (isEn) "Images / Voice" else "Картинки / Голосовые") to "${stats.generatedImagesCount} / ${stats.voiceMessagesCount}"
        ),
        accentColor = primaryColor
    )

    val favTitle = stats.favoriteCharacterName ?: (if (isEn) "No favorite yet" else "Пока никого")
    val peakStr = stats.peakHour?.let { String.format("%02d:00", it) } ?: "—"
    val slide4 = YearWrapSlide(
        badge = if (isEn) "HABITS & FAVORITE" else "ПРИВЫЧКИ И ФАВОРИТ",
        title = if (isEn) "Your #1 companion" else "Твой главный собеседник",
        bigValue = favTitle,
        subtitle = if (stats.favoriteCharacterMessages > 0) {
            if (isEn) "${stats.favoriteCharacterMessages} messages together"
            else "${stats.favoriteCharacterMessages} сообщений вместе"
        } else "",
        remark = if (stats.nightMessagesCount >= 15) {
            if (isEn) "${stats.nightMessagesCount} messages after midnight... Sleep is optional, huh?"
            else "${stats.nightMessagesCount} сообщений после полуночи... Сон для слабых, да?"
        } else {
            if (isEn) "Peak activity around $peakStr. Cozy vibes."
            else "Пик активности около $peakStr. Самое время для историй."
        },
        details = listOf(
            (if (isEn) "Peak hour" else "Любимый час") to peakStr,
            (if (isEn) "Night messages (00–05)" else "Ночные (00:00–05:00)") to "${stats.nightMessagesCount}",
            (if (isEn) "Reactions left" else "Реакций поставлено") to "${stats.reactionsCount}"
        ),
        accentColor = primaryColor
    )

    val slide5 = YearWrapSlide(
        badge = if (isEn) "ANDROID SYSTEM" else "СИСТЕМНАЯ СВОДКА",
        title = if (isEn) "Your trusty device" else "Твой верный аппарат",
        bigValue = stats.deviceModel,
        subtitle = "Android ${stats.androidVersion} (API ${stats.sdkInt})",
        remark = if (isEn) "Your ${stats.deviceModel} heroically carried all those tokens and cache."
        else "Твой ${stats.deviceModel} героически тянул все эти токены, кэш и фантазии.",
        details = listOf(
            (if (isEn) "CPU Cores / RAM" else "Ядра CPU / ОЗУ") to "${stats.cpuCores} / ${stats.totalRamMb} MB",
            (if (isEn) "App storage used" else "Занято приложением") to String.format("%.1f MB", stats.appStorageMb)
        ),
        accentColor = primaryColor
    )

    val slide6 = YearWrapSlide(
        badge = if (isEn) "FINALE 2026" else "ЗАКЛЮЧЕНИЕ 2026",
        title = if (isEn) "Thank you for 2026!" else "Спасибо за этот 2026 год!",
        bigValue = "2026 → 2027",
        subtitle = if (isEn) "Even that scared gnome is proud of you" else "Даже тот запуганный гномик тобой гордится",
        remark = if (isEn) "May 2027 bring even wilder plots, warmer chats and zero crashes. Curtains up anytime with the button at the top!"
        else "Пусть в 2027-м будет ещё больше крутых сюжетов, тёплых диалогов и ноль вылетов. Захочешь пересмотреть — жми кнопку сверху, но без гномика!",
        details = emptyList(),
        accentColor = primaryColor,
        isConclusion = true
    )

    return listOf(slide1, slide2, slide3, slide4, slide5, slide6)
}
