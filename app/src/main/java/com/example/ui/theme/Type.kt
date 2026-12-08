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
        fontFamily = AmiriQuranFamily,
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
        fontFamily = AmiriFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 38.sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun quranText(sizeSp: Int) = TextStyle(
        fontFamily = AmiriQuranFamily,
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 2.12f).sp,
        textDirection = TextDirection.Rtl,
        platformStyle = ArabicPlatformStyle
    )
    fun translationText(sizeSp: Int = 16) = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.6f).sp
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
