package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

val LocalLiquidBackdrop = compositionLocalOf<Backdrop?> { null }

enum class LiquidGlassQuality(val id: String) {
    AUTO("auto"),
    BALANCED("balanced"),
    MAX("max");

    companion object {
        fun fromId(id: String): LiquidGlassQuality =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

fun isLowEndDevice(context: Context): Boolean {
    return runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) return@runCatching true
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        val cores = Runtime.getRuntime().availableProcessors()
        totalGb in 0.5..4.5 || cores <= 4
    }.getOrDefault(false)
}

enum class LiquidGlassFrostType(val id: String) {
    CLEAR("clear"),
    FROSTED("frosted"),
    CRYSTAL("crystal"),
    SMOKED("smoked");

    companion object {
        fun fromId(id: String): LiquidGlassFrostType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FROSTED
    }
}

data class LiquidGlassStyle(
    val backgroundColor: Color,
    val contentColor: Color,
    val subtitleColor: Color,
    val borderColor: Color,
    val borderStroke: BorderStroke?,
    val inputBackground: Color,
    val isLight: Boolean,
    val isLiquidGlassActive: Boolean = false,
    val frostType: LiquidGlassFrostType = LiquidGlassFrostType.FROSTED,
    val effectStrength: Float = 0.7f,
    val blurRadiusDp: Float = 16f,
    val refractionHeightDp: Float = 12f,
    val refractionAmountDp: Float = 22f,
    val surfaceTintColor: Color = Color.Transparent,
    val highlightEnabled: Boolean = true,
    val specularIntensity: Float = 0.8f,
    val chromaticAberration: Boolean = false,
    val quality: LiquidGlassQuality = LiquidGlassQuality.AUTO,
    val isBalancedQuality: Boolean = false
)

