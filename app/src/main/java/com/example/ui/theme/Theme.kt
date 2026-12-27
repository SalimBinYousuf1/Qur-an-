package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UiStyle
import com.example.data.prefs.UnifiedTheme
import com.example.ui.components.DayNightCycleMath
import com.example.ui.components.rememberDayNightPhase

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
    val isDayNight: Boolean = false,
    val isClassic: Boolean = false,
    val isPureWhite: Boolean = false,
    val isPopup: Boolean = false
) {
    val isAtmospheric: Boolean get() = isRainGlass || isDayNight
    val isGlassSurface: Boolean get() = (isRainGlass || isDayNight) && !isPopup
    val isNeumorphic: Boolean get() = !isClassic && !isAtmospheric && !isDark && !isPopup

    /**
     * Resolves an opaque popup palette that strictly follows the active app theme
     * (never falling back to soft-neumorphic light/dark sheets in Classic, Dark,
     * Rain Glass, or Day & Night themes). When night reading mode is toggled on
     * over a light base theme, switches to crisp Classic Dark overlay surfaces.
     */
    fun forReaderOverlay(isNightMode: Boolean): QuranExtendedColors =
        if (isNightMode && !isDark) {
            ClassicDarkExtendedColors.asPopup()
        } else {
            asPopup()
        }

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
            isDayNight = false,
            isClassic = false,
            isPopup = true
        )
        isDayNight && isDark -> copy(
            background = BackgroundRainGlass,
            surface = PopupSurfaceRainGlass,
            sheetSurface = SheetSurfaceRainGlass,
            sheetBorder = SheetBorderRainGlass,
            paper = PopupPaperRainGlass,
            primarySoft = PopupPrimarySoftRainGlass,
            divider = SheetBorderRainGlass,
            chip = PopupChipRainGlass,
            isDark = true,
            isRainGlass = false,
            isDayNight = true,
            isClassic = false,
            isPopup = true
        )
        isDayNight -> copy(
            background = BackgroundClassicLight,
            surface = PopupSurfaceClassicLight,
            sheetSurface = SheetSurfaceClassicLight,
            sheetBorder = SheetBorderClassicLight,
            paper = PopupPaperClassicLight,
            primarySoft = PrimarySoftDayGlass.copy(alpha = 1f),
            divider = SheetBorderClassicLight,
            chip = PopupChipClassicLight,
            isDark = false,
            isRainGlass = false,
            isDayNight = true,
            isClassic = false,
            isPopup = true
        )
        isClassic && isDark -> copy(
            background = BackgroundClassicDark,
            surface = PopupSurfaceClassicDark,
            sheetSurface = SheetSurfaceClassicDark,
            sheetBorder = SheetBorderClassicDark,
            paper = PopupPaperClassicDark,
            primarySoft = PopupPrimarySoftClassicDark,
            divider = SheetBorderClassicDark,
            chip = PopupChipClassicDark,
            isDark = true,
            isRainGlass = false,
            isClassic = true,
            isPopup = true
        )
        isPureWhite -> copy(
            background = BackgroundPureWhite,
            surface = SurfacePureWhite,
            sheetSurface = BackgroundPureWhite,
            sheetBorder = DividerPureWhite,
            paper = PaperPureWhite,
            primarySoft = PrimarySoftPureWhite,
            divider = DividerPureWhite,
            chip = ChipPureWhite,
            isDark = false,
            isRainGlass = false,
            isClassic = true,
            isPureWhite = true,
            isPopup = true
        )
        isClassic -> copy(
            background = BackgroundClassicLight,
            surface = PopupSurfaceClassicLight,
            sheetSurface = SheetSurfaceClassicLight,
            sheetBorder = SheetBorderClassicLight,
            paper = PopupPaperClassicLight,
            primarySoft = PopupPrimarySoftClassicLight,
            divider = SheetBorderClassicLight,
            chip = PopupChipClassicLight,
            isDark = false,
            isRainGlass = false,
            isClassic = true,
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

val LocalArabicScript = staticCompositionLocalOf { ArabicScript.INDOPAK }

val LocalQuranColors = staticCompositionLocalOf {
    QuranExtendedColors(
        background = BackgroundClassicLight,
        surface = SurfaceClassicLight,
        sheetSurface = SheetSurfaceClassicLight,
        sheetBorder = SheetBorderClassicLight,
        paper = PaperClassicLight,
        primary = PrimaryClassicLight,
        primaryDark = PrimaryDarkClassicLight,
        primarySoft = PrimarySoftClassicLight,
        gold = GoldClassicLight,
        textPrimary = TextPrimaryClassicLight,
        textSecondary = TextSecondaryClassicLight,
        textTertiary = TextTertiaryClassicLight,
        divider = DividerClassicLight,
        chip = ChipClassicLight,
        isDark = false,
        isRainGlass = false,
        isClassic = true,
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
    isClassic = false,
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
    isClassic = false,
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
    isClassic = false,
    isPopup = false
)

internal val ClassicLightExtendedColors = QuranExtendedColors(
    background = BackgroundClassicLight,
    surface = SurfaceClassicLight,
    sheetSurface = SheetSurfaceClassicLight,
    sheetBorder = SheetBorderClassicLight,
    paper = PaperClassicLight,
    primary = PrimaryClassicLight,
    primaryDark = PrimaryDarkClassicLight,
    primarySoft = PrimarySoftClassicLight,
    gold = GoldClassicLight,
    textPrimary = TextPrimaryClassicLight,
    textSecondary = TextSecondaryClassicLight,
    textTertiary = TextTertiaryClassicLight,
    divider = DividerClassicLight,
    chip = ChipClassicLight,
    isDark = false,
    isRainGlass = false,
    isClassic = true,
    isPopup = false
)

internal val PureWhiteExtendedColors = QuranExtendedColors(
    background = BackgroundPureWhite,
    surface = SurfacePureWhite,
    sheetSurface = BackgroundPureWhite,
    sheetBorder = DividerPureWhite,
    paper = PaperPureWhite,
    primary = PrimaryPureWhite,
    primaryDark = PrimaryDarkPureWhite,
    primarySoft = PrimarySoftPureWhite,
    gold = GoldPureWhite,
    textPrimary = TextPrimaryPureWhite,
    textSecondary = TextSecondaryPureWhite,
    textTertiary = TextTertiaryPureWhite,
    divider = DividerPureWhite,
    chip = ChipPureWhite,
    isDark = false,
    isRainGlass = false,
    isClassic = true,
    isPureWhite = true,
    isPopup = false
)

internal val ClassicDarkExtendedColors = QuranExtendedColors(
    background = BackgroundClassicDark,
    surface = SurfaceClassicDark,
    sheetSurface = SheetSurfaceClassicDark,
    sheetBorder = SheetBorderClassicDark,
    paper = PaperClassicDark,
    primary = PrimaryClassicDark,
    primaryDark = PrimaryDarkClassicDark,
    primarySoft = PrimarySoftClassicDark,
    gold = GoldClassicDark,
    textPrimary = TextPrimaryClassicDark,
    textSecondary = TextSecondaryClassicDark,
    textTertiary = TextTertiaryClassicDark,
    divider = DividerClassicDark,
    chip = ChipClassicDark,
    isDark = true,
    isRainGlass = false,
    isClassic = true,
    isPopup = false
)

internal val DayGlassExtendedColors = QuranExtendedColors(
    background = BackgroundDayGlass,
    surface = SurfaceDayGlass,
    sheetSurface = SheetSurfaceClassicLight,
    sheetBorder = SheetBorderClassicLight,
    paper = PaperDayGlass,
    primary = PrimaryDayGlass,
    primaryDark = PrimaryDarkDayGlass,
    primarySoft = PrimarySoftDayGlass,
    gold = GoldDayGlass,
    textPrimary = TextPrimaryDayGlass,
    textSecondary = TextSecondaryDayGlass,
    textTertiary = TextTertiaryDayGlass,
    divider = DividerDayGlass,
    chip = ChipDayGlass,
    isDark = false,
    isRainGlass = false,
    isDayNight = true,
    isClassic = false,
    isPopup = false
)

internal val NightGlassExtendedColors = QuranExtendedColors(
    background = BackgroundNightGlass,
    surface = SurfaceNightGlass,
    sheetSurface = SheetSurfaceRainGlass,
    sheetBorder = SheetBorderRainGlass,
    paper = PaperNightGlass,
    primary = PrimaryNightGlass,
    primaryDark = PrimaryDarkNightGlass,
    primarySoft = PrimarySoftNightGlass,
    gold = GoldNightGlass,
    textPrimary = TextPrimaryNightGlass,
    textSecondary = TextSecondaryNightGlass,
    textTertiary = TextTertiaryNightGlass,
    divider = DividerNightGlass,
    chip = ChipNightGlass,
    isDark = true,
    isRainGlass = false,
    isDayNight = true,
    isClassic = false,
    isPopup = false
)

internal val PopupLightExtendedColors = LightExtendedColors.asPopup()
internal val PopupDarkExtendedColors = DarkExtendedColors.asPopup()
internal val PopupRainGlassExtendedColors = RainGlassExtendedColors.asPopup()
internal val PopupClassicLightExtendedColors = ClassicLightExtendedColors.asPopup()
internal val PopupClassicDarkExtendedColors = ClassicDarkExtendedColors.asPopup()
internal val PopupDayGlassExtendedColors = DayGlassExtendedColors.asPopup()
internal val PopupNightGlassExtendedColors = NightGlassExtendedColors.asPopup()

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

internal val AppClassicLightColorScheme = lightColorScheme(
    primary = PrimaryClassicLight,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftClassicLight,
    onPrimaryContainer = PrimaryDarkClassicLight,
    secondary = GoldClassicLight,
    onSecondary = Color.White,
    background = BackgroundClassicLight,
    onBackground = TextPrimaryClassicLight,
    surface = SurfaceClassicLight,
    onSurface = TextPrimaryClassicLight,
    surfaceBright = SurfaceClassicLight,
    surfaceDim = BackgroundClassicLight,
    surfaceContainerLowest = SurfaceClassicLight,
    surfaceContainerLow = SheetSurfaceClassicLight,
    surfaceContainer = PaperClassicLight,
    surfaceContainerHigh = SheetSurfaceClassicLight,
    surfaceContainerHighest = ChipClassicLight,
    surfaceVariant = ChipClassicLight,
    onSurfaceVariant = TextSecondaryClassicLight,
    surfaceTint = Color.Transparent,
    outline = DividerClassicLight,
    outlineVariant = DividerClassicLight,
    scrim = ScrimColor,
    error = ErrorRed
)

internal val AppPureWhiteColorScheme = lightColorScheme(
    primary = PrimaryPureWhite,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftPureWhite,
    onPrimaryContainer = PrimaryDarkPureWhite,
    secondary = GoldPureWhite,
    onSecondary = Color.White,
    background = BackgroundPureWhite,
    onBackground = TextPrimaryPureWhite,
    surface = SurfacePureWhite,
    onSurface = TextPrimaryPureWhite,
    surfaceBright = BackgroundPureWhite,
    surfaceDim = SurfacePureWhite,
    surfaceContainerLowest = BackgroundPureWhite,
    surfaceContainerLow = SurfacePureWhite,
    surfaceContainer = SurfacePureWhite,
    surfaceContainerHigh = ChipPureWhite,
    surfaceContainerHighest = ChipPureWhite,
    surfaceVariant = ChipPureWhite,
    onSurfaceVariant = TextSecondaryPureWhite,
    surfaceTint = Color.Transparent,
    outline = DividerPureWhite,
    outlineVariant = DividerPureWhite,
    scrim = ScrimColor,
    error = ErrorRed
)

internal val AppClassicDarkColorScheme = darkColorScheme(
    primary = PrimaryClassicDark,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftClassicDark,
    onPrimaryContainer = TextPrimaryClassicDark,
    secondary = GoldClassicDark,
    onSecondary = Color.Black,
    background = BackgroundClassicDark,
    onBackground = TextPrimaryClassicDark,
    surface = SurfaceClassicDark,
    onSurface = TextPrimaryClassicDark,
    surfaceBright = ChipClassicDark,
    surfaceDim = BackgroundClassicDark,
    surfaceContainerLowest = BackgroundClassicDark,
    surfaceContainerLow = SheetSurfaceClassicDark,
    surfaceContainer = PaperClassicDark,
    surfaceContainerHigh = SheetSurfaceClassicDark,
    surfaceContainerHighest = ChipClassicDark,
    surfaceVariant = ChipClassicDark,
    onSurfaceVariant = TextSecondaryClassicDark,
    surfaceTint = Color.Transparent,
    outline = DividerClassicDark,
    outlineVariant = DividerClassicDark,
    scrim = ScrimColor,
    error = ErrorRed
)

internal fun popupColorScheme(
    isDark: Boolean,
    isRainGlass: Boolean = false,
    isClassic: Boolean = false
) = when {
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
    isClassic && isDark -> AppClassicDarkColorScheme.copy(
        background = SheetSurfaceClassicDark,
        surface = SheetSurfaceClassicDark,
        surfaceContainerLowest = SheetSurfaceClassicDark,
        surfaceContainerLow = SheetSurfaceClassicDark,
        surfaceContainer = PopupSurfaceClassicDark,
        surfaceContainerHigh = PopupSurfaceClassicDark,
        surfaceContainerHighest = PopupChipClassicDark,
        surfaceVariant = PopupChipClassicDark,
        outline = SheetBorderClassicDark,
        outlineVariant = SheetBorderClassicDark
    )
    isClassic -> AppClassicLightColorScheme.copy(
        background = SheetSurfaceClassicLight,
        surface = SheetSurfaceClassicLight,
        surfaceContainerLowest = SheetSurfaceClassicLight,
        surfaceContainerLow = SheetSurfaceClassicLight,
        surfaceContainer = PopupSurfaceClassicLight,
        surfaceContainerHigh = PopupSurfaceClassicLight,
        surfaceContainerHighest = PopupChipClassicLight,
        surfaceVariant = PopupChipClassicLight,
        outline = SheetBorderClassicLight,
        outlineVariant = SheetBorderClassicLight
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
    val ScreenHorizontalPadding = 16.dp
    val CardRadius = 16.dp
    val SheetTopRadius = 24.dp
    val CardGap = 8.dp
    val TopBarHeight = 52.dp
    val BottomTabBarHeight = 62.dp
    val IconCircleSize = 44.dp
    val PrimaryButtonHeight = 48.dp
    val PlayButtonSize = 52.dp
    val RowHeight = 52.dp
    val SettingsRowHeight = 48.dp
}

/**
 * Unified 6-theme forward sequence on Swipe Left:
 * Off-White -> Pure White -> Soft Neumorphic -> Rain Glass -> Day & Night -> Dark -> Off-White.
 */
fun nextUnifiedThemeOnSwipeLeft(current: UnifiedTheme): UnifiedTheme = when (current) {
    UnifiedTheme.OFF_WHITE -> UnifiedTheme.PURE_WHITE
    UnifiedTheme.PURE_WHITE -> UnifiedTheme.SOFT_NEUMORPHIC
    UnifiedTheme.SOFT_NEUMORPHIC -> UnifiedTheme.RAIN_GLASS
    UnifiedTheme.RAIN_GLASS -> UnifiedTheme.DAY_NIGHT
    UnifiedTheme.DAY_NIGHT -> UnifiedTheme.DARK
    UnifiedTheme.DARK -> UnifiedTheme.OFF_WHITE
}

/**
 * Unified 6-theme reverse sequence on Swipe Right:
 * Off-White -> Dark -> Day & Night -> Rain Glass -> Soft Neumorphic -> Pure White -> Off-White.
 */
fun prevUnifiedThemeOnSwipeRight(current: UnifiedTheme): UnifiedTheme = when (current) {
    UnifiedTheme.OFF_WHITE -> UnifiedTheme.DARK
    UnifiedTheme.DARK -> UnifiedTheme.DAY_NIGHT
    UnifiedTheme.DAY_NIGHT -> UnifiedTheme.RAIN_GLASS
    UnifiedTheme.RAIN_GLASS -> UnifiedTheme.SOFT_NEUMORPHIC
    UnifiedTheme.SOFT_NEUMORPHIC -> UnifiedTheme.PURE_WHITE
    UnifiedTheme.PURE_WHITE -> UnifiedTheme.OFF_WHITE
}

@Composable
fun QuranAppTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    uiStyle: UiStyle = UiStyle.CLASSIC,
    arabicScript: ArabicScript = ArabicScript.INDOPAK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isRainGlass = themeMode == ThemeMode.RAIN_GLASS
    val isDayNight = themeMode == ThemeMode.DAY_NIGHT
    val isPureWhite = themeMode == ThemeMode.PURE_WHITE
    val isClassic = !isRainGlass && !isDayNight && (uiStyle == UiStyle.CLASSIC || isPureWhite)
    val dayNightPhase = rememberDayNightPhase(enabled = isDayNight)
    val smoothDaylight = if (isDayNight) DayNightCycleMath.smoothDaylightMix(dayNightPhase) else 1f
    val isDayPhase = !isDayNight || smoothDaylight >= 0.45f

    val useDark = when (themeMode) {
        ThemeMode.LIGHT, ThemeMode.PURE_WHITE -> false
        ThemeMode.DARK, ThemeMode.RAIN_GLASS -> true
        ThemeMode.DAY_NIGHT -> !isDayPhase
        ThemeMode.SYSTEM -> systemDark
    }

    val extended = if (isDayNight) {
        val t = smoothDaylight
        val base = if (isDayPhase) DayGlassExtendedColors else NightGlassExtendedColors
        base.copy(
            background = lerp(NightGlassExtendedColors.background, DayGlassExtendedColors.background, t),
            surface = lerp(NightGlassExtendedColors.surface, DayGlassExtendedColors.surface, t),
            sheetSurface = lerp(NightGlassExtendedColors.sheetSurface, DayGlassExtendedColors.sheetSurface, t),
            sheetBorder = lerp(NightGlassExtendedColors.sheetBorder, DayGlassExtendedColors.sheetBorder, t),
            paper = lerp(NightGlassExtendedColors.paper, DayGlassExtendedColors.paper, t),
            primary = lerp(NightGlassExtendedColors.primary, DayGlassExtendedColors.primary, t),
            primaryDark = lerp(NightGlassExtendedColors.primaryDark, DayGlassExtendedColors.primaryDark, t),
            primarySoft = lerp(NightGlassExtendedColors.primarySoft, DayGlassExtendedColors.primarySoft, t),
            gold = lerp(NightGlassExtendedColors.gold, DayGlassExtendedColors.gold, t),
            textPrimary = lerp(NightGlassExtendedColors.textPrimary, DayGlassExtendedColors.textPrimary, t),
            textSecondary = lerp(NightGlassExtendedColors.textSecondary, DayGlassExtendedColors.textSecondary, t),
            textTertiary = lerp(NightGlassExtendedColors.textTertiary, DayGlassExtendedColors.textTertiary, t),
            divider = lerp(NightGlassExtendedColors.divider, DayGlassExtendedColors.divider, t),
            chip = lerp(NightGlassExtendedColors.chip, DayGlassExtendedColors.chip, t),
            isDark = !isDayPhase
        )
    } else {
        when {
            isRainGlass -> RainGlassExtendedColors
            isPureWhite -> PureWhiteExtendedColors
            isClassic && useDark -> ClassicDarkExtendedColors
            isClassic -> ClassicLightExtendedColors
            useDark -> DarkExtendedColors
            else -> LightExtendedColors
        }
    }

    val m3Scheme = when {
        isRainGlass -> AppRainGlassColorScheme
        isDayNight -> {
            val t = smoothDaylight
            val dayScheme = AppClassicLightColorScheme.copy(
                primary = PrimaryDayGlass,
                onPrimary = Color.White,
                primaryContainer = PrimarySoftDayGlass.copy(alpha = 1f),
                secondary = GoldDayGlass
            )
            AppRainGlassColorScheme.copy(
                primary = lerp(AppRainGlassColorScheme.primary, dayScheme.primary, t),
                onPrimary = lerp(AppRainGlassColorScheme.onPrimary, dayScheme.onPrimary, t),
                primaryContainer = lerp(AppRainGlassColorScheme.primaryContainer, dayScheme.primaryContainer, t),
                onPrimaryContainer = lerp(AppRainGlassColorScheme.onPrimaryContainer, dayScheme.onPrimaryContainer, t),
                secondary = lerp(AppRainGlassColorScheme.secondary, dayScheme.secondary, t),
                background = lerp(AppRainGlassColorScheme.background, dayScheme.background, t),
                onBackground = lerp(AppRainGlassColorScheme.onBackground, dayScheme.onBackground, t),
                surface = lerp(AppRainGlassColorScheme.surface, dayScheme.surface, t),
                onSurface = lerp(AppRainGlassColorScheme.onSurface, dayScheme.onSurface, t),
                surfaceVariant = lerp(AppRainGlassColorScheme.surfaceVariant, dayScheme.surfaceVariant, t),
                onSurfaceVariant = lerp(AppRainGlassColorScheme.onSurfaceVariant, dayScheme.onSurfaceVariant, t),
                outline = lerp(AppRainGlassColorScheme.outline, dayScheme.outline, t)
            )
        }
        isPureWhite -> AppPureWhiteColorScheme
        isClassic && useDark -> AppClassicDarkColorScheme
        isClassic -> AppClassicLightColorScheme
        useDark -> AppDarkColorScheme
        else -> AppLightColorScheme
    }

    CompositionLocalProvider(
        LocalQuranColors provides extended,
        LocalArabicScript provides arabicScript
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
