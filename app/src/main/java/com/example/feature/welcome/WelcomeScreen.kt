package com.example.feature.welcome

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.UserSettings
import com.example.feature.qibla.CityPickerDialog
import com.example.ui.components.CardSection
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WelcomeScreen(
    container: AppContainer,
    onDone: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    var showCityPicker by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }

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
            fetchLocationOrOpenPicker()
        } else {
            showCityPicker = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = QuranDimens.ScreenHorizontalPadding)
            .testTag("welcome_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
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
                    modifier = Modifier.testTag("welcome_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        style = QuranTypographyTokens.Label,
                        color = colors.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CardSection {
                    Column {
                        Image(
                            painter = painterResource(R.drawable.img_quran_rehal_hero),
                            contentDescription = stringResource(R.string.splash_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = stringResource(R.string.welcome_title),
                                style = QuranTypographyTokens.Greeting,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.welcome_arabic),
                                style = QuranTypographyTokens.ArabicListName,
                                color = colors.primary
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.welcome_language),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )

                CardSection {
                    LanguageOptionRow(
                        label = "English",
                        selected = settings.language == "en",
                        onClick = { scope.launch { container.preferences.setLanguage("en") } },
                        modifier = Modifier.testTag("lang_en")
                    )
                    HorizontalDivider(color = colors.divider)
                    LanguageOptionRow(
                        label = "العربية",
                        selected = settings.language == "ar",
                        onClick = { scope.launch { container.preferences.setLanguage("ar") } },
                        modifier = Modifier.testTag("lang_ar")
                    )
                }

                CardSection {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Text(
                                text = stringResource(R.string.welcome_location_prompt),
                                style = QuranTypographyTokens.Body,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = locationStatus ?: settings.selectedCityName,
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                        QuranPrimaryButton(
                            text = stringResource(R.string.welcome_allow_location),
                            onClick = {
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
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("welcome_allow_location")
                        )
                        TextButton(
                            onClick = { showCityPicker = true },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("welcome_choose_city")
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_choose_city),
                                style = QuranTypographyTokens.Label,
                                color = colors.primary
                            )
                        }
                    }
                }
            }

            QuranPrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = {
                    scope.launch {
                        container.preferences.setOnboardingCompleted(true)
                        withContext(Dispatchers.Main) { onDone() }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .testTag("welcome_continue_button")
            )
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
                }
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = if (selected) colors.primarySoft else colors.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(QuranDimens.SettingsRowHeight)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = QuranTypographyTokens.Body,
                color = colors.textPrimary
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.primary
                )
            }
        }
    }
}