@Composable
fun rememberLiquidGlassStyle(
    userSettings: UserSettings
): LiquidGlassStyle {
    val context = LocalContext.current
    val isLowEnd = remember(context) { isLowEndDevice(context) }
    val requestedQuality = LiquidGlassQuality.fromId(userSettings.liquidGlassQuality)
    val isBalanced = requestedQuality == LiquidGlassQuality.BALANCED ||
        (requestedQuality == LiquidGlassQuality.AUTO && isLowEnd)

    val isTranslucentEnabled = userSettings.glassmorphismEnabled
    val isLiquidEnabled = userSettings.liquidGlassEnabled
    val isAnyGlassEnabled = isTranslucentEnabled || isLiquidEnabled
    val isLight = userSettings.wallpaperTone == "light"
    val alpha = userSettings.glassAlpha.coerceIn(0.15f, 0.95f)
    val frostType = LiquidGlassFrostType.fromId(userSettings.liquidGlassFrostType)
    val strength = userSettings.liquidGlassEffectStrength.coerceIn(0f, 1f)
    val baseBlur = userSettings.glassBlurRadius.coerceIn(0f, 32f)

    val rawBlurDp = when (frostType) {
        LiquidGlassFrostType.CLEAR -> (baseBlur * 0.22f).coerceIn(0f, 7f)
        LiquidGlassFrostType.FROSTED -> baseBlur.coerceIn(4f, 32f)
        LiquidGlassFrostType.CRYSTAL -> (baseBlur * 0.12f).coerceIn(0f, 4f)
        LiquidGlassFrostType.SMOKED -> (baseBlur * 0.85f).coerceIn(4f, 28f)
    }
    // Downscaled / capped blur radius keeps real frosted glass look with far lower GPU fill-rate
    val effectiveBlurDp = if (isBalanced) {
        (rawBlurDp * 0.72f).coerceAtMost(12f)
    } else {
        rawBlurDp
    }

    val refractionScaleForQuality = if (isBalanced) 0.85f else 1f
    val refractionHeightDp = when (frostType) {
        LiquidGlassFrostType.CLEAR -> 14f * strength * refractionScaleForQuality
        LiquidGlassFrostType.FROSTED -> 11f * strength * refractionScaleForQuality
        LiquidGlassFrostType.CRYSTAL -> 20f * strength * refractionScaleForQuality
        LiquidGlassFrostType.SMOKED -> 10f * strength * refractionScaleForQuality
    }

    val refractionAmountDp = when (frostType) {
        LiquidGlassFrostType.CLEAR -> 28f * strength * refractionScaleForQuality
        LiquidGlassFrostType.FROSTED -> 20f * strength * refractionScaleForQuality
        LiquidGlassFrostType.CRYSTAL -> 38f * strength * refractionScaleForQuality
        LiquidGlassFrostType.SMOKED -> 18f * strength * refractionScaleForQuality
    }

    val surfaceTintAlpha = when (frostType) {
        LiquidGlassFrostType.CLEAR -> if (isLight) (alpha * 0.22f).coerceIn(0.05f, 0.30f) else (alpha * 0.16f).coerceIn(0.04f, 0.24f)
        LiquidGlassFrostType.FROSTED -> if (isLight) (alpha * 0.42f).coerceIn(0.12f, 0.56f) else (alpha * 0.36f).coerceIn(0.10f, 0.50f)
        LiquidGlassFrostType.CRYSTAL -> if (isLight) (alpha * 0.14f).coerceIn(0.03f, 0.22f) else (alpha * 0.12f).coerceIn(0.03f, 0.20f)
        LiquidGlassFrostType.SMOKED -> if (isLight) (alpha * 0.68f).coerceIn(0.22f, 0.78f) else (alpha * 0.64f).coerceIn(0.20f, 0.78f)
    }

    val surfaceTint = if (isLight) {
        Color(0xFFF8FAFC).copy(alpha = surfaceTintAlpha)
    } else {
        Color(0xFF10131C).copy(alpha = surfaceTintAlpha)
    }

    val bg = when {
        !isAnyGlassEnabled -> MaterialTheme.colorScheme.surface
        isLiquidEnabled -> surfaceTint
        isLight -> Color(0xFFFFFFFF).copy(alpha = alpha.coerceAtLeast(0.40f))
        else -> Color(0xFF0F1117).copy(alpha = alpha)
    }

    val content = when {
        !isAnyGlassEnabled -> MaterialTheme.colorScheme.onSurface
        isLight -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }

    val subtitle = when {
        !isAnyGlassEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
        isLight -> Color(0xFF475569)
        else -> Color(0xFFCBD5E1)
    }

    val borderColor = when {
        !isAnyGlassEnabled -> Color.Transparent
        isLight -> Color(0xFF0F172A).copy(alpha = if (isLiquidEnabled) 0.14f else 0.12f)
        else -> Color(0xFFFFFFFF).copy(alpha = if (isLiquidEnabled) 0.22f else 0.14f)
    }

    val borderStroke = if (isAnyGlassEnabled && !isLiquidEnabled) {
        BorderStroke(1.dp, borderColor)
    } else {
        null
    }

    val inputBg = when {
        !isAnyGlassEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        isLight -> Color(0x1F000000)
        else -> Color(0x2EFFFFFF)
    }

    return LiquidGlassStyle(
        backgroundColor = bg,
        contentColor = content,
        subtitleColor = subtitle,
        borderColor = borderColor,
        borderStroke = borderStroke,
        inputBackground = inputBg,
        isLight = isLight,
        isLiquidGlassActive = isLiquidEnabled,
        frostType = frostType,
        effectStrength = strength,
        blurRadiusDp = effectiveBlurDp,
        refractionHeightDp = refractionHeightDp,
        refractionAmountDp = refractionAmountDp,
        surfaceTintColor = surfaceTint,
        highlightEnabled = userSettings.glassBorderGlow,
        specularIntensity = userSettings.glassSpecularIntensity.coerceIn(0f, 1f),
        chromaticAberration = if (isBalanced) false else userSettings.liquidGlassChromaticAberration,
        quality = requestedQuality,
        isBalancedQuality = isBalanced
    )
}

