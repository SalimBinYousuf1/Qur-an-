package com.example.feature.qibla

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.usecase.DailyPrayerTimes
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerName
import com.example.ui.components.CardSection
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PrayerTimesCard(
    today: LocalDate,
    prayerTimes: DailyPrayerTimes,
    nextPrayer: PrayerName,
    cityName: String,
    use24Hour: Boolean,
    isArabic: Boolean,
    onOpenCityPicker: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current

    CardSection(
        modifier = modifier
            .then(if (onOpenDetails != null) Modifier.clickable(onClick = onOpenDetails) else Modifier)
            .testTag("prayer_times_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.today),
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val gregText = remember(today, isArabic) {
                        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", if (isArabic) Locale("ar") else Locale.ENGLISH)
                        today.format(fmt)
                    }
                    val hijriText = remember(today, isArabic) {
                        HijriDateFormatter.format(today, isArabic)
                    }
                    Text(
                        text = "$gregText • $hijriText",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }

                val isNeu = colors.isNeumorphic
                val pillBorder = when {
                    colors.isRainGlass -> BorderStroke(1.dp, Color(0x528BB8F0))
                    colors.isDayNight -> BorderStroke(1.dp, colors.divider)
                    isNeu -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                    else -> BorderStroke(1.dp, colors.divider)
                }
                Box(
                    modifier = Modifier.then(
                        if (isNeu) {
                            Modifier.neumorphicExtruded(
                                cornerRadius = 18.dp,
                                isDark = colors.isDark,
                                offset = 3.dp,
                                blurRadius = 5.5.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                ) {
                    Surface(
                        onClick = onOpenCityPicker,
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = pillBorder,
                        shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier.testTag("prayer_city_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .then(
                                    when {
                                        isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                        !colors.isAtmospheric -> Modifier.background(colors.surface)
                                        else -> Modifier
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = cityName,
                                style = QuranTypographyTokens.Label,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrayerColumn(
                    icon = Icons.Outlined.WbTwilight,
                    name = stringResource(R.string.prayer_fajr),
                    time = prayerTimes.fajr,
                    use24Hour = use24Hour,
                    isActive = nextPrayer == PrayerName.FAJR,
                    iconTint = colors.primary,
                    modifier = Modifier.weight(1f)
                )
                PrayerColumn(
                    icon = Icons.Outlined.WbSunny,
                    name = stringResource(R.string.prayer_dhuhr),
                    time = prayerTimes.dhuhr,
                    use24Hour = use24Hour,
                    isActive = nextPrayer == PrayerName.DHUHR,
                    iconTint = GoldAccent,
                    modifier = Modifier.weight(1f)
                )
                PrayerColumn(
                    icon = Icons.Outlined.WbSunny,
                    name = stringResource(R.string.prayer_asr),
                    time = prayerTimes.asr,
                    use24Hour = use24Hour,
                    isActive = nextPrayer == PrayerName.ASR,
                    iconTint = Color(0xFFD98E2B),
                    modifier = Modifier.weight(1f)
                )
                PrayerColumn(
                    icon = Icons.Outlined.WbTwilight,
                    name = stringResource(R.string.prayer_maghrib),
                    time = prayerTimes.maghrib,
                    use24Hour = use24Hour,
                    isActive = nextPrayer == PrayerName.MAGHRIB,
                    iconTint = Color(0xFFD06A32),
                    modifier = Modifier.weight(1f)
                )
                PrayerColumn(
                    icon = Icons.Outlined.WbTwilight,
                    name = stringResource(R.string.prayer_isha),
                    time = prayerTimes.isha,
                    use24Hour = use24Hour,
                    isActive = nextPrayer == PrayerName.ISHA,
                    isIsha = true,
                    iconTint = if (colors.isDark) Color(0xFFA8C5FF) else Color(0xFF475B94),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(8.dp))
            val sunriseFormatted = formatPrayerClock(prayerTimes.sunrise, use24Hour).let { (t, amPm) ->
                if (amPm.isNotEmpty()) "$t $amPm" else t
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sunrise, sunriseFormatted),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
                if (onOpenDetails != null) {
                    Text(
                        text = "Sehri, Iftar & all times ›",
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerColumn(
    icon: ImageVector,
    name: String,
    time: LocalTime,
    use24Hour: Boolean,
    isActive: Boolean,
    iconTint: Color,
    isIsha: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val (clock, amPm) = remember(time, use24Hour) { formatPrayerClock(time, use24Hour) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isActive) {
                    Modifier
                        .border(1.dp, colors.primary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .background(
                            when {
                                colors.isNeumorphic -> neumorphicRecessedColor(colors)
                                else -> colors.primarySoft
                            }
                        )
                        .then(
                            if (colors.isNeumorphic) {
                                Modifier.neumorphicInset(
                                    cornerRadius = 16.dp,
                                    isDark = colors.isDark,
                                    offset = 3.dp,
                                    blurRadius = 5.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isIsha) {
            IshaCrescentMoonIcon(
                isActive = isActive,
                isDark = colors.isDark,
                tint = iconTint,
                contentDescription = name,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = name,
            style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = clock,
            style = QuranTypographyTokens.Label.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (amPm.isNotEmpty()) {
            Text(
                text = amPm,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun IshaCrescentMoonIcon(
    isActive: Boolean,
    isDark: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val moonTop = if (isActive || isDark) Color(0xFFFFDF8E) else tint
    val moonBottom = if (isActive || isDark) GoldAccent else tint.copy(alpha = 0.85f)
    val starColor = if (isActive || isDark) Color(0xFFFFE7A8) else GoldAccent
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.44f
            val cy = h * 0.54f
            val outerR = w * 0.36f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        moonBottom.copy(alpha = if (isActive) 0.34f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(moonTop, moonBottom),
                    start = Offset(cx - outerR, cy - outerR),
                    end = Offset(cx + outerR, cy + outerR)
                ),
                radius = outerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.Transparent,
                radius = outerR * 0.80f,
                center = Offset(cx + outerR * 0.46f, cy - outerR * 0.34f),
                blendMode = BlendMode.Clear
            )

            fun drawFourPointStar(sx: Float, sy: Float, r: Float, alpha: Float) {
                val inner = r * 0.28f
                val starPath = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx + inner, sy - inner)
                    lineTo(sx + r, sy)
                    lineTo(sx + inner, sy + inner)
                    lineTo(sx, sy + r)
                    lineTo(sx - inner, sy + inner)
                    lineTo(sx - r, sy)
                    lineTo(sx - inner, sy - inner)
                    close()
                }
                drawPath(starPath, starColor.copy(alpha = alpha))
            }

            drawFourPointStar(sx = w * 0.78f, sy = h * 0.27f, r = w * 0.14f, alpha = 0.95f)
            drawFourPointStar(sx = w * 0.62f, sy = h * 0.16f, r = w * 0.085f, alpha = 0.72f)
        }
    }
}

private fun formatPrayerClock(time: LocalTime, use24Hour: Boolean): Pair<String, String> {
    if (use24Hour) {
        return "%02d:%02d".format(time.hour, time.minute) to ""
    }
    val h12 = when {
        time.hour == 0 -> 12
        time.hour > 12 -> time.hour - 12
        else -> time.hour
    }
    val amPm = if (time.hour < 12) "AM" else "PM"
    return "$h12:%02d".format(time.minute) to amPm
}
