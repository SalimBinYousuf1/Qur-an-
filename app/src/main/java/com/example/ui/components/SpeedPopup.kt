package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranExtendedColors
import com.example.ui.theme.QuranTypographyTokens
import kotlin.math.abs

val PLAYBACK_SPEED_OPTIONS: List<Float> = listOf(
    0.5f, 0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f, 1.75f, 2.0f
)

fun formatPlaybackSpeed(speed: Float): String {
    val clean = when {
        abs(speed - 0.5f) < 0.01f -> "0.5x"
        abs(speed - 0.75f) < 0.01f -> "0.75x"
        abs(speed - 0.9f) < 0.01f -> "0.9x"
        abs(speed - 1.0f) < 0.01f -> "1.0x"
        abs(speed - 1.15f) < 0.01f -> "1.15x"
        abs(speed - 1.25f) < 0.01f -> "1.25x"
        abs(speed - 1.5f) < 0.01f -> "1.5x"
        abs(speed - 1.75f) < 0.01f -> "1.75x"
        abs(speed - 2.0f) < 0.01f -> "2.0x"
        else -> String.format(java.util.Locale.US, "%.2fx", speed).trimEnd('0').let {
            if (it.endsWith(".x")) it.replace(".x", ".0x") else it
        }
    }
    return clean
}

/**
 * Compact anchored popup container with a scrollable list of playback speeds.
 * Strictly opaque and theme-matched via `asPopup()` so it never washes out in any theme.
 */
@Composable
fun PlaybackSpeedPopupMenu(
    expanded: Boolean,
    selectedSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    extendedColors: QuranExtendedColors = LocalQuranColors.current.asPopup(),
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    testTagPrefix: String = "speed_popup"
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(expanded, selectedSpeed) {
        if (expanded) {
            val idx = PLAYBACK_SPEED_OPTIONS.indexOfFirst { abs(it - selectedSpeed) < 0.03f }.coerceAtLeast(0)
            val approxTargetPx = (idx - 1).coerceAtLeast(0) * 110
            scrollState.scrollTo(approxTargetPx.coerceAtMost(scrollState.maxValue))
        }
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = offset,
        containerColor = extendedColors.sheetSurface,
        border = BorderStroke(1.dp, extendedColors.sheetBorder),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(156.dp)
            .testTag(testTagPrefix)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Speed",
                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = extendedColors.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            HorizontalDivider(color = extendedColors.divider)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 216.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            PLAYBACK_SPEED_OPTIONS.forEach { speed ->
                val isSelected = abs(speed - selectedSpeed) < 0.03f
                val label = formatPlaybackSpeed(speed)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) extendedColors.primarySoft else extendedColors.sheetSurface
                        )
                        .clickable {
                            onSelectSpeed(speed)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("${testTagPrefix}_${label}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = QuranTypographyTokens.Body.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) extendedColors.primary else extendedColors.textPrimary
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = extendedColors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Centered compact scrollable popup container for contexts without a tight anchor
 * (such as modal bottom sheets or dialogs).
 */
@Composable
fun PlaybackSpeedCompactPopup(
    selectedSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    extendedColors: QuranExtendedColors = LocalQuranColors.current.asPopup(),
    testTagPrefix: String = "speed_popup_compact"
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedSpeed) {
        val idx = PLAYBACK_SPEED_OPTIONS.indexOfFirst { abs(it - selectedSpeed) < 0.03f }.coerceAtLeast(0)
        val approxTargetPx = (idx - 1).coerceAtLeast(0) * 110
        scrollState.scrollTo(approxTargetPx.coerceAtMost(scrollState.maxValue))
    }
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = extendedColors.sheetSurface,
            border = BorderStroke(1.dp, extendedColors.sheetBorder),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .width(184.dp)
                .testTag(testTagPrefix)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Playback Speed",
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = extendedColors.textSecondary
                    )
                    Text(
                        text = formatPlaybackSpeed(selectedSpeed),
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Bold),
                        color = extendedColors.primary
                    )
                }
                HorizontalDivider(color = extendedColors.divider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 228.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PLAYBACK_SPEED_OPTIONS.forEach { speed ->
                            val isSelected = abs(speed - selectedSpeed) < 0.03f
                            val label = formatPlaybackSpeed(speed)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) extendedColors.primarySoft else extendedColors.sheetSurface
                                    )
                                    .clickable {
                                        onSelectSpeed(speed)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("${testTagPrefix}_${label}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = QuranTypographyTokens.Body.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) extendedColors.primary else extendedColors.textPrimary
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = extendedColors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