@Composable
fun Modifier.liquidGlassBackdrop(
    userSettings: UserSettings,
    shape: Shape = RoundedCornerShape(16.dp),
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    enabled: Boolean = userSettings.liquidGlassEnabled,
    surfaceTintOverride: Color? = null,
    blurScale: Float = 1f,
    refractionScale: Float = 1f,
    enableShadow: Boolean = true,
    enableInnerShadow: Boolean = false,
    fallbackColor: Color? = null,
    fallbackBorder: BorderStroke? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null
): Modifier {
    val style = rememberLiquidGlassStyle(userSettings)
    if (!enabled || backdrop == null) {
        val resolvedBg = fallbackColor ?: style.backgroundColor
        val resolvedBorder = fallbackBorder ?: style.borderStroke
        return this
            .clip(shape)
            .background(resolvedBg, shape)
            .then(
                if (resolvedBorder != null) Modifier.border(resolvedBorder, shape) else Modifier
            )
    }

    val tintColor = surfaceTintOverride ?: style.surfaceTintColor
    val effectiveBlur = (style.blurRadiusDp * blurScale).coerceIn(0f, 36f)
    val effectiveRefractionHeight = style.refractionHeightDp * refractionScale
    val effectiveRefractionAmount = style.refractionAmountDp * refractionScale
    val isLight = style.isLight
    val frost = style.frostType
    val strength = style.effectStrength
    val highlightAlpha = if (style.highlightEnabled) {
        style.specularIntensity.coerceIn(0f, 1f)
    } else {
        0f
    }

    val highlightProvider: (() -> Highlight?)? = if (highlightAlpha > 0.01f) {
        {
            val highlightStyle = when (frost) {
                LiquidGlassFrostType.FROSTED -> HighlightStyle.Ambient(
                    intensity = (0.35f * highlightAlpha).coerceIn(0.05f, 0.75f)
                )
                LiquidGlassFrostType.SMOKED -> HighlightStyle.Default(
                    color = (if (isLight) Color.White else Color.White).copy(alpha = (0.35f * highlightAlpha).coerceIn(0.05f, 0.75f)),
                    falloff = 1.4f
                )
                LiquidGlassFrostType.CLEAR, LiquidGlassFrostType.CRYSTAL -> HighlightStyle.Default(
                    color = Color.White.copy(alpha = (0.65f * highlightAlpha).coerceIn(0.05f, 0.95f)),
                    falloff = 1f
                )
            }
            Highlight(
                width = 0.85.dp,
                blurRadius = if (frost == LiquidGlassFrostType.FROSTED) 0.6.dp else 0.35.dp,
                alpha = highlightAlpha,
                style = highlightStyle
            )
        }
    } else {
        null
    }

    val shadowProvider: (() -> Shadow?)? = if (enableShadow && !style.isBalancedQuality) {
        {
            Shadow(
                radius = 16.dp,
                color = Color.Black.copy(alpha = if (isLight) 0.10f else 0.24f)
            )
        }
    } else {
        null
    }

    val innerShadowProvider: (() -> InnerShadow?)? = if (enableInnerShadow && !style.isBalancedQuality) {
        {
            InnerShadow(
                radius = 10.dp,
                color = (if (isLight) Color.White else Color.White).copy(alpha = 0.08f * highlightAlpha.coerceAtLeast(0.3f))
            )
        }
    } else {
        null
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            // Single merged colorControls pass (replaces separate vibrancy() + colorControls() passes)
            when (frost) {
                LiquidGlassFrostType.CLEAR -> {
                    if (strength > 0.05f) {
                        colorControls(saturation = 1.45f)
                    }
                    if (effectiveBlur > 0.2f) blur(effectiveBlur.dp.toPx())
                }
                LiquidGlassFrostType.FROSTED -> {
                    val sat = if (strength > 0.05f) 1.32f + 0.18f * strength else 1.08f
                    colorControls(
                        brightness = if (isLight) 0.04f else -0.02f,
                        contrast = 1.0f,
                        saturation = sat.coerceAtMost(1.65f)
                    )
                    if (effectiveBlur > 0.2f) blur(effectiveBlur.dp.toPx())
                }
                LiquidGlassFrostType.CRYSTAL -> {
                    colorControls(
                        brightness = 0f,
                        contrast = 1.06f,
                        saturation = (1.42f + 0.2f * strength).coerceAtMost(1.70f)
                    )
                    if (effectiveBlur > 0.2f) blur(effectiveBlur.dp.toPx())
                }
                LiquidGlassFrostType.SMOKED -> {
                    colorControls(
                        brightness = if (isLight) 0.03f else -0.07f,
                        contrast = 1.05f,
                        saturation = 1.05f
                    )
                    if (effectiveBlur > 0.2f) blur(effectiveBlur.dp.toPx())
                }
            }

            if (shape is CornerBasedShape && size.isSpecified && strength > 0.01f) {
                val minDim = size.minDimension
                if (minDim > 2f) {
                    val safeHeight = effectiveRefractionHeight.dp.toPx().coerceAtMost(minDim * 0.45f)
                    val safeAmount = effectiveRefractionAmount.dp.toPx().coerceAtMost(minDim * 0.85f)
                    if (safeHeight > 0.5f && safeAmount > 0.5f) {
                        lens(
                            refractionHeight = safeHeight,
                            refractionAmount = safeAmount,
                            depthEffect = !style.isBalancedQuality && (frost == LiquidGlassFrostType.CRYSTAL || frost == LiquidGlassFrostType.CLEAR),
                            chromaticAberration = !style.isBalancedQuality && (style.chromaticAberration || (frost == LiquidGlassFrostType.CRYSTAL && style.quality == LiquidGlassQuality.MAX))
                        )
                    }
                }
            }
        },
        highlight = highlightProvider,
        shadow = shadowProvider,
        innerShadow = innerShadowProvider,
        layerBlock = layerBlock,
        onDrawSurface = {
            if (tintColor.alpha > 0f) {
                drawRect(tintColor)
            }
        }
    )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    userSettings: UserSettings,
    elevation: Dp = 0.dp,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    surfaceTintOverride: Color? = null,
    blurScale: Float = 1f,
    refractionScale: Float = 1f,
    enableShadow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlassBackdrop(
            userSettings = userSettings,
            shape = shape,
            backdrop = backdrop,
            surfaceTintOverride = surfaceTintOverride,
            blurScale = blurScale,
            refractionScale = refractionScale,
            enableShadow = enableShadow && elevation >= 0.dp
        )
    ) {
        content()
    }
}

