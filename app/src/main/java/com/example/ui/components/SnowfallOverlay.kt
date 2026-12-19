package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class SnowType {
    DOT,
    VECTOR_CRYSTAL
}

private class SnowParticle(
    var spawnX: Float,
    var currentX: Float,
    var currentY: Float,
    var speedY: Float,
    var swayAmpPx: Float,
    var swayFreq: Float,
    var radiusPx: Float,
    var baseAlpha: Float,
    var dropLimitRatio: Float,
    var rotationDeg: Float,
    var rotationSpeed: Float,
    var ageSec: Float,
    var type: SnowType
)

private fun DrawScope.drawVectorSnowflake(
    centerX: Float,
    centerY: Float,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    strokeWidth: Float
) {
    val radOffset = rotationDeg * (PI.toFloat() / 180f)
    val branchPos = radius * 0.62f
    val branchLen = radius * 0.28f
    val branchAngle = 0.58f // ~33 deg chevron

    for (i in 0 until 6) {
        val angle = radOffset + i * (PI.toFloat() / 3f)
        val cosA = cos(angle)
        val sinA = sin(angle)

        val endX = centerX + cosA * radius
        val endY = centerY + sinA * radius
        drawLine(
            color = color,
            start = Offset(centerX, centerY),
            end = Offset(endX, endY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val midX = centerX + cosA * branchPos
        val midY = centerY + sinA * branchPos
        val leftAngle = angle - branchAngle
        val rightAngle = angle + branchAngle
        drawLine(
            color = color,
            start = Offset(midX, midY),
            end = Offset(midX + cos(leftAngle) * branchLen, midY + sin(leftAngle) * branchLen),
            strokeWidth = strokeWidth * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(midX, midY),
            end = Offset(midX + cos(rightAngle) * branchLen, midY + sin(rightAngle) * branchLen),
            strokeWidth = strokeWidth * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Seasonal Snowfall Overlay (triggered when "event" in info.json is "newyear").
 *
 * Minimalist Canvas-driven snowfall using delicate vector crystals and soft dots.
 */
@Composable
fun SnowfallOverlay(
    isActive: Boolean,
    dropLimit: Float = 0.85f,
    snowAlpha: Float = 0.65f,
    isLightTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val density = LocalDensity.current
    var screenWidthPx by remember { mutableFloatStateOf(1080f) }
    var screenHeightPx by remember { mutableFloatStateOf(2400f) }

    val particleCount = 28
    val particles = remember { ArrayList<SnowParticle>(particleCount) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var isInitialized by remember { mutableStateOf(false) }

    val effectiveDropLimit = dropLimit.coerceIn(0.15f, 1.0f)

    // Helper to spawn/respawn a particle
    fun initParticle(
        p: SnowParticle,
        width: Float,
        height: Float,
        randomizeY: Boolean
    ) {
        val rand = Random.nextFloat()
        val type = if (rand < 0.25f) SnowType.VECTOR_CRYSTAL else SnowType.DOT

        val spawnX = Random.nextFloat() * (width + 40f) - 20f
        val dropRatio = Random.nextFloat() * 0.30f + 0.70f

        val (radiusDp, speedDp, baseAlpha) = when (type) {
            SnowType.DOT -> {
                val sizeTier = Random.nextFloat()
                when {
                    sizeTier < 0.65f -> Triple(Random.nextFloat() * 0.8f + 0.8f, Random.nextFloat() * 28f + 32f, Random.nextFloat() * 0.30f + 0.32f)
                    else -> Triple(Random.nextFloat() * 0.9f + 1.5f, Random.nextFloat() * 35f + 50f, Random.nextFloat() * 0.25f + 0.48f)
                }
            }
            SnowType.VECTOR_CRYSTAL -> {
                Triple(Random.nextFloat() * 1.6f + 3.2f, Random.nextFloat() * 32f + 42f, Random.nextFloat() * 0.25f + 0.48f)
            }
        }

        val sizePx = with(density) { radiusDp.dp.toPx() }
        val speedPx = with(density) { speedDp.dp.toPx() }
        val swayAmp = with(density) { (Random.nextFloat() * 12f + 6f).dp.toPx() }
        val swayFreq = Random.nextFloat() * 1.2f + 0.7f

        p.spawnX = spawnX
        p.currentX = spawnX
        p.currentY = if (randomizeY) Random.nextFloat() * (height * effectiveDropLimit) else -sizePx - Random.nextFloat() * 40f
        p.speedY = speedPx
        p.swayAmpPx = swayAmp
        p.swayFreq = swayFreq
        p.radiusPx = sizePx
        p.baseAlpha = baseAlpha
        p.dropLimitRatio = dropRatio
        p.rotationDeg = Random.nextFloat() * 360f
        p.rotationSpeed = Random.nextFloat() * 40f - 20f
        p.ageSec = Random.nextFloat() * 10f
        p.type = type
    }

    // Initialize particle pool once screen dimensions are available
    LaunchedEffect(isActive, screenWidthPx, screenHeightPx) {
        if (!isInitialized && screenWidthPx > 50f && screenHeightPx > 50f) {
            particles.clear()
            for (i in 0 until particleCount) {
                val dummy = SnowParticle(
                    spawnX = 0f,
                    currentX = 0f,
                    currentY = 0f,
                    speedY = 80f,
                    swayAmpPx = 14f,
                    swayFreq = 1f,
                    radiusPx = 3f,
                    baseAlpha = 0.5f,
                    dropLimitRatio = 1f,
                    rotationDeg = 0f,
                    rotationSpeed = 0f,
                    ageSec = 0f,
                    type = SnowType.DOT
                )
                initParticle(dummy, screenWidthPx, screenHeightPx, randomizeY = true)
                particles.add(dummy)
            }
            isInitialized = true
        }
    }

    // Physics animation loop: native display refresh with ZERO recompositions
    LaunchedEffect(isActive, isInitialized) {
        var lastTimeNanos = 0L
        while (isActive) {
            withFrameNanos { nowNanos ->
                if (lastTimeNanos != 0L && isInitialized) {
                    val dt = ((nowNanos - lastTimeNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    val fullLimitY = screenHeightPx * effectiveDropLimit

                    for (i in 0 until particles.size) {
                        val p = particles[i]
                        p.ageSec += dt
                        p.currentY += p.speedY * dt
                        p.currentX = p.spawnX + sin(p.ageSec * p.swayFreq) * p.swayAmpPx
                        p.rotationDeg = (p.rotationDeg + p.rotationSpeed * dt) % 360f

                        val particleMaxY = fullLimitY * p.dropLimitRatio
                        if (p.currentY >= particleMaxY) {
                            initParticle(p, screenWidthPx, screenHeightPx, randomizeY = false)
                        }
                    }
                    if (particles.isNotEmpty()) {
                        frameTick++
                    }
                }
                lastTimeNanos = nowNanos
            }
        }
    }

    val flakeTint = if (isLightTheme) Color(0xFF7B9BC9) else Color(0xFFF2F7FF)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            screenWidthPx = size.width
            screenHeightPx = size.height

            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val fullSettingLimitY = size.height * effectiveDropLimit
            val clampedUserAlpha = snowAlpha.coerceIn(0.05f, 1.0f)
            val crystalStroke = 0.85.dp.toPx().coerceAtLeast(1f)

            for (i in 0 until particles.size) {
                val p = particles[i]
                val particleLimitY = fullSettingLimitY * p.dropLimitRatio

                if (p.currentY in -50f..particleLimitY) {
                    val remainingDistance = particleLimitY - p.currentY
                    val fadeRange = (p.radiusPx * 6f).coerceAtLeast(35f)
                    val fadeFactor = (remainingDistance / fadeRange).coerceIn(0f, 1f)

                    val computedAlpha = (p.baseAlpha * clampedUserAlpha * fadeFactor).coerceIn(0f, 1f)
                    val particleColor = flakeTint.copy(alpha = computedAlpha)

                    when (p.type) {
                        SnowType.DOT -> {
                            drawCircle(
                                color = particleColor,
                                radius = p.radiusPx,
                                center = Offset(p.currentX, p.currentY)
                            )
                        }
                        SnowType.VECTOR_CRYSTAL -> {
                            drawVectorSnowflake(
                                centerX = p.currentX,
                                centerY = p.currentY,
                                radius = p.radiusPx,
                                rotationDeg = p.rotationDeg,
                                color = particleColor,
                                strokeWidth = crystalStroke
                            )
                        }
                    }
                }
            }
        }
    }
}
