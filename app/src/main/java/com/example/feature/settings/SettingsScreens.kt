package com.example.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.BuildConfig
import com.example.R
import com.example.data.download.NetworkCheckResult
import com.example.data.prefs.QuranFontSize
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UserSettings
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.domain.model.TranslationPack
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.feature.audio.formatBytesReadable
import com.example.feature.qibla.CityPickerDialog
import com.example.feature.qibla.PrayerScheduler
import com.example.ui.components.ActiveDownloadsCard
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranGlassCard
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appleBackdropBrush
import com.example.ui.components.appleGlassBorderBrush
import com.example.ui.components.appleGlassFillBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenReciter: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTranslation: () -> Unit,
    onOpenCalculationMethod: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val downloads by container.downloadRepository.observeAudioDownloads().collectAsStateWithLifecycle(initialValue = emptyList())

    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pickerDialog by remember { mutableStateOf<String?>(null) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showPrayerAlertPicker by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = container.userRepository.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                snackbarHostState.showSnackbar("Bookmarks and notes exported.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val count = runCatching { container.userRepository.importBackupJson(text) }.getOrNull()
                    if (count != null) {
                        snackbarHostState.showSnackbar("Imported $count items.")
                    } else {
                        snackbarHostState.showSnackbar("Could not read backup file.")
                    }
                }
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val coords = container.locationSource.getCurrentCoordinates()
                if (coords != null) {
                    container.preferences.setCity(-1, "Current Location", coords.latitude, coords.longitude, coords.timezoneId, true)
                    snackbarHostState.showSnackbar("Location updated.")
                }
            }
        }
    }

    fun matchesFilter(label: String): Boolean {
        return searchQuery.isBlank() || label.contains(searchQuery.trim(), ignoreCase = true)
    }

    val isArabic = settings.language == "ar"
    val currentReciter = remember(settings.selectedReciterId) {
        container.catalogRepository.getReciter(settings.selectedReciterId)
    }
    val audioBytes = remember(downloads) { container.downloadRepository.calculateDownloadedAudioBytes() }
    val pagesBytes = remember { container.downloadRepository.calculateInstalledPagesSizeBytes() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.background(Color.Transparent)) {
                StandardTopBar(
                    title = stringResource(R.string.settings_title),
                    onBack = onBack,
                    trailing = {
                        CircleIconButton(
                            icon = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.reader_search),
                            onClick = {
                                searchActive = !searchActive
                                if (!searchActive) searchQuery = ""
                            },
                            modifier = Modifier.testTag("settings_search_button")
                        )
                    }
                )
                if (searchActive) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings…", color = colors.textTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 6.dp)
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("settings_screen")
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile card
            if (searchQuery.isBlank()) {
                CardSection(
                    modifier = Modifier
                        .clickable(onClick = onOpenAbout)
                        .testTag("settings_profile_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primarySoft,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_mosque_emblem),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_tagline),
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
            }

            // Appearance
            SettingsGroup(title = stringResource(R.string.section_appearance)) {
                if (matchesFilter("Theme")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        label = "Theme",
                        value = settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() },
                        onClick = { pickerDialog = "theme" },
                        modifier = Modifier.testTag("setting_theme")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Font Size")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.FormatSize,
                        label = "Font Size",
                        value = settings.fontSize.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                        onClick = { pickerDialog = "font_size" },
                        modifier = Modifier.testTag("setting_font_size")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Reading Mode Page Style")) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = "Reading Mode",
                        value = if (settings.readingMode == ReadingMode.MUSHAF) "Mushaf" else "Text",
                        onClick = { pickerDialog = "reading_mode" },
                        modifier = Modifier.testTag("setting_reading_mode")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Page View")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.ChromeReaderMode,
                        label = stringResource(R.string.sheet_page_view),
                        value = if (settings.twoPageLandscape) stringResource(R.string.page_view_two) else stringResource(R.string.page_view_single),
                        onClick = { scope.launch { container.preferences.setTwoPageLandscape(!settings.twoPageLandscape) } }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Night Mode")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.DarkMode,
                        label = stringResource(R.string.sheet_night_mode),
                        checked = settings.nightMode,
                        onCheckedChange = { v -> scope.launch { container.preferences.setNightMode(v) } },
                        modifier = Modifier.testTag("setting_night_mode")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Keep screen on")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Visibility,
                        label = "Keep screen on",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { v -> scope.launch { container.preferences.setKeepScreenOn(v) } }
                    )
                }
            }

            // Audio & Recitation
            SettingsGroup(title = stringResource(R.string.section_audio)) {
                if (matchesFilter("Reciter")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Headphones,
                        label = stringResource(R.string.reciter_label),
                        value = currentReciter.displayName(isArabic),
                        onClick = onOpenReciter
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Auto Play")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PlayArrow,
                        label = "Auto Play",
                        checked = settings.autoPlay,
                        onCheckedChange = { v -> scope.launch { container.preferences.setAutoPlay(v) } }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Playback Speed")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Speed,
                        label = "Playback Speed",
                        value = "${settings.playbackSpeed}x",
                        onClick = { pickerDialog = "speed" }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Follow audio in reader")) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = "Follow audio in reader",
                        checked = settings.followAudioInReader,
                        onCheckedChange = { v -> scope.launch { container.preferences.setFollowAudioInReader(v) } }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Downloads")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.CloudDownload,
                        label = stringResource(R.string.downloads_title),
                        value = formatBytesReadable(audioBytes),
                        onClick = onOpenDownloads
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Allow mobile data")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.CloudDownload,
                        label = "Allow mobile data for downloads",
                        checked = settings.allowMobileDataDownloads,
                        onCheckedChange = { v -> scope.launch { container.preferences.setAllowMobileDataDownloads(v) } }
                    )
                }
            }

            // Translation & Text
            SettingsGroup(title = stringResource(R.string.section_translation)) {
                if (matchesFilter("Translation")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        label = stringResource(R.string.sheet_translation),
                        value = settings.selectedTranslationId,
                        onClick = onOpenTranslation,
                        modifier = Modifier.testTag("setting_translation")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Tafsir")) {
                    val activeTafsir = remember(settings.selectedTafsirId) {
                        container.catalogRepository.getTafsir(settings.selectedTafsirId)
                    }
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = stringResource(R.string.sheet_tafsir),
                        value = activeTafsir?.name ?: "Ibn Kathir",
                        onClick = onOpenTranslation
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Show translation in Text mode")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Visibility,
                        label = "Show translation in Text mode",
                        checked = settings.showTranslationInTextMode,
                        onCheckedChange = { v -> scope.launch { container.preferences.setShowTranslationInTextMode(v) } }
                    )
                }
            }

            // Prayer & Qibla
            SettingsGroup(title = stringResource(R.string.section_prayer)) {
                if (matchesFilter("Calculation Method")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = "Calculation Method",
                        value = CalculationMethod.fromId(settings.calculationMethod).displayName,
                        onClick = onOpenCalculationMethod
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Asr Method")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = "Asr Method",
                        value = if (settings.asrMethod == "HANAFI") "Hanafi" else "Standard",
                        onClick = { pickerDialog = "asr" }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Time Format")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = "Time Format",
                        value = when (settings.timeFormat) {
                            TimeFormatSetting.SYSTEM -> "System"
                            TimeFormatSetting.H12 -> "12-hour"
                            TimeFormatSetting.H24 -> "24-hour"
                        },
                        onClick = { pickerDialog = "time_format" }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Prayer Notifications")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Notifications,
                        label = "Prayer Notifications",
                        checked = settings.prayerNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                container.preferences.setPrayerNotificationsEnabled(enabled)
                                if (enabled) {
                                    val times = PrayerTimesCalculator.calculate(
                                        LocalDate.now(),
                                        settings.selectedLat,
                                        settings.selectedLon,
                                        settings.selectedTimezone,
                                        CalculationMethod.fromId(settings.calculationMethod),
                                        AsrMethod.fromId(settings.asrMethod)
                                    )
                                    PrayerScheduler.scheduleDailyAlarms(
                                        context,
                                        times,
                                        settings.selectedCityName,
                                        settings.selectedTimezone,
                                        settings.enabledPrayerAlerts
                                    )
                                    showPrayerAlertPicker = true
                                } else {
                                    PrayerScheduler.cancelAll(context)
                                }
                            }
                        }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Location")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.LocationOn,
                        label = "Location",
                        value = settings.selectedCityName,
                        onClick = { showCityPicker = true }
                    )
                }
            }

            // General
            SettingsGroup(title = stringResource(R.string.section_general)) {
                if (matchesFilter("Notifications")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Notifications,
                        label = "Notifications",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { v -> scope.launch { container.preferences.setNotificationsEnabled(v) } }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Language")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        label = stringResource(R.string.welcome_language),
                        value = if (isArabic) "العربية" else "English",
                        onClick = { pickerDialog = "language" },
                        modifier = Modifier.testTag("setting_language")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Backup & Restore")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Backup,
                        label = "Backup & Restore",
                        value = null,
                        onClick = { showBackupDialog = true }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Storage Clear audio cache")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Storage,
                        label = "Storage",
                        value = "Pages ${formatBytesReadable(pagesBytes)} • Audio ${formatBytesReadable(audioBytes)}",
                        onClick = { showClearCacheConfirm = true }
                    )
                }
            }

            // About
            SettingsGroup(title = stringResource(R.string.section_about)) {
                SettingsNavRow(
                    icon = Icons.Outlined.Info,
                    label = stringResource(R.string.about_title),
                    value = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = onOpenAbout,
                    modifier = Modifier.testTag("setting_about")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }

    // Pickers
    when (pickerDialog) {
        "theme" -> OptionPickerDialog(
            title = "Theme",
            options = listOf(ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark", ThemeMode.SYSTEM to "System"),
            selected = settings.themeMode,
            onSelect = { m -> scope.launch { container.preferences.setThemeMode(m) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "font_size" -> OptionPickerDialog(
            title = "Font Size",
            options = listOf(
                QuranFontSize.SMALL to "Small",
                QuranFontSize.MEDIUM to "Medium",
                QuranFontSize.LARGE to "Large",
                QuranFontSize.EXTRA_LARGE to "Extra Large"
            ),
            selected = settings.fontSize,
            onSelect = { f -> scope.launch { container.preferences.setFontSize(f) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "reading_mode" -> OptionPickerDialog(
            title = "Reading Mode",
            options = listOf(ReadingMode.MUSHAF to "Mushaf", ReadingMode.TEXT to "Text"),
            selected = settings.readingMode,
            onSelect = { m -> scope.launch { container.preferences.setReadingMode(m) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "speed" -> OptionPickerDialog(
            title = "Playback Speed",
            options = listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x"),
            selected = settings.playbackSpeed,
            onSelect = { s ->
                container.audioController.setSpeed(s)
                pickerDialog = null
            },
            onDismiss = { pickerDialog = null }
        )
        "asr" -> OptionPickerDialog(
            title = "Asr Method",
            options = listOf("STANDARD" to "Standard (Shafi'i, Maliki, Hanbali)", "HANAFI" to "Hanafi"),
            selected = settings.asrMethod,
            onSelect = { a -> scope.launch { container.preferences.setAsrMethod(a) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "time_format" -> OptionPickerDialog(
            title = "Time Format",
            options = listOf(
                TimeFormatSetting.SYSTEM to "System default",
                TimeFormatSetting.H12 to "12-hour",
                TimeFormatSetting.H24 to "24-hour"
            ),
            selected = settings.timeFormat,
            onSelect = { t -> scope.launch { container.preferences.setTimeFormat(t) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "language" -> OptionPickerDialog(
            title = stringResource(R.string.welcome_language),
            options = listOf("en" to "English", "ar" to "العربية"),
            selected = settings.language,
            onSelect = { lang -> scope.launch { container.preferences.setLanguage(lang) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            quranRepository = container.quranRepository,
            onUseDeviceLocation = {
                showCityPicker = false
                runCatching {
                    locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            onSelectCity = { city ->
                scope.launch {
                    container.preferences.setCity(city.id, city.name, city.latitude, city.longitude, city.timezone, false)
                }
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            tonalElevation = 0.dp,
            title = { Text("Backup & Restore", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Export or import your bookmarks, notes, and reading progress as JSON.",
                        style = QuranTypographyTokens.Body,
                        color = colors.textSecondary
                    )
                    TextButton(onClick = {
                        showBackupDialog = false
                        runCatching { exportLauncher.launch("quran_app_backup.json") }
                    }) {
                        Text("Export bookmarks and notes", color = colors.primary)
                    }
                    TextButton(onClick = {
                        showBackupDialog = false
                        runCatching { importLauncher.launch(arrayOf("application/json", "*/*")) }
                    }) {
                        Text("Import backup JSON", color = colors.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text(stringResource(R.string.action_close), color = colors.textSecondary)
                }
            }
        )
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            tonalElevation = 0.dp,
            title = { Text("Clear audio cache?", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary) },
            text = { Text("Downloaded audio files (${formatBytesReadable(audioBytes)}) will be removed.", style = QuranTypographyTokens.Body, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.audioController.stop()
                        container.downloadRepository.clearAllAudioCache()
                        showClearCacheConfirm = false
                        snackbarHostState.showSnackbar("Audio cache cleared.")
                    }
                }) {
                    Text(stringResource(R.string.action_delete), color = colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    if (showPrayerAlertPicker) {
        val prayerKeys = listOf("FAJR" to "Fajr", "DHUHR" to "Dhuhr", "ASR" to "Asr", "MAGHRIB" to "Maghrib", "ISHA" to "Isha")
        AlertDialog(
            onDismissRequest = { showPrayerAlertPicker = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            tonalElevation = 0.dp,
            title = { Text("Prayer alerts", style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary) },
            text = {
                Column {
                    prayerKeys.forEach { (key, label) ->
                        val checked = key in settings.enabledPrayerAlerts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = if (checked) settings.enabledPrayerAlerts - key else settings.enabledPrayerAlerts + key
                                    scope.launch { container.preferences.setEnabledPrayerAlerts(next) }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    val next = if (checked) settings.enabledPrayerAlerts - key else settings.enabledPrayerAlerts + key
                                    scope.launch { container.preferences.setEnabledPrayerAlerts(next) }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                            )
                            Text(label, style = QuranTypographyTokens.Body, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrayerAlertPicker = false }) {
                    Text(stringResource(R.string.action_close), color = colors.primary)
                }
            }
        )
    }
}

@Composable
fun TranslationScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val allPacks = remember { container.catalogRepository.getAllPacks() }
    val translationPacks = remember(allPacks) { allPacks.filter { it.kind == "TRANSLATION" } }
    val tafsirPacks = remember(allPacks) { allPacks.filter { it.kind == "TAFSIR" } }
    val allDownloads by container.downloadRepository.observeAllDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadMap = remember(allDownloads) {
        allDownloads
            .filter { it.kind == DownloadKind.TRANSLATION.name || it.kind == DownloadKind.TAFSIR.name }
            .associateBy { it.packId }
    }
    val activePackDownloads = remember(allDownloads) {
        allDownloads.filter {
            (it.kind == DownloadKind.TRANSLATION.name || it.kind == DownloadKind.TAFSIR.name) &&
                it.status == DownloadStatus.DOWNLOADING.name
        }
    }
    val offlineMsg = stringResource(R.string.offline_download_msg)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.section_translation),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("translation_screen")
        ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activePackDownloads.isNotEmpty()) {
                item(key = "active_pack_downloads") {
                    ActiveDownloadsCard(
                        activeDownloads = activePackDownloads,
                        onCancel = { packId -> container.downloadRepository.cancelDownload(packId) }
                    )
                }
            }

            item(key = "header_translations") {
                Text(
                    text = stringResource(R.string.translations_section_title),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item(key = "translation_none") {
                val noneSelected = settings.selectedTranslationId == "none"
                val cardFill = if (noneSelected) {
                    Brush.verticalGradient(listOf(colors.primarySoft.copy(alpha = 0.86f), colors.primarySoft.copy(alpha = 0.68f)))
                } else {
                    appleGlassFillBrush()
                }
                val cardBorder = if (noneSelected) {
                    Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.65f), colors.primary.copy(alpha = 0.35f)))
                } else {
                    appleGlassBorderBrush()
                }
                QuranGlassCard(
                    onClick = { scope.launch { container.preferences.setSelectedTranslationId("none") } },
                    fillBrush = cardFill,
                    borderBrush = cardBorder
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = noneSelected,
                            onClick = { scope.launch { container.preferences.setSelectedTranslationId("none") } },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("None (Arabic only)", style = QuranTypographyTokens.Body, color = colors.textPrimary)
                            Text("Show Uthmani Qur'an text only in Text mode", style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                        }
                    }
                }
            }

            items(translationPacks, key = { it.id }) { pack ->
                val dl = downloadMap[pack.id]
                val isInstalled = pack.bundled || dl?.status == DownloadStatus.COMPLETED.name
                val isDownloading = dl?.status == DownloadStatus.DOWNLOADING.name
                val isSelected = settings.selectedTranslationId == pack.id
                PackItemCard(
                    pack = pack,
                    isInstalled = isInstalled,
                    isDownloading = isDownloading,
                    progressPercent = dl?.progressPercent ?: 0,
                    isSelected = isSelected,
                    canSelectWithoutDownload = false,
                    onSelect = {
                        scope.launch { container.preferences.setSelectedTranslationId(pack.id) }
                    },
                    onDownload = {
                        if (isInstalled || isDownloading) return@PackItemCard
                        val job = scope.launch {
                            if (container.downloadRepository.checkNetworkPermission() == NetworkCheckResult.OFFLINE) {
                                snackbarHostState.showSnackbar(offlineMsg)
                                return@launch
                            }
                            val res = container.downloadRepository.downloadTranslationPack(pack)
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("The download was incomplete. Try again.")
                            }
                        }
                        container.downloadRepository.registerJob(pack.id, job)
                    },
                    onCancelDownload = {
                        container.downloadRepository.cancelDownload(pack.id)
                    },
                    onDelete = {
                        scope.launch {
                            container.downloadRepository.deleteTranslationPack(pack)
                            if (settings.selectedTranslationId == pack.id) {
                                container.preferences.setSelectedTranslationId("en.sahih")
                            }
                        }
                    }
                )
            }

            item(key = "header_tafsirs") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.tafsirs_section_title),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
            }

            items(tafsirPacks, key = { it.id }) { pack ->
                val dl = downloadMap[pack.id]
                val isInstalled = pack.bundled || dl?.status == DownloadStatus.COMPLETED.name
                val isDownloading = dl?.status == DownloadStatus.DOWNLOADING.name
                val isSelected = settings.selectedTafsirId == pack.id
                PackItemCard(
                    pack = pack,
                    isInstalled = isInstalled,
                    isDownloading = isDownloading,
                    progressPercent = dl?.progressPercent ?: 0,
                    isSelected = isSelected,
                    canSelectWithoutDownload = true,
                    onSelect = {
                        scope.launch { container.preferences.setSelectedTafsirId(pack.id) }
                    },
                    onDownload = {
                        if (isInstalled || isDownloading) return@PackItemCard
                        val job = scope.launch {
                            if (container.downloadRepository.checkNetworkPermission() == NetworkCheckResult.OFFLINE) {
                                snackbarHostState.showSnackbar(offlineMsg)
                                return@launch
                            }
                            val res = container.downloadRepository.downloadTranslationPack(pack)
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("The download was incomplete. Try again.")
                            }
                        }
                        container.downloadRepository.registerJob(pack.id, job)
                    },
                    onCancelDownload = {
                        container.downloadRepository.cancelDownload(pack.id)
                    },
                    onDelete = {
                        scope.launch {
                            container.downloadRepository.deleteTranslationPack(pack)
                        }
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun PackItemCard(
    pack: TranslationPack,
    isInstalled: Boolean,
    isDownloading: Boolean,
    progressPercent: Int,
    isSelected: Boolean,
    canSelectWithoutDownload: Boolean,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalQuranColors.current
    val cardFill = if (isSelected) {
        Brush.verticalGradient(listOf(colors.primarySoft.copy(alpha = 0.86f), colors.primarySoft.copy(alpha = 0.68f)))
    } else {
        appleGlassFillBrush()
    }
    val cardBorder = if (isSelected) {
        Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.65f), colors.primary.copy(alpha = 0.35f)))
    } else {
        appleGlassBorderBrush()
    }
    QuranGlassCard(
        onClick = {
            if (isInstalled || canSelectWithoutDownload) {
                onSelect()
            }
        },
        fillBrush = cardFill,
        borderBrush = cardBorder,
        modifier = Modifier.testTag("pack_${pack.id}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isInstalled || canSelectWithoutDownload) {
                RadioButton(
                    selected = isSelected,
                    onClick = onSelect,
                    colors = RadioButtonDefaults.colors(selectedColor = colors.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${pack.name} (${pack.language})",
                    style = QuranTypographyTokens.Body,
                    color = colors.textPrimary
                )
                Text(
                    text = "${pack.translator} • ${pack.license}",
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
            }
            when {
                isDownloading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${progressPercent}%",
                            style = QuranTypographyTokens.Caption,
                            color = colors.primary
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                        IconButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_cancel),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                !isInstalled -> {
                    TextButton(onClick = onDownload) {
                        Text("Download (~${formatBytesReadable(pack.approxSizeKb * 1024L)})", color = colors.primary)
                    }
                }
                !pack.bundled -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.already_downloaded_label),
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        TextButton(onClick = onDelete) {
                            Text(stringResource(R.string.action_delete), color = colors.textSecondary)
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primarySoft.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = stringResource(R.string.already_downloaded_label),
                            style = QuranTypographyTokens.Caption,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalculationMethodScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val scope = rememberCoroutineScope()
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = "Calculation Method",
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("calculation_method_screen")
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(CalculationMethod.entries, key = { it.id }) { method ->
                    val selected = settings.calculationMethod == method.id
                    val cardFill = if (selected) {
                        Brush.verticalGradient(listOf(colors.primarySoft.copy(alpha = 0.86f), colors.primarySoft.copy(alpha = 0.68f)))
                    } else {
                        appleGlassFillBrush()
                    }
                    val cardBorder = if (selected) {
                        Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.65f), colors.primary.copy(alpha = 0.35f)))
                    } else {
                        appleGlassBorderBrush()
                    }
                    QuranGlassCard(
                        onClick = {
                            scope.launch {
                                container.preferences.setCalculationMethod(method.id)
                                withContext(Dispatchers.Main) { onBack() }
                            }
                        },
                        fillBrush = cardFill,
                        borderBrush = cardBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    scope.launch {
                                        container.preferences.setCalculationMethod(method.id)
                                        withContext(Dispatchers.Main) { onBack() }
                                    }
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(method.displayName, style = QuranTypographyTokens.Body, color = colors.textPrimary)
                                Text(method.regionDescription, style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalQuranColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = QuranTypographyTokens.Caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        CardSection {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = LocalQuranColors.current.divider
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(QuranDimens.SettingsRowHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = QuranTypographyTokens.Label,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(QuranDimens.SettingsRowHeight)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = QuranTypographyTokens.Body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalQuranColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        tonalElevation = 0.dp,
        title = { Text(title, style = QuranTypographyTokens.SectionTitle, color = colors.textPrimary) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = QuranTypographyTokens.Body, color = colors.textPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = colors.textSecondary)
            }
        }
    )
}