@Composable
fun LiquidGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    userSettings: UserSettings,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    fontWeight: FontWeight = FontWeight.Normal,
    fontStyle: FontStyle? = null,
    fontSize: TextUnit = 11.5.sp,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val style = rememberLiquidGlassStyle(userSettings)
    val isTranslucent = userSettings.glassmorphismEnabled
    val isLiquid = userSettings.liquidGlassEnabled && backdrop != null

    val pillShape = CircleShape
    val fallbackBg = if (isTranslucent) {
        if (style.isLight) Color(0x28000000) else Color(0x35FFFFFF)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    val fallbackBorder = if (isTranslucent) {
        BorderStroke(1.dp, style.borderColor)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }

    val pillTint = if (style.isLight) {
        Color.White.copy(alpha = (userSettings.glassAlpha * 0.42f).coerceIn(0.10f, 0.55f))
    } else {
        Color(0xFF141824).copy(alpha = (userSettings.glassAlpha * 0.45f).coerceIn(0.10f, 0.55f))
    }

    val pillTextColor = if (isTranslucent || isLiquid) style.contentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .liquidGlassBackdrop(
                userSettings = userSettings,
                shape = pillShape,
                backdrop = backdrop,
                surfaceTintOverride = pillTint,
                blurScale = 0.75f,
                refractionScale = 0.85f,
                enableShadow = false,
                fallbackColor = fallbackBg,
                fallbackBorder = fallbackBorder
            )
            .clip(pillShape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Box(modifier = Modifier.padding(end = 4.dp))
            }
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                color = pillTextColor
            )
        }
    }
}
