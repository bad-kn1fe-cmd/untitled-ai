package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Процедурная отрисовка люка-ловушки в верхней части экрана.
 * @param openProgress 0f = закрыт, 1f = распахнут вниз на петлях.
 * @param shakeOffsetPx лёгкое подрагивание, когда внутри сидит напуганный гномик.
 * @param glowPulse 0..1 пульсация тёплого света из щели.
 */
@Composable
fun TrapdoorCanvas(
    openProgress: Float,
    shakeOffsetPx: Float,
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Тёмный проём в потолке (виден, когда люк открывается)
        val framePad = w * 0.07f
        val innerW = w - framePad * 2f
        val innerH = h - framePad * 1.4f

        // Тень вокруг рамки
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(framePad * 0.5f, 0f),
            size = Size(w - framePad, h),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // Внешняя кованая рама
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3E3A37), Color(0xFF23201E), Color(0xFF161413))
            ),
            topLeft = Offset(framePad * 0.6f, 0f),
            size = Size(w - framePad * 1.2f, h * 0.94f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Внутренняя дыра (чердак)
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF050406), Color(0xFF120C14), Color(0xFF1F1410))
            ),
            topLeft = Offset(framePad, framePad * 0.4f),
            size = Size(innerW, innerH * 0.85f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Если люк закрыт или слегка приоткрыт — свет из щели
        if (openProgress < 0.3f) {
            val glowAlpha = (0.28f + 0.35f * glowPulse) * (1f - openProgress * 3f).coerceIn(0f, 1f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD166).copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w / 2f, h * 0.85f),
                    radius = w * 0.55f
                ),
                topLeft = Offset(0f, h * 0.4f),
                size = Size(w, h * 0.6f)
            )
        }

        // Дверца люка (откидывается вниз от верхней кромки на петлях)
        val doorScaleY = cos(openProgress * (PI * 0.58)).toFloat()
        val doorTop = framePad * 0.45f
        val doorHeight = (innerH * 0.84f) * kotlin.math.abs(doorScaleY).coerceAtLeast(0.08f)

        withTransform({
            translate(left = shakeOffsetPx, top = 0f)
        }) {
            val doorBrush = if (doorScaleY >= 0f) {
                Brush.verticalGradient(
                    listOf(Color(0xFF7A4E2D), Color(0xFF5D3A1F), Color(0xFF422713))
                )
            } else {
                // Изнанка дверцы при сильном открытии
                Brush.verticalGradient(
                    listOf(Color(0xFF3A2210), Color(0xFF28170B))
                )
            }

            drawRoundRect(
                brush = doorBrush,
                topLeft = Offset(framePad, doorTop),
                size = Size(innerW, doorHeight),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Доски и заклёпки
            val plankCount = 4
            val plankW = innerW / plankCount
            for (i in 1 until plankCount) {
                val px = framePad + plankW * i
                drawLine(
                    color = Color(0xFF241409).copy(alpha = 0.7f),
                    start = Offset(px, doorTop + 2f),
                    end = Offset(px, doorTop + doorHeight - 2f),
                    strokeWidth = 2.5f
                )
            }

            // Поперечная стальная планка
            if (doorHeight > 18f) {
                drawRect(
                    color = Color(0xFF2B2928),
                    topLeft = Offset(framePad + 4f, doorTop + doorHeight * 0.55f),
                    size = Size(innerW - 8f, (doorHeight * 0.14f).coerceIn(4f, 10f))
                )
            }

            // Латунное кольцо-ручка
            val ringCenter = Offset(w / 2f, doorTop + doorHeight * 0.78f)
            if (doorScaleY > 0.1f) {
                drawCircle(
                    color = Color(0xFFD4AF37),
                    radius = (w * 0.055f).coerceAtLeast(6f),
                    center = ringCenter,
                    style = Stroke(width = 3.5f)
                )
                drawCircle(
                    color = Color(0xFF9C7A1C),
                    radius = 3.5f,
                    center = Offset(ringCenter.x, ringCenter.y - (w * 0.045f))
                )
            }

            // Петли сверху
            val hingeW = w * 0.11f
            val hingeH = (h * 0.16f).coerceAtLeast(8f)
            listOf(framePad + w * 0.08f, w - framePad - w * 0.08f - hingeW).forEach { hx ->
                drawRoundRect(
                    color = Color(0xFF1F1D1C),
                    topLeft = Offset(hx, doorTop - 2f),
                    size = Size(hingeW, hingeH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawCircle(
                    color = Color(0xFF7D7874),
                    radius = 2.2f,
                    center = Offset(hx + hingeW / 2f, doorTop + hingeH * 0.5f)
                )
            }
        }
    }
}

/**
 * Запуганный и неуверенный гномик, который вываливается из люка, дрожит,
 * а затем разводит руки от груди в стороны, раскрывая между ними карты 2026.
 *
 * @param tremblePhase фаза дрожи (непрерывное время).
 * @param trembleAmount интенсивность дрожи (0f..1f).
 * @param hatLagX инерционное смещение кончика колпака по X.
 * @param hatLagY инерционное смещение кончика колпака по Y.
 * @param revealProgress 0f = руки прижаты к груди (боится), 1f = руки разведены в стороны и между ними карты.
 * @param sweatProgress 0f..1f анимация капельки пота.
 */
@Composable
fun ScaredGnomeCanvas(
    tremblePhase: Float,
    trembleAmount: Float,
    hatLagX: Float,
    hatLagY: Float,
    revealProgress: Float,
    sweatProgress: Float,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.56f
        val scale = minOf(w, h) / 260f

        val jx = sin(tremblePhase * 47f) * 3.2f * trembleAmount * scale
        val jy = cos(tremblePhase * 53f) * 2.0f * trembleAmount * scale

        withTransform({
            translate(left = jx, top = jy)
        }) {
            // Тень под ногами
            drawOval(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(cx - 48f * scale, cy + 74f * scale),
                size = Size(96f * scale, 18f * scale)
            )

            // Сапожки
            drawOval(
                color = Color(0xFF3B2314),
                topLeft = Offset(cx - 38f * scale, cy + 62f * scale),
                size = Size(30f * scale, 18f * scale)
            )
            drawOval(
                color = Color(0xFF3B2314),
                topLeft = Offset(cx + 8f * scale, cy + 62f * scale),
                size = Size(30f * scale, 18f * scale)
            )

            // Туловище (бордово-синяя туника)
            val bodyPath = Path().apply {
                moveTo(cx - 34f * scale, cy + 64f * scale)
                quadraticTo(cx - 42f * scale, cy + 16f * scale, cx - 22f * scale, cy - 6f * scale)
                lineTo(cx + 22f * scale, cy - 6f * scale)
                quadraticTo(cx + 42f * scale, cy + 16f * scale, cx + 34f * scale, cy + 64f * scale)
                close()
            }
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF2B4C7E), Color(0xFF1A2F52))
                )
            )

            // Пояс с золотой пряжкой
            drawRect(
                color = Color(0xFF2D1B10),
                topLeft = Offset(cx - 36f * scale, cy + 28f * scale),
                size = Size(72f * scale, 10f * scale)
            )
            drawRoundRect(
                color = Color(0xFFFFD166),
                topLeft = Offset(cx - 9f * scale, cy + 26f * scale),
                size = Size(18f * scale, 14f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale),
                style = Stroke(width = 3f * scale)
            )

            // Голова
            val headCenter = Offset(cx, cy - 26f * scale)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFDFC4), Color(0xFFF3BA96)),
                    center = Offset(headCenter.x - 6f * scale, headCenter.y - 6f * scale),
                    radius = 34f * scale
                ),
                radius = 29f * scale,
                center = headCenter
            )

            // Уши
            drawCircle(color = Color(0xFFF0B38E), radius = 7f * scale, center = Offset(cx - 29f * scale, headCenter.y + 2f * scale))
            drawCircle(color = Color(0xFFF0B38E), radius = 7f * scale, center = Offset(cx + 29f * scale, headCenter.y + 2f * scale))

            // Румяные щёки
            drawOval(
                color = Color(0xFFFF758F).copy(alpha = 0.42f),
                topLeft = Offset(cx - 22f * scale, headCenter.y + 4f * scale),
                size = Size(12f * scale, 7f * scale)
            )
            drawOval(
                color = Color(0xFFFF758F).copy(alpha = 0.42f),
                topLeft = Offset(cx + 10f * scale, headCenter.y + 4f * scale),
                size = Size(12f * scale, 7f * scale)
            )

            // Пушистая белая борода
            val beardPath = Path().apply {
                moveTo(cx - 26f * scale, headCenter.y + 8f * scale)
                quadraticTo(cx - 34f * scale, headCenter.y + 38f * scale, cx - 12f * scale, headCenter.y + 52f * scale)
                quadraticTo(cx, headCenter.y + 62f * scale, cx + 12f * scale, headCenter.y + 52f * scale)
                quadraticTo(cx + 34f * scale, headCenter.y + 38f * scale, cx + 26f * scale, headCenter.y + 8f * scale)
                quadraticTo(cx, headCenter.y + 18f * scale, cx - 26f * scale, headCenter.y + 8f * scale)
                close()
            }
            drawPath(
                path = beardPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))
                )
            )

            // Испуганные глаза (дрожащие зрачки)
            val pupilJitterX = sin(tremblePhase * 31f) * 1.6f * trembleAmount * scale
            val pupilJitterY = cos(tremblePhase * 37f) * 1.2f * trembleAmount * scale
            listOf(-10f, 10f).forEach { eyeDx ->
                val eyeCenter = Offset(cx + eyeDx * scale, headCenter.y - 3f * scale)
                drawOval(
                    color = Color.White,
                    topLeft = Offset(eyeCenter.x - 6.5f * scale, eyeCenter.y - 8f * scale),
                    size = Size(13f * scale, 16f * scale)
                )
                drawOval(
                    color = Color(0xFF3D2C2E),
                    topLeft = Offset(eyeCenter.x - 6.5f * scale, eyeCenter.y - 8f * scale),
                    size = Size(13f * scale, 16f * scale),
                    style = Stroke(width = 1.4f * scale)
                )
                // Маленькие зрачки от страха (или шире при раскрытии карт)
                val pupilR = (2.6f + revealProgress * 1.3f) * scale
                drawCircle(
                    color = Color(0xFF1A1423),
                    radius = pupilR,
                    center = Offset(eyeCenter.x + pupilJitterX, eyeCenter.y + pupilJitterY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.1f * scale,
                    center = Offset(eyeCenter.x + pupilJitterX - 1f * scale, eyeCenter.y + pupilJitterY - 1.5f * scale)
                )
            }

            // Брови домиком (неуверенность/испуг)
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(cx - 17f * scale, headCenter.y - 11f * scale),
                end = Offset(cx - 4f * scale, headCenter.y - 15f * scale),
                strokeWidth = 3.2f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(cx + 17f * scale, headCenter.y - 11f * scale),
                end = Offset(cx + 4f * scale, headCenter.y - 15f * scale),
                strokeWidth = 3.2f * scale,
                cap = StrokeCap.Round
            )

            // Нос-картошка
            drawOval(
                color = Color(0xFFE89878),
                topLeft = Offset(cx - 6f * scale, headCenter.y + 1f * scale),
                size = Size(12f * scale, 9f * scale)
            )

            // Рот (маленький испуганный "о" или робкая улыбка при раскрытии)
            if (revealProgress < 0.4f) {
                drawOval(
                    color = Color(0xFF5A1E28),
                    topLeft = Offset(cx - 3.5f * scale, headCenter.y + 13f * scale),
                    size = Size(7f * scale, 6f * scale)
                )
            } else {
                drawArc(
                    color = Color(0xFF5A1E28),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - 6f * scale, headCenter.y + 10f * scale),
                    size = Size(12f * scale, 8f * scale),
                    style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
                )
            }

            // Капелька пота от волнения
            if (trembleAmount > 0.2f) {
                val sweatY = headCenter.y - 12f * scale + sweatProgress * 18f * scale
                val sweatAlpha = (1f - sweatProgress).coerceIn(0f, 1f) * trembleAmount
                drawOval(
                    color = Color(0xFF7DD3FC).copy(alpha = sweatAlpha),
                    topLeft = Offset(cx + 21f * scale, sweatY),
                    size = Size(4.5f * scale, 7.5f * scale)
                )
            }

            // Остроконечный красный колпак с физикой кончика
            val hatTipX = cx + 10f * scale + hatLagX * scale
            val hatTipY = headCenter.y - 82f * scale + hatLagY * scale
            val hatPath = Path().apply {
                moveTo(cx - 31f * scale, headCenter.y - 15f * scale)
                quadraticTo(cx - 18f * scale, headCenter.y - 54f * scale, hatTipX, hatTipY)
                quadraticTo(cx + 22f * scale, headCenter.y - 46f * scale, cx + 31f * scale, headCenter.y - 15f * scale)
                quadraticTo(cx, headCenter.y - 22f * scale, cx - 31f * scale, headCenter.y - 15f * scale)
                close()
            }
            drawPath(
                path = hatPath,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFD90429), Color(0xFF8D0801)),
                    start = Offset(cx - 20f * scale, hatTipY),
                    end = Offset(cx + 20f * scale, headCenter.y)
                )
            )
            // Белый помпон на конце колпака
            drawCircle(
                color = Color(0xFFF8FAFC),
                radius = 7f * scale,
                center = Offset(hatTipX, hatTipY)
            )

            // --- КАРТЫ МЕЖДУ РАЗВЕДЁННЫМИ РУКАМИ ---
            if (revealProgress > 0.05f) {
                drawRevealedCardsFan(
                    cx = cx,
                    cy = cy + 6f * scale,
                    scale = scale,
                    revealProgress = revealProgress,
                    textMeasurer = textMeasurer
                )
            }

            // --- РУКИ (от груди в стороны при revealProgress 0 -> 1) ---
            val leftShoulder = Offset(cx - 24f * scale, cy + 4f * scale)
            val rightShoulder = Offset(cx + 24f * scale, cy + 4f * scale)

            // При 0: руки скрещены/прижаты у груди; при 1: разведены далеко в стороны
            val leftHandX = cx - (8f + revealProgress * 74f) * scale
            val leftHandY = cy + (14f - revealProgress * 14f) * scale
            val rightHandX = cx + (8f + revealProgress * 74f) * scale
            val rightHandY = cy + (14f - revealProgress * 14f) * scale

            // Левый рукав + ладошка
            drawLine(
                color = Color(0xFF2B4C7E),
                start = leftShoulder,
                end = Offset(leftHandX, leftHandY),
                strokeWidth = 13f * scale,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFF7C9A6),
                radius = 7.5f * scale,
                center = Offset(leftHandX, leftHandY)
            )

            // Правый рукав + ладошка
            drawLine(
                color = Color(0xFF2B4C7E),
                start = rightShoulder,
                end = Offset(rightHandX, rightHandY),
                strokeWidth = 13f * scale,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFF7C9A6),
                radius = 7.5f * scale,
                center = Offset(rightHandX, rightHandY)
            )
        }
    }
}

