package com.example.feature.welcome

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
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
private val WelcomeLocationCardRect = ExactImageHotspotMath.RectF(
    left = 0.060f, top = 0.610f, right = 0.940f, bottom = 0.796f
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
    var locationPermGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val isLocationDone = locationPermGranted || settings.usingDeviceLocation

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
        locationPermGranted = granted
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

        val activeBgRes = if (isLocationDone) R.drawable.bg_welcome_location_done else R.drawable.bg_welcome_exact

        if (useFit) {
            Image(
                painter = painterResource(activeBgRes),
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

        // Exact welcome artwork (swaps cleanly to location-card-free version once allowed)
        Image(
            painter = painterResource(activeBgRes),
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

        // 3. Location permission card — completely replaced by a minimal Vercel-style liquid glass Done pill with tick icon
        if (isLocationDone) {
            val mappedCard = ExactImageHotspotMath.mapNormalizedRect(
                rect = WelcomeLocationCardRect,
                containerWidth = containerW,
                containerHeight = containerH,
                fitCenter = useFit
            )
            val areaCenterY = (mappedCard.top + mappedCard.bottom) / 2f
            val maxPillW = with(density) { (mappedCard.right - mappedCard.left).toDp() }
            val statusSub = if (settings.selectedCityName.isNotBlank()) {
                settings.selectedCityName
            } else {
                "Location enabled"
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = mappedCard.left.roundToInt(),
                            y = (areaCenterY - with(density) { 28.dp.toPx() }).roundToInt()
                        )
                    }
                    .width(maxPillW)
                    .height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = { fetchLocationOrOpenPicker() },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.34f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("welcome_location_done_card")
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color(0xFF14181C).copy(alpha = 0.28f)
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(Color(0xFF10B981), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Done",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "Done",
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            letterSpacing = (-0.2).sp,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .background(Color.White.copy(alpha = 0.45f), CircleShape)
                        )
                        Text(
                            text = statusSub,
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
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
        }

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
