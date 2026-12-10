package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.example.R

import com.example.data.prefs.ArabicScript

val NotoSerifFamily = FontFamily(
    Font(R.font.noto_serif, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val AmiriFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

val AmiriQuranFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal)
)

// South Asian Indo-Pak script rendered in Amiri (with classic jazm & diacritic support)
val IndoPakFamily = AmiriFamily

// Classical South Asian / Traditional Naskh secondary display family
val ScheherazadeNewFamily = FontFamily(
    Font(R.font.scheherazade_new, FontWeight.Normal)
)

// Modern Standard Arabic Imla'i script rendered in Amiri
val ImlaeiFamily = AmiriFamily

val CrimsonProItalicFamily = FontFamily(
    Font(R.font.crimson_pro, FontWeight.Normal, FontStyle.Italic)
)

@Suppress("DEPRECATION")
private val ArabicPlatformStyle = PlatformTextStyle(includeFontPadding = true)

object QuranTypographyTokens {
    val DisplayLatin = TextStyle(
        fontFamily = NotoSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp
    )
    val Calligraphy = TextStyle(
        fontFamily = IndoPakFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 76.sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun calligraphy(script: ArabicScript) = TextStyle(
        fontFamily = fontFamilyForScript(script),
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 76.sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    val Greeting = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    )
    val ScreenTitle = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    )
    val SectionTitle = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    )
    val Body = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )
    val Label = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
    val Caption = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    val ArabicListName = TextStyle(
        fontFamily = IndoPakFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 38.sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun arabicListName(script: ArabicScript) = TextStyle(
        fontFamily = listFontFamilyForScript(script),
        fontWeight = FontWeight.Normal,
        fontSize = if (script == ArabicScript.INDOPAK) 22.sp else 20.sp,
        lineHeight = 38.sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun fontFamilyForScript(script: ArabicScript): FontFamily = when (script) {
        ArabicScript.INDOPAK -> IndoPakFamily
        ArabicScript.IMLAEI -> ImlaeiFamily
        ArabicScript.UTHMANI -> AmiriQuranFamily
    }
    fun listFontFamilyForScript(script: ArabicScript): FontFamily = when (script) {
        ArabicScript.INDOPAK -> IndoPakFamily
        ArabicScript.IMLAEI -> ImlaeiFamily
        ArabicScript.UTHMANI -> AmiriFamily
    }
    fun quranText(sizeSp: Int, script: ArabicScript = ArabicScript.INDOPAK) = TextStyle(
        fontFamily = fontFamilyForScript(script),
        fontWeight = FontWeight.Normal,
        fontSize = (if (script == ArabicScript.INDOPAK) (sizeSp + 2) else sizeSp).sp,
        lineHeight = (sizeSp * if (script == ArabicScript.INDOPAK) 2.0f else 2.08f).sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun mushafPageText(sizeSp: Float, script: ArabicScript) = TextStyle(
        fontFamily = fontFamilyForScript(script),
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * if (script == ArabicScript.INDOPAK) 1.78f else 1.72f).sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun translationText(sizeSp: Int = 16) = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.6f).sp
    )
    fun tafsirArabicText(sizeSp: Int = 20) = TextStyle(
        fontFamily = AmiriFamily,
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.72f).sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    val QuoteText = TextStyle(
        fontFamily = CrimsonProItalicFamily,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = 18.sp,
        lineHeight = 26.sp
    )
}

val AppTypography = Typography(
    displayLarge = QuranTypographyTokens.DisplayLatin,
    headlineMedium = QuranTypographyTokens.Greeting,
    titleLarge = QuranTypographyTokens.ScreenTitle,
    titleMedium = QuranTypographyTokens.SectionTitle,
    bodyLarge = QuranTypographyTokens.Body,
    bodyMedium = QuranTypographyTokens.Body,
    labelLarge = QuranTypographyTokens.Label,
    bodySmall = QuranTypographyTokens.Caption,
    labelSmall = QuranTypographyTokens.Caption
)
