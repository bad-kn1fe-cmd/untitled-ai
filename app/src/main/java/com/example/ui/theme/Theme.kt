package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

data class AppThemeOption(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color,
    val noteRu: String = "",
    val noteEn: String = ""
)

val AvailableThemes = listOf(
    AppThemeOption(
        id = "graphite",
        name = "graphite",
        isDark = true,
        previewBg = Color(0xFF121214),
        previewSurface = Color(0xFF1C1C20),
        previewAccent = Color(0xFFE4E4E7),
        noteRu = "классический тёмно-серый (база)",
        noteEn = "classic dark gray (base)"
    ),
    AppThemeOption(
        id = "ocean",
        name = "ocean",
        isDark = true,
        previewBg = Color(0xFF0C1B2A),
        previewSurface = Color(0xFF142A40),
        previewAccent = Color(0xFFBAE6FD),
        noteRu = "глубокий голубой / морской",
        noteEn = "deep ocean blue"
    ),
    AppThemeOption(
        id = "forest",
        name = "forest",
        isDark = true,
        previewBg = Color(0xFF0D2018),
        previewSurface = Color(0xFF153326),
        previewAccent = Color(0xFFA7F3D0),
        noteRu = "насыщенный лесной зелёный",
        noteEn = "rich forest green"
    ),
    AppThemeOption(
        id = "crimson",
        name = "crimson",
        isDark = true,
        previewBg = Color(0xFF240F14),
        previewSurface = Color(0xFF36171F),
        previewAccent = Color(0xFFFECDD3),
        noteRu = "тёмно-красный / винный бордо",
        noteEn = "dark wine bordeaux"
    ),
    AppThemeOption(
        id = "cocoa",
        name = "cocoa",
        isDark = true,
        previewBg = Color(0xFF1F1612),
        previewSurface = Color(0xFF2E221C),
        previewAccent = Color(0xFFFED7AA),
        noteRu = "тёплый какао / тёмный шоколад",
        noteEn = "warm cocoa / dark chocolate"
    ),
    AppThemeOption(
        id = "plum",
        name = "plum",
        isDark = true,
        previewBg = Color(0xFF1E1226),
        previewSurface = Color(0xFF2C1C38),
        previewAccent = Color(0xFFDDD6FE),
        noteRu = "сочный сливовый / фиолетовый",
        noteEn = "rich plum purple"
    ),
    AppThemeOption(
        id = "indigo",
        name = "indigo",
        isDark = true,
        previewBg = Color(0xFF13162D),
        previewSurface = Color(0xFF1E2242),
        previewAccent = Color(0xFFC7D2FE),
        noteRu = "ночной индиго / синий",
        noteEn = "night indigo blue"
    ),
    AppThemeOption(
        id = "teal",
        name = "teal",
        isDark = true,
        previewBg = Color(0xFF0D2124),
        previewSurface = Color(0xFF153338),
        previewAccent = Color(0xFFA5F3FC),
        noteRu = "глубокая бирюза / тил",
        noteEn = "deep teal"
    ),
    AppThemeOption(
        id = "olive",
        name = "olive",
        isDark = true,
        previewBg = Color(0xFF1A1D12),
        previewSurface = Color(0xFF272B1B),
        previewAccent = Color(0xFFD9F99D),
        noteRu = "приглушённый оливковый",
        noteEn = "muted olive"
    ),
    AppThemeOption(
        id = "copper",
        name = "copper",
        isDark = true,
        previewBg = Color(0xFF24150E),
        previewSurface = Color(0xFF362016),
        previewAccent = Color(0xFFFDE68A),
        noteRu = "тёплая медь / тёмная охра",
        noteEn = "warm copper / dark ochre"
    )
)

private fun buildTintedDarkScheme(
    background: Color,
    surface: Color,
    accentColor: Color
): ColorScheme {
    val onAccent = if (accentColor.luminance() > 0.42f) AccentButtonTextDark else Color.White
    val surfaceVariant = lerp(surface, Color.White, 0.08f)
    val mutedText = lerp(Color(0xFFA1A1AA), lerp(surface, Color.White, 0.65f), 0.14f)
    val outline = lerp(surface, Color.White, 0.18f)
    val outlineVariant = lerp(surface, Color.White, 0.10f)

    return darkColorScheme(
        primary = accentColor,
        onPrimary = onAccent,
        primaryContainer = lerp(surface, accentColor, 0.22f),
        onPrimaryContainer = Color(0xFFF4F4F5),
        secondary = accentColor,
        onSecondary = onAccent,
        secondaryContainer = lerp(surface, accentColor, 0.15f),
        onSecondaryContainer = Color(0xFFF4F4F5),
        tertiary = lerp(accentColor, Color.White, 0.15f),
        onTertiary = onAccent,
        background = background,
        onBackground = Color(0xFFF4F4F5),
        surface = surface,
        onSurface = Color(0xFFF4F4F5),
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = mutedText,
        outline = outline,
        outlineVariant = outlineVariant,
        error = ErrorRed,
        onError = AccentButtonTextDark
    )
}

@Composable
fun AiRoleplayTheme(
    themeMode: String = "graphite",
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = Color(0xFFDDD6FE),
    fontFamily: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    content: @Composable () -> Unit
) {
    val effectiveMode = when (themeMode) {
        "system" -> if (darkTheme) "graphite" else "light"
        "dark" -> "graphite"
        else -> themeMode
    }

    val colorScheme: ColorScheme = if (effectiveMode == "light") {
        val onAccent = if (accentColor.luminance() > 0.42f) AccentButtonTextDark else Color.White
        lightColorScheme(
            primary = accentColor,
            onPrimary = onAccent,
            primaryContainer = accentColor.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFF18181B),
            secondary = accentColor,
            onSecondary = onAccent,
            secondaryContainer = Color(0xFFE4E4E7),
            onSecondaryContainer = Color(0xFF18181B),
            tertiary = Color(0xFF52525B),
            onTertiary = Color.White,
            background = Color(0xFFF8F9FA),
            onBackground = Color(0xFF181A20),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF181A20),
            surfaceVariant = Color(0xFFECEEF2),
            onSurfaceVariant = Color(0xFF494C56),
            outline = Color(0xFFCBD0D9),
            outlineVariant = Color(0xFFE2E4E9),
            error = ErrorRed,
            onError = Color.White
        )
    } else {
        val themeSpec = AvailableThemes.find { it.id == effectiveMode } ?: AvailableThemes.first()
        buildTintedDarkScheme(
            background = themeSpec.previewBg,
            surface = themeSpec.previewSurface,
            accentColor = accentColor
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = createAppTypography(fontFamily),
        content = content
    )
}
