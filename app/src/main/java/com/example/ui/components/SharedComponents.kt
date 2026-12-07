package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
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
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranExtendedColors
import com.example.ui.theme.QuranTypographyTokens
import com.example.ui.theme.ScrimColor
import com.example.ui.theme.popupColorScheme

val LocalBottomChromePadding = compositionLocalOf<Dp> { 0.dp }

@Composable
fun appBackdropBrush(): Brush {
    val colors = LocalQuranColors.current
    return if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0C140F),
                Color(0xFF121914),
                Color(0xFF0D1510)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE9F1EB),
                Color(0xFFF2F6F2),
                Color(0xFFE5EEE7)
            )
        )
    }
}

/**
 * Draws a soft elevation shadow strictly OUTSIDE the rounded bounds using ClipOp.Difference.
 */
fun Modifier.quranOuterShadow(
    cornerRadius: Dp,
    isDark: Boolean = false,
    alpha: Float = if (isDark) 0.28f else 0.07f,
    layers: Int = 3,
    spreadStep: Dp = 1.6.dp,
    offsetY: Dp = 2.dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val offsetYPx = offsetY.toPx()
    val cardPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        )
    }
    clipPath(cardPath, clipOp = ClipOp.Difference) {
        for (i in layers downTo 1) {
            val spread = spreadStep.toPx() * i
            val layerAlpha = alpha * (1f - (i - 1f) / layers.toFloat()) * 0.72f
            val r = radiusPx + spread
            drawRoundRect(
                color = Color.Black.copy(alpha = layerAlpha),
                topLeft = Offset(-spread * 0.55f, offsetYPx - spread * 0.18f),
                size = Size(size.width + spread * 1.1f, size.height + spread * 1.04f),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
}

@Composable
fun QuranCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    shadowElevation: Dp = 4.dp,
    containerColor: Color = LocalQuranColors.current.surface,
    borderColor: Color = LocalQuranColors.current.divider,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalQuranColors.current
    val opaqueContainer = containerColor.copy(alpha = 1f)
    val opaqueBorder = borderColor.copy(alpha = 1f)
    val outerMod = modifier
        .fillMaxWidth()
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.quranOuterShadow(cornerRadius = cornerRadius, isDark = colors.isDark)
            } else {
                Modifier
            }
        )
    Box(modifier = outerMod) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = opaqueContainer,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, opaqueBorder),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(opaqueContainer),
                    content = content
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = opaqueContainer,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, opaqueBorder),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(opaqueContainer),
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
    val m3Scheme = popupColorScheme(popupColors.isDark)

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
    val m3Scheme = popupColorScheme(popupColors.isDark)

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
        val opaqueBg = if (popupColors.isDark) Color(0xFF15241C) else popupColors.primaryDark
        val borderColor = if (popupColors.isDark) popupColors.primary else GoldAccent
        CompositionLocalProvider(LocalQuranColors provides popupColors) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .quranOuterShadow(cornerRadius = 22.dp, isDark = popupColors.isDark, alpha = 0.14f)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = opaqueBg,
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 0.dp,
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

