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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CardSection
import com.example.ui.components.FormationIconKind
import com.example.ui.components.FormationMotionIcon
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
                kind = FormationIconKind.LISTEN,
                phaseOffsetMs = 0,
                label = stringResource(R.string.audio_title),
                onClick = onOpenAudio,
                modifier = Modifier.testTag("more_audio")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = colors.divider)
            MoreMenuRow(
                kind = FormationIconKind.BOOKMARKS,
                phaseOffsetMs = 260,
                label = stringResource(R.string.bookmarks_title),
                onClick = onOpenBookmarks,
                modifier = Modifier.testTag("more_bookmarks")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = colors.divider)
            MoreMenuRow(
                kind = FormationIconKind.NOTES,
                phaseOffsetMs = 520,
                label = stringResource(R.string.notes_title),
                onClick = onOpenNotes,
                modifier = Modifier.testTag("more_notes")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = colors.divider)
            MoreMenuRow(
                kind = FormationIconKind.SEARCH,
                phaseOffsetMs = 780,
                label = stringResource(R.string.search_title),
                onClick = onOpenSearch,
                modifier = Modifier.testTag("more_search")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        CardSection {
            MoreMenuRow(
                kind = FormationIconKind.SETTINGS,
                phaseOffsetMs = 1040,
                label = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
                modifier = Modifier.testTag("more_settings")
            )
            HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = colors.divider)
            MoreMenuRow(
                kind = FormationIconKind.INFO,
                phaseOffsetMs = 1300,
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
    kind: FormationIconKind,
    phaseOffsetMs: Int,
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
        FormationMotionIcon(
            kind = kind,
            inkColor = colors.textPrimary,
            accentColor = colors.primary,
            size = 34.dp,
            phaseOffsetMs = phaseOffsetMs,
            showBoundaryRing = true,
            sessionKey = "more_row_${kind.name}"
        )
        Spacer(modifier = Modifier.width(12.dp))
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
