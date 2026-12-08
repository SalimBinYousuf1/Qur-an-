package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode

@Immutable
data class QuranExtendedColors(
    val background: Color,
    val surface: Color,
    val sheetSurface: Color,
    val sheetBorder: Color,
    val paper: Color,
    val primary: Color,
    val primaryDark: Color,
    val primarySoft: Color,
    val gold: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val chip: Color,
    val isDark: Boolean,
    val isRainGlass: Boolean = false,
    val isPopup: Boolean = false
) {
    /**
     * Forces every container token to a solid 100%-opaque app-themed color
     * and sets [isPopup] = true to disable any translucent/glass fills inside
     * bottom sheets, dialogs, and snackbars.
     */
    fun asPopup(): QuranExtendedColors = when {
        isRainGlass -> copy(
            background = BackgroundRainGlass,
            surface = PopupSurfaceRainGlass,
            sheetSurface = SheetSurfaceRainGlass,
            sheetBorder = SheetBorderRainGlass,
            paper = PopupPaperRainGlass,
            primarySoft = PopupPrimarySoftRainGlass,
            divider = SheetBorderRainGlass,
            chip = PopupChipRainGlass,
            isDark = true,
            isRainGlass = true,
            isPopup = true
        )
        isDark -> copy(
            background = BackgroundDark,
            surface = PopupSurfaceDark,
            sheetSurface = SheetSurfaceDark,
            sheetBorder = SheetBorderDark,
            paper = PopupPaperDark,
            primarySoft = PopupPrimarySoftDark,
            divider = DividerDark,
            chip = PopupChipDark,
            isPopup = true
        )
        else -> copy(
            background = BackgroundLight,
            surface = PopupSurfaceLight,
            sheetSurface = SheetSurfaceLight,
            sheetBorder = SheetBorderLight,
            paper = PopupPaperLight,
            primarySoft = PopupPrimarySoftLight,
            divider = DividerLight,
            chip = PopupChipLight,
            isPopup = true
        )
    }
}

val LocalQuranColors = staticCompositionLocalOf {
    QuranExtendedColors(
        background = BackgroundLight,
        surface = SurfaceLight,
        sheetSurface = SheetSurfaceLight,
        sheetBorder = SheetBorderLight,
        paper = PaperLight,
        primary = PrimaryGreen,
        primaryDark = PrimaryDarkGreen,
        primarySoft = PrimarySoftLight,
        gold = GoldAccent,
        textPrimary = TextPrimaryLight,
        textSecondary = TextSecondaryLight,
        textTertiary = TextTertiaryLight,
        divider = DividerLight,
        chip = ChipLight,
        isDark = false,
        isRainGlass = false,
        isPopup = false
    )
}

internal val LightExtendedColors = QuranExtendedColors(
    background = BackgroundLight,
    surface = SurfaceLight,
    sheetSurface = SheetSurfaceLight,
    sheetBorder = SheetBorderLight,
    paper = PaperLight,
    primary = PrimaryGreen,
    primaryDark = PrimaryDarkGreen,
    primarySoft = PrimarySoftLight,
    gold = GoldAccent,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textTertiary = TextTertiaryLight,
    divider = DividerLight,
    chip = ChipLight,
    isDark = false,
    isRainGlass = false,
    isPopup = false
)

internal val DarkExtendedColors = QuranExtendedColors(
    background = BackgroundDark,
    surface = SurfaceDark,
    sheetSurface = SheetSurfaceDark,
    sheetBorder = SheetBorderDark,
    paper = PaperDark,
    primary = PrimaryGreenDarkTheme,
    primaryDark = PrimaryDarkGreenDarkTheme,
    primarySoft = PrimarySoftDark,
    gold = GoldAccentDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textTertiary = TextTertiaryDark,
    divider = DividerDark,
    chip = ChipDark,
    isDark = true,
    isRainGlass = false,
    isPopup = false
)

internal val RainGlassExtendedColors = QuranExtendedColors(
    background = BackgroundRainGlass,
    surface = SurfaceRainGlass,
    sheetSurface = SheetSurfaceRainGlass,
    sheetBorder = SheetBorderRainGlass,
    paper = PaperRainGlass,
    primary = PrimaryRainGlass,
    primaryDark = PrimaryDarkRainGlass,
    primarySoft = PrimarySoftRainGlass,
    gold = GoldRainGlass,
    textPrimary = TextPrimaryRainGlass,
    textSecondary = TextSecondaryRainGlass,
    textTertiary = TextTertiaryRainGlass,
    divider = DividerRainGlass,
    chip = ChipRainGlass,
    isDark = true,
    isRainGlass = true,
    isPopup = false
)

internal val PopupLightExtendedColors = LightExtendedColors.asPopup()
internal val PopupDarkExtendedColors = DarkExtendedColors.asPopup()
internal val PopupRainGlassExtendedColors = RainGlassExtendedColors.asPopup()

internal val AppLightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftLight,
    onPrimaryContainer = PrimaryDarkGreen,
    secondary = GoldAccent,
    onSecondary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceBright = SurfaceLight,
    surfaceDim = BackgroundLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = SheetSurfaceLight,
    surfaceContainer = PaperLight,
    surfaceContainerHigh = SheetSurfaceLight,
    surfaceContainerHighest = ChipLight,
    surfaceVariant = ChipLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceTint = Color.Transparent,
    outline = DividerLight,
    outlineVariant = DividerLight,
    scrim = ScrimColor,
    error = ErrorRed
)

