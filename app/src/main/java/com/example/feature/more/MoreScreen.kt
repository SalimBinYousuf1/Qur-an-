package com.example.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CardSection
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.Tactile3DIconBadge
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun MoreScreen(
    onOpenAudio: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSehriIftar: () -> Unit = {},
    onOpenNamesOfAllah: () -> Unit = {},
    onOpenDuroods: () -> Unit = {},
    onOpenDailyDuas: () -> Unit = {},
    onOpenTasbih: () -> Unit = {},
    onOpenQadaTracker: () -> Unit = {},
    onOpenWallpapers: () -> Unit = {},
    onOpenRingtones: () -> Unit = {},
    onOpenHijriCalendar: () -> Unit = {},
    onOpenZakat: () -> Unit = {}
) {
    val colors = LocalQuranColors.current
    val bottomChromePad = LocalBottomChromePadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
            .padding(bottom = 24.dp + bottomChromePad)
            .testTag("more_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QuranDimens.TopBarHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tab_more),
                    style = QuranTypographyTokens.ScreenTitle,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Quran Tools (sculpted tactile 3D icon badges with spring press physics)
            CardSection {
                MoreTactileRow(
                    icon = Icons.Outlined.Headphones,
                    accent = colors.primary,
                    label = stringResource(R.string.audio_title),
                    subtitle = "Reciters, downloads & offline playback",
                    onClick = onOpenAudio,
                    modifier = Modifier.testTag("more_audio")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.BookmarkBorder,
                    accent = lerp(colors.primary, colors.gold, 0.45f),
                    label = stringResource(R.string.bookmarks_title),
                    subtitle = "Saved verses & quick resume markers",
                    onClick = onOpenBookmarks,
                    modifier = Modifier.testTag("more_bookmarks")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.EditNote,
                    accent = Color(0xFF2D7D9A),
                    label = stringResource(R.string.notes_title),
                    subtitle = "Personal reflections & study notes",
                    onClick = onOpenNotes,
                    modifier = Modifier.testTag("more_notes")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.Search,
                    accent = Color(0xFF4C6EF5),
                    label = stringResource(R.string.search_title),
                    subtitle = "Offline Quran, Hadith & smart lookup",
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("more_search")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Settings & About placed ABOVE Islamic Companion as requested
            CardSection {
                MoreTactileRow(
                    icon = Icons.Outlined.Settings,
                    accent = Color(0xFF52606D),
                    label = stringResource(R.string.settings_title),
                    subtitle = "Themes, scripts, speed, audio & preferences",
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("more_settings")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.Info,
                    accent = Color(0xFF3E63DD),
                    label = stringResource(R.string.about_title),
                    subtitle = "Version, sources & credits",
                    onClick = onOpenAbout,
                    modifier = Modifier.testTag("more_about")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Islamic Companion",
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            CardSection {
                MoreTactileRow(
                    icon = Icons.Outlined.NightsStay,
                    accent = Color(0xFF1D4E89),
                    label = "Sehri & Iftar Times",
                    subtitle = "Live countdown, duas & 30-day table",
                    onClick = onOpenSehriIftar,
                    modifier = Modifier.testTag("more_sehri_iftar")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.AutoAwesome,
                    accent = Color(0xFFB7791F),
                    label = "99 Names of Allah",
                    subtitle = "Asma ul Husna with meanings & counter",
                    onClick = onOpenNamesOfAllah,
                    modifier = Modifier.testTag("more_names_allah")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.MenuBook,
                    accent = Color(0xFF0F766E),
                    label = "Durood & Salawat",
                    subtitle = "Arabic, English & Urdu collection",
                    onClick = onOpenDuroods,
                    modifier = Modifier.testTag("more_duroods")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.VolunteerActivism,
                    accent = Color(0xFF2F855A),
                    label = "Daily Duas & Ruqyah",
                    subtitle = "Morning, evening, travel & healing duas",
                    onClick = onOpenDailyDuas,
                    modifier = Modifier.testTag("more_daily_duas")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.Fingerprint,
                    accent = Color(0xFF6B46C1),
                    label = "Digital Tasbih",
                    subtitle = "Saved haptic dhikr counter",
                    onClick = onOpenTasbih,
                    modifier = Modifier.testTag("more_tasbih")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.CheckCircleOutline,
                    accent = Color(0xFF0E7490),
                    label = "Qada Prayer & Fast Tracker",
                    subtitle = "Track & complete missed prayers/fasts",
                    onClick = onOpenQadaTracker,
                    modifier = Modifier.testTag("more_qada")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.Wallpaper,
                    accent = Color(0xFF9C4221),
                    label = "Islamic Wallpapers (34)",
                    subtitle = "Photos, calligraphy & geometric art",
                    onClick = onOpenWallpapers,
                    modifier = Modifier.testTag("more_wallpapers")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.MusicNote,
                    accent = Color(0xFFB83280),
                    label = "Nasheeds, Naat & Adhan",
                    subtitle = "Real audio stream, download & ringtones",
                    onClick = onOpenRingtones,
                    modifier = Modifier.testTag("more_ringtones")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.CalendarMonth,
                    accent = Color(0xFF2B6CB0),
                    label = "Hijri Calendar",
                    subtitle = "Today's date & upcoming events",
                    onClick = onOpenHijriCalendar,
                    modifier = Modifier.testTag("more_hijri")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = colors.divider)
                MoreTactileRow(
                    icon = Icons.Outlined.Calculate,
                    accent = Color(0xFF276749),
                    label = "Zakat Calculator",
                    subtitle = "Instant 2.5% wealth & Nisab check",
                    onClick = onOpenZakat,
                    modifier = Modifier.testTag("more_zakat")
                )
            }
        }
    }
}

@Composable
private fun MoreTactileRow(
    icon: ImageVector,
    accent: Color,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    TactileHapticOnPress(interactionSource)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactile3DPress(pressed = pressed, depthScale = 0.985f, tiltXDeg = 2.5f, pressDropDp = 1.0f)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.10f)),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tactile3DIconBadge(
            icon = icon,
            contentDescription = label,
            accentColor = accent,
            isDark = colors.isDark,
            size = 42.dp,
            pressed = pressed
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = QuranTypographyTokens.Body,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
