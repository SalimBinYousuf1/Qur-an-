package com.example.feature.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.data.prefs.UserSettings
import com.example.ui.components.CardSection
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.StandardTopBar
import com.example.ui.components.Tactile3DIconBadge
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

private data class QadaRowModel(
    val key: String,
    val label: String,
    val subtitle: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun QadaTrackerScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    var showResetConfirm by remember { mutableStateOf(false) }

    val rows = listOf(
        QadaRowModel("FAJR", "Fajr", "2 Fard", settings.qadaFajr, Icons.Outlined.WbTwilight, Color(0xFF0EA5E9)),
        QadaRowModel("DHUHR", "Dhuhr", "4 Fard", settings.qadaDhuhr, Icons.Outlined.WbSunny, Color(0xFFF59E0B)),
        QadaRowModel("ASR", "Asr", "4 Fard", settings.qadaAsr, Icons.Outlined.WbSunny, Color(0xFFD97706)),
        QadaRowModel("MAGHRIB", "Maghrib", "3 Fard", settings.qadaMaghrib, Icons.Outlined.WbTwilight, Color(0xFFEA580C)),
        QadaRowModel("ISHA", "Isha", "4 Fard", settings.qadaIsha, Icons.Outlined.Bedtime, Color(0xFF6366F1)),
        QadaRowModel("WITR", "Witr", "3 Wajib", settings.qadaWitr, Icons.Outlined.NightsStay, Color(0xFF7C3AED)),
        QadaRowModel("FASTS", "Missed Fasts", "Ramadan Qada", settings.qadaFasts, Icons.Outlined.CalendarToday, Color(0xFF0D9488))
    )
    val totalPrayers = settings.qadaFajr + settings.qadaDhuhr + settings.qadaAsr +
        settings.qadaMaghrib + settings.qadaIsha + settings.qadaWitr

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = "Qada Tracker",
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("qada_tracker_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(padding),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "REMAINING QADA PRAYERS",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = totalPrayers.toString(),
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary
                                )
                                Text(
                                    text = "Missed Fasts: ${settings.qadaFasts} • Saved automatically offline",
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.textSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { scope.launch { container.preferences.addQadaFullDay() } },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("qada_add_full_day")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("+1 Full Day", fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = { showResetConfirm = true },
                                        border = BorderStroke(1.dp, colors.divider),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset all", tint = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    items(rows, key = { it.key }) { row ->
                        val minusInteraction = remember { MutableInteractionSource() }
                        val plusInteraction = remember { MutableInteractionSource() }
                        val minusPressed by minusInteraction.collectIsPressedAsState()
                        val plusPressed by plusInteraction.collectIsPressedAsState()
                        TactileHapticOnPress(minusInteraction, enabled = settings.hapticsEnabled)
                        TactileHapticOnPress(plusInteraction, enabled = settings.hapticsEnabled)

                        CardSection {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Tactile3DIconBadge(
                                    icon = row.icon,
                                    contentDescription = null,
                                    accentColor = row.accent,
                                    isDark = colors.isDark,
                                    size = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.label,
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                }
                                Surface(
                                    onClick = { scope.launch { container.preferences.adjustQada(row.key, -1) } },
                                    interactionSource = minusInteraction,
                                    shape = CircleShape,
                                    color = colors.chip,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .tactile3DPress(minusPressed)
                                        .testTag("qada_minus_${row.key.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease ${row.label}", tint = colors.textPrimary)
                                    }
                                }
                                Text(
                                    text = row.count.toString(),
                                    style = QuranTypographyTokens.SectionTitle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Surface(
                                    onClick = { scope.launch { container.preferences.adjustQada(row.key, 1) } },
                                    interactionSource = plusInteraction,
                                    shape = CircleShape,
                                    color = colors.primary,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .tactile3DPress(plusPressed)
                                        .testTag("qada_plus_${row.key.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase ${row.label}", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showResetConfirm) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showResetConfirm = false },
            extendedColors = popupColors,
            title = { Text("Reset Qada Tracker?", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = { Text("This sets all missed prayer and fast counters back to 0.", style = QuranTypographyTokens.Body, color = popupColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.preferences.resetAllQada()
                        showResetConfirm = false
                    }
                }) { Text("Reset", color = popupColors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = popupColors.textSecondary)
                }
            }
        )
    }
}