private fun DrawScope.drawRevealedCardsFan(
    cx: Float,
    cy: Float,
    scale: Float,
    revealProgress: Float,
    textMeasurer: TextMeasurer
) {
    // Золотистое сияние между руками
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD166).copy(alpha = 0.55f * revealProgress),
                Color(0xFFFF9F1C).copy(alpha = 0.20f * revealProgress),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = 95f * scale * revealProgress
        ),
        radius = 95f * scale * revealProgress,
        center = Offset(cx, cy)
    )

    val cardCount = 5
    val cardW = 34f * scale
    val cardH = 48f * scale
    val palette = listOf(
        Color(0xFF1D3557),
        Color(0xFF6A1B9A),
        Color(0xFFB5179E),
        Color(0xFF0077B6),
        Color(0xFF9B2226)
    )

    for (i in 0 until cardCount) {
        val norm = (i - (cardCount - 1) / 2f) // -2..2
        val spreadX = norm * 25f * scale * revealProgress
        val spreadY = (kotlin.math.abs(norm) * 5f - 12f) * scale * revealProgress
        val angle = norm * 14f * revealProgress

        withTransform({
            translate(left = cx + spreadX, top = cy + spreadY)
            rotate(degrees = angle, pivot = Offset.Zero)
            scale(scaleX = revealProgress.coerceAtLeast(0.01f), scaleY = revealProgress.coerceAtLeast(0.01f), pivot = Offset.Zero)
        }) {
            val topLeft = Offset(-cardW / 2f, -cardH / 2f)
            drawRoundRect(
                color = palette[i % palette.size],
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawRoundRect(
                color = Color(0xFFFFD166),
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(6f * scale, 6f * scale),
                style = Stroke(width = 1.8f * scale)
            )
            if (i == 2 && revealProgress > 0.55f) {
                val layout = textMeasurer.measure(
                    text = "2026",
                    style = TextStyle(
                        color = Color(0xFFFFE082),
                        fontSize = (9f * scale).coerceAtLeast(7f).sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(-layout.size.width / 2f, -layout.size.height / 2f)
                )
            }
        }
    }
}

/**
 * Тяжёлые бархатные цирковые занавесы с физикой инерции ткани.
 *
 * @param closeProgress 0f = полностью открыты (за краями экрана), 1f = плотно сомкнуты в центре.
 * @param dragLagPx инерционное отставание нижней кромки ткани при движении (положительное/отрицательное).
 * @param swayPhase фаза остаточного колыхания ткани.
 * @param swayAmplitude амплитуда остаточного колыхания после остановки.
 */
@Composable
fun CircusCurtainsCanvas(
    closeProgress: Float,
    dragLagPx: Float,
    swayPhase: Float,
    swayAmplitude: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val halfW = w / 2f

        // Левая и правая портьеры
        // При closeProgress = 0 -> кромка за краем экрана (-24f); при 1 -> доходит до центра (halfW + 12f перекрытие)
        val overlap = 16f
        val leftEdgeX = (-24f) + closeProgress * (halfW + overlap + 24f)
        val rightEdgeX = (w + 24f) - closeProgress * (halfW + overlap + 24f)

        drawSingleCurtain(
            isLeft = true,
            anchorX = 0f,
            innerEdgeX = leftEdgeX,
            height = h,
            dragLagPx = dragLagPx,
            swayPhase = swayPhase,
            swayAmplitude = swayAmplitude
        )

        drawSingleCurtain(
            isLeft = false,
            anchorX = w,
            innerEdgeX = rightEdgeX,
            height = h,
            dragLagPx = -dragLagPx,
            swayPhase = swayPhase + 0.7f,
            swayAmplitude = swayAmplitude
        )

        // Верхний цирковой ламбрекен (появляется, когда шторы хоть чуть видны)
        val pelmetAlpha = (closeProgress * 2.5f).coerceIn(0f, 1f)
        if (pelmetAlpha > 0.01f) {
            drawCircusPelmet(width = w, height = h, alpha = pelmetAlpha, swayPhase = swayPhase, swayAmplitude = swayAmplitude)
        }
    }
}

