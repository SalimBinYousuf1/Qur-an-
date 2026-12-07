package com.example.feature.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.AppContainer
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.CardSection
import com.example.ui.components.QuranOutlinedButton
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appleBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens

@Composable
fun AboutScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val reciters = remember { container.catalogRepository.getReciters() }
    var showLicenses by remember { mutableStateOf(false) }
    val supportEmail = stringResource(R.string.support_email)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.about_title),
                    onBack = onBack
                )
            },
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("about_screen")
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CardSection {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.img_quran_book_icon),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.app_name), style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary)
                            Text("Version ${BuildConfig.VERSION_NAME}", style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                        }
                    }
                    Text(stringResource(R.string.about_privacy), style = QuranTypographyTokens.Body, color = colors.textPrimary)
                }
            }

            CardSection {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Verified Content Sources", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary)
                    Text(
                        text = "• Qur'an Text (Uthmani v1.1) & Metadata: Tanzil Project (tanzil.net), CC BY 3.0.",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Madani Mushaf Pages (604 pages) & Glyph Bounds: King Fahd Glorious Qur'an Printing Complex (1405H).",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Translation: Sahih International (Tanzil Project), with optional Pickthall, Yusuf Ali, and Tafsir Al-Muyassar packs.",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• City Coordinates: GeoNames cities15000 (CC BY 4.0).",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Fonts: Inter, Noto Serif, Amiri, Amiri Quran, Crimson Pro (SIL OFL 1.1).",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    HorizontalDivider(color = colors.divider)
                    Text("Reciters", style = QuranTypographyTokens.Label, color = colors.textPrimary)
                    reciters.forEach { r ->
                        Text(
                            text = "• ${r.nameEnglish} (${r.style}) — ${r.permissionRef}",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            CardSection {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Accuracy & Known Limits", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary)
                    Text(
                        text = "• Verse of the day uses a deterministic rotation (day of year modulo 6,236).",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Prayer times are astronomically calculated and may differ slightly from a local mosque timetable.",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "• Compass accuracy depends on device sensors and magnetic interference.",
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }
            }

            QuranOutlinedButton(
                text = "Open-source licenses",
                onClick = { showLicenses = true },
                modifier = Modifier.fillMaxWidth()
            )

            QuranPrimaryButton(
                text = "Send feedback",
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:$supportEmail")
                        putExtra(Intent.EXTRA_SUBJECT, "Quran App Feedback (v${BuildConfig.VERSION_NAME})")
                    }
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        }
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            tonalElevation = 0.dp,
            title = { Text("Open-source licenses", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary) },
            text = {
                Text(
                    text = "Jetpack Compose, AndroidX Room, DataStore, Navigation, Media3 ExoPlayer, WorkManager, OkHttp, Coil, Google Play Services Location (Apache License 2.0).",
                    style = QuranTypographyTokens.Body,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) {
                    Text(stringResource(R.string.action_close), color = colors.primary)
                }
            }
        )
    }
}
