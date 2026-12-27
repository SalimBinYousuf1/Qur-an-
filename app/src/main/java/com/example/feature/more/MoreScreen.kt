package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CardSection
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun MoreScreen(
    onOpenAudio: () -> Unit,
    onOpenWordByWord: () -> Unit = {},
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

            // Primary Quran Tools — strictly app-themed icons & surfaces
            CardSection {
                MoreThemedRow(
                    icon = Icons.Outlined.Headphones,
                    label = stringResource(R.string.audio_title),
                    subtitle = "Reciters, downloads & offline playback",
                    onClick = onOpenAudio,
                    modifier = Modifier.testTag("more_audio")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Word-by-Word Recitation",
                    subtitle = "Live word highlight synced to real reciters",
                    onClick = onOpenWordByWord,
                    modifier = Modifier.testTag("more_word_by_word")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.BookmarkBorder,
                    label = stringResource(R.string.bookmarks_title),
                    subtitle = "Saved verses & quick resume markers",
                    onClick = onOpenBookmarks,
                    modifier = Modifier.testTag("more_bookmarks")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.EditNote,
                    label = stringResource(R.string.notes_title),
                    subtitle = "Personal reflections & study notes",
                    onClick = onOpenNotes,
                    modifier = Modifier.testTag("more_notes")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.Search,
                    label = stringResource(R.string.search_title),
                    subtitle = "Offline Quran, Hadith & smart lookup",
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("more_search")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Settings & About placed ABOVE Islamic Companion
            CardSection {
                MoreThemedRow(
                    icon = Icons.Outlined.Settings,
                    label = stringResource(R.string.settings_title),
                    subtitle = "Themes, scripts, speed, audio & preferences",
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("more_settings")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.Info,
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
                MoreThemedRow(
                    icon = Icons.Outlined.NightsStay,
                    label = "Sehri & Iftar Times",
                    subtitle = "Live countdown, duas & 30-day table",
                    onClick = onOpenSehriIftar,
                    modifier = Modifier.testTag("more_sehri_iftar")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "99 Names of Allah",
                    subtitle = "Asma ul Husna with meanings & counter",
                    onClick = onOpenNamesOfAllah,
                    modifier = Modifier.testTag("more_names_allah")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.MenuBook,
                    label = "Durood & Salawat",
                    subtitle = "Arabic, English & Urdu collection",
                    onClick = onOpenDuroods,
                    modifier = Modifier.testTag("more_duroods")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.VolunteerActivism,
                    label = "Daily Duas & Adhkar (${com.example.feature.hub.DailyDuasData.duas.size})",
                    subtitle = "Morning & evening checklist, healing & more",
                    onClick = onOpenDailyDuas,
                    modifier = Modifier.testTag("more_daily_duas")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.Fingerprint,
                    label = "Digital Tasbih",
                    subtitle = "Saved haptic dhikr counter",
                    onClick = onOpenTasbih,
                    modifier = Modifier.testTag("more_tasbih")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.CheckCircleOutline,
                    label = "Qada Prayer & Fast Tracker",
                    subtitle = "Track & complete missed prayers/fasts",
                    onClick = onOpenQadaTracker,
                    modifier = Modifier.testTag("more_qada")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.Wallpaper,
                    label = "4K Islamic Wallpapers (${com.example.feature.hub.IslamicWallpaperCatalog.all.size})",
                    subtitle = "Real photos, favorites tab & 4K save",
                    onClick = onOpenWallpapers,
                    modifier = Modifier.testTag("more_wallpapers")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.CalendarMonth,
                    label = "Hijri Calendar",
                    subtitle = "Today's date & upcoming events",
                    onClick = onOpenHijriCalendar,
                    modifier = Modifier.testTag("more_hijri")
                )
                HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = colors.divider)
                MoreThemedRow(
                    icon = Icons.Outlined.Calculate,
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
private fun MoreThemedRow(
    icon: ImageVector,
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
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = colors.primarySoft,
            border = BorderStroke(0.75.dp, colors.divider),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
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
