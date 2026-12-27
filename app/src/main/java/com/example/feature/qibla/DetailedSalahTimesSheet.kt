package com.example.feature.qibla

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.DailyPrayerTimes
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerName
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.ui.components.QuranOpaqueBottomSheet
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailedSalahTimesSheet(
    today: LocalDate,
    prayerTimes: DailyPrayerTimes,
    nextPrayer: PrayerName,
    nowTime: LocalTime,
    cityName: String,
    calculationMethodId: String,
    asrMethodId: String,
    use24Hour: Boolean,
    isArabic: Boolean,
    onOpenCityPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalQuranColors.current
    val popupColors = colors.asPopup()
    val details = remember(prayerTimes) { PrayerTimesCalculator.calculateDetailed(prayerTimes) }
    val calcMethod = remember(calculationMethodId) { CalculationMethod.fromId(calculationMethodId) }
    val asrMethod = remember(asrMethodId) { AsrMethod.fromId(asrMethodId) }

    val gregText = remember(today, isArabic) {
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy", if (isArabic) Locale("ar") else Locale.ENGLISH)
            .format(today)
    }
    val hijriText = remember(today, isArabic) {
        HijriDateFormatter.format(today, isArabic)
    }

    val nextTargetTime = remember(prayerTimes, nextPrayer) {
        when (nextPrayer) {
            PrayerName.FAJR -> prayerTimes.fajr
            PrayerName.SUNRISE -> prayerTimes.sunrise
            PrayerName.DHUHR -> prayerTimes.dhuhr
            PrayerName.ASR -> prayerTimes.asr
            PrayerName.MAGHRIB -> prayerTimes.maghrib
            PrayerName.ISHA -> prayerTimes.isha
        }
    }
    val nextPrayerLabel = when (nextPrayer) {
        PrayerName.FAJR -> "Fajr"
        PrayerName.SUNRISE -> "Sunrise"
        PrayerName.DHUHR -> "Dhuhr"
        PrayerName.ASR -> "Asr"
        PrayerName.MAGHRIB -> "Maghrib • Iftar"
        PrayerName.ISHA -> "Isha"
    }
    val countdownText = remember(nowTime, nextTargetTime) {
        val rawMinutes = Duration.between(nowTime, nextTargetTime).toMinutes()
        val mins = if (rawMinutes < 0) rawMinutes + 24 * 60 else rawMinutes
        val h = mins / 60
        val m = mins % 60
        if (h > 0) "in ${h}h ${m}m" else "in ${m}m"
    }

    fun fmt(t: LocalTime): String = formatDetailedTime(t, use24Hour)
    fun fmtRange(a: LocalTime, b: LocalTime): String = "${fmt(a)} – ${fmt(b)}"

    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = popupColors
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("detailed_salah_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prayer & Sun Times",
                        style = QuranTypographyTokens.SectionTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                        color = popupColors.textPrimary
                    )
                    Text(
                        text = "$gregText • $hijriText",
                        style = QuranTypographyTokens.Caption,
                        color = popupColors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = popupColors.textSecondary)
                }
            }

            // City + Method bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenCityPicker,
                    shape = RoundedCornerShape(50),
                    color = popupColors.primarySoft,
                    border = BorderStroke(1.dp, popupColors.divider)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = popupColors.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = cityName,
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = popupColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = popupColors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = popupColors.surface,
                    border = BorderStroke(1.dp, popupColors.divider),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "${calcMethod.id} • ${if (asrMethod == AsrMethod.HANAFI) "Hanafi" else "Standard"}",
                        style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
                        color = popupColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Next prayer highlight + Sehri / Iftar pair
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = popupColors.primarySoft,
                border = BorderStroke(1.dp, popupColors.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Next Prayer",
                                style = QuranTypographyTokens.Caption,
                                color = popupColors.primary
                            )
                            Text(
                                text = nextPrayerLabel,
                                style = QuranTypographyTokens.SectionTitle.copy(fontWeight = FontWeight.SemiBold),
                                color = popupColors.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = fmt(nextTargetTime),
                                style = QuranTypographyTokens.SectionTitle.copy(fontWeight = FontWeight.Bold),
                                color = popupColors.primary
                            )
                            Text(
                                text = countdownText,
                                style = QuranTypographyTokens.Caption,
                                color = popupColors.textSecondary
                            )
                        }
                    }

                    HorizontalDivider(color = popupColors.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickFastingStat(
                            label = "Sehri Ends (Imsak)",
                            value = fmt(details.sehriEnds),
                            modifier = Modifier.weight(1f)
                        )
                        QuickFastingStat(
                            label = "Fajr (Fast Starts)",
                            value = fmt(details.fajr),
                            modifier = Modifier.weight(1f)
                        )
                        QuickFastingStat(
                            label = "Iftar (Maghrib)",
                            value = fmt(details.maghribIftar),
                            alignEnd = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Obligatory (Fard) Prayers
            SalahSectionCard(title = "Obligatory (Fard) Prayers") {
                SalahDetailRow(
                    icon = Icons.Outlined.WbTwilight,
                    label = "Fajr",
                    subtitle = "Subh Sadiq • Dawn",
                    time = fmt(details.fajr),
                    isHighlighted = nextPrayer == PrayerName.FAJR
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbSunny,
                    label = "Dhuhr",
                    subtitle = "Midday after Zawal",
                    time = fmt(details.dhuhr),
                    isHighlighted = nextPrayer == PrayerName.DHUHR
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbSunny,
                    label = "Asr",
                    subtitle = if (asrMethod == AsrMethod.HANAFI) "Hanafi shadow (2x)" else "Standard shadow (1x)",
                    time = fmt(details.asr),
                    isHighlighted = nextPrayer == PrayerName.ASR
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbTwilight,
                    label = "Maghrib (Iftar)",
                    subtitle = "Just after sunset",
                    time = fmt(details.maghribIftar),
                    isHighlighted = nextPrayer == PrayerName.MAGHRIB
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.NightsStay,
                    label = "Isha",
                    subtitle = "Night prayer",
                    time = fmt(details.isha),
                    isHighlighted = nextPrayer == PrayerName.ISHA
                )
            }

            // Sun, Fasting & Night Times
            SalahSectionCard(title = "Sun, Fasting & Night") {
                SalahDetailRow(
                    icon = Icons.Outlined.Bedtime,
                    label = "Sehri Ends (Imsak)",
                    subtitle = "Recommended stop (10 min before Fajr)",
                    time = fmt(details.sehriEnds)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbTwilight,
                    label = "Sunrise (Shuruq)",
                    subtitle = "Tulu-e-Aftab • Fajr ends",
                    time = fmt(details.sunrise)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.BrightnessHigh,
                    label = "Zawal (Solar Noon)",
                    subtitle = "Sun directly overhead",
                    time = fmtRange(details.zawalStart, details.zawalEnd)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbTwilight,
                    label = "Sunset (Ghurub)",
                    subtitle = "Ghurub-e-Aftab • Fast breaks",
                    time = fmt(details.sunset)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.NightsStay,
                    label = "Islamic Midnight",
                    subtitle = "Midpoint of Sunset to Fajr",
                    time = fmt(details.islamicMidnight)
                )
            }

            // Optional / Nafl Prayers
            SalahSectionCard(title = "Optional (Nafl) Prayers") {
                SalahDetailRow(
                    icon = Icons.Outlined.WbSunny,
                    label = "Ishraq",
                    subtitle = "15–30 min after Sunrise",
                    time = fmtRange(details.ishraqStart, details.ishraqEnd)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.BrightnessHigh,
                    label = "Chasht (Duha)",
                    subtitle = "Forenoon voluntary prayer",
                    time = fmtRange(details.chashtStart, details.chashtEnd)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WbTwilight,
                    label = "Awwabin",
                    subtitle = "After Maghrib Sunnah",
                    time = fmt(details.awwabinStart)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.Schedule,
                    label = "Tahajjud (Last Third)",
                    subtitle = "Best night prayer window until Fajr",
                    time = fmtRange(details.tahajjudStart, details.fajr)
                )
            }

            // Makruh / Prohibited Times
            SalahSectionCard(title = "Makruh (Prohibited) Times") {
                SalahDetailRow(
                    icon = Icons.Outlined.WarningAmber,
                    label = "Sunrise Window",
                    subtitle = "During sunrise (~15 min)",
                    time = fmtRange(details.sunrise, details.makruhSunriseEnd),
                    accentTint = Color(0xFFB45309)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WarningAmber,
                    label = "Zawal (Zenith)",
                    subtitle = "Before Dhuhr (~10 min)",
                    time = fmtRange(details.zawalStart, details.zawalEnd),
                    accentTint = Color(0xFFB45309)
                )
                HorizontalDivider(color = popupColors.divider)
                SalahDetailRow(
                    icon = Icons.Outlined.WarningAmber,
                    label = "Sunset Window",
                    subtitle = "As sun sets (~15 min before Maghrib)",
                    time = fmtRange(details.makruhSunsetStart, details.sunset),
                    accentTint = Color(0xFFB45309)
                )
            }
        }
    }
}

@Composable
private fun QuickFastingStat(
    label: String,
    value: String,
    alignEnd: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = QuranTypographyTokens.Caption.copy(fontSize = 10.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun SalahSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalQuranColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SalahDetailRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    time: String,
    isHighlighted: Boolean = false,
    accentTint: Color? = null
) {
    val colors = LocalQuranColors.current
    val tint = accentTint ?: if (isHighlighted) colors.primary else colors.textSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isHighlighted) Modifier.clickable(enabled = false, onClick = {})
                else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = QuranTypographyTokens.Body.copy(
                    fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = if (isHighlighted) colors.primary else colors.textPrimary
            )
            Text(
                text = subtitle,
                style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = time,
            style = QuranTypographyTokens.Label.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = if (isHighlighted) colors.primary else (accentTint ?: colors.textPrimary)
        )
    }
}

private fun formatDetailedTime(time: LocalTime, use24Hour: Boolean): String {
    if (use24Hour) return "%02d:%02d".format(time.hour, time.minute)
    val h12 = when {
        time.hour == 0 -> 12
        time.hour > 12 -> time.hour - 12
        else -> time.hour
    }
    val amPm = if (time.hour < 12) "AM" else "PM"
    return "$h12:%02d $amPm".format(time.minute)
}
