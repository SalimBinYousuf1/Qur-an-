package com.example.feature.welcome

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.UserSettings
import com.example.feature.qibla.CityPickerDialog
import com.example.ui.components.GoldMihrabDivider
import com.example.ui.components.IslamicLatticeBackground
import com.example.ui.components.OrnamentGoldDark
import com.example.ui.components.drawMistyMosqueSkyline
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.InterFamily
import com.example.ui.theme.QuranDimens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val WelcomeBackdrop = Color(0xFFF5F6F8)
private val WelcomeInkPrimary = Color(0xFF101419)
private val WelcomeInkSecondary = Color(0xFF4B5360)
private val WelcomeInkMuted = Color(0xFF6B7382)
private val WelcomeCardBorder = Color(0xFFE7E9EE)
private val WelcomeRoyalBlue = Color(0xFF1664FF)
private val WelcomePinHaloOuter = Color(0xFFF0F5FF)
private val WelcomePinHaloInner = Color(0xFFDDE9FF)
private val WelcomeCharcoalPill = Color(0xFF11151B)

@Composable
fun WelcomeScreen(
    container: AppContainer,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    var showCityPicker by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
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
                locationStatus = label
            } else {
                showCityPicker = true
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            hasLocationPermission = true
            fetchLocationOrOpenPicker()
        } else {
            showCityPicker = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF7F8FA), WelcomeBackdrop, Color(0xFFEEF1F5))
                )
            )
            .testTag("welcome_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle Islamic lattice in corners matching Image 1
        IslamicLatticeBackground(
            modifier = Modifier.fillMaxSize(),
            lineColor = Color(0xFFDADEE5),
            cellDp = 50.dp,
            alphaScale = 0.42f
        )

        // Subtle misty mosque skyline rising across the mid-section behind greeting & cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawMistyMosqueSkyline(
                centerX = size.width * 0.62f,
                baseY = size.height * 0.56f,
                width = size.width * 1.15f,
                height = size.height * 0.22f,
                tint = Color(0xFF9AA3B2),
                topAlpha = 0.14f
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top-right "Skip" action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QuranDimens.TopBarHeight),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            container.preferences.setOnboardingCompleted(true)
                            withContext(Dispatchers.Main) { onDone() }
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("welcome_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = WelcomeInkPrimary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Banner Card with Al-Quran Al-Kareem calligraphy + Rehal Qur'an + glowing lantern
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(770f / 432f)
                        .heightIn(min = 152.dp, max = 228.dp)
                        .quranOuterShadow(cornerRadius = 24.dp, isDark = false, alpha = 0.16f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(percent = 7),
                        color = Color(0xFF2B2219),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_welcome_hero_card),
                            contentDescription = stringResource(R.string.splash_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(percent = 7))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Greeting + Subtitle
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.welcome_title),
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        color = WelcomeInkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.welcome_subtitle),
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = WelcomeInkSecondary
                    )
                }

                // Centered gold mihrab arch divider
                GoldMihrabDivider(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 2.dp),
                    goldColor = OrnamentGoldDark
                )

                // Language Dropdown Selector Card matching Image 1
                Box(modifier = Modifier.fillMaxWidth()) {
                    val activeLanguageLabel = if (settings.language == "ar") "العربية" else "English"
                    Surface(
                        onClick = { languageMenuExpanded = true },
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(0.9.dp, WelcomeCardBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 68.dp)
                            .testTag("welcome_language_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = stringResource(R.string.welcome_language),
                                tint = WelcomeInkSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.welcome_language),
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = WelcomeInkMuted
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = activeLanguageLabel,
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.5.sp,
                                    color = WelcomeInkPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = WelcomeInkSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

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
                                    color = WelcomeInkPrimary
                                )
                            },
                            trailingIcon = {
                                if (settings.language == "en") {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = WelcomeRoyalBlue)
                                }
                            },
                            onClick = {
                                languageMenuExpanded = false
                                scope.launch { container.preferences.setLanguage("en") }
                            },
                            modifier = Modifier.testTag("lang_en")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "العربية",
                                    fontFamily = InterFamily,
                                    fontWeight = if (settings.language == "ar") FontWeight.SemiBold else FontWeight.Normal,
                                    color = WelcomeInkPrimary
                                )
                            },
                            trailingIcon = {
                                if (settings.language == "ar") {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = WelcomeRoyalBlue)
                                }
                            },
                            onClick = {
                                languageMenuExpanded = false
                                scope.launch { container.preferences.setLanguage("ar") }
                            },
                            modifier = Modifier.testTag("lang_ar")
                        )
                    }
                }

                // Location Permission & City Picker Card matching Image 1
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(0.9.dp, WelcomeCardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Concentric pale blue halo + vivid royal blue pin icon
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(WelcomePinHaloOuter),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(WelcomePinHaloInner),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = WelcomeRoyalBlue,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.welcome_location_prompt),
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 21.sp,
                                    color = WelcomeInkPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val activeCityNote = locationStatus ?: settings.selectedCityName.takeIf { it.isNotBlank() }
                                val subtitle = if (activeCityNote != null && locationStatus != null) {
                                    "$activeCityNote • ${stringResource(R.string.welcome_location_subtitle)}"
                                } else {
                                    stringResource(R.string.welcome_location_subtitle)
                                }
                                Text(
                                    text = subtitle,
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = WelcomeInkSecondary
                                )
                            }
                        }

                        // Vibrant royal blue Allow Location pill button smoothly fades away once granted
                        AnimatedVisibility(
                            visible = !hasLocationPermission,
                            enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                            exit = fadeOut(tween(450)) + shrinkVertically(tween(450))
                        ) {
                            Surface(
                                onClick = {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        hasLocationPermission = true
                                        fetchLocationOrOpenPicker()
                                    } else {
                                        runCatching {
                                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }.onFailure {
                                            showCityPicker = true
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = WelcomeRoyalBlue,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("welcome_allow_location")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NearMe,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.welcome_allow_location),
                                        fontFamily = InterFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = hasLocationPermission,
                            enter = fadeIn(tween(350, delayMillis = 150)) + expandVertically(tween(300)),
                            exit = fadeOut(tween(200))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WelcomePinHaloOuter,
                                border = BorderStroke(0.8.dp, WelcomePinHaloInner),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_location_granted_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = WelcomeRoyalBlue,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = locationStatus ?: stringResource(R.string.welcome_location_granted),
                                        fontFamily = InterFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = WelcomeRoyalBlue
                                    )
                                }
                            }
                        }

                        // Inline hairline dividers flanking "Choose City" link
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Color(0xFFECEEF2)
                            )
                            TextButton(
                                onClick = { showCityPicker = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 8.dp)
                                    .testTag("welcome_choose_city")
                            ) {
                                Text(
                                    text = stringResource(R.string.welcome_choose_city),
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = WelcomeRoyalBlue
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Color(0xFFECEEF2)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Bottom primary deep-charcoal Continue pill button
            Surface(
                onClick = {
                    scope.launch {
                        container.preferences.setOnboardingCompleted(true)
                        withContext(Dispatchers.Main) { onDone() }
                    }
                },
                shape = RoundedCornerShape(50),
                color = WelcomeCharcoalPill,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .height(54.dp)
                    .testTag("welcome_continue_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.action_continue),
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            quranRepository = container.quranRepository,
            onUseDeviceLocation = {
                showCityPicker = false
                runCatching {
                    locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }.onFailure {
                    showCityPicker = true
                }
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
                    locationStatus = city.name
                }
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
