package com.example.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.BuildConfig
import com.example.R
import com.example.data.download.NetworkCheckResult
import com.example.data.prefs.ArabicScript
import com.example.data.prefs.QuranFontSize
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UnifiedTheme
import com.example.data.prefs.UserSettings
import com.example.data.user.DownloadKind
import com.example.data.user.DownloadStatus
import com.example.domain.model.TranslationPack
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.feature.audio.formatBytesReadable
import com.example.feature.hub.AdhkarReminderScheduler
import com.example.feature.qibla.CityPickerDialog
import com.example.feature.qibla.PrayerScheduler
import com.example.ui.components.ActiveDownloadsCard
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.PlaybackSpeedPopupMenu
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.formatPlaybackSpeed
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
    val allDownloads by container.downloadRepository.observeAllDownloads().collectAsStateWithLifecycle(initialValue = emptyList())
    val downloads = remember(allDownloads) {
        allDownloads.filter { it.kind == DownloadKind.AUDIO.name }
    }

    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pickerDialog by remember { mutableStateOf<String?>(null) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showPrayerAlertPicker by remember { mutableStateOf(false) }
    var showResetHubConfirm by remember { mutableStateOf(false) }
    var backupSummary by remember { mutableStateOf<com.example.data.user.BackupSummary?>(null) }

    LaunchedEffect(showBackupDialog, settings) {
        if (showBackupDialog) {
            backupSummary = withContext(Dispatchers.IO) {
                runCatching { container.userRepository.getBackupSummary(settings) }.getOrNull()
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val currentSettings = container.preferences.settings.first()
                    val json = container.userRepository.exportBackupJson(currentSettings)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot write file")
                    }
                }.isSuccess
                snackbarHostState.showSnackbar(
                    if (ok) "Bookmarks, notes, and settings exported." else "Could not save backup file."
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) {
                    val count = runCatching {
                        container.userRepository.importBackupJson(text, container.preferences)
                    }.getOrNull()
                    if (count != null) {
                        snackbarHostState.showSnackbar("Restored $count items from backup.")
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
                    val nearest = container.quranRepository.findNearestCity(coords.latitude, coords.longitude)
                    val label = nearest?.let { "Near ${it.name}" } ?: "Current Location"
                    container.preferences.setCity(-1, label, coords.latitude, coords.longitude, coords.timezoneId, true)
                    snackbarHostState.showSnackbar("Location updated ($label).")
                } else {
                    snackbarHostState.showSnackbar("Could not read GPS location. Select a city manually.")
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            if (granted) {
                container.preferences.setPrayerNotificationsEnabled(true)
                showPrayerAlertPicker = true
            } else {
                container.preferences.setPrayerNotificationsEnabled(false)
                snackbarHostState.showSnackbar("Notification permission is needed for prayer alerts.")
            }
        }
    }

    val adhkarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            if (granted) {
                container.preferences.setAdhkarReminderEnabled(true)
                AdhkarReminderScheduler.sync(context, true)
                snackbarHostState.showSnackbar("Optional Morning & Evening Adhkar reminders enabled.")
            } else {
                container.preferences.setAdhkarReminderEnabled(false)
                AdhkarReminderScheduler.sync(context, false)
                snackbarHostState.showSnackbar("Notification permission is needed for Adhkar reminders.")
            }
        }
    }

    fun matchesFilter(vararg labels: String): Boolean {
        return searchQuery.isBlank() || labels.any { it.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val isArabic = settings.language == "ar"
    val currentReciter = remember(settings.selectedReciterId) {
        container.catalogRepository.getReciter(settings.selectedReciterId)
    }
    var pagesBytes by remember { mutableStateOf(container.downloadRepository.calculateInstalledPagesSizeBytes()) }
    LaunchedEffect(Unit) {
        pagesBytes = container.downloadRepository.getBundledPagesAndDbSizeBytes()
    }
    val audioBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedAudioBytes() }
    val packsBytes = remember(allDownloads) { container.downloadRepository.calculateDownloadedPacksBytes(allDownloads) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    colors.isNeumorphic -> neumorphicRecessedColor(colors)
                                    else -> colors.chip
                                }
                            )
                            .then(
                                if (colors.isNeumorphic) {
                                    Modifier.neumorphicInset(
                                        cornerRadius = 18.dp,
                                        isDark = colors.isDark,
                                        offset = 3.5.dp,
                                        blurRadius = 6.dp
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search settings…", color = colors.textTertiary) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("settings_screen")
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Image(
                            painter = painterResource(R.drawable.ic_quran_app_logo),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(56.dp)
                        )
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
                val isSysDark = androidx.compose.foundation.isSystemInDarkTheme()
                val activeUnifiedTheme = settings.resolveUnifiedTheme(isSysDark)
                val themeTitle = stringResource(R.string.setting_theme)
                val themeValue = when (activeUnifiedTheme) {
                    UnifiedTheme.OFF_WHITE -> stringResource(R.string.theme_off_white)
                    UnifiedTheme.PURE_WHITE -> stringResource(R.string.theme_pure_white)
                    UnifiedTheme.SOFT_NEUMORPHIC -> stringResource(R.string.theme_soft_neumorphic)
                    UnifiedTheme.RAIN_GLASS -> stringResource(R.string.theme_rain_glass)
                    UnifiedTheme.DAY_NIGHT -> stringResource(R.string.theme_day_night)
                    UnifiedTheme.DARK -> stringResource(R.string.theme_dark)
                }
                if (matchesFilter("Theme Pure White Off White Minimalist Soft Neumorphic Rain Glass Day Night Transition Dark", themeTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        label = themeTitle,
                        value = themeValue,
                        onClick = { pickerDialog = "theme" },
                        modifier = Modifier.testTag("setting_theme")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Quick Access Icon Style 3D Simple Minimal Flat")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        label = "Quick Access Icons",
                        value = if (settings.useSimpleQuickIcons) "Simple" else "3D Sculpted",
                        onClick = { pickerDialog = "icon_style" },
                        modifier = Modifier.testTag("setting_icon_style")
                    )
                    SettingsDivider()
                }
                val fontSizeTitle = stringResource(R.string.setting_font_size)
                if (matchesFilter("Font Size", fontSizeTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.FormatSize,
                        label = fontSizeTitle,
                        value = settings.fontSize.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                        onClick = { pickerDialog = "font_size" },
                        modifier = Modifier.testTag("setting_font_size")
                    )
                    SettingsDivider()
                }
                val readingModeTitle = stringResource(R.string.setting_reading_mode)
                if (matchesFilter("Reading Mode Page Style", readingModeTitle)) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = readingModeTitle,
                        value = if (settings.readingMode == ReadingMode.MUSHAF) {
                            stringResource(R.string.reading_mode_mushaf)
                        } else {
                            stringResource(R.string.reading_mode_text)
                        },
                        onClick = { pickerDialog = "reading_mode" },
                        modifier = Modifier.testTag("setting_reading_mode")
                    )
                    SettingsDivider()
                }
                val arabicScriptTitle = stringResource(R.string.setting_arabic_script)
                val arabicScriptValue = when (settings.arabicScript) {
                    ArabicScript.INDOPAK -> stringResource(R.string.script_short_indopak)
                    ArabicScript.IMLAEI -> stringResource(R.string.script_short_imlaei)
                    ArabicScript.UTHMANI -> stringResource(R.string.script_short_uthmani)
                }
                if (matchesFilter("Arabic Mushaf Script Indo-Pak Imlai Uthmani Nastaliq Rasm", arabicScriptTitle)) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = arabicScriptTitle,
                        value = arabicScriptValue,
                        onClick = { pickerDialog = "arabic_script" },
                        modifier = Modifier.testTag("setting_arabic_script")
                    )
                    SettingsDivider()
                }
                val pageViewTitle = stringResource(R.string.sheet_page_view)
                if (matchesFilter("Page View", pageViewTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.ChromeReaderMode,
                        label = pageViewTitle,
                        value = if (settings.twoPageLandscape) stringResource(R.string.page_view_two) else stringResource(R.string.page_view_single),
                        onClick = { scope.launch { container.preferences.setTwoPageLandscape(!settings.twoPageLandscape) } }
                    )
                    SettingsDivider()
                }
                val nightModeTitle = stringResource(R.string.sheet_night_mode)
                if (matchesFilter("Night Mode", nightModeTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.DarkMode,
                        label = nightModeTitle,
                        checked = settings.nightMode,
                        onCheckedChange = { v -> scope.launch { container.preferences.setNightMode(v) } },
                        modifier = Modifier.testTag("setting_night_mode")
                    )
                    SettingsDivider()
                }
                val keepScreenTitle = stringResource(R.string.setting_keep_screen_on)
                if (matchesFilter("Keep screen on", keepScreenTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Visibility,
                        label = keepScreenTitle,
                        checked = settings.keepScreenOn,
                        onCheckedChange = { v -> scope.launch { container.preferences.setKeepScreenOn(v) } }
                    )
                }
            }

            // Audio & Recitation
            SettingsGroup(title = stringResource(R.string.section_audio)) {
                val reciterTitle = stringResource(R.string.reciter_label)
                if (matchesFilter("Reciter", reciterTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Headphones,
                        label = reciterTitle,
                        value = currentReciter.displayName(isArabic),
                        onClick = onOpenReciter
                    )
                    SettingsDivider()
                }
                val autoPlayTitle = stringResource(R.string.setting_auto_play)
                if (matchesFilter("Auto Play", autoPlayTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.PlayArrow,
                        label = autoPlayTitle,
                        checked = settings.autoPlay,
                        onCheckedChange = { v -> scope.launch { container.preferences.setAutoPlay(v) } }
                    )
                    SettingsDivider()
                }
                val speedTitle = stringResource(R.string.setting_playback_speed)
                if (matchesFilter("Playback Speed", speedTitle)) {
                    var showSpeedPopup by remember { mutableStateOf(false) }
                    Box {
                        SettingsNavRow(
                            icon = Icons.Outlined.Speed,
                            label = speedTitle,
                            value = formatPlaybackSpeed(settings.playbackSpeed),
                            onClick = { showSpeedPopup = true }
                        )
                        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp)) {
                            PlaybackSpeedPopupMenu(
                                expanded = showSpeedPopup,
                                selectedSpeed = settings.playbackSpeed,
                                onSelectSpeed = { s -> container.audioController.setSpeed(s) },
                                onDismiss = { showSpeedPopup = false },
                                extendedColors = colors.asPopup(),
                                testTagPrefix = "settings_speed_popup"
                            )
                        }
                    }
                    SettingsDivider()
                }
                val followTitle = stringResource(R.string.setting_follow_audio)
                if (matchesFilter("Follow audio in reader", followTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = followTitle,
                        checked = settings.followAudioInReader,
                        onCheckedChange = { v -> scope.launch { container.preferences.setFollowAudioInReader(v) } }
                    )
                    SettingsDivider()
                }
                val downloadsTitle = stringResource(R.string.downloads_title)
                if (matchesFilter("Downloads", downloadsTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.CloudDownload,
                        label = downloadsTitle,
                        value = formatBytesReadable(audioBytes),
                        onClick = onOpenDownloads
                    )
                    SettingsDivider()
                }
                val mobileDataTitle = stringResource(R.string.setting_mobile_data)
                if (matchesFilter("Allow mobile data", mobileDataTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.CloudDownload,
                        label = mobileDataTitle,
                        checked = settings.allowMobileDataDownloads,
                        onCheckedChange = { v -> scope.launch { container.preferences.setAllowMobileDataDownloads(v) } }
                    )
                }
            }

            // Translation & Text
            SettingsGroup(title = stringResource(R.string.section_translation)) {
                if (matchesFilter("Translation")) {
                    val translationDisplayName = remember(settings.selectedTranslationId) {
                        if (settings.selectedTranslationId == "none") {
                            "None"
                        } else {
                            container.catalogRepository.getPack(settings.selectedTranslationId)?.name
                                ?: settings.selectedTranslationId
                        }
                    }
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        label = stringResource(R.string.sheet_translation),
                        value = translationDisplayName,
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
                val calcMethodTitle = stringResource(R.string.setting_calc_method)
                if (matchesFilter("Calculation Method", calcMethodTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = calcMethodTitle,
                        value = CalculationMethod.fromId(settings.calculationMethod).displayName,
                        onClick = onOpenCalculationMethod
                    )
                    SettingsDivider()
                }
                val asrTitle = stringResource(R.string.setting_asr_method)
                if (matchesFilter("Asr Method", asrTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = asrTitle,
                        value = if (settings.asrMethod == "HANAFI") "Hanafi" else "Standard",
                        onClick = { pickerDialog = "asr" }
                    )
                    SettingsDivider()
                }
                val timeFmtTitle = stringResource(R.string.setting_time_format)
                if (matchesFilter("Time Format", timeFmtTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Schedule,
                        label = timeFmtTitle,
                        value = when (settings.timeFormat) {
                            TimeFormatSetting.SYSTEM -> stringResource(R.string.theme_system)
                            TimeFormatSetting.H12 -> "12h"
                            TimeFormatSetting.H24 -> "24h"
                        },
                        onClick = { pickerDialog = "time_format" }
                    )
                    SettingsDivider()
                }
                val prayerNotifsTitle = stringResource(R.string.setting_prayer_notifs)
                if (matchesFilter("Prayer Notifications", prayerNotifsTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Notifications,
                        label = prayerNotifsTitle,
                        checked = settings.prayerNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                if (enabled) {
                                    val needsRuntimePerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsRuntimePerm) {
                                        runCatching {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        return@launch
                                    }
                                    container.preferences.setPrayerNotificationsEnabled(true)
                                    if (!settings.notificationsEnabled) {
                                        snackbarHostState.showSnackbar("General Notifications are turned off below.")
                                    }
                                    showPrayerAlertPicker = true
                                } else {
                                    container.preferences.setPrayerNotificationsEnabled(false)
                                }
                            }
                        }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Adhkar Reminder Morning Evening Optional Notification")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Notifications,
                        label = "Adhkar Reminder (Optional)",
                        checked = settings.adhkarReminderEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                if (enabled) {
                                    val needsRuntimePerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsRuntimePerm) {
                                        runCatching {
                                            adhkarPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        return@launch
                                    }
                                    container.preferences.setAdhkarReminderEnabled(true)
                                    AdhkarReminderScheduler.sync(context, true)
                                    snackbarHostState.showSnackbar("Morning (7:30 AM) & Evening (6:00 PM) reminders on.")
                                } else {
                                    container.preferences.setAdhkarReminderEnabled(false)
                                    AdhkarReminderScheduler.sync(context, false)
                                }
                            }
                        },
                        modifier = Modifier.testTag("setting_adhkar_reminder")
                    )
                    SettingsDivider()
                }
                val locationTitle = stringResource(R.string.setting_location)
                if (matchesFilter("Location", locationTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.LocationOn,
                        label = locationTitle,
                        value = settings.selectedCityName,
                        onClick = { showCityPicker = true }
                    )
                }
            }

            // General
            SettingsGroup(title = stringResource(R.string.section_general)) {
                val notificationsTitle = stringResource(R.string.setting_notifications)
                if (matchesFilter("Notifications", notificationsTitle)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Notifications,
                        label = notificationsTitle,
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { v -> scope.launch { container.preferences.setNotificationsEnabled(v) } }
                    )
                    SettingsDivider()
                }
                val languageTitle = stringResource(R.string.welcome_language)
                if (matchesFilter("Language", languageTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        label = languageTitle,
                        value = if (isArabic) "العربية" else "English",
                        onClick = { pickerDialog = "language" },
                        modifier = Modifier.testTag("setting_language")
                    )
                    SettingsDivider()
                }
                val backupTitle = stringResource(R.string.setting_backup_restore)
                if (matchesFilter("Backup & Restore Export Import JSON Local", backupTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Backup,
                        label = backupTitle,
                        value = "Local JSON",
                        onClick = { showBackupDialog = true },
                        modifier = Modifier.testTag("setting_backup_restore")
                    )
                    SettingsDivider()
                }
                val storageTitle = stringResource(R.string.storage_title)
                if (matchesFilter("Storage Clear audio cache", storageTitle)) {
                    val totalDownloadedBytes = audioBytes + packsBytes
                    SettingsNavRow(
                        icon = Icons.Outlined.Storage,
                        label = storageTitle,
                        value = "${formatBytesReadable(pagesBytes)} • ${formatBytesReadable(totalDownloadedBytes)}",
                        onClick = { showClearCacheConfirm = true }
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Haptic Feedback Vibration Touch Physics")) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        label = "Haptic Feedback",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { v -> scope.launch { container.preferences.setHapticsEnabled(v) } },
                        modifier = Modifier.testTag("setting_haptics")
                    )
                    SettingsDivider()
                }
                if (matchesFilter("Reset Hub Counters Tasbih Qada")) {
                    SettingsNavRow(
                        icon = Icons.Outlined.RestartAlt,
                        label = "Reset Hub Counters",
                        value = "Tasbih & Qada",
                        onClick = { showResetHubConfirm = true },
                        modifier = Modifier.testTag("setting_reset_hub")
                    )
                }
            }

            // About
            SettingsGroup(title = stringResource(R.string.section_about)) {
                val developerTitle = stringResource(R.string.setting_developer)
                val developerName = stringResource(R.string.developer_name)
                if (matchesFilter("Developer Salim Bin Yousuf", developerTitle, developerName)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Person,
                        label = developerTitle,
                        value = developerName,
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("setting_developer")
                    )
                    SettingsDivider()
                }
                val aboutTitle = stringResource(R.string.about_title)
                if (matchesFilter("About Version", aboutTitle)) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        label = aboutTitle,
                        value = "v${BuildConfig.VERSION_NAME}",
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("setting_about")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }
        }
    }

    // Pickers
    when (pickerDialog) {
        "theme" -> OptionPickerDialog(
            title = stringResource(R.string.setting_theme),
            options = listOf(
                UnifiedTheme.OFF_WHITE to stringResource(R.string.theme_off_white),
                UnifiedTheme.PURE_WHITE to stringResource(R.string.theme_pure_white),
                UnifiedTheme.SOFT_NEUMORPHIC to stringResource(R.string.theme_soft_neumorphic),
                UnifiedTheme.RAIN_GLASS to stringResource(R.string.theme_rain_glass),
                UnifiedTheme.DAY_NIGHT to stringResource(R.string.theme_day_night),
                UnifiedTheme.DARK to stringResource(R.string.theme_dark)
            ),
            selected = settings.resolveUnifiedTheme(androidx.compose.foundation.isSystemInDarkTheme()),
            onSelect = { t -> scope.launch { container.preferences.setUnifiedTheme(t) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "icon_style" -> OptionPickerDialog(
            title = "Quick Access Icons",
            options = listOf(
                false to "3D Sculpted (animated clay style)",
                true to "Simple Minimal (clean flat icons)"
            ),
            selected = settings.useSimpleQuickIcons,
            onSelect = { simple -> scope.launch { container.preferences.setUseSimpleQuickIcons(simple) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "font_size" -> OptionPickerDialog(
            title = stringResource(R.string.setting_font_size),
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
            title = stringResource(R.string.setting_reading_mode),
            options = listOf(
                ReadingMode.MUSHAF to stringResource(R.string.reading_mode_mushaf),
                ReadingMode.TEXT to stringResource(R.string.reading_mode_text)
            ),
            selected = settings.readingMode,
            onSelect = { m -> scope.launch { container.preferences.setReadingMode(m) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "arabic_script" -> ArabicScriptPickerDialog(
            selected = settings.arabicScript,
            onSelect = { s ->
                scope.launch { container.preferences.setArabicScript(s) }
                pickerDialog = null
            },
            onDismiss = { pickerDialog = null }
        )
        "asr" -> OptionPickerDialog(
            title = stringResource(R.string.setting_asr_method),
            options = listOf("STANDARD" to "Standard (Shafi'i, Maliki, Hanbali)", "HANAFI" to "Hanafi"),
            selected = settings.asrMethod,
            onSelect = { a -> scope.launch { container.preferences.setAsrMethod(a) }; pickerDialog = null },
            onDismiss = { pickerDialog = null }
        )
        "time_format" -> OptionPickerDialog(
            title = stringResource(R.string.setting_time_format),
            options = listOf(
                TimeFormatSetting.SYSTEM to stringResource(R.string.theme_system),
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
        val popupColors = colors.asPopup()
        val summary = backupSummary
        QuranOpaqueDialog(
            onDismissRequest = { showBackupDialog = false },
            extendedColors = popupColors,
            title = { Text("Backup & Restore", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save or restore bookmarks, notes, reading progress, streaks, Qada, Tasbih, favorite 4K wallpapers, and preferences as a local JSON file.",
                        style = QuranTypographyTokens.Body,
                        color = popupColors.textSecondary
                    )
                    if (summary != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = popupColors.primarySoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Ready to export:",
                                    style = QuranTypographyTokens.Caption,
                                    color = popupColors.primary
                                )
                                Text(
                                    text = "${summary.bookmarkCount} bookmarks • ${summary.noteCount} notes • ${summary.favoriteWallpapersCount} saved wallpapers",
                                    style = QuranTypographyTokens.Caption,
                                    color = popupColors.textPrimary
                                )
                                Text(
                                    text = "Streak: ${settings.readingStreakDays}d • Qada total: ${summary.qadaTotalCount} • Tasbih: ${settings.tasbihCount}",
                                    style = QuranTypographyTokens.Caption,
                                    color = popupColors.textSecondary
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                showBackupDialog = false
                                runCatching { exportLauncher.launch("quran_app_backup.json") }
                            },
                            modifier = Modifier.testTag("backup_export_button")
                        ) {
                            Text("Export JSON", color = popupColors.primary)
                        }
                        TextButton(
                            onClick = {
                                showBackupDialog = false
                                runCatching { importLauncher.launch(arrayOf("application/json", "*/*")) }
                            },
                            modifier = Modifier.testTag("backup_import_button")
                        ) {
                            Text("Restore JSON", color = popupColors.primary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text(stringResource(R.string.action_close), color = popupColors.textSecondary)
                }
            }
        )
    }

    if (showClearCacheConfirm) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            extendedColors = popupColors,
            title = { Text("Offline Storage", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bundled Qur'an & 604 Pages: ${formatBytesReadable(pagesBytes)}",
                        style = QuranTypographyTokens.Body,
                        color = popupColors.textPrimary
                    )
                    Text(
                        text = "Downloaded Audio: ${formatBytesReadable(audioBytes)}",
                        style = QuranTypographyTokens.Body,
                        color = popupColors.textSecondary
                    )
                    Text(
                        text = "Offline Translations & Tafsirs: ${formatBytesReadable(packsBytes)}",
                        style = QuranTypographyTokens.Body,
                        color = popupColors.textSecondary
                    )
                    if (audioBytes > 0L) {
                        TextButton(onClick = {
                            scope.launch {
                                container.audioController.stop()
                                container.downloadRepository.clearAllAudioCache()
                                showClearCacheConfirm = false
                                snackbarHostState.showSnackbar("Audio cache cleared.")
                            }
                        }) {
                            Text("Clear audio cache (${formatBytesReadable(audioBytes)})", color = popupColors.primary)
                        }
                    }
                    if (packsBytes > 0L) {
                        TextButton(onClick = {
                            scope.launch {
                                container.downloadRepository.clearAllDownloadedPacks()
                                val currentPack = container.catalogRepository.getPack(settings.selectedTranslationId)
                                if (currentPack != null && !currentPack.bundled && settings.selectedTranslationId != "none") {
                                    container.preferences.setSelectedTranslationId("en.sahih")
                                }
                                showClearCacheConfirm = false
                                snackbarHostState.showSnackbar("Downloaded packs cleared.")
                            }
                        }) {
                            Text("Clear downloaded packs (${formatBytesReadable(packsBytes)})", color = popupColors.primary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) {
                    Text(stringResource(R.string.action_close), color = popupColors.textSecondary)
                }
            }
        )
    }

    if (showPrayerAlertPicker) {
        val popupColors = colors.asPopup()
        val prayerKeys = listOf("FAJR" to "Fajr", "DHUHR" to "Dhuhr", "ASR" to "Asr", "MAGHRIB" to "Maghrib", "ISHA" to "Isha")
        QuranOpaqueDialog(
            onDismissRequest = { showPrayerAlertPicker = false },
            extendedColors = popupColors,
            title = { Text("Prayer alerts", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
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
                                colors = CheckboxDefaults.colors(checkedColor = popupColors.primary)
                            )
                            Text(label, style = QuranTypographyTokens.Body, color = popupColors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrayerAlertPicker = false }) {
                    Text(stringResource(R.string.action_close), color = popupColors.primary)
                }
            }
        )
    }

    if (showResetHubConfirm) {
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { showResetHubConfirm = false },
            extendedColors = popupColors,
            title = { Text("Reset Hub Counters?", style = QuranTypographyTokens.SectionTitle, color = popupColors.textPrimary) },
            text = {
                Text(
                    "This resets your Digital Tasbih count and all Qada prayer and fast counters back to 0.",
                    style = QuranTypographyTokens.Body,
                    color = popupColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.preferences.resetAllHubCounters()
                        showResetHubConfirm = false
                        snackbarHostState.showSnackbar("Tasbih and Qada counters reset.")
                    }
                }) { Text("Reset", color = popupColors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showResetHubConfirm = false }) {
                    Text("Cancel", color = popupColors.textSecondary)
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
            .background(appBackdropBrush())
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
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
                QuranCard(
                    onClick = { scope.launch { container.preferences.setSelectedTranslationId("none") } },
                    containerColor = if (noneSelected) colors.primarySoft else colors.surface,
                    borderColor = if (noneSelected) colors.primary else colors.divider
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
                            Text("Show Arabic Qur'an text only in Text mode", style = QuranTypographyTokens.Caption, color = colors.textSecondary)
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
                    canSelectWithoutDownload = true,
                    onSelect = {
                        scope.launch { container.preferences.setSelectedTranslationId(pack.id) }
                    },
                    onDownload = {
                        if (isInstalled || isDownloading) return@PackItemCard
                        container.downloadRepository.startTranslationPackDownload(
                            pack = pack,
                            onFailureMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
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
                        container.downloadRepository.startTranslationPackDownload(
                            pack = pack,
                            onFailureMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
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
    QuranCard(
        onClick = {
            if (isInstalled || canSelectWithoutDownload) {
                onSelect()
            }
        },
        containerColor = if (isSelected) colors.primarySoft else colors.surface,
        borderColor = if (isSelected) colors.primary else colors.divider,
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
                        color = colors.primarySoft,
                        tonalElevation = 0.dp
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
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.setting_calc_method),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("calculation_method_screen")
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(CalculationMethod.entries, key = { it.id }) { method ->
                    val selected = settings.calculationMethod == method.id
                    QuranCard(
                        onClick = {
                            scope.launch {
                                container.preferences.setCalculationMethod(method.id)
                                withContext(Dispatchers.Main) { onBack() }
                            }
                        },
                        containerColor = if (selected) colors.primarySoft else colors.surface,
                        borderColor = if (selected) colors.primary else colors.divider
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = QuranTypographyTokens.Label,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 188.dp)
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
    val colors = LocalQuranColors.current.asPopup()
    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        extendedColors = colors,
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

@Composable
fun ArabicScriptPickerDialog(
    selected: ArabicScript,
    onSelect: (ArabicScript) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalQuranColors.current.asPopup()
    val entries = listOf(
        Triple(
            ArabicScript.INDOPAK,
            stringResource(R.string.script_indopak_title),
            stringResource(R.string.script_indopak_desc)
        ),
        Triple(
            ArabicScript.IMLAEI,
            stringResource(R.string.script_imlaei_title),
            stringResource(R.string.script_imlaei_desc)
        ),
        Triple(
            ArabicScript.UTHMANI,
            stringResource(R.string.script_uthmani_title),
            stringResource(R.string.script_uthmani_desc)
        )
    )
    QuranOpaqueDialog(
        onDismissRequest = onDismiss,
        extendedColors = colors,
        title = {
            Text(
                text = stringResource(R.string.setting_arabic_script),
                style = QuranTypographyTokens.SectionTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { (script, title, desc) ->
                    val isSelected = script == selected
                    Surface(
                        onClick = { onSelect(script) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) colors.primarySoft else colors.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.primary else colors.divider
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_option_${script.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelect(script) },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = QuranTypographyTokens.Label,
                                        color = if (isSelected) colors.primary else colors.textPrimary
                                    )
                                    Text(
                                        text = if (script == ArabicScript.INDOPAK) {
                                            "$desc • First-time internet connection required to download pages."
                                        } else {
                                            desc
                                        },
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ArabicDiacriticsHelper.bismillahForScript(script),
                                style = QuranTypographyTokens.quranText(19, script),
                                color = colors.textPrimary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
