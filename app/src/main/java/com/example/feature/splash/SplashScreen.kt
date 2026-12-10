package com.example.feature.splash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppContainer
import com.example.R
import com.example.ui.components.GoldFourPointDivider
import com.example.ui.components.GoldMihrabDivider
import com.example.ui.components.GoldRosetteDivider
import com.example.ui.components.IslamicLatticeBackground
import com.example.ui.components.OrnamentGoldDark
import com.example.ui.components.ParchmentSpandrelBg
import com.example.ui.components.SplashArchBackdropCanvas
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.NotoSerifFamily
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val SplashEmeraldInk = Color(0xFF132E21)
private val SplashSubtitleInk = Color(0xFF474E4A)
private val SplashTaglineInk = Color(0xFF282E2A)
private val SplashDotGold = Color(0xFFC2953B)
private val SplashCardMat = Color(0xFFFDFBF6)
private val SplashCardGoldRim = Color(0xFFC8A45D)

@Composable
fun SplashScreen(
    container: AppContainer,
    onNavigateToWelcome: () -> Unit,
    onNavigateToHome: () -> Unit
) {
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ParchmentSpandrelBg)
            .testTag("splash_screen")
    ) {
        val totalHeight = maxHeight
        val isCompactHeight = totalHeight < 640.dp

        // Warm geometric Islamic lattice spandrel background
        IslamicLatticeBackground(
            modifier = Modifier.fillMaxSize(),
            cellDp = 52.dp,
            alphaScale = 0.65f
        )

        // Mirrored Moorish ogee arches + cool mist + fanous lantern + crescent moon + mosque mist
        SplashArchBackdropCanvas(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 14.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Clearance below hanging golden lantern & moon
            Spacer(modifier = Modifier.height((totalHeight * 0.145f).coerceIn(72.dp, 138.dp)))

            // Title cluster: Arabic calligraphy -> 8-point rosette divider -> Quran -> THE HOLY QURAN
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.splash_calligraphy),
                    style = QuranTypographyTokens.Calligraphy.copy(
                        fontFamily = AmiriQuranFamily,
                        fontSize = if (isCompactHeight) 36.sp else 43.sp,
                        lineHeight = if (isCompactHeight) 56.sp else 66.sp
                    ),
                    color = SplashEmeraldInk,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                GoldRosetteDivider(
                    modifier = Modifier.fillMaxWidth(0.72f),
                    starSize = 18.dp,
                    goldColor = OrnamentGoldDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.splash_title),
                    style = QuranTypographyTokens.DisplayLatin.copy(
                        fontFamily = NotoSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactHeight) 36.sp else 44.sp,
                        lineHeight = if (isCompactHeight) 40.sp else 48.sp
                    ),
                    color = SplashEmeraldInk,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = QuranTypographyTokens.Caption.copy(
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 3.6.sp
                    ),
                    color = SplashSubtitleInk,
                    textAlign = TextAlign.Center
                )
            }

            // Centerpiece Hero Card: Qur'an on carved wooden rehal + tasbih + warm glowing lantern
            val cardMaxWidth = if (isCompactHeight) 220.dp else 268.dp
            Box(
                modifier = Modifier
                    .padding(vertical = if (isCompactHeight) 8.dp else 14.dp)
                    .widthIn(max = cardMaxWidth)
                    .fillMaxWidth(0.74f)
                    .aspectRatio(608f / 490f)
                    .quranOuterShadow(cornerRadius = 30.dp, isDark = false, alpha = 0.14f)
            ) {
                Surface(
                    shape = RoundedCornerShape(percent = 12),
                    color = SplashCardMat,
                    border = BorderStroke(1.1.dp, SplashCardGoldRim),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.5.dp)
                            .clip(RoundedCornerShape(percent = 11))
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_splash_quran_rehal),
                            contentDescription = stringResource(R.string.splash_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Bottom Ornamental Band: Mihrab divider -> READ • LISTEN • REFLECT -> 4-point star rule
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GoldMihrabDivider(
                    modifier = Modifier.fillMaxWidth(0.68f),
                    goldColor = OrnamentGoldDark
                )
                Spacer(modifier = Modifier.height(10.dp))

                val rawTagline = stringResource(R.string.splash_tagline)
                val parts = rawTagline.split("•").map { it.trim() }.filter { it.isNotEmpty() }
                if (parts.size == 3) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        parts.forEachIndexed { idx, segment ->
                            Text(
                                text = segment.uppercase(),
                                style = QuranTypographyTokens.Caption.copy(
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 2.6.sp
                                ),
                                color = SplashTaglineInk
                            )
                            if (idx < parts.lastIndex) {
                                Text(
                                    text = "•",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SplashDotGold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = rawTagline.uppercase(),
                        style = QuranTypographyTokens.Caption.copy(
                            letterSpacing = 2.6.sp,
                            fontSize = 11.5.sp
                        ),
                        color = SplashTaglineInk,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                GoldFourPointDivider(
                    modifier = Modifier.fillMaxWidth(0.60f),
                    goldColor = OrnamentGoldDark
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.developed_by_text),
                    style = QuranTypographyTokens.Caption.copy(
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = SplashSubtitleInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_developer_credit")
                )

                if (integrityError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.splash_integrity_error),
                        style = QuranTypographyTokens.Caption,
                        color = SplashSubtitleInk,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { retryTick++ }) {
                        Text(
                            text = stringResource(R.string.action_retry),
                            color = SplashEmeraldInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (showPreparingNote) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.splash_preparing),
                        style = QuranTypographyTokens.Caption,
                        color = SplashSubtitleInk,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