@Composable
fun ActiveDownloadsCard(
    activeDownloads: List<DownloadEntity>,
    onCancel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeDownloads.isEmpty()) return
    val colors = LocalQuranColors.current
    val opaqueBg = colors.primarySoft.copy(alpha = 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .quranOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = opaqueBg,
            contentColor = colors.textPrimary,
            border = BorderStroke(1.dp, colors.primary),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_downloads_card")
        ) {
            Column(
                modifier = Modifier
                    .background(opaqueBg)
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
    borderColor: Color = LocalQuranColors.current.divider
) {
    val colors = LocalQuranColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "circle_btn_scale"
    )
    val opaqueContainer = containerColor.copy(alpha = 1f)
    val opaqueBorder = borderColor.copy(alpha = 1f)

    Box(
        modifier = modifier
            .size(QuranDimens.IconCircleSize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .quranOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark, spreadStep = 1.4.dp, offsetY = 1.5.dp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = opaqueContainer,
            contentColor = iconTint,
            border = BorderStroke(1.dp, opaqueBorder),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(opaqueContainer),
                contentAlignment = Alignment.Center
            ) {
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
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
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
                if (enabled) {
                    Modifier.quranOuterShadow(cornerRadius = 26.dp, isDark = colors.isDark, alpha = 0.14f)
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(50),
            color = if (enabled) colors.primaryDark else colors.chip,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) colors.primaryDark else colors.divider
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "outlined_btn_scale"
    )
    val opaqueBg = colors.surface.copy(alpha = 1f)
    Box(
        modifier = modifier
            .height(QuranDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .quranOuterShadow(cornerRadius = 26.dp, isDark = colors.isDark)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(50),
            color = opaqueBg,
            contentColor = colors.primary,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(opaqueBg)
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
    val opaqueBg = backgroundColor.copy(alpha = 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .quranOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = opaqueBg,
            contentColor = colors.textPrimary,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.background(opaqueBg),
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
    val trackFill = colors.chip.copy(alpha = 1f)
    val thumbFill = (if (colors.isDark) colors.primaryDark else colors.surface).copy(alpha = 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .quranOuterShadow(cornerRadius = 23.dp, isDark = colors.isDark)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(50),
            color = trackFill,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(trackFill)
                    .padding(3.5.dp)
            ) {
                val count = options.size.coerceAtLeast(1)
                val segmentWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "segment_indicator_offset"
                )

                // Sliding opaque pill thumb
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .quranOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark, spreadStep = 1.dp, offsetY = 1.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(50),
                        color = thumbFill,
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (colors.isDark) colors.primary else colors.divider
                        ),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(thumbFill))
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    options.forEachIndexed { index, label ->
                        val selected = index == selectedIndex
                        val textColor by animateColorAsState(
                            targetValue = when {
                                selected && colors.isDark -> Color.White
                                selected -> colors.primary
                                else -> colors.textSecondary
                            },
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
}

@Composable
fun SurahRow(
    surah: SurahEntity,
    isArabicUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = colors.primarySoft,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = formatNumber(surah.id, isArabicUi),
                    style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isArabicUi) ArabicDiacriticsHelper.formatSilkDisplay(surah.nameArabic) else surah.nameTransliteration,
                style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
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
                text = ArabicDiacriticsHelper.formatSilkDisplay(surah.nameArabic),
                style = QuranTypographyTokens.ArabicListName,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            Surface(
                shape = CircleShape,
                color = colors.chip,
                border = BorderStroke(0.75.dp, colors.divider),
                tonalElevation = 0.dp,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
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
    val opaqueBg = colors.surface.copy(alpha = 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 8.dp)
            .quranOuterShadow(cornerRadius = 24.dp, isDark = colors.isDark, alpha = if (colors.isDark) 0.38f else 0.12f)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_player"),
            shape = RoundedCornerShape(24.dp),
            color = opaqueBg,
            contentColor = colors.textPrimary,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .background(opaqueBg)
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
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = colors.primarySoft,
                    border = BorderStroke(1.dp, colors.divider),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.reader_play),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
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
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val opaqueBarBg = colors.surface.copy(alpha = 1f)
    val opaqueCapsuleBg = colors.primarySoft.copy(alpha = 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(QuranDimens.BottomTabBarHeight)
                .quranOuterShadow(cornerRadius = 32.dp, isDark = colors.isDark, alpha = if (colors.isDark) 0.40f else 0.12f)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(32.dp),
                color = opaqueBarBg,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, colors.divider),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(opaqueBarBg)
                        .padding(4.dp)
                ) {
                    val count = tabs.size.coerceAtLeast(1)
                    val tabWidth = maxWidth / count
                    val activeOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                        label = "floating_tab_pill_offset"
                    )

                    // Sliding opaque active capsule
                    Surface(
                        modifier = Modifier
                            .offset(x = activeOffset)
                            .width(tabWidth)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(28.dp),
                        color = opaqueCapsuleBg,
                        border = BorderStroke(1.dp, colors.divider),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(opaqueCapsuleBg)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.route == selectedRoute
                            val tintColor by animateColorAsState(
                                targetValue = if (selected) colors.primary else colors.textSecondary,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "tab_tint"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { onSelect(tab) }
                                    .testTag("tab_${tab.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = tintColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = tintColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
