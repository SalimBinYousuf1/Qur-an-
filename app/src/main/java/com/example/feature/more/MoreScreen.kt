package com.example.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CardSection
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.appBackdropBrush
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
    onOpenAbout: () -> Unit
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

        CardSection {
            MoreMenuRow(
                icon = Icons.Outlined.Headphones,
                label = stringResource(R.string.audio_title),
                onClick = onOpenAudio,
                modifier = Modifier.testTag("more_audio")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
            MoreMenuRow(
                icon = Icons.Outlined.BookmarkBorder,
                label = stringResource(R.string.bookmarks_title),
                onClick = onOpenBookmarks,
                modifier = Modifier.testTag("more_bookmarks")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
            MoreMenuRow(
                icon = Icons.Outlined.EditNote,
                label = stringResource(R.string.notes_title),
                onClick = onOpenNotes,
                modifier = Modifier.testTag("more_notes")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
            MoreMenuRow(
                icon = Icons.Outlined.Search,
                label = stringResource(R.string.search_title),
                onClick = onOpenSearch,
                modifier = Modifier.testTag("more_search")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        CardSection {
            MoreMenuRow(
                icon = Icons.Outlined.Settings,
                label = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
                modifier = Modifier.testTag("more_settings")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.divider)
            MoreMenuRow(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.about_title),
                onClick = onOpenAbout,
                modifier = Modifier.testTag("more_about")
            )
        }
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(QuranDimens.SettingsRowHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
