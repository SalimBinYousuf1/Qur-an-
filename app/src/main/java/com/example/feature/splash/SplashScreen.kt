package com.example.feature.splash

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppContainer
import com.example.R
import com.example.ui.components.neumorphicExtruded
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf

@Composable
fun SplashScreen(
    container: AppContainer,
    onNavigateToWelcome: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val colors = LocalQuranColors.current
    var showPreparingNote by remember { mutableStateOf(false) }
    var integrityError by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(retryTick) {
        integrityError = false
        val minDelay = async { delay(1200L) }
        val slowNoteJob = async {
            delay(8000L)
            showPreparingNote = true
        }
        val ok = runCatching { container.quranRepository.verifyIntegrity() }.getOrDefault(false)
        minDelay.await()
        slowNoteJob.cancel()
        if (!ok) {
            integrityError = true
            return@LaunchedEffect
        }
        val settings = container.preferences.settings.first()
        withContext(Dispatchers.Main) {
            if (settings.onboardingCompleted) {
                onNavigateToHome()
            } else {
                onNavigateToWelcome()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("splash_screen")
    ) {
        // Soft sunlit mosque backdrop fading cleanly into alabaster background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.TopCenter)
        ) {
            Image(
                painter = painterResource(R.drawable.img_mosque_sky_header),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (colors.isDark) 0.14f else 0.24f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.2f),
                                colors.background.copy(alpha = 0.75f),
                                colors.background
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.splash_calligraphy),
                    style = QuranTypographyTokens.Calligraphy,
                    color = colors.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.splash_title),
                    style = QuranTypographyTokens.DisplayLatin,
                    color = colors.primaryDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = QuranTypographyTokens.Caption.copy(letterSpacing = 2.sp),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Realistic Qur'an on carved wooden rehal hero image
            Box(
                modifier = Modifier
                    .widthIn(max = 296.dp)
                    .fillMaxWidth(0.84f)
                    .height(216.dp)
                    .then(
                        if (colors.isRainGlass) Modifier
                        else Modifier.neumorphicExtruded(cornerRadius = 26.dp, isDark = colors.isDark)
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        0.75.dp,
                        when {
                            colors.isRainGlass -> androidx.compose.ui.graphics.Color(0x528BB8F0)
                            colors.isDark -> androidx.compose.ui.graphics.Color(0xFF333A4A).copy(alpha = 0.55f)
                            else -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.60f)
                        }
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_quran_rehal_hero),
                        contentDescription = stringResource(R.string.splash_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.65f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                    Icon(
                        imageVector = Icons.Outlined.Mosque,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(18.dp)
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                when {
                    integrityError -> {
                        Text(
                            text = stringResource(R.string.splash_integrity_error),
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { retryTick++ }) {
                            Text(stringResource(R.string.action_retry), color = colors.primary)
                        }
                    }
                    showPreparingNote -> {
                        Text(
                            text = stringResource(R.string.splash_preparing),
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    else -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }
}
