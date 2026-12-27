package com.example.feature.hub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.feature.share.ShareChoiceAndImageSheet
import com.example.feature.share.ShareContentData
import com.example.ui.components.CardSection
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

@Composable
fun DuroodsScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val counts = remember { mutableStateMapOf<String, Int>() }
    var pendingShareData by remember { mutableStateOf<ShareContentData?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(title = "Durood & Salawat", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("duroods_screen")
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
                    items(IslamicHubData.duroods, key = { it.id }) { durood ->
                        val count = counts[durood.id] ?: 0
                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = durood.title,
                                        style = QuranTypographyTokens.SectionTitle,
                                        color = colors.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val text = "${durood.title}\n\n${durood.arabic}\n\n${durood.transliteration}\n\n${durood.english}\n\n${durood.urdu}"
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText(durood.title, text))
                                            scope.launch { snackbarHostState.showSnackbar("Copied ${durood.title}") }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy ${durood.title}",
                                            tint = colors.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val text = "${durood.title}\n\n${durood.arabic}\n\n${durood.english}\n\n${durood.urdu}"
                                            pendingShareData = ShareContentData(
                                                arabicText = durood.arabic,
                                                translationText = durood.english,
                                                urduText = durood.urdu,
                                                reference = durood.title,
                                                rawShareText = text
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Share ${durood.title}",
                                            tint = colors.textSecondary
                                        )
                                    }
                                }

                                Text(
                                    text = durood.arabic,
                                    style = QuranTypographyTokens.quranText(25, activeScript),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = durood.transliteration,
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = durood.english,
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = durood.urdu,
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.primarySoft,
                                    border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.25f)),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = durood.virtue,
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            counts[durood.id] = count + 1
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.primary,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (count == 0) "Count Recitation" else "Recited: $count  (+1)",
                                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                    if (count > 0) {
                                        Surface(
                                            onClick = { counts[durood.id] = 0 },
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.surface,
                                            border = BorderStroke(1.dp, colors.divider),
                                            tonalElevation = 0.dp,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Reset",
                                                    style = QuranTypographyTokens.Label,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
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

    pendingShareData?.let { shareData ->
        ShareChoiceAndImageSheet(
            data = shareData,
            onDismiss = { pendingShareData = null }
        )
    }
}
