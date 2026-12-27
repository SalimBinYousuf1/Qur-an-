package com.example.feature.share

import androidx.compose.ui.graphics.Color

const val SHARE_STAMP_TEXT = "Qur'an app : Salim Bin Yousuf"

/**
 * Structured content passed to the unified Share choice & Image Card studio.
 * Arabic and Urdu text always render in the bundled Amiri font.
 */
data class ShareContentData(
    val arabicText: String = "",
    val translationText: String = "",
    val urduText: String = "",
    val reference: String = "",
    val pageLabel: String = "",
    val rawShareText: String
)

enum class ShareCardBackground(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val topColorHex: Int,
    val bottomColorHex: Int,
    val primaryInkHex: Int,
    val secondaryInkHex: Int,
    val dividerHex: Int,
    val stampBlueHex: Int,
    val swatchColor: Color
) {
    CREAM(
        id = "cream",
        label = "Cream",
        isDark = false,
        topColorHex = 0xFFFDFBF5.toInt(),
        bottomColorHex = 0xFFF3ECDD.toInt(),
        primaryInkHex = 0xFF1A1F1C.toInt(),
        secondaryInkHex = 0xFF4D544F.toInt(),
        dividerHex = 0x337A6B4F,
        stampBlueHex = 0xFF1A62D6.toInt(),
        swatchColor = Color(0xFFF8F3E8)
    ),
    OAT(
        id = "oat",
        label = "Oat",
        isDark = false,
        topColorHex = 0xFFF0E8DA.toInt(),
        bottomColorHex = 0xFFE3D7C2.toInt(),
        primaryInkHex = 0xFF231D16.toInt(),
        secondaryInkHex = 0xFF5A4E40.toInt(),
        dividerHex = 0x386E5D47,
        stampBlueHex = 0xFF1755BD.toInt(),
        swatchColor = Color(0xFFE9DFCE)
    ),
    SAGE(
        id = "sage",
        label = "Sage",
        isDark = false,
        topColorHex = 0xFFECF2EC.toInt(),
        bottomColorHex = 0xFFD9E4DA.toInt(),
        primaryInkHex = 0xFF14241B.toInt(),
        secondaryInkHex = 0xFF405749.toInt(),
        dividerHex = 0x33355744,
        stampBlueHex = 0xFF185BC9.toInt(),
        swatchColor = Color(0xFFE2EBE3)
    ),
    SKY_DAWN(
        id = "sky_dawn",
        label = "Dawn",
        isDark = false,
        topColorHex = 0xFFEFF5FA.toInt(),
        bottomColorHex = 0xFFDCE7F1.toInt(),
        primaryInkHex = 0xFF142030.toInt(),
        secondaryInkHex = 0xFF42546B.toInt(),
        dividerHex = 0x333B5778,
        stampBlueHex = 0xFF1554C0.toInt(),
        swatchColor = Color(0xFFE4EEF6)
    ),
    SANDSTONE(
        id = "sandstone",
        label = "Sand",
        isDark = false,
        topColorHex = 0xFFE5D4BE.toInt(),
        bottomColorHex = 0xFFD5BE9F.toInt(),
        primaryInkHex = 0xFF241B12.toInt(),
        secondaryInkHex = 0xFF594633.toInt(),
        dividerHex = 0x3D63492E,
        stampBlueHex = 0xFF144AA8.toInt(),
        swatchColor = Color(0xFFDDC8AD)
    ),
    STARS_MIDNIGHT(
        id = "stars_midnight",
        label = "Midnight",
        isDark = true,
        topColorHex = 0xFF0A1124.toInt(),
        bottomColorHex = 0xFF182848.toInt(),
        primaryInkHex = 0xFFF7F5EF.toInt(),
        secondaryInkHex = 0xFFC5CFE0.toInt(),
        dividerHex = 0x3D9CB2D6,
        stampBlueHex = 0xFF74B9FF.toInt(),
        swatchColor = Color(0xFF111D38)
    ),
    MASJID(
        id = "masjid",
        label = "Masjid",
        isDark = true,
        topColorHex = 0xFF0B2923.toInt(),
        bottomColorHex = 0xFF17453A.toInt(),
        primaryInkHex = 0xFFF8F6F0.toInt(),
        secondaryInkHex = 0xFFC4DBD4.toInt(),
        dividerHex = 0x40A4C9BC,
        stampBlueHex = 0xFF7CC4FF.toInt(),
        swatchColor = Color(0xFF12382F)
    ),
    OBSIDIAN(
        id = "obsidian",
        label = "Obsidian",
        isDark = true,
        topColorHex = 0xFF111418.toInt(),
        bottomColorHex = 0xFF1D2228.toInt(),
        primaryInkHex = 0xFFF4F4F2.toInt(),
        secondaryInkHex = 0xFFBCC3CC.toInt(),
        dividerHex = 0x339AA3B0,
        stampBlueHex = 0xFF6FB4FF.toInt(),
        swatchColor = Color(0xFF171B20)
    )
}

enum class ShareEnglishFont(val label: String) {
    INTER("Sans"),
    SERIF("Serif"),
    CRIMSON("Italic")
}
