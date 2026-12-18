package com.example.feature.welcome

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.UserSettings
import com.example.feature.qibla.CityPickerDialog
import com.example.ui.components.ExactImageHotspot
import com.example.ui.components.ExactImageHotspotMath
import com.example.ui.theme.InterFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Exact normalized hitboxes measured directly from bg_welcome_exact.png (852 x 1846)
private val WelcomeSkipRect = ExactImageHotspotMath.RectF(
    left = 0.785f, top = 0.062f, right = 0.946f, bottom = 0.110f
)
private val WelcomeLanguageRect = ExactImageHotspotMath.RectF(
    left = 0.060f, top = 0.514f, right = 0.940f, bottom = 0.594f
)
private val WelcomeAllowLocationRect = ExactImageHotspotMath.RectF(
    left = 0.098f, top = 0.730f, right = 0.902f, bottom = 0.784f
)
private val WelcomeChooseCityRect = ExactImageHotspotMath.RectF(
    left = 0.340f, top = 0.804f, right = 0.660f, bottom = 0.840f
)
private val WelcomeContinueRect = ExactImageHotspotMath.RectF(
    left = 0.128f, top = 0.869f, right = 0.872f, bottom = 0.933f
)

@Composable
fun WelcomeScreen(
    container: AppContainer,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())

    var showCityPicker by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    fun finishOnboarding() {
        scope.launch {
            container.preferences.setOnboardingCompleted(true)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun fetchLocationOrOpenPicker() {
        scope.launch {
            val coords = container.locationSource.getCurrentCoordinates()
            if (coords != null) {
                val nearest = container.quranRepository.findNearestCity(coords.latitude, coords.longitude)
                val label = nearest?.let { "Near ${it.name}" } ?: "Current Location"
                container.preferences.setCity(
                    cityId = -1,
                    cityName = label,
                    lat = coords.latitude,
                    lon = coords.longitude,
                    timezone = coords.timezoneId,
                    usingDeviceLocation = true
                )
                snackbarHostState.showSnackbar("Location set: $label")
            } else {
                showCityPicker = true
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchLocationOrOpenPicker()
        } else {
            showCityPicker = true
        }
    }

    fun triggerLocationRequest() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            fetchLocationOrOpenPicker()
        } else {
            runCatching {
                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }.onFailure {
                showCityPicker = true
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1F1A15))
            .testTag("welcome_screen")
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val useFit = ExactImageHotspotMath.shouldUseFitLayout(containerW, containerH)

        if (useFit) {
            Image(
                painter = painterResource(R.drawable.bg_welcome_exact),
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

        // Exact unaltered welcome artwork
        Image(
            painter = painterResource(R.drawable.bg_welcome_exact),
            contentDescription = stringResource(R.string.welcome_title),
            contentScale = if (useFit) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 1. Skip button hitbox
        ExactImageHotspot(
            normalizedRect = WelcomeSkipRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.action_skip),
            testTag = "welcome_skip_button",
            shape = RoundedCornerShape(50),
            onClick = { finishOnboarding() }
        )

        // 2. Language dropdown hitbox + anchored DropdownMenu
        ExactImageHotspot(
            normalizedRect = WelcomeLanguageRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.welcome_language),
            testTag = "welcome_language_selector",
            shape = RoundedCornerShape(24.dp),
            onClick = { languageMenuExpanded = true }
        )

        val mappedLang = ExactImageHotspotMath.mapNormalizedRect(
            rect = WelcomeLanguageRect,
            containerWidth = containerW,
            containerHeight = containerH,
            fitCenter = useFit
        )
        Box(
            modifier = Modifier.offset {
                IntOffset(
                    x = mappedLang.left.roundToInt(),
                    y = mappedLang.bottom.roundToInt()
                )
            }
        ) {
            DropdownMenu(
                expanded = languageMenuExpanded,
                onDismissRequest = { languageMenuExpanded = false },
                containerColor = Color.White
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "English",
                            fontFamily = InterFamily,
                            fontWeight = if (settings.language == "en") FontWeight.SemiBold else FontWeight.Normal,
                            color = Color(0xFF14181C)
                        )
                    },
                    trailingIcon = {
                        if (settings.language == "en") {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF176B4F))
                        }
                    },
                    onClick = {
                        languageMenuExpanded = false
                        scope.launch {
                            container.preferences.setLanguage("en")
                            snackbarHostState.showSnackbar("Language set to English")
                        }
                    },
                    modifier = Modifier.testTag("lang_en")
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "العربية",
                            fontFamily = InterFamily,
                            fontWeight = if (settings.language == "ar") FontWeight.SemiBold else FontWeight.Normal,
                            color = Color(0xFF14181C)
                        )
                    },
                    trailingIcon = {
                        if (settings.language == "ar") {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF176B4F))
                        }
                    },
                    onClick = {
                        languageMenuExpanded = false
                        scope.launch {
                            container.preferences.setLanguage("ar")
                            snackbarHostState.showSnackbar("تم تعيين اللغة إلى العربية")
                        }
                    },
                    modifier = Modifier.testTag("lang_ar")
                )
            }
        }

        // 3. Allow Location white pill hitbox
        ExactImageHotspot(
            normalizedRect = WelcomeAllowLocationRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.welcome_allow_location),
            testTag = "welcome_allow_location",
            shape = RoundedCornerShape(50),
            rippleColor = Color.Black.copy(alpha = 0.14f),
            onClick = { triggerLocationRequest() }
        )

        // 4. Choose City underlined link hitbox
        ExactImageHotspot(
            normalizedRect = WelcomeChooseCityRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.welcome_choose_city),
            testTag = "welcome_choose_city",
            shape = RoundedCornerShape(12.dp),
            onClick = { showCityPicker = true }
        )

        // 5. Continue bottom pill hitbox
        ExactImageHotspot(
            normalizedRect = WelcomeContinueRect,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            fitCenter = useFit,
            contentDescription = stringResource(R.string.action_continue),
            testTag = "welcome_continue_button",
            shape = RoundedCornerShape(50),
            onClick = { finishOnboarding() }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            quranRepository = container.quranRepository,
            onUseDeviceLocation = {
                showCityPicker = false
                triggerLocationRequest()
            },
            onSelectCity = { city ->
                scope.launch {
                    container.preferences.setCity(
                        cityId = city.id,
                        cityName = city.name,
                        lat = city.latitude,
                        lon = city.longitude,
                        timezone = city.timezone,
                        usingDeviceLocation = false
                    )
                    snackbarHostState.showSnackbar("City set: ${city.name}")
                }
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
