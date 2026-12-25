package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.quran.SurahEntity
import com.example.data.user.DownloadEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.theme.AppShapes
import com.example.ui.theme.AppTypography
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.NeuShadowDarkDark
import com.example.ui.theme.NeuShadowDarkLight
import com.example.ui.theme.NeuShadowLightDark
import com.example.ui.theme.NeuShadowLightLight
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranExtendedColors
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.ScrimColor
import com.example.ui.theme.popupColorScheme

val LocalBottomChromePadding = compositionLocalOf<Dp> { 0.dp }

@Composable
fun appBackdropBrush(): Brush {
    val colors = LocalQuranColors.current
    return when {
        colors.isRainGlass -> Brush.verticalGradient(
            colors = listOf(
                Color(0x28060A10),
                Color(0x42060A10)
            )
        )
        colors.isDayNight && colors.isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0x1C060B18),
                Color(0x30060B18)
            )
        )
        colors.isDayNight -> Brush.verticalGradient(
            colors = listOf(
                Color(0x0DFFFFFF),
                Color(0x1AE8F4FD)
            )
        )
        colors.isClassic && colors.isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF121519),
                Color(0xFF101215),
                Color(0xFF0D0F12)
            )
        )
        colors.isClassic -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFAF9F7),
                Color(0xFFF7F7F5),
                Color(0xFFF4F4F1)
            )
        )
        colors.isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF222630),
                Color(0xFF21252E),
                Color(0xFF1F232C)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE3E8EF),
                Color(0xFFE0E5EC),
                Color(0xFFDDE3EB)
            )
        )
    }
}

/**
 * 3D directional bevel rim for Soft Neumorphic raised surfaces (lit top-left, shaded bottom-right).
 */
fun neumorphicBevelBorder(
    isDark: Boolean,
    width: Dp = 1.dp
): BorderStroke {
    val lightRim = if (isDark) Color(0xFF3F485E).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.62f)
    val darkRim = if (isDark) Color(0xFF0C0F14).copy(alpha = 0.42f) else NeuShadowDarkLight.copy(alpha = 0.28f)
    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(lightRim, Color.Transparent, darkRim)
        )
    )
}

/**
 * Subtle directional surface sheen so raised Soft Neumorphic elements feel tangibly sculpted.
 */
fun neumorphicFaceBrush(
    colors: QuranExtendedColors,
    customSurface: Color = colors.surface
): Brush {
    if (!colors.isNeumorphic) {
        return Brush.verticalGradient(listOf(customSurface, customSurface))
    }
    return if (customSurface != colors.surface) {
        Brush.verticalGradient(listOf(customSurface, customSurface))
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFE6EBF2), Color(0xFFE0E5EC), Color(0xFFDADFE8))
        )
    }
}

/**
 * Slightly darker recessed clay fill for depressed/inset Soft Neumorphic wells.
 */
fun neumorphicRecessedColor(colors: QuranExtendedColors): Color =
    if (colors.isDark) Color(0xFF1B1F27) else Color(0xFFD9DFE7)

/**
 * Dual-directional Soft Neumorphic extruded outer shadow:
 * top-left light highlight + bottom-right cool slate shadow, matching CSS:
 * 9px 9px 16px rgb(163, 177, 198, 0.6), -9px -9px 16px rgba(255, 255, 255, 0.8)
 */
fun Modifier.neumorphicExtruded(
    cornerRadius: Dp,
    isDark: Boolean = false,
    offset: Dp = 5.dp,
    blurRadius: Dp = 9.dp,
    strength: Float = 1f
): Modifier = this.drawBehind {
    if (strength <= 0.01f || size.width <= 0f || size.height <= 0f) return@drawBehind
    val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val offsetPx = offset.toPx().coerceAtLeast(1f)
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val darkAlpha = ((if (isDark) 0.72f else 0.56f) * strength).coerceIn(0f, 1f)
    val lightAlpha = ((if (isDark) 0.44f else 0.64f) * strength).coerceIn(0f, 1f)
    val darkColor = (if (isDark) NeuShadowDarkDark else NeuShadowDarkLight).copy(alpha = darkAlpha)
    val lightColor = (if (isDark) NeuShadowLightDark else NeuShadowLightLight).copy(alpha = lightAlpha)

    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        val darkPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = darkColor.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        nativeCanvas.drawRoundRect(
            offsetPx,
            offsetPx,
            size.width + offsetPx,
            size.height + offsetPx,
            r,
            r,
            darkPaint
        )

        val lightPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = lightColor.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        nativeCanvas.drawRoundRect(
            -offsetPx,
            -offsetPx,
            size.width - offsetPx,
            size.height - offsetPx,
            r,
            r,
            lightPaint
        )
    }
}

/**
 * Dual-directional Soft Neumorphic depressed/inset shadow clipped inside rounded bounds,
 * matching CSS: inset 6px 6px 12px dark, inset -6px -6px 12px light.
 */