private fun DrawScope.drawSingleCurtain(
    isLeft: Boolean,
    anchorX: Float,
    innerEdgeX: Float,
    height: Float,
    dragLagPx: Float,
    swayPhase: Float,
    swayAmplitude: Float
) {
    val span = if (isLeft) (innerEdgeX - anchorX) else (anchorX - innerEdgeX)
    if (span <= 2f) return

    // Рисуем складки как полосы от края к центру, чтобы каждая складка имела свой объёмный градиент
    val foldCount = 7
    val stepsY = 18

    fun edgeOffsetAt(yNorm: Float, foldFactor: Float): Float {
        // Тяжёлая ткань: верх закреплён на кольцах (lag = 0), низ прогибается квадратично
        val inertiaLag = dragLagPx * (yNorm * yNorm)
        val wave = sin(swayPhase * 5.5f - yNorm * 3.4f) * swayAmplitude * (yNorm * 0.9f)
        val dir = if (isLeft) 1f else -1f
        return (inertiaLag + wave * dir) * foldFactor
    }

    // Общий силуэт шторы с кривой кромкой
    val curtainPath = Path().apply {
        moveTo(anchorX, 0f)
        lineTo(innerEdgeX, 0f)
        for (s in 1..stepsY) {
            val yn = s / stepsY.toFloat()
            val y = yn * height
            val x = innerEdgeX + edgeOffsetAt(yn, 1f)
            lineTo(x, y)
        }
        lineTo(anchorX, height)
        close()
    }

    // Базовый глубокий бархатный цвет
    drawPath(
        path = curtainPath,
        color = Color(0xFF4F0410)
    )

    // Вертикальные объёмные складки
    for (f in 0 until foldCount) {
        val t0 = f / foldCount.toFloat()
        val t1 = (f + 1) / foldCount.toFloat()
        val foldPath = Path().apply {
            val startX0 = anchorX + (innerEdgeX - anchorX) * t0
            val startX1 = anchorX + (innerEdgeX - anchorX) * t1
            moveTo(startX0, 0f)
            lineTo(startX1, 0f)
            for (s in 1..stepsY) {
                val yn = s / stepsY.toFloat()
                val y = yn * height
                val x1 = startX1 + edgeOffsetAt(yn, t1)
                lineTo(x1, y)
            }
            for (s in stepsY downTo 1) {
                val yn = s / stepsY.toFloat()
                val y = yn * height
                val x0 = startX0 + edgeOffsetAt(yn, t0)
                lineTo(x0, y)
            }
            close()
        }

        val xStart = anchorX + (innerEdgeX - anchorX) * t0
        val xEnd = anchorX + (innerEdgeX - anchorX) * t1
        val foldBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF2B0107),
                Color(0xFF8B0A1F),
                Color(0xFFB81432),
                Color(0xFF6B0616),
                Color(0xFF2B0107)
            ),
            startX = minOf(xStart, xEnd),
            endX = maxOf(xStart, xEnd).coerceAtLeast(minOf(xStart, xEnd) + 1f)
        )
        drawPath(path = foldPath, brush = foldBrush)
    }

    // Золотая кайма по внутренней кромке и снизу
    val trimPath = Path().apply {
        moveTo(innerEdgeX, 0f)
        for (s in 1..stepsY) {
            val yn = s / stepsY.toFloat()
            lineTo(innerEdgeX + edgeOffsetAt(yn, 1f), yn * height)
        }
    }
    drawPath(
        path = trimPath,
        color = Color(0xFFD4AF37),
        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCircusPelmet(
    width: Float,
    height: Float,
    alpha: Float,
    swayPhase: Float,
    swayAmplitude: Float
) {
    val scallopCount = 6
    val scallopW = width / scallopCount
    val baseH = (height * 0.085f).coerceIn(58f, 110f)

    val pelmetPath = Path().apply {
        moveTo(0f, 0f)
        lineTo(width, 0f)
        lineTo(width, baseH * 0.55f)
        for (i in scallopCount - 1 downTo 0) {
            val xRight = (i + 1) * scallopW
            val xLeft = i * scallopW
            val xMid = (xLeft + xRight) / 2f
            val wave = sin(swayPhase * 4f + i) * (swayAmplitude * 0.12f)
            quadraticTo(xMid, baseH * 1.18f + wave, xLeft, baseH * 0.55f)
        }
        close()
    }

    drawPath(
        path = pelmetPath,
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF3A030B).copy(alpha = alpha),
                Color(0xFF8C0B20).copy(alpha = alpha),
                Color(0xFF590512).copy(alpha = alpha)
            )
        )
    )

    // Золотой кант по нижнему краю ламбрекена
    val borderPath = Path().apply {
        moveTo(0f, baseH * 0.55f)
        for (i in 0 until scallopCount) {
            val xLeft = i * scallopW
            val xRight = (i + 1) * scallopW
            val xMid = (xLeft + xRight) / 2f
            val wave = sin(swayPhase * 4f + i) * (swayAmplitude * 0.12f)
            quadraticTo(xMid, baseH * 1.18f + wave, xRight, baseH * 0.55f)
        }
    }
    drawPath(
        path = borderPath,
        color = Color(0xFFFFD166).copy(alpha = alpha),
        style = Stroke(width = 5f, cap = StrokeCap.Round)
    )
}
