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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.quran.SurahEntity
import com.example.data.user.DownloadEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

val LocalBottomChromePadding = compositionLocalOf<Dp> { 0.dp }

/**
 * Subtle ambient atmospheric backdrop so Apple-style translucent glass surfaces show depth.
 */
@Composable
fun appleBackdropBrush(): Brush {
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
 * Draws a soft drop shadow strictly OUTSIDE the rounded bounds using ClipOp.Difference so
 * semi-transparent glass fills never suffer from muddy interior shadow bleed.
 */
fun Modifier.appleOuterShadow(
    cornerRadius: Dp,
    isDark: Boolean = false,
    alpha: Float = if (isDark) 0.28f else 0.06f,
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
fun appleGlassFillBrush(
    topAlphaLight: Float = 0.76f,
    bottomAlphaLight: Float = 0.60f,
    topAlphaDark: Float = 0.72f,
    bottomAlphaDark: Float = 0.56f
): Brush {
    val colors = LocalQuranColors.current
    return Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                Color(0xFF1E2621).copy(alpha = topAlphaDark),
                Color(0xFF171E1A).copy(alpha = bottomAlphaDark)
            )
        } else {
            listOf(
                Color(0xFFFCFEFC).copy(alpha = topAlphaLight),
                Color(0xFFF3F7F3).copy(alpha = bottomAlphaLight)
            )
        }
    )
}

@Composable
fun appleGlassBorderBrush(): Brush {
    val colors = LocalQuranColors.current
    return Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                Color.White.copy(alpha = 0.22f),
                colors.divider.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.08f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.96f),
                colors.divider.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.52f)
            )
        }
    )
}

