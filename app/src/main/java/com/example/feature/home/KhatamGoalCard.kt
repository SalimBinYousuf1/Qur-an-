package com.example.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.UserSettings
import com.example.domain.usecase.KhatamPlanner
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun KhatamGoalCard(
    settings: UserSettings,
    currentPage: Int,
    totalPages: Int,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSetDailyGoal: (Int) -> Unit,
    onSelectTargetDays: (Int) -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    var showPlanner by remember { mutableStateOf(false) }

    val pagesToday = remember(settings.pagesReadToday, settings.lastReadDateKey) {
        KhatamPlanner.effectivePagesReadToday(settings.pagesReadToday, settings.lastReadDateKey)
    }
    val streak = remember(settings.readingStreakDays, settings.lastReadDateKey) {
        KhatamPlanner.effectiveStreakDays(settings.readingStreakDays, settings.lastReadDateKey)
    }
    val targetFraction = KhatamPlanner.dailyProgressFraction(pagesToday, settings.dailyPageGoal)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 550),
        label = "khatam_ring_sweep"
    )
    val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
    val estDays = KhatamPlanner.estimatedDaysRemaining(remainingPages, settings.dailyPageGoal)
    val isGoalDone = pagesToday >= settings.dailyPageGoal
    val isNeu = colors.isNeumorphic
    val cardBorder = when {
        colors.isRainGlass -> BorderStroke(0.9.dp, Color(0x528BB8F0))
        colors.isDayNight -> BorderStroke(0.9.dp, colors.divider)
        isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
        else -> BorderStroke(0.9.dp, colors.divider)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1040.dp)
                .padding(horizontal = horizontalPad)
                .padding(top = 12.dp)
                .then(
                    if (isNeu) {
                        Modifier.neumorphicExtruded(
                            cornerRadius = 22.dp,
                            isDark = colors.isDark,
                            offset = 4.dp,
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
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showPlanner = true }
                    .testTag("khatam_goal_card"),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = cardBorder,
                shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            when {
                                isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                !colors.isAtmospheric -> Modifier.background(colors.surface)
                                else -> Modifier
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Animated Daily Goal Progress Ring
                    Box(
                        modifier = Modifier.size(54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = colors.divider.copy(alpha = if (colors.isDark) 0.55f else 0.7f)
                        val activeColor = if (isGoalDone) Color(0xFF10B981) else colors.primary
                        Canvas(modifier = Modifier.size(52.dp)) {
                            val strokeW = 5.5.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            if (animatedFraction > 0.005f) {
                                drawArc(
                                    color = activeColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        if (isGoalDone) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Goal complete",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = "$pagesToday/${settings.dailyPageGoal}",
                                style = QuranTypographyTokens.Caption.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isGoalDone) "Daily Goal Complete" else "Daily Reading Goal",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            if (streak > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.primary.copy(alpha = if (colors.isDark) 0.20f else 0.12f),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocalFireDepartment,
                                            contentDescription = "Reading streak",
                                            tint = colors.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "${streak}d",
                                            style = QuranTypographyTokens.Caption.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.primary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val subtitle = if (estDays == 0) {
                            "Khatam milestone reached • ${settings.dailyPageGoal} pg/day"
                        } else {
                            "Khatam in ~$estDays days • ${settings.dailyPageGoal} pg/day"
                        }
                        Text(
                            text = subtitle,
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                    }

                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Configure Khatam goal",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showPlanner) {
        KhatamPlannerDialog(
            settings = settings,
            pagesToday = pagesToday,
            remainingPages = remainingPages,
            onSelectTargetDays = onSelectTargetDays,
            onSetDailyGoal = onSetDailyGoal,
            onResetToday = onResetToday,
            onDismiss = { showPlanner = false }
        )
    }
}

@Composable
private fun KhatamPlannerDialog(
    settings: UserSettings,
    pagesToday: Int,
    remainingPages: Int,
    onSelectTargetDays: (Int) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onResetToday: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalQuranColors.current
    val estDays = KhatamPlanner.estimatedDaysRemaining(remainingPages, settings.dailyPageGoal)

    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Khatam Planner",
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khatam_planner_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose how quickly you want to complete the Qur'an, or set a custom daily page target.",
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KhatamPlanner.PRESET_TARGET_DAYS.forEach { days ->
                        val selected = settings.dailyPageGoal == KhatamPlanner.pagesPerDayForTarget(days)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTargetDays(days) },
                            label = { Text("${days}d") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primarySoft,
                                selectedLabelColor = colors.primary,
                                labelColor = colors.textPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.divider,
                                selectedBorderColor = colors.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("khatam_preset_${days}d")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.divider),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSetDailyGoal((settings.dailyPageGoal - 1).coerceAtLeast(1)) },
                            modifier = Modifier.testTag("khatam_goal_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = "Decrease daily goal",
                                tint = colors.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${settings.dailyPageGoal} pages / day",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Est. completion: ~$estDays days",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = { onSetDailyGoal((settings.dailyPageGoal + 1).coerceAtMost(50)) },
                            modifier = Modifier.testTag("khatam_goal_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Increase daily goal",
                                tint = colors.textPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Read today: $pagesToday pages",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                    if (pagesToday > 0) {
                        TextButton(onClick = onResetToday) {
                            Text("Reset today", color = colors.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            QuranPrimaryButton(
                text = "Done",
                onClick = onDismiss
            )
        }
    )
}