fun Modifier.neumorphicInset(
    cornerRadius: Dp,
    isDark: Boolean = false,
    offset: Dp = 3.5.dp,
    blurRadius: Dp = 6.dp,
    strength: Float = 1f
): Modifier = this.drawBehind {
    if (strength <= 0.01f || size.width <= 0f || size.height <= 0f) return@drawBehind
    val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val offsetPx = offset.toPx().coerceAtLeast(1f)
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val strokeW = (blurPx * 1.9f + offsetPx * 1.7f).coerceAtLeast(5f)
    val halfStroke = strokeW / 2f

    val darkAlpha = ((if (isDark) 0.70f else 0.54f) * strength).coerceIn(0f, 1f)
    val lightAlpha = ((if (isDark) 0.40f else 0.74f) * strength).coerceIn(0f, 1f)
    val darkColor = (if (isDark) NeuShadowDarkDark else NeuShadowDarkLight).copy(alpha = darkAlpha)
    val lightColor = (if (isDark) NeuShadowLightDark else NeuShadowLightLight).copy(alpha = lightAlpha)

    val clipShape = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(r, r)
            )
        )
    }

    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        nativeCanvas.save()
        nativeCanvas.clipPath(clipShape.asAndroidPath())

        val darkPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = strokeW
            color = darkColor.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        nativeCanvas.drawRoundRect(
            -halfStroke + offsetPx,
            -halfStroke + offsetPx,
            size.width + halfStroke + offsetPx,
            size.height + halfStroke + offsetPx,
            r + halfStroke,
            r + halfStroke,
            darkPaint
        )

        val lightPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = strokeW
            color = lightColor.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        nativeCanvas.drawRoundRect(
            -halfStroke - offsetPx,
            -halfStroke - offsetPx,
            size.width + halfStroke - offsetPx,
            size.height + halfStroke - offsetPx,
            r + halfStroke,
            r + halfStroke,
            lightPaint
        )

        nativeCanvas.restore()
    }
}

/**
 * Soft 3D exterior depth shadow outside element bounds.
 */
fun Modifier.quranOuterShadow(
    cornerRadius: Dp,
    isDark: Boolean = false,
    alpha: Float = if (isDark) 0.65f else 0.52f,
    layers: Int = 2,
    spreadStep: Dp = 1.dp,
    offsetY: Dp = 4.dp
): Modifier = this.neumorphicExtruded(
    cornerRadius = cornerRadius,
    isDark = isDark,
    offset = 4.dp,
    blurRadius = 8.dp,
    strength = 0.92f
)

