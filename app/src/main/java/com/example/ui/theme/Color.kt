package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Sophisticated Dark Theme Palette
val SophisticatedDarkBackground = Color(0xFF1C1B1F)
val SophisticatedDarkSurface = Color(0xFF25232A)
val SophisticatedDarkSurfaceVariant = Color(0xFF2B2930)
val SophisticatedDarkSurfaceContainerHigh = Color(0xFF36343B)
val SophisticatedDarkBorder = Color(0xFF49454F)

val SophisticatedLightBackground = Color(0xFFFBF8FD)
val SophisticatedLightSurface = Color(0xFFFFFFFF)
val SophisticatedLightSurfaceVariant = Color(0xFFE7E0EC)
val SophisticatedLightBorder = Color(0xFFCAC4D0)

val TextPrimaryDark = Color(0xFFE6E1E5)
val TextSecondaryDark = Color(0xFF938F99)
val TextMutedDark = Color(0xFF79747E)

val TextPrimaryLight = Color(0xFF1C1B1F)
val TextSecondaryLight = Color(0xFF49454F)
val TextMutedLight = Color(0xFF79747E)

// Theme Accents
val SophisticatedLavender = Color(0xFFD0BCFF)
val SophisticatedMauve = Color(0xFFCCC2DC)
val SophisticatedRose = Color(0xFFEFB8C8)
val SophisticatedPurpleContainer = Color(0xFF381E72)
val SophisticatedPurpleContainerOn = Color(0xFFEADDFF)
val SophisticatedHighlight = Color(0xFFE8DEF8)

val SuccessGreen = Color(0xFF81C784)
val ErrorRed = Color(0xFFF2B8B5)
val WarningOrange = Color(0xFFFFB74D)

val AccentButtonTextDark = Color(0xFF09090B)

data class AccentPreset(
    val name: String,
    val colorLong: Long,
    val buttonTextLong: Long,
    val noteRu: String,
    val noteEn: String
)

val AccentPresetDetails = listOf(
    AccentPreset("silver", 0xFFE4E4E7L, 0xFF09090BL, "универсальный строгий монохром", "versatile monochrome"),
    AccentPreset("ice", 0xFFBAE6FDL, 0xFF09090BL, "чистый светло-голубой", "clean light blue"),
    AccentPreset("mint", 0xFFA7F3D0L, 0xFF09090BL, "свежий мятно-зелёный", "fresh mint green"),
    AccentPreset("coral", 0xFFFECDD3L, 0xFF09090BL, "мягкий красно-коралловый", "soft coral red"),
    AccentPreset("cream", 0xFFFDE68AL, 0xFF09090BL, "тёплый кремово-золотой", "warm cream gold"),
    AccentPreset("lavender", 0xFFDDD6FEL, 0xFF09090BL, "светлая лаванда", "soft lavender"),
    AccentPreset("periwinkle", 0xFFC7D2FEL, 0xFF09090BL, "мягкий сине-сиреневый", "soft periwinkle"),
    AccentPreset("aqua", 0xFFA5F3FCL, 0xFF09090BL, "спокойный бирюзовый", "calm aqua"),
    AccentPreset("sage", 0xFFD9F99DL, 0xFF09090BL, "мягкий салатово-оливковый", "soft olive sage"),
    AccentPreset("peach", 0xFFFED7AAL, 0xFF09090BL, "тёплый персиково-карамельный", "warm peach caramel")
)

val AccentPresets: List<Pair<String, Long>> = AccentPresetDetails.map { it.name to it.colorLong }
