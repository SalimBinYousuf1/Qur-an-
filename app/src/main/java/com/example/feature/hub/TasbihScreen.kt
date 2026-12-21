package com.example.feature.hub

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.data.prefs.UserSettings
import com.example.ui.components.CardSection
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

@Composable
fun TasbihScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())

    val presets = IslamicHubData.tasbihPresets
    val presetIdx = settings.tasbihPresetIndex.coerceIn(0, presets.lastIndex)
    val preset = presets[presetIdx]
    val count = settings.tasbihCount
    val target = settings.tasbihTarget.coerceAtLeast(1)
    val cycleCount = count % target
    val completedRounds = count / target
    val progressTarget = if (count > 0 && cycleCount == 0) 1f else cycleCount.toFloat() / target.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 180),
        label = "tasbih_ring"
    )
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = "Digital Tasbih",
                    onBack = onBack,
                    trailing = {
                        Surface(
                            onClick = { showResetDialog = true },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(0.8.dp, colors.divider),
                            tonalElevation = 0.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Reset counter",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("tasbih_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Preset selector strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEachIndexed { idx, item ->
                            val selected = idx == presetIdx
                            Surface(
                                onClick = {
                                    scope.launch {
                                        container.preferences.setTasbihPresetIndex(idx)
                                        container.preferences.setTasbihTarget(item.recommendedTarget)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.primary else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.primary else colors.divider),
                                tonalElevation = 0.dp,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item.transliteration,
                                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Active Dhikr Card
                    CardSection {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = preset.arabic,
                                style = QuranTypographyTokens.quranText(32, activeScript),
                                color = colors.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = preset.transliteration,
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = preset.meaning,
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Tactile Ring Counter Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(244.dp)
                            .clip(CircleShape)
                            .clickable {
                                val next = count + 1
                                val hitGoal = (next % target == 0)
                                view.performHapticFeedback(
                                    if (hitGoal) HapticFeedbackConstants.LONG_PRESS
                                    else HapticFeedbackConstants.CLOCK_TICK
                                )
                                scope.launch { container.preferences.setTasbihCount(next) }
                            }
                            .testTag("tasbih_tap_button")
                    ) {
                        val trackColor = colors.divider.copy(alpha = 0.7f)
                        val activeColor = colors.primary
                        val innerColor = colors.surface
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 14.dp.toPx()
                            val pad = strokeW / 2f + 6.dp.toPx()
                            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                            drawCircle(color = innerColor, radius = (size.minDimension / 2f) - strokeW - 10.dp.toPx())
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = activeColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$count",
                                style = QuranTypographyTokens.ScreenTitle.copy(
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Target $target • Rounds: $completedRounds",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap anywhere inside",
                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary
                            )
                        }
                    }

                    // Target options
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(33, 34, 99, 100).forEach { goal ->
                            val selected = target == goal
                            Surface(
                                onClick = {
                                    scope.launch { container.preferences.setTasbihTarget(goal) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.primarySoft else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.primary else colors.divider),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$goal",
                                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.primary else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showResetDialog = false },
            extendedColors = popupColors,
            title = {
                Text("Reset Tasbih Counter?", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary)
            },
            text = {
                Text("This will reset your saved count of $count back to 0.", style = QuranTypographyTokens.Body, color = popupColors.textSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch { container.preferences.setTasbihCount(0) }
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = popupColors.primary, contentColor = Color.White)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = popupColors.textSecondary)
                }
            }
        )
    }
}