@Composable
fun QuranGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    shadowElevation: Dp = 4.dp,
    fillBrush: Brush = appleGlassFillBrush(),
    borderBrush: Brush = appleGlassBorderBrush(),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalQuranColors.current
    val outerMod = modifier
        .fillMaxWidth()
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.appleOuterShadow(cornerRadius = cornerRadius, isDark = colors.isDark)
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
                color = Color.Transparent,
                border = BorderStroke(0.85.dp, borderBrush),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fillBrush),
                    content = content
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(0.85.dp, borderBrush),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fillBrush),
                    content = content
                )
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
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.divider)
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
        val containerBrush = Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(Color(0xFF1E3127), Color(0xFF15241C))
            } else {
                listOf(colors.primaryDark, colors.primaryDark)
            }
        )
        val borderColor = if (colors.isDark) colors.primary.copy(alpha = 0.65f) else GoldAccent.copy(alpha = 0.75f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .appleOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark, alpha = 0.14f)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (colors.isDark) Color(0xFF15241C) else colors.primaryDark,
                border = BorderStroke(0.9.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_snackbar")
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(containerBrush)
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
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .appleOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(0.9.dp, colors.primary.copy(alpha = 0.40f)),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_downloads_card")
        ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.primarySoft.copy(alpha = 0.86f),
                            colors.primarySoft.copy(alpha = 0.68f)
                        )
                    )
                )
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
                    HorizontalDivider(color = colors.primary.copy(alpha = 0.16f))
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
                        trackColor = colors.surface.copy(alpha = 0.65f),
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
    val glassFill = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(containerColor.copy(alpha = 0.78f), containerColor.copy(alpha = 0.62f))
        } else {
            listOf(containerColor.copy(alpha = 0.86f), containerColor.copy(alpha = 0.72f))
        }
    )
    val rimBrush = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(Color.White.copy(alpha = 0.24f), borderColor.copy(alpha = 0.55f))
        } else {
            listOf(Color.White.copy(alpha = 0.96f), borderColor.copy(alpha = 0.72f))
        }
    )

    Box(
        modifier = modifier
            .size(QuranDimens.IconCircleSize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .appleOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark, spreadStep = 1.4.dp, offsetY = 1.5.dp)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(0.85.dp, rimBrush),
            shadowElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glassFill),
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
    val glassFill = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(
                colors.primary.copy(alpha = 0.88f),
                colors.primaryDark.copy(alpha = 0.94f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(colors.chip.copy(alpha = 0.7f), colors.chip.copy(alpha = 0.6f))
        )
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
                    Modifier.appleOuterShadow(cornerRadius = 26.dp, isDark = colors.isDark, alpha = 0.14f)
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
            color = Color.Transparent,
            border = BorderStroke(
                width = 0.9.dp,
                color = if (enabled) Color.White.copy(alpha = 0.34f) else colors.divider
            ),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glassFill)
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
    Box(
        modifier = modifier
            .height(QuranDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .appleOuterShadow(cornerRadius = 26.dp, isDark = colors.isDark)
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            border = BorderStroke(0.9.dp, appleGlassBorderBrush()),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        appleGlassFillBrush(
                            topAlphaLight = 0.78f,
                            bottomAlphaLight = 0.60f,
                            topAlphaDark = 0.68f,
                            bottomAlphaDark = 0.52f
                        )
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
    val fillBrush = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(backgroundColor.copy(alpha = 0.74f), backgroundColor.copy(alpha = 0.58f))
        } else {
            listOf(backgroundColor.copy(alpha = 0.78f), backgroundColor.copy(alpha = 0.62f))
        }
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .appleOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(0.85.dp, appleGlassBorderBrush()),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.background(fillBrush),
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
    val trackFill = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(colors.chip.copy(alpha = 0.76f), colors.chip.copy(alpha = 0.60f))
        } else {
            listOf(colors.chip.copy(alpha = 0.78f), colors.chip.copy(alpha = 0.62f))
        }
    )
    val thumbFill = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(colors.primary.copy(alpha = 0.90f), colors.primaryDark.copy(alpha = 0.92f))
        } else {
            listOf(Color.White.copy(alpha = 0.94f), colors.primarySoft.copy(alpha = 0.80f))
        }
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .appleOuterShadow(cornerRadius = 23.dp, isDark = colors.isDark)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            border = BorderStroke(0.8.dp, appleGlassBorderBrush()),
            shadowElevation = 0.dp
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

                // Sliding frosted glass pill thumb
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .appleOuterShadow(cornerRadius = 20.dp, isDark = colors.isDark, spreadStep = 1.dp, offsetY = 1.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 0.75.dp,
                            color = if (colors.isDark) Color.White.copy(alpha = 0.25f) else colors.primary.copy(alpha = 0.18f)
                        ),
                        shadowElevation = 0.dp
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
            color = colors.primarySoft.copy(alpha = 0.82f),
            border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.22f)),
            shadowElevation = 0.dp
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
                color = colors.chip.copy(alpha = 0.65f),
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
    val frostedBrush = appleGlassFillBrush(
        topAlphaLight = 0.92f,
        bottomAlphaLight = 0.86f,
        topAlphaDark = 0.90f,
        bottomAlphaDark = 0.84f
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 8.dp)
            .appleOuterShadow(cornerRadius = 24.dp, isDark = colors.isDark, alpha = if (colors.isDark) 0.34f else 0.09f)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_player"),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(0.9.dp, appleGlassBorderBrush()),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .background(frostedBrush)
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
                    color = colors.primarySoft.copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, colors.primary.copy(alpha = 0.25f)),
                    shadowElevation = 0.dp,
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
    val translucentBrush = appleGlassFillBrush(
        topAlphaLight = 0.92f,
        bottomAlphaLight = 0.86f,
        topAlphaDark = 0.90f,
        bottomAlphaDark = 0.84f
    )
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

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
                .appleOuterShadow(cornerRadius = 32.dp, isDark = colors.isDark, alpha = if (colors.isDark) 0.36f else 0.10f)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(32.dp),
                color = Color.Transparent,
                border = BorderStroke(0.95.dp, appleGlassBorderBrush()),
                shadowElevation = 0.dp
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(translucentBrush)
                        .padding(4.dp)
                ) {
                    val count = tabs.size.coerceAtLeast(1)
                    val tabWidth = maxWidth / count
                    val activeOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                        label = "floating_tab_pill_offset"
                    )

                    // Sliding translucent glass active capsule
                    Surface(
                        modifier = Modifier
                            .offset(x = activeOffset)
                            .width(tabWidth)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (colors.isDark) colors.primary.copy(alpha = 0.42f) else colors.primary.copy(alpha = 0.22f)
                        ),
                        shadowElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (colors.isDark) {
                                            listOf(
                                                colors.primary.copy(alpha = 0.30f),
                                                colors.primarySoft.copy(alpha = 0.42f)
                                            )
                                        } else {
                                            listOf(
                                                colors.primarySoft.copy(alpha = 0.90f),
                                                Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    )
                                )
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

