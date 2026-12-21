package com.example.feature.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UserSettings
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.ui.components.CardSection
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SehriIftarScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val zoneId = remember(settings.selectedTimezone) {
        runCatching { ZoneId.of(settings.selectedTimezone) }.getOrElse { ZoneId.systemDefault() }
    }
    var nowDateTime by remember(zoneId) { mutableStateOf(LocalDateTime.now(zoneId)) }
    LaunchedEffect(zoneId) {
        while (true) {
            nowDateTime = LocalDateTime.now(zoneId)
            delay(1_000L)
        }
    }

    val method = remember(settings.calculationMethod) { CalculationMethod.fromId(settings.calculationMethod) }
    val asr = remember(settings.asrMethod) { AsrMethod.fromId(settings.asrMethod) }
    val today = nowDateTime.toLocalDate()
    val todayTimes = remember(today, settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr) {
        PrayerTimesCalculator.calculate(today, settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr)
    }
    val tomorrowTimes = remember(today, settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr) {
        PrayerTimesCalculator.calculate(today.plusDays(1), settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr)
    }

    val schedule = remember(today, settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr) {
        (0L..29L).map { offset ->
            val d = today.plusDays(offset)
            d to PrayerTimesCalculator.calculate(d, settings.selectedLat, settings.selectedLon, settings.selectedTimezone, method, asr)
        }
    }

    val is24h = settings.timeFormat == TimeFormatSetting.H24
    val timeFormatter = remember(is24h) {
        DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a")
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM") }

    val (nextEventName, nextEventTime, remainingSec) = remember(nowDateTime, todayTimes, tomorrowTimes) {
        val nowTime = nowDateTime.toLocalTime()
        val sehriEnd = todayTimes.fajr
        val iftarStart = todayTimes.maghrib
        when {
            nowTime.isBefore(sehriEnd) -> Triple(
                "Sehri Ends In",
                sehriEnd,
                Duration.between(nowDateTime, LocalDateTime.of(today, sehriEnd)).seconds.coerceAtLeast(0L)
            )
            nowTime.isBefore(iftarStart) -> Triple(
                "Iftar Starts In",
                iftarStart,
                Duration.between(nowDateTime, LocalDateTime.of(today, iftarStart)).seconds.coerceAtLeast(0L)
            )
            else -> Triple(
                "Tomorrow's Sehri In",
                tomorrowTimes.fajr,
                Duration.between(nowDateTime, LocalDateTime.of(today.plusDays(1), tomorrowTimes.fajr)).seconds.coerceAtLeast(0L)
            )
        }
    }

    val hrs = remainingSec / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val countdownText = String.format("%02d:%02d:%02d", hrs, mins, secs)

    val fastDuration = remember(todayTimes) {
        val d = Duration.between(todayTimes.fajr, todayTimes.maghrib)
        val fh = d.toHours()
        val fm = d.toMinutes() % 60
        "${fh}h ${fm}m"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(title = "Sehri & Iftar", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("sehri_iftar_screen")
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Countdown Hero Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.primaryDark,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(colors.primaryDark, colors.primary)
                                        )
                                    )
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${settings.selectedCityName} • ${HijriDateFormatter.format(today, false)}",
                                        style = QuranTypographyTokens.Caption,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = nextEventName,
                                    style = QuranTypographyTokens.Label,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = countdownText,
                                    style = QuranTypographyTokens.ScreenTitle.copy(
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "At ${nextEventTime.format(timeFormatter)} • Fast duration: $fastDuration",
                                    style = QuranTypographyTokens.Caption,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // Today's Sehri & Iftar Tiles
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FastTimeCard(
                                title = "Sehri Ends",
                                subtitle = "Fajr / Pre-dawn",
                                timeText = todayTimes.fajr.format(timeFormatter),
                                icon = Icons.Outlined.NightsStay,
                                modifier = Modifier.weight(1f)
                            )
                            FastTimeCard(
                                title = "Iftar Time",
                                subtitle = "Maghrib / Sunset",
                                timeText = todayTimes.maghrib.format(timeFormatter),
                                icon = Icons.Outlined.WbTwilight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Caution note
                    item {
                        Text(
                            text = "Note: For safety, finish Sehri ~2 minutes before Fajr and confirm with your local masjid.",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                    }

                    // Fasting Duas
                    item {
                        Text(
                            text = "Fasting Duas",
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary
                        )
                    }
                    item {
                        FastingDuaCard(dua = IslamicHubData.sehriDua, activeScript = activeScript)
                    }
                    item {
                        FastingDuaCard(dua = IslamicHubData.iftarDua, activeScript = activeScript)
                    }
                    item {
                        FastingDuaCard(dua = IslamicHubData.iftarSunnahDua, activeScript = activeScript)
                    }

                    // 30-Day Schedule
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Next 30 Days Schedule",
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary
                        )
                    }
                    item {
                        CardSection {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.primarySoft)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Date",
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    modifier = Modifier.weight(1.3f)
                                )
                                Text(
                                    text = "Sehri",
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Iftar",
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            schedule.forEachIndexed { idx, (d, t) ->
                                val isToday = idx == 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isToday) colors.primarySoft.copy(alpha = 0.45f) else Color.Transparent)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isToday) "Today (${d.format(dateFormatter)})" else d.format(dateFormatter),
                                        style = QuranTypographyTokens.Caption.copy(
                                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isToday) colors.primary else colors.textPrimary,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    Text(
                                        text = t.fajr.format(timeFormatter),
                                        style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = t.maghrib.format(timeFormatter),
                                        style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (idx < schedule.lastIndex) {
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FastTimeCard(
    title: String,
    subtitle: String,
    timeText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(0.95.dp, colors.divider),
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = QuranTypographyTokens.Label,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = timeText,
                style = QuranTypographyTokens.ScreenTitle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = colors.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun FastingDuaCard(
    dua: FastingDua,
    activeScript: com.example.data.prefs.ArabicScript
) {
    val colors = LocalQuranColors.current
    CardSection {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = dua.title,
                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary
            )
            Text(
                text = dua.arabic,
                style = QuranTypographyTokens.quranText(24, activeScript),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = dua.transliteration,
                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary
            )
            Text(
                text = dua.english,
                style = QuranTypographyTokens.Body,
                color = colors.textPrimary
            )
            Text(
                text = dua.urdu,
                style = QuranTypographyTokens.Body,
                color = colors.textSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
