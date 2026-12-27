package com.example.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.example.AppContainer
import com.example.R
import com.example.ui.components.ExactImageHotspot
import com.example.ui.components.ExactImageHotspotMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SplashStartReadingRect = ExactImageHotspotMath.RectF(
    left = 0.220f,
    top = 0.544f,
    right = 0.780f,
    bottom = 0.612f
)

private const val SPLASH_AUTO_ADVANCE_MS = 1500L

@Composable
fun SplashScreen(
    container: AppContainer,
    onNavigateToWelcome: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    var isReady by remember { mutableStateOf(false) }
    var integrityError by remember { mutableStateOf(false) }
    var onboardingCompleted by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }
    var pendingProceed by remember { mutableStateOf(false) }
    var hasNavigated by remember { mutableStateOf(false) }
    val splashAlpha = remember { Animatable(1f) }

    fun navigateOnce(toHome: Boolean) {
        if (hasNavigated) return
        hasNavigated = true
        if (toHome) onNavigateToHome() else onNavigateToWelcome()
    }

    LaunchedEffect(retryTick) {
        integrityError = false
        val ok = runCatching { container.quranRepository.verifyIntegrity() }.getOrDefault(false)
        if (!ok) {
            integrityError = true
            isReady = false
            pendingProceed = false
            return@LaunchedEffect
        }
        val settings = container.preferences.settings.first()
        onboardingCompleted = settings.onboardingCompleted
        isReady = true
        if (pendingProceed) {
            pendingProceed = false
            withContext(Dispatchers.Main) {
                navigateOnce(toHome = onboardingCompleted)
            }
        }
    }

    // On returning launches (after first-install setup), smoothly fade out to Home after 1.5 seconds
    // while still allowing the user to tap "Start Reciting" at any time to skip immediately.
    LaunchedEffect(isReady, onboardingCompleted, integrityError) {
        if (isReady && onboardingCompleted && !integrityError && !hasNavigated) {
            delay(SPLASH_AUTO_ADVANCE_MS)
            if (!hasNavigated) {
                splashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420)
                )
                navigateOnce(toHome = true)
            }
        }
    }

    fun handleStartReading() {
        if (integrityError) {
            retryTick++
            return
        }
        if (hasNavigated) return
        if (isReady) {
            navigateOnce(toHome = onboardingCompleted)
        } else {
            pendingProceed = true
            scope.launch {
                val settings = container.preferences.settings.first()
                onboardingCompleted = settings.onboardingCompleted
                snackbarHostState.showSnackbar("Preparing Quran…")
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1714))
            .alpha(splashAlpha.value)
            .testTag("splash_screen")
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val useFit = ExactImageHotspotMath.shouldUseFitLayout(containerW, containerH)

        if (useFit) {
            Image(
                painter = painterResource(R.drawable.bg_splash_exact),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        // Exact unaltered splash screen artwork
        Image(
            painter = painterResource(R.drawable.bg_splash_exact),
            contentDescription = stringResource(R.string.splash_title),
            contentScale = if (useFit) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Exact interactive hitbox directly over the "Start Reciting ->" glass pill
        ExactImageHotspot(
            normalizedRect = SplashStartReadingRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.splash_start_reading),
            testTag = "splash_start_reading_button",
            shape = RoundedCornerShape(50),
            onClick = { handleStartReading() }
        )

        // Only displayed on database integrity error so default screen stays 100% unaltered
        if (integrityError) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xE615181C),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.splash_integrity_error),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { retryTick++ }) {
                        Text(
                            text = stringResource(R.string.action_retry),
                            color = Color(0xFFFFD670),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
    }
}