@Composable
fun QuranCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    shadowElevation: Dp = 4.dp,
    containerColor: Color = LocalQuranColors.current.surface,
    borderColor: Color = LocalQuranColors.current.divider,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val resolvedContainer = if (colors.isPopup || !colors.isAtmospheric) {
        containerColor.copy(alpha = 1f)
    } else {
        containerColor
    }
    val useCustomBorder = borderColor != colors.divider || colors.isPopup
    val resolvedBorder = when {
        useCustomBorder -> BorderStroke(
            width = 1.dp,
            color = if (colors.isPopup || !colors.isAtmospheric) borderColor.copy(alpha = 1f) else borderColor
        )
        colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(1.dp, colors.divider)
    }
    val outerMod = modifier
        .fillMaxWidth()
        .then(
            if (shadowElevation > 0.dp && isNeu) {
                Modifier.neumorphicExtruded(
                    cornerRadius = cornerRadius,
                    isDark = colors.isDark,
                    offset = 5.dp,
                    blurRadius = 9.dp
                )
            } else {
                Modifier
            }
        )
    val columnBgMod = when {
        isNeu -> Modifier.background(neumorphicFaceBrush(colors, resolvedContainer))
        colors.isPopup || !colors.isAtmospheric -> Modifier.background(resolvedContainer)
        else -> Modifier
    }
    val surfaceElev = if (colors.isClassic && !colors.isPopup) 1.dp else 0.dp
    Box(modifier = outerMod) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = resolvedContainer,
                contentColor = colors.textPrimary,
                border = resolvedBorder,
                shadowElevation = surfaceElev,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(columnBgMod),
                    content = content
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = resolvedContainer,
                contentColor = colors.textPrimary,
                border = resolvedBorder,
                shadowElevation = surfaceElev,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(columnBgMod),
                    content = content
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranOpaqueBottomSheet(
    onDismissRequest: () -> Unit,
    extendedColors: QuranExtendedColors = LocalQuranColors.current,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetShape = RoundedCornerShape(
        topStart = QuranDimens.SheetTopRadius,
        topEnd = QuranDimens.SheetTopRadius
    )
    val popupColors = remember(extendedColors) { extendedColors.asPopup() }
    val opaqueBg = popupColors.sheetSurface.copy(alpha = 1f)
    val opaqueBorder = popupColors.sheetBorder.copy(alpha = 1f)
    val m3Scheme = popupColorScheme(
        isDark = popupColors.isDark,
        isRainGlass = popupColors.isRainGlass || (popupColors.isDayNight && popupColors.isDark),
        isClassic = popupColors.isClassic || (popupColors.isDayNight && !popupColors.isDark)
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = opaqueBg,
        contentColor = popupColors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = ScrimColor,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalQuranColors provides popupColors) {
            MaterialTheme(
                colorScheme = m3Scheme,
                typography = AppTypography,
                shapes = AppShapes
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = sheetShape,
                    color = opaqueBg,
                    contentColor = popupColors.textPrimary,
                    border = BorderStroke(1.2.dp, opaqueBorder),
                    tonalElevation = 0.dp,
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(opaqueBg, sheetShape),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun QuranOpaqueDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    extendedColors: QuranExtendedColors = LocalQuranColors.current,
    modifier: Modifier = Modifier
) {
    val dialogShape = RoundedCornerShape(24.dp)
    val popupColors = remember(extendedColors) { extendedColors.asPopup() }
    val opaqueBg = popupColors.sheetSurface.copy(alpha = 1f)
    val opaqueBorder = popupColors.sheetBorder.copy(alpha = 1f)
    val m3Scheme = popupColorScheme(
        isDark = popupColors.isDark,
        isRainGlass = popupColors.isRainGlass || (popupColors.isDayNight && popupColors.isDark),
        isClassic = popupColors.isClassic || (popupColors.isDayNight && !popupColors.isDark)
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalQuranColors provides popupColors) {
            MaterialTheme(
                colorScheme = m3Scheme,
                typography = AppTypography,
                shapes = AppShapes
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = dialogShape,
                        color = opaqueBg,
                        contentColor = popupColors.textPrimary,
                        border = BorderStroke(1.2.dp, opaqueBorder),
                        shadowElevation = 16.dp,
                        tonalElevation = 0.dp,
                        modifier = modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(opaqueBg, dialogShape)
                                .padding(24.dp)
                        ) {
                            if (title != null) {
                                title()
                                if (text != null) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                            if (text != null) {
                                text()
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dismissButton?.invoke()
                                confirmButton()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuranSheetDragHandle(
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.sheetBorder)
        )
    }
}

@Composable
fun QuranSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding()
    ) { data ->
        val popupColors = remember(colors) { colors.asPopup() }
        val opaqueBg = when {
            popupColors.isRainGlass || (popupColors.isDayNight && popupColors.isDark) -> popupColors.sheetSurface.copy(alpha = 1f)
            popupColors.isDayNight -> Color(0xFF19324D)
            popupColors.isClassic && popupColors.isDark -> Color(0xFF1F2924)
            popupColors.isClassic -> Color(0xFF1A2922)
            popupColors.isDark -> Color(0xFF1A1F29)
            else -> Color(0xFF282F3E)
        }
        val borderColor = if (popupColors.isDark) popupColors.primary else GoldAccent
        CompositionLocalProvider(LocalQuranColors provides popupColors) {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = opaqueBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 8.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_snackbar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(opaqueBg)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GoldAccent)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = data.visuals.message,
                            style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        val actionLabel = data.visuals.actionLabel
                        if (actionLabel != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = { data.performAction() },
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                    color = GoldAccent
                                )
                            }
                        } else if (data.visuals.withDismissAction) {
                            IconButton(
                                onClick = { data.dismiss() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Depressed pill badge matching Soft Neumorphic HTML `.badge`.
 */
@Composable
fun NeumorphicBadge(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = LocalQuranColors.current.primary
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val bg = when {
        colors.isPopup -> colors.surface.copy(alpha = 1f)
        isNeu -> neumorphicRecessedColor(colors)
        else -> colors.primarySoft
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .then(
                if (isNeu) {
                    Modifier.neumorphicInset(
                        cornerRadius = 20.dp,
                        isDark = colors.isDark,
                        offset = 3.dp,
                        blurRadius = 5.dp
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = QuranTypographyTokens.Caption.copy(
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ActiveDownloadsCard(
    activeDownloads: List<DownloadEntity>,
    onCancel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeDownloads.isEmpty()) return
    val colors = LocalQuranColors.current
    val resolvedBg = if (!colors.isAtmospheric) colors.surface.copy(alpha = 1f) else colors.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (colors.isNeumorphic) {
                    Modifier.neumorphicExtruded(cornerRadius = 22.dp, isDark = colors.isDark)
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = resolvedBg,
            contentColor = colors.textPrimary,
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_downloads_card")
        ) {
            Column(
                modifier = Modifier
                    .then(if (!colors.isAtmospheric) Modifier.background(resolvedBg) else Modifier)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.downloading_active_title),
                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary
                    )
                }
                activeDownloads.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(color = colors.divider)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.downloading_status_pct, item.progressPercent.coerceIn(0, 100)),
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.primary
                                )
                            }
                            TextButton(
                                onClick = { onCancel(item.packId) },
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.action_cancel),
                                    style = QuranTypographyTokens.Label,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (item.progressPercent.coerceIn(0, 100)) / 100f },
                            color = colors.primary,
                            trackColor = colors.surface,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalQuranColors.current.surface,
    iconTint: Color = LocalQuranColors.current.textPrimary,
    borderColor: Color = LocalQuranColors.current.divider,
    formationKind: FormationIconKind? = null,
    phaseOffsetMs: Int = 0
) {
    val colors = LocalQuranColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    TactileHapticOnPress(interactionSource)
    val isNeu = colors.isNeumorphic
    val resolvedContainer = if (colors.isPopup || !colors.isAtmospheric) {
        containerColor.copy(alpha = 1f)
    } else {
        containerColor
    }
    val rimBorder = when {
        borderColor != colors.divider -> BorderStroke(
            width = 1.dp,
            color = if (colors.isPopup || !colors.isAtmospheric) borderColor.copy(alpha = 1f) else borderColor
        )
        colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.75.dp, colors.divider)
    }

    Box(
        modifier = modifier
            .size(QuranDimens.IconCircleSize)
            .tactile3DPress(pressed = pressed, depthScale = 0.89f, tiltXDeg = 14f, pressDropDp = 2.0f)
            .then(
                if (isNeu) {
                    Modifier.neumorphicExtruded(
                        cornerRadius = 22.dp,
                        isDark = colors.isDark,
                        offset = 3.dp,
                        blurRadius = 5.5.dp,
                        strength = if (pressed) 0f else 1f
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = resolvedContainer,
            contentColor = iconTint,
            border = rimBorder,
            shadowElevation = if (colors.isClassic && !colors.isPopup) 1.dp else 0.dp,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        when {
                            colors.isAtmospheric -> Modifier
                            isNeu && pressed -> Modifier.background(neumorphicRecessedColor(colors))
                            isNeu -> Modifier.background(neumorphicFaceBrush(colors, resolvedContainer))
                            else -> Modifier.background(resolvedContainer)
                        }
                    )
                    .then(
                        if (pressed && isNeu) {
                            Modifier.neumorphicInset(
                                cornerRadius = 22.dp,
                                isDark = colors.isDark,
                                offset = 3.dp,
                                blurRadius = 5.dp
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (formationKind != null) {
                    FormationMotionIcon(
                        kind = formationKind,
                        inkColor = iconTint,
                        accentColor = colors.primary,
                        size = 32.dp,
                        phaseOffsetMs = phaseOffsetMs,
                        showBoundaryRing = true,
                        modifier = Modifier.semantics {
                            semanticsContentDescription = contentDescription
                        }
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StandardTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .statusBarsPadding()
            .height(QuranDimens.TopBarHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            CircleIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back")
            )
        } else {
            Spacer(modifier = Modifier.size(QuranDimens.IconCircleSize))
        }
        Text(
            text = title,
            style = QuranTypographyTokens.ScreenTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.size(QuranDimens.IconCircleSize))
        }
    }
}

@Composable
fun QuranPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalQuranColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "primary_btn_scale"
    )
    val btnFill = if (enabled) {
        Brush.verticalGradient(colors = listOf(colors.primary, colors.primaryDark))
    } else {
        Brush.verticalGradient(colors = listOf(colors.chip, colors.chip))
    }

    Box(
        modifier = modifier
            .height(QuranDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
            if (enabled && !pressed && colors.isNeumorphic) {
                    Modifier.neumorphicExtruded(cornerRadius = 18.dp, isDark = colors.isDark, offset = 4.dp, blurRadius = 7.dp)
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(18.dp),
            color = if (enabled) colors.primaryDark else colors.chip,
            border = BorderStroke(
                width = 0.8.dp,
                color = if (enabled) Color.White.copy(alpha = 0.18f) else colors.divider
            ),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(btnFill)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) Color.White else colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuranOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "outlined_btn_scale"
    )
    val opaqueBg = if (colors.isAtmospheric && !colors.isPopup) colors.surface else colors.surface.copy(alpha = 1f)
    val rimBorder = when {
        colors.isRainGlass && !colors.isPopup -> BorderStroke(0.85.dp, Color(0x528BB8F0))
        colors.isDayNight && !colors.isPopup -> BorderStroke(0.85.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.85.dp, colors.divider)
    }
    Box(
        modifier = modifier
            .height(QuranDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (!isNeu) {
                    Modifier
                } else {
                    Modifier.neumorphicExtruded(
                        cornerRadius = 18.dp,
                        isDark = colors.isDark,
                        offset = 4.dp,
                        blurRadius = 7.dp,
                        strength = if (pressed) 0f else 1f
                    )
                }
            )
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(18.dp),
            color = opaqueBg,
            contentColor = colors.primary,
            border = rimBorder,
            shadowElevation = if (colors.isClassic && !colors.isPopup) 1.dp else 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        when {
                            colors.isAtmospheric && !colors.isPopup -> Modifier
                            isNeu && pressed -> Modifier.background(neumorphicRecessedColor(colors))
                            isNeu -> Modifier.background(neumorphicFaceBrush(colors, opaqueBg))
                            else -> Modifier.background(opaqueBg)
                        }
                    )
                    .then(
                        if (pressed && isNeu) {
                            Modifier.neumorphicInset(
                                cornerRadius = 18.dp,
                                isDark = colors.isDark,
                                offset = 3.5.dp,
                                blurRadius = 6.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CardSection(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalQuranColors.current.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val resolvedBg = if (colors.isPopup || !colors.isAtmospheric) {
        backgroundColor.copy(alpha = 1f)
    } else {
        backgroundColor
    }
    val rimBorder = when {
        colors.isPopup -> BorderStroke(0.95.dp, colors.sheetBorder)
        colors.isRainGlass -> BorderStroke(0.95.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.95.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.95.dp, colors.divider)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isNeu) {
                    Modifier.neumorphicExtruded(
                        cornerRadius = 24.dp,
                        isDark = colors.isDark,
                        offset = 5.dp,
                        blurRadius = 9.dp
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = resolvedBg,
            contentColor = colors.textPrimary,
            border = rimBorder,
            shadowElevation = if (colors.isClassic && !colors.isPopup) 1.dp else 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = when {
                    isNeu -> Modifier.background(neumorphicFaceBrush(colors, resolvedBg))
                    colors.isPopup || !colors.isAtmospheric -> Modifier.background(resolvedBg)
                    else -> Modifier
                },
                content = content
            )
        }
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val trackFill = when {
        isNeu -> neumorphicRecessedColor(colors)
        colors.isPopup -> colors.chip.copy(alpha = 1f)
        !colors.isAtmospheric -> colors.chip.copy(alpha = 1f)
        else -> colors.surface
    }
    val thumbFill = when {
        colors.isPopup -> colors.primarySoft
        colors.isRainGlass -> Color(0x4070B5FF)
        colors.isDayNight && colors.isDark -> Color(0x4070B5FF)
        colors.isDayNight -> Color(0xECFFFFFF)
        isNeu -> colors.surface
        else -> colors.primarySoft
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (colors.isClassic && !colors.isPopup) colors.chip else trackFill)
            .then(
                if (isNeu) {
                    Modifier.neumorphicInset(
                        cornerRadius = 24.dp,
                        isDark = colors.isDark,
                        offset = 3.5.dp,
                        blurRadius = 6.dp
                    )
                } else {
                    Modifier
                }
            )
            .padding(4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val count = options.size.coerceAtLeast(1)
            val segmentWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "segment_indicator_offset"
            )

            // Sliding raised pill thumb
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .then(
                        if (isNeu) {
                            Modifier.neumorphicExtruded(
                                cornerRadius = 20.dp,
                                isDark = colors.isDark,
                                offset = 2.5.dp,
                                blurRadius = 4.5.dp
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(50),
                    color = thumbFill,
                    border = when {
                        colors.isAtmospheric && !colors.isPopup -> BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.65f))
                        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 0.9.dp)
                        else -> BorderStroke(0.8.dp, colors.divider)
                    },
                    shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    isNeu -> Modifier.background(neumorphicFaceBrush(colors, thumbFill))
                                    !colors.isAtmospheric -> Modifier.background(thumbFill)
                                    else -> Modifier
                                }
                            )
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.textSecondary,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "segment_text_color"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelect(index) }
                            .testTag("segment_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = QuranTypographyTokens.Label.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SurahRow(
    surah: SurahEntity,
    isArabicUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    startPadding: androidx.compose.ui.unit.Dp = 16.dp,
    endPadding: androidx.compose.ui.unit.Dp = 16.dp,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = LocalQuranColors.current
    val revLabel = if (surah.revelation.equals("Meccan", ignoreCase = true)) {
        stringResource(R.string.meccan)
    } else {
        stringResource(R.string.medinan)
    }
    val metaText = stringResource(R.string.surah_meta, surah.ayahCount, revLabel)
    val a11yDescription = "Surah ${surah.id}, ${surah.nameTransliteration}, ${surah.ayahCount} verses, ${surah.revelation}"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { contentDescription = a11yDescription }
            .padding(start = startPadding, end = endPadding, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Badge (frosted in Rain Glass, primarySoft pill in Classic, carved inset in Soft Neumorphic)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    when {
                        colors.isNeumorphic -> neumorphicRecessedColor(colors)
                        else -> colors.primarySoft
                    }
                )
                .then(
                    if (colors.isNeumorphic) {
                        Modifier.neumorphicInset(
                            cornerRadius = 20.dp,
                            isDark = colors.isDark,
                            offset = 3.dp,
                            blurRadius = 5.dp
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatNumber(surah.id, isArabicUi),
                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.Bold),
                color = colors.primary
            )
        }
        val activeScript = LocalArabicScript.current
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isArabicUi) ArabicDiacriticsHelper.formatForScript(surah.nameArabic, activeScript) else surah.nameTransliteration,
                style = if (isArabicUi) QuranTypographyTokens.arabicListName(activeScript) else QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaText,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (!isArabicUi) {
            Text(
                text = ArabicDiacriticsHelper.formatForScript(surah.nameArabic, activeScript),
                style = QuranTypographyTokens.arabicListName(activeScript),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 128.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            colors.isNeumorphic -> neumorphicRecessedColor(colors)
                            else -> colors.chip
                        }
                    )
                    .then(
                        if (colors.isNeumorphic) {
                            Modifier.neumorphicInset(
                                cornerRadius = 15.dp,
                                isDark = colors.isDark,
                                offset = 2.5.dp,
                                blurRadius = 4.dp
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    state: AudioPlaybackState,
    isArabicUi: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isActive) return
    val colors = LocalQuranColors.current
    val isNeu = colors.isNeumorphic
    val resolvedBg = if (!colors.isAtmospheric) colors.surface.copy(alpha = 1f) else colors.surface
    val rimBorder = when {
        colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.85.dp, colors.divider)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isNeu) {
                        Modifier.neumorphicExtruded(
                            cornerRadius = 24.dp,
                            isDark = colors.isDark,
                            offset = 4.5.dp,
                            blurRadius = 8.dp
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mini_player"),
                shape = RoundedCornerShape(24.dp),
                color = resolvedBg,
                contentColor = colors.textPrimary,
                border = rimBorder,
                shadowElevation = if (isNeu) 0.dp else if (colors.isAtmospheric) 10.dp else 6.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .then(
                            when {
                                isNeu -> Modifier.background(neumorphicFaceBrush(colors, resolvedBg))
                                !colors.isAtmospheric -> Modifier.background(resolvedBg)
                                else -> Modifier
                            }
                        )
                        .clickable(onClick = onOpenPlayer)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.surahName,
                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.reciterName} • ${formatNumber(state.currentAyahNumber, isArabicUi)}/${formatNumber(state.totalAyahsInSurah, isArabicUi)}",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .then(
                                if (isNeu) {
                                    Modifier.neumorphicExtruded(
                                        cornerRadius = 20.dp,
                                        isDark = colors.isDark,
                                        offset = 2.5.dp,
                                        blurRadius = 4.5.dp
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = if (colors.isClassic) colors.primarySoft else resolvedBg,
                            border = rimBorder,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("mini_player_play_pause")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (isNeu) Modifier.background(neumorphicFaceBrush(colors, resolvedBg)) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.reader_play),
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("mini_player_stop")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

data class TabItem(
    val route: String,
    val labelRes: Int,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector
)

@Composable
fun BottomTabBar(
    tabs: List<TabItem>,
    selectedRoute: String,
    onSelect: (TabItem) -> Unit,
    modifier: Modifier = Modifier,
    homeIsScrollToTop: Boolean = false,
    quranIsScrollToTop: Boolean = false
) {
    val colors = LocalQuranColors.current
    val isDark = colors.isDark
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    // Strictly app-themed claymorphism surfaces derived from LocalQuranColors
    val barTopColor = when {
        colors.isRainGlass -> colors.surface.copy(alpha = 0.88f)
        colors.isDayNight -> colors.surface.copy(alpha = 0.94f)
        isDark -> androidx.compose.ui.graphics.lerp(colors.surface, Color.White, 0.08f)
        else -> androidx.compose.ui.graphics.lerp(colors.surface, Color.White, 0.65f)
    }
    val barBottomColor = when {
        colors.isRainGlass -> colors.surface.copy(alpha = 0.78f)
        colors.isDayNight -> androidx.compose.ui.graphics.lerp(colors.surface, colors.background, 0.35f)
        isDark -> androidx.compose.ui.graphics.lerp(colors.surface, Color.Black, 0.18f)
        else -> androidx.compose.ui.graphics.lerp(colors.surface, colors.primarySoft, 0.38f)
    }
    val barRimTop = when {
        colors.isRainGlass -> Color(0x70B7D5FF)
        isDark -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val barRimBottom = when {
        isDark || colors.isRainGlass -> Color.Black.copy(alpha = 0.42f)
        else -> colors.primary.copy(alpha = 0.12f)
    }
    val barBorder = when {
        colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
        isDark -> BorderStroke(0.85.dp, colors.divider)
        else -> BorderStroke(0.85.dp, colors.divider.copy(alpha = 0.9f))
    }

    val selTopColor = when {
        colors.isRainGlass -> colors.primary.copy(alpha = 0.28f)
        isDark -> androidx.compose.ui.graphics.lerp(colors.primarySoft, Color.White, 0.08f)
        else -> Color.White
    }
    val selBottomColor = when {
        colors.isRainGlass -> colors.primary.copy(alpha = 0.16f)
        isDark -> colors.primarySoft
        else -> androidx.compose.ui.graphics.lerp(colors.primarySoft, colors.surface, 0.35f)
    }
    val selRimTop = when {
        colors.isRainGlass -> Color(0x77CFE5FF)
        isDark -> Color.White.copy(alpha = 0.20f)
        else -> Color.White
    }
    val selRimBottom = when {
        isDark || colors.isRainGlass -> Color.Black.copy(alpha = 0.30f)
        else -> colors.primary.copy(alpha = 0.14f)
    }

    // Track per-tab formation trigger strictly on real tab transitions (never on back-navigation!)
    val tabFormationKeys = remember(tabs.size) {
        androidx.compose.runtime.mutableStateListOf<Int>().apply {
            repeat(tabs.size) { add(0) }
        }
    }

    // Selection capsule squash-and-stretch settle physics
    val capsuleScaleX = remember { Animatable(1f) }
    val capsuleScaleY = remember { Animatable(1f) }
    val glideEase = remember { CubicBezierEasing(0.32f, 0.72f, 0f, 1f) }
    val settleEase = remember { CubicBezierEasing(0.34f, 1.32f, 0.64f, 1f) }

    LaunchedEffect(selectedRoute, tabs.size) {
        val prevRoute = ClayTabBarSession.lastSelectedRoute
        val isActualTabTransition = ClayTabBarSession.consumeAnimationFor(selectedRoute) ||
            (ClayTabBarSession.hasRenderedOnce && prevRoute != null && prevRoute != selectedRoute)

        ClayTabBarSession.hasRenderedOnce = true
        ClayTabBarSession.lastSelectedRoute = selectedRoute

        if (!isActualTabTransition) {
            return@LaunchedEffect
        }
        if (selectedIndex in 0 until tabFormationKeys.size) {
            tabFormationKeys[selectedIndex] = tabFormationKeys[selectedIndex] + 1
        }
        delay(120L)
        launch {
            capsuleScaleX.snapTo(1.10f)
            capsuleScaleX.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 520
                    1.10f at 0 using settleEase
                    0.96f at 190 using settleEase
                    1.0f at 520
                }
            )
        }
        launch {
            capsuleScaleY.snapTo(0.88f)
            capsuleScaleY.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 520
                    0.88f at 0 using settleEase
                    1.04f at 190 using settleEase
                    1.0f at 520
                }
            )
        }
    }

    val barShape = RoundedCornerShape(999.dp)
    val barHeight = 68.dp
    val innerPad = 6.dp
    val itemGap = 2.dp
    val capsuleCorner = 26.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
            shape = barShape,
            color = Color.Transparent,
            border = barBorder,
            shadowElevation = if (isDark || colors.isRainGlass) 12.dp else 8.dp,
            tonalElevation = 0.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(barTopColor, barBottomColor)
                        )
                    )
                    // Inner molded clay bevel: top highlight + bottom subtle tint
                    .drawWithContent {
                        drawContent()
                        val r = size.height / 2f
                        val insetPath = Path().apply {
                            addRoundRect(
                                RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r))
                            )
                        }
                        clipPath(insetPath) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(barRimTop, Color.Transparent),
                                    startY = 0f,
                                    endY = 4.dp.toPx()
                                ),
                                size = Size(size.width, 4.dp.toPx())
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, barRimBottom),
                                    startY = size.height - 6.dp.toPx(),
                                    endY = size.height
                                ),
                                topLeft = Offset(0f, size.height - 6.dp.toPx()),
                                size = Size(size.width, 6.dp.toPx())
                            )
                        }
                    }
                    .padding(innerPad)
            ) {
                val count = tabs.size.coerceAtLeast(1)
                val totalGap = itemGap * (count - 1)
                val tabWidth = ((maxWidth - totalGap) / count).coerceAtLeast(0.dp)
                val activeOffset by animateDpAsState(
                    targetValue = (tabWidth + itemGap) * selectedIndex,
                    animationSpec = tween(durationMillis = 480, easing = glideEase),
                    label = "clay_capsule_offset"
                )

                // Gliding sculpted clay selection capsule (hardware-safe Compose elevation)
                Surface(
                    modifier = Modifier
                        .offset(x = activeOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = capsuleScaleX.value.coerceIn(0.85f, 1.2f)
                            scaleY = capsuleScaleY.value.coerceIn(0.80f, 1.15f)
                        },
                    shape = RoundedCornerShape(capsuleCorner),
                    color = Color.Transparent,
                    border = BorderStroke(
                        0.75.dp,
                        if (isDark || colors.isRainGlass) colors.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.9f)
                    ),
                    shadowElevation = if (isDark || colors.isRainGlass) 2.dp else 4.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(selTopColor, selBottomColor)
                                )
                            )
                            .drawWithContent {
                                drawContent()
                                val r = capsuleCorner.toPx()
                                val selPath = Path().apply {
                                    addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
                                }
                                clipPath(selPath) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(selRimTop, Color.Transparent),
                                            startY = 0f,
                                            endY = 3.5.dp.toPx()
                                        ),
                                        size = Size(size.width, 3.5.dp.toPx())
                                    )
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, selRimBottom),
                                            startY = size.height - 5.dp.toPx(),
                                            endY = size.height
                                        ),
                                        topLeft = Offset(0f, size.height - 5.dp.toPx()),
                                        size = Size(size.width, 5.dp.toPx())
                                    )
                                }
                            }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(itemGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = tab.route == selectedRoute
                        val formKey = tabFormationKeys.getOrNull(idx) ?: 0
                        val palette = remember(tab.route, colors.primary, colors.gold, colors.textSecondary, isDark) {
                            clayPaletteForRoute(
                                route = tab.route,
                                primaryColor = colors.primary,
                                goldColor = colors.gold,
                                mutedColor = colors.textSecondary,
                                isDark = isDark || colors.isRainGlass
                            )
                        }
                        val tabInteraction = remember { MutableInteractionSource() }
                        val tabPressed by tabInteraction.collectIsPressedAsState()
                        TactileHapticOnPress(tabInteraction)

                        val labelOffsetY = remember { Animatable(0f) }
                        val labelAlpha = remember { Animatable(1f) }
                        LaunchedEffect(selected, formKey) {
                            if (selected && formKey > 0) {
                                labelOffsetY.snapTo(5f)
                                labelAlpha.snapTo(0.35f)
                                launch {
                                    labelOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(460, easing = settleEase)
                                    )
                                }
                                launch {
                                    labelAlpha.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(460)
                                    )
                                }
                            } else {
                                labelOffsetY.snapTo(0f)
                                labelAlpha.snapTo(1f)
                            }
                        }

                        val inactiveLabelColor = colors.textSecondary
                        val activeLabelColor = if (isDark || colors.isRainGlass) palette.activeLabelDark else palette.activeLabelLight
                        val tintColor by animateColorAsState(
                            targetValue = if (selected) activeLabelColor else inactiveLabelColor,
                            animationSpec = tween(durationMillis = 280),
                            label = "clay_tab_lbl_color"
                        )

                        val denseTabs = tabs.size >= 5
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .tactile3DPress(pressed = tabPressed, depthScale = 0.89f, tiltXDeg = 14f, pressDropDp = 2.0f)
                                .clip(RoundedCornerShape(capsuleCorner))
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = androidx.compose.material3.ripple(
                                        bounded = true,
                                        color = colors.primary.copy(alpha = 0.14f)
                                    ),
                                    onClick = {
                                        if (tab.route != selectedRoute) {
                                            ClayTabBarSession.markTabTransition(tab.route)
                                        }
                                        onSelect(tab)
                                    }
                                )
                                .padding(horizontal = 2.dp)
                                .testTag("tab_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val isScrollToTop = selected && (
                                (tab.route == "home" && homeIsScrollToTop) ||
                                    (tab.route == "quran" && quranIsScrollToTop)
                                )
                            if (isScrollToTop) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (colors.isAtmospheric) colors.sheetSurface else colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (colors.isAtmospheric) colors.primary.copy(alpha = 0.65f) else colors.divider
                                    ),
                                    shadowElevation = if (isDark || colors.isRainGlass) 2.dp else 3.dp,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.size(if (denseTabs) 32.dp else 34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.scroll_to_top),
                                            tint = colors.primary,
                                            modifier = Modifier.size(if (denseTabs) 22.dp else 24.dp)
                                        )
                                    }
                                }
                            } else {
                                BottomTab3DIcon(
                                    route = tab.route,
                                    selected = selected,
                                    pressed = tabPressed,
                                    primaryColor = colors.primary,
                                    goldColor = colors.gold,
                                    mutedColor = colors.textSecondary,
                                    isDark = isDark || colors.isRainGlass,
                                    contentDescription = stringResource(tab.labelRes),
                                    size = if (denseTabs) 29.dp else 32.dp,
                                    formationKey = formKey
                                )
                            }
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = if (isScrollToTop) "Top" else stringResource(tab.labelRes),
                                style = QuranTypographyTokens.Caption.copy(
                                    fontSize = if (denseTabs) TextUnit(10f, TextUnitType.Sp) else TextUnit(10.5f, TextUnitType.Sp),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tintColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.graphicsLayer {
                                    translationY = labelOffsetY.value * density
                                    alpha = labelAlpha.value.coerceIn(0f, 1f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