internal val AppDarkColorScheme = darkColorScheme(
    primary = PrimaryGreenDarkTheme,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = GoldAccentDark,
    onSecondary = Color.Black,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceBright = ChipDark,
    surfaceDim = BackgroundDark,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SheetSurfaceDark,
    surfaceContainer = PaperDark,
    surfaceContainerHigh = SheetSurfaceDark,
    surfaceContainerHighest = ChipDark,
    surfaceVariant = ChipDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceTint = Color.Transparent,
    outline = DividerDark,
    outlineVariant = DividerDark,
    scrim = ScrimColor,
    error = ErrorRed
)

internal val AppRainGlassColorScheme = darkColorScheme(
    primary = PrimaryRainGlass,
    onPrimary = Color.White,
    primaryContainer = PopupPrimarySoftRainGlass,
    onPrimaryContainer = TextPrimaryRainGlass,
    secondary = GoldRainGlass,
    onSecondary = Color.Black,
    background = BackgroundRainGlass,
    onBackground = TextPrimaryRainGlass,
    surface = SheetSurfaceRainGlass,
    onSurface = TextPrimaryRainGlass,
    surfaceBright = PopupChipRainGlass,
    surfaceDim = BackgroundRainGlass,
    surfaceContainerLowest = BackgroundRainGlass,
    surfaceContainerLow = SheetSurfaceRainGlass,
    surfaceContainer = PopupSurfaceRainGlass,
    surfaceContainerHigh = PopupSurfaceRainGlass,
    surfaceContainerHighest = PopupChipRainGlass,
    surfaceVariant = PopupChipRainGlass,
    onSurfaceVariant = TextSecondaryRainGlass,
    surfaceTint = Color.Transparent,
    outline = SheetBorderRainGlass,
    outlineVariant = SheetBorderRainGlass,
    scrim = ScrimColor,
    error = ErrorRed
)

internal fun popupColorScheme(isDark: Boolean, isRainGlass: Boolean = false) = when {
    isRainGlass -> AppRainGlassColorScheme.copy(
        background = SheetSurfaceRainGlass,
        surface = SheetSurfaceRainGlass,
        surfaceContainerLowest = SheetSurfaceRainGlass,
        surfaceContainerLow = SheetSurfaceRainGlass,
        surfaceContainer = PopupSurfaceRainGlass,
        surfaceContainerHigh = PopupSurfaceRainGlass,
        surfaceContainerHighest = PopupChipRainGlass,
        surfaceVariant = PopupChipRainGlass,
        outline = SheetBorderRainGlass,
        outlineVariant = SheetBorderRainGlass
    )
    isDark -> AppDarkColorScheme.copy(
        background = SheetSurfaceDark,
        surface = SheetSurfaceDark,
        surfaceContainerLowest = SheetSurfaceDark,
        surfaceContainerLow = SheetSurfaceDark,
        surfaceContainer = PopupSurfaceDark,
        surfaceContainerHigh = PopupSurfaceDark,
        surfaceContainerHighest = PopupChipDark,
        surfaceVariant = PopupChipDark,
        outline = SheetBorderDark,
        outlineVariant = SheetBorderDark
    )
    else -> AppLightColorScheme.copy(
        background = SheetSurfaceLight,
        surface = SheetSurfaceLight,
        surfaceContainerLowest = SheetSurfaceLight,
        surfaceContainerLow = SheetSurfaceLight,
        surfaceContainer = PopupSurfaceLight,
        surfaceContainerHigh = PopupSurfaceLight,
        surfaceContainerHighest = PopupChipLight,
        surfaceVariant = PopupChipLight,
        outline = SheetBorderLight,
        outlineVariant = SheetBorderLight
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

object QuranDimens {
    val ScreenHorizontalPadding = 20.dp
    val CardRadius = 16.dp
    val SheetTopRadius = 24.dp
    val CardGap = 10.dp
    val TopBarHeight = 56.dp
    val BottomTabBarHeight = 64.dp
    val IconCircleSize = 44.dp
    val PrimaryButtonHeight = 52.dp
    val PlayButtonSize = 56.dp
    val RowHeight = 56.dp
    val SettingsRowHeight = 52.dp
}

/**
 * Cycles across the 3 explicit themes when swiping left on HomeScreen:
 * Light -> Dark -> Rain Glass -> Light.
 * If currently on System, moves cleanly to the next distinct explicit theme.
 */
fun nextThemeOnSwipeLeft(current: ThemeMode, isSystemDark: Boolean = false): ThemeMode = when (current) {
    ThemeMode.LIGHT -> ThemeMode.DARK
    ThemeMode.DARK -> ThemeMode.RAIN_GLASS
    ThemeMode.RAIN_GLASS -> ThemeMode.LIGHT
    ThemeMode.SYSTEM -> if (isSystemDark) ThemeMode.RAIN_GLASS else ThemeMode.DARK
}

@Composable
fun QuranAppTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isRainGlass = themeMode == ThemeMode.RAIN_GLASS
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.RAIN_GLASS -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val extended = when {
        isRainGlass -> RainGlassExtendedColors
        useDark -> DarkExtendedColors
        else -> LightExtendedColors
    }
    val m3Scheme = when {
        isRainGlass -> AppRainGlassColorScheme
        useDark -> AppDarkColorScheme
        else -> AppLightColorScheme
    }

    CompositionLocalProvider(LocalQuranColors provides extended) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
