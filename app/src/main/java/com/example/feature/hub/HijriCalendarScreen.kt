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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.usecase.HijriDateFormatter
import com.example.ui.components.CardSection
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HijriCalendarScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val today = remember { LocalDate.now() }
    val hijriEn = remember(today) { HijriDateFormatter.format(today, false) }
    val hijriAr = remember(today) { HijriDateFormatter.format(today, true) }
    val gregFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy") }
    val eventDateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }
    val events = remember(today) { IslamicHubData.computeUpcomingEvents(today) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(title = "Hijri Calendar", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("hijri_calendar_screen")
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
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.primaryDark,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(listOf(colors.primaryDark, colors.primary))
                                    )
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "TODAY",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = hijriEn,
                                    style = QuranTypographyTokens.ScreenTitle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = hijriAr,
                                    style = QuranTypographyTokens.SectionTitle,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = today.format(gregFormatter),
                                    style = QuranTypographyTokens.Caption,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Upcoming Islamic Dates",
                            style = QuranTypographyTokens.SectionTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(events, key = { it.title }) { event ->
                        CardSection {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.primarySoft,
                                    border = BorderStroke(0.9.dp, colors.primary.copy(alpha = 0.25f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (event.daysAway == 0L) "Today" else "${event.daysAway}d",
                                            style = QuranTypographyTokens.SectionTitle.copy(fontWeight = FontWeight.Bold),
                                            color = colors.primary
                                        )
                                        Text(
                                            text = if (event.daysAway == 0L) "now" else "away",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.primary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${event.hijriLabel} • ${event.gregorianDate.format(eventDateFormatter)}",
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = event.description,
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Note: Lunar dates are estimated offline using the Umm al-Qura / Hijri calendar and may vary by 1 day based on local moon sighting.",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
