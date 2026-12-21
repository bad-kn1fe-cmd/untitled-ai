package com.example.desktop.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.desktop.resources.Res
import com.example.desktop.resources.montserrat
import com.example.desktop.resources.playfair_display
import com.example.desktop.resources.roboto_mono
import org.jetbrains.compose.resources.Font

val DarkBg = Color(0xFF141318)
val DarkSurface = Color(0xFF1E1C24)
val DarkSurfaceVariant = Color(0xFF282631)
val DarkSurfaceHigh = Color(0xFF33303E)
val DarkBorder = Color(0xFF423E4E)

val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF0B0B0F)
val OledSurfaceVariant = Color(0xFF15151C)
val OledBorder = Color(0xFF2A2A35)

val LightBg = Color(0xFFFBF8FD)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEE8F4)
val LightBorder = Color(0xFFD0C9D9)

val SuccessGreen = Color(0xFF81C784)
val ErrorRed = Color(0xFFF2B8B5)
val WarningOrange = Color(0xFFFFB74D)

data class DesktopAccentPreset(
    val id: String,
    val labelRu: String,
    val labelEn: String,
    val color: Color,
    val onColor: Color = Color(0xFF09090B)
)

val DesktopAccentPresets = listOf(
    DesktopAccentPreset("lavender", "Лаванда", "Lavender", Color(0xFFD0BCFF)),
    DesktopAccentPreset("silver", "Серебро", "Silver", Color(0xFFE4E4E7)),
    DesktopAccentPreset("ice", "Лёд", "Ice", Color(0xFFBAE6FD)),
    DesktopAccentPreset("mint", "Мята", "Mint", Color(0xFFA7F3D0)),
    DesktopAccentPreset("coral", "Коралл", "Coral", Color(0xFFFECDD3)),
    DesktopAccentPreset("cream", "Крем", "Cream", Color(0xFFFDE68A)),
    DesktopAccentPreset("periwinkle", "Барвинок", "Periwinkle", Color(0xFFC7D2FE)),
    DesktopAccentPreset("aqua", "Аква", "Aqua", Color(0xFFA5F3FC)),
    DesktopAccentPreset("sage", "Шалфей", "Sage", Color(0xFFD9F99D)),
    DesktopAccentPreset("peach", "Персик", "Peach", Color(0xFFFED7AA))
)

fun findAccent(id: String): DesktopAccentPreset =
    DesktopAccentPresets.find { it.id.equals(id, ignoreCase = true) } ?: DesktopAccentPresets.first()

@Composable
fun resolveDesktopFontFamily(id: String): FontFamily = when (id.lowercase()) {
    "montserrat" -> FontFamily(Font(Res.font.montserrat, FontWeight.Normal))
    "playfair", "playfair_display" -> FontFamily(Font(Res.font.playfair_display, FontWeight.Normal))
    "roboto_mono" -> FontFamily(Font(Res.font.roboto_mono, FontWeight.Normal))
    else -> FontFamily.Default
}

private fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    headlineLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun UntitledDesktopTheme(
    themeMode: String = "dark",
    accentPreset: String = "lavender",
    fontFamilyId: String = "default",
    content: @Composable () -> Unit
) {
    val accent = findAccent(accentPreset)
    val fontFamily = resolveDesktopFontFamily(fontFamilyId)

    val scheme: ColorScheme = when (themeMode.lowercase()) {
        "light" -> lightColorScheme(
            primary = Color(0xFF6750A4),
            onPrimary = Color.White,
            primaryContainer = accent.color.copy(alpha = 0.45f),
            onPrimaryContainer = Color(0xFF1C1B1F),
            secondary = Color(0xFF625B71),
            background = LightBg,
            onBackground = Color(0xFF1C1B1F),
            surface = LightSurface,
            onSurface = Color(0xFF1C1B1F),
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = Color(0xFF49454F),
            outline = LightBorder,
            outlineVariant = LightBorder.copy(alpha = 0.6f),
            error = Color(0xFFB3261E)
        )
        "oled" -> darkColorScheme(
            primary = accent.color,
            onPrimary = accent.onColor,
            primaryContainer = accent.color.copy(alpha = 0.18f),
            onPrimaryContainer = accent.color,
            secondary = Color(0xFFCCC2DC),
            background = OledBg,
            onBackground = Color(0xFFE6E1E5),
            surface = OledSurface,
            onSurface = Color(0xFFE6E1E5),
            surfaceVariant = OledSurfaceVariant,
            onSurfaceVariant = Color(0xFFA09BA8),
            outline = OledBorder,
            outlineVariant = OledBorder.copy(alpha = 0.6f),
            error = ErrorRed
        )
        else -> darkColorScheme(
            primary = accent.color,
            onPrimary = accent.onColor,
            primaryContainer = accent.color.copy(alpha = 0.2f),
            onPrimaryContainer = accent.color,
            secondary = Color(0xFFCCC2DC),
            background = DarkBg,
            onBackground = Color(0xFFE6E1E5),
            surface = DarkSurface,
            onSurface = Color(0xFFE6E1E5),
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFFA39FAD),
            outline = DarkBorder,
            outlineVariant = DarkBorder.copy(alpha = 0.55f),
            error = ErrorRed
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = buildTypography(fontFamily),
        content = content
    )
}
