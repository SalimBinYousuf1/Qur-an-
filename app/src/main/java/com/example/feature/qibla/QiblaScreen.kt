package com.example.feature.qibla

import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.prefs.TimeFormatSetting
import com.example.data.prefs.UserSettings
import com.example.data.quran.AyahEntity
import com.example.data.quran.SurahEntity
import com.example.domain.model.formatNumber
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerName
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.domain.usecase.QiblaCalculator
import com.example.domain.usecase.VerseOfTheDay
import com.example.sensors.CompassMath
import com.example.sensors.CompassReading
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.theme.LocalArabicScript
import com.example.ui.components.QuranCard
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicBevelBorder
import com.example.ui.components.neumorphicExtruded
import com.example.ui.components.neumorphicFaceBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.components.quranOuterShadow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.NeuShadowDarkDark
import com.example.ui.theme.NeuShadowDarkLight
import com.example.ui.theme.NeuShadowLightDark
import com.example.ui.theme.NeuShadowLightLight
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QiblaScreen(
    container: AppContainer,
    onBack: (() -> Unit)? = null,
    onOpenCalculationMethod: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val compassReading by container.compassSensor.observeHeading().collectAsStateWithLifecycle(
        initialValue = CompassReading(0f, needsCalibration = false, hasSensor = container.compassSensor.hasCompassSensor())
    )

    var today by remember { mutableStateOf(LocalDate.now()) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var showCityPicker by remember { mutableStateOf(false) }
    var locationDeniedNote by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }
    var verseAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var verseSurah by remember { mutableStateOf<SurahEntity?>(null) }
    var verseTranslation by remember { mutableStateOf<String?>(null) }

    // Keep True North magnetic declination synced and refresh device GPS when enabled
    LaunchedEffect(settings.selectedLat, settings.selectedLon) {
        container.compassSensor.updateLocation(settings.selectedLat, settings.selectedLon)
    }

    LaunchedEffect(settings.usingDeviceLocation) {
        if (settings.usingDeviceLocation &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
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
            }
        }
    }

    // Recompute date when returning to foreground (Section 12.7)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now()
                nowTime = LocalTime.now()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(settings.selectedTranslationId, today) {
        val gIdx = VerseOfTheDay.globalIndexForDate(today)
        val ayah = container.quranRepository.getAyah(gIdx)
        verseAyah = ayah
        if (ayah != null) {
            verseSurah = container.quranRepository.getSurah(ayah.surahId)
            verseTranslation = if (settings.selectedTranslationId == "none") {
                null
            } else {
                container.quranRepository.getTranslationText(settings.selectedTranslationId, ayah.globalIndex)
                    ?.takeIf { it.isNotBlank() }
                    ?: container.quranRepository.getTranslationText("en.sahih", ayah.globalIndex)
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            locationDeniedNote = false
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
                }
            }
        } else {
            locationDeniedNote = true
        }
    }

    val qibla = remember(settings.selectedLat, settings.selectedLon) {
        QiblaCalculator.calculate(settings.selectedLat, settings.selectedLon)
    }

    val prayerTimes = remember(
        today,
        settings.selectedLat,
        settings.selectedLon,
        settings.selectedTimezone,
        settings.calculationMethod,
        settings.asrMethod
    ) {
        PrayerTimesCalculator.calculate(
            date = today,
            latitude = settings.selectedLat,
            longitude = settings.selectedLon,
            timezoneId = settings.selectedTimezone,
            method = CalculationMethod.fromId(settings.calculationMethod),
            asrMethod = AsrMethod.fromId(settings.asrMethod)
        )
    }

    val nextPrayer = remember(prayerTimes, nowTime) {
        PrayerTimesCalculator.currentOrNextPrayer(prayerTimes, nowTime)
    }

    val signedTurnDiff = CompassMath.shortestAngleDiff(compassReading.azimuthDegrees, qibla.exactBearing.toFloat())
    val angularDiff = kotlin.math.abs(signedTurnDiff)
    val isAligned = compassReading.hasSensor && !qibla.isAtKaaba && angularDiff <= 3.0f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val isArabic = settings.language == "ar"
    val use24Hour = when (settings.timeFormat) {
        TimeFormatSetting.SYSTEM -> AndroidDateFormat.is24HourFormat(context)
        TimeFormatSetting.H12 -> false
        TimeFormatSetting.H24 -> true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .verticalScroll(rememberScrollState())
            .testTag("qibla_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Compass area with sunlit mosque sky backdrop fading seamlessly (skipped in Rain Glass)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!colors.isRainGlass) {
                Image(
                    painter = painterResource(R.drawable.img_mosque_sky_header),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (colors.isDark) 0.14f else 0.24f,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Black,
                                    0.65f to Color.Black.copy(alpha = 0.65f),
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .statusBarsPadding()
                    .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(QuranDimens.TopBarHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        CircleIconButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack
                        )
                    } else {
                        Spacer(modifier = Modifier.size(QuranDimens.IconCircleSize))
                    }
                    Text(
                        text = stringResource(R.string.qibla_title),
                        style = QuranTypographyTokens.ScreenTitle,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    CircleIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.section_prayer),
                        onClick = onOpenCalculationMethod,
                        modifier = Modifier.testTag("qibla_settings_button")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val targetDialTarget = CompassMath.normalizeDegrees(-compassReading.azimuthDegrees)
                val unwrappedHolder = remember { FloatArray(1) { targetDialTarget } }
                val unwrappedDialDeg = remember(targetDialTarget) {
                    val next = CompassMath.unwrapRotation(unwrappedHolder[0], targetDialTarget)
                    unwrappedHolder[0] = next
                    next
                }
                val animatedDialRotation by animateFloatAsState(
                    targetValue = unwrappedDialDeg,
                    animationSpec = spring(
                        dampingRatio = 0.92f,
                        stiffness = 620f
                    ),
                    label = "qibla_dial_rotation"
                )

                if (compassReading.hasSensor) {
                    QiblaCompassDial(
                        dialRotationDeg = animatedDialRotation,
                        qiblaBearingDeg = qibla.exactBearing.toFloat(),
                        isAligned = isAligned,
                        isDark = colors.isDark,
                        isAtmospheric = colors.isAtmospheric,
                        isClassic = colors.isClassic,
                        primaryColor = colors.primary,
                        surfaceColor = colors.surface,
                        ringNeutral = colors.divider,
                        textColor = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .widthIn(min = 210.dp, max = 304.dp)
                            .aspectRatio(1f)
                            .testTag("qibla_compass")
                    )
                } else {
                    QuranCard(
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_no_sensor),
                            style = QuranTypographyTokens.Body,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (compassReading.hasSensor && !qibla.isAtKaaba) {
                    val liveHeadingInt = compassReading.azimuthDegrees.roundToInt() % 360
                    val liveDir = CompassMath.cardinal16(compassReading.azimuthDegrees)
                    Text(
                        text = "${formatNumber(liveHeadingInt, isArabic)}° $liveDir",
                        style = QuranTypographyTokens.Greeting.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isAligned) colors.primary else colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                val pillBg by animateColorAsState(
                    targetValue = if (isAligned) colors.primary else colors.primarySoft,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "qibla_pill_bg"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (isAligned) Color.White else colors.primary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "qibla_pill_fg"
                )
                Box(
                    modifier = Modifier.then(
                        if (!colors.isAtmospheric && !colors.isClassic) Modifier.quranOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark)
                        else Modifier
                    )
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAligned) GoldAccent else colors.divider
                        ),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier.testTag("qibla_bearing_pill")
                    ) {
                        val turnRounded = angularDiff.roundToInt()
                        val turnFormatted = formatNumber(turnRounded, isArabic)
                        val qiblaFormatted = formatNumber(qibla.bearingDegrees, isArabic)
                        val pillText = when {
                            qibla.isAtKaaba -> stringResource(R.string.qibla_at_kaaba)
                            isAligned -> "${stringResource(R.string.qibla_aligned)} • $qiblaFormatted° ${qibla.compassDirection}"
                            compassReading.hasSensor && signedTurnDiff > 3f -> stringResource(R.string.qibla_turn_right, turnFormatted, qiblaFormatted)
                            compassReading.hasSensor && signedTurnDiff < -3f -> stringResource(R.string.qibla_turn_left, turnFormatted, qiblaFormatted)
                            else -> stringResource(R.string.qibla_bearing_only, qiblaFormatted, qibla.compassDirection)
                        }
                        Text(
                            text = pillText,
                            style = QuranTypographyTokens.Label.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = pillFg,
                            modifier = Modifier
                                .then(if (!colors.isAtmospheric) Modifier.background(pillBg) else Modifier)
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!qibla.isAtKaaba) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val distRounded = qibla.distanceKm.roundToInt()
                    Text(
                        text = "Qibla ${formatNumber(qibla.bearingDegrees, isArabic)}° ${qibla.compassDirection} • ${formatNumber(distRounded, isArabic)} km to Makkah • True North",
                        style = QuranTypographyTokens.Caption.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                if (compassReading.hasSensor && (compassReading.needsCalibration || compassReading.hasMagneticInterference)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val statusText = if (compassReading.hasMagneticInterference) {
                        "Magnetic interference detected (${compassReading.magneticStrengthUt.roundToInt()} µT) — move away from metal or magnets"
                    } else {
                        stringResource(R.string.qibla_calibrate)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, GoldAccent),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = statusText,
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(colors.surface)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val isNeu = !colors.isAtmospheric && !colors.isClassic
                val pillBorder = when {
                    colors.isRainGlass -> BorderStroke(1.dp, Color(0x528BB8F0))
                    colors.isDayNight -> BorderStroke(1.dp, colors.divider)
                    colors.isClassic -> BorderStroke(1.dp, colors.divider)
                    else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.then(
                            if (isNeu && !settings.usingDeviceLocation) {
                                Modifier.neumorphicExtruded(
                                    cornerRadius = 18.dp,
                                    isDark = colors.isDark,
                                    offset = 3.dp,
                                    blurRadius = 5.5.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                    ) {
                        Surface(
                            onClick = {
                                runCatching {
                                    locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = colors.surface,
                            border = if (settings.usingDeviceLocation) {
                                BorderStroke(1.dp, colors.primary)
                            } else {
                                pillBorder
                            },
                            shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(
                                        when {
                                            isNeu && settings.usingDeviceLocation -> Modifier.background(neumorphicRecessedColor(colors))
                                            isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                            !colors.isAtmospheric -> Modifier.background(colors.surface)
                                            else -> Modifier
                                        }
                                    )
                                    .then(
                                        if (settings.usingDeviceLocation && isNeu) {
                                            Modifier.neumorphicInset(
                                                cornerRadius = 18.dp,
                                                isDark = colors.isDark,
                                                offset = 3.dp,
                                                blurRadius = 5.dp
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (settings.usingDeviceLocation) {
                                        stringResource(R.string.qibla_live_gps)
                                    } else {
                                        stringResource(R.string.qibla_use_gps)
                                    },
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                    color = if (settings.usingDeviceLocation) colors.primary else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.then(
                            if (isNeu) {
                                Modifier.neumorphicExtruded(
                                    cornerRadius = 18.dp,
                                    isDark = colors.isDark,
                                    offset = 3.dp,
                                    blurRadius = 5.5.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                    ) {
                        Surface(
                            onClick = { showCityPicker = true },
                            shape = RoundedCornerShape(50),
                            color = colors.surface,
                            border = pillBorder,
                            shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(
                                        when {
                                            isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                            !colors.isAtmospheric -> Modifier.background(colors.surface)
                                            else -> Modifier
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = settings.selectedCityName,
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (locationDeniedNote) {
                Text(
                    text = stringResource(R.string.qibla_using_city, settings.selectedCityName),
                    style = QuranTypographyTokens.Caption,
                    color = colors.textSecondary
                )
            }

            // Prayer Times Card
            CardSection {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.today),
                                    style = QuranTypographyTokens.SectionTitle,
                                    color = colors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val gregText = remember(today, isArabic) {
                                val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", if (isArabic) Locale("ar") else Locale.ENGLISH)
                                today.format(fmt)
                            }
                            val hijriText = remember(today, isArabic) {
                                HijriDateFormatter.format(today, isArabic)
                            }
                            Text(
                                text = "$gregText • $hijriText",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }

                        val isNeu = !colors.isAtmospheric && !colors.isClassic
                        val pillBorder = when {
                            colors.isRainGlass -> BorderStroke(1.dp, Color(0x528BB8F0))
                            colors.isDayNight -> BorderStroke(1.dp, colors.divider)
                            colors.isClassic -> BorderStroke(1.dp, colors.divider)
                            else -> neumorphicBevelBorder(isDark = colors.isDark, width = 1.dp)
                        }
                        Box(
                            modifier = Modifier.then(
                                if (isNeu) {
                                    Modifier.neumorphicExtruded(
                                        cornerRadius = 18.dp,
                                        isDark = colors.isDark,
                                        offset = 3.dp,
                                        blurRadius = 5.5.dp
                                    )
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            Surface(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(50),
                                color = colors.surface,
                                border = pillBorder,
                                shadowElevation = if (colors.isClassic) 1.dp else 0.dp,
                                tonalElevation = 0.dp,
                                modifier = Modifier.testTag("qibla_city_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .then(
                                            when {
                                                isNeu -> Modifier.background(neumorphicFaceBrush(colors))
                                                !colors.isAtmospheric -> Modifier.background(colors.surface)
                                                else -> Modifier
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = settings.selectedCityName,
                                        style = QuranTypographyTokens.Label,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PrayerColumn(
                            icon = Icons.Outlined.WbTwilight,
                            name = stringResource(R.string.prayer_fajr),
                            time = prayerTimes.fajr,
                            use24Hour = use24Hour,
                            isActive = nextPrayer == PrayerName.FAJR,
                            iconTint = colors.primary,
                            modifier = Modifier.weight(1f)
                        )
                        PrayerColumn(
                            icon = Icons.Outlined.WbSunny,
                            name = stringResource(R.string.prayer_dhuhr),
                            time = prayerTimes.dhuhr,
                            use24Hour = use24Hour,
                            isActive = nextPrayer == PrayerName.DHUHR,
                            iconTint = GoldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        PrayerColumn(
                            icon = Icons.Outlined.WbSunny,
                            name = stringResource(R.string.prayer_asr),
                            time = prayerTimes.asr,
                            use24Hour = use24Hour,
                            isActive = nextPrayer == PrayerName.ASR,
                            iconTint = Color(0xFFD98E2B),
                            modifier = Modifier.weight(1f)
                        )
                        PrayerColumn(
                            icon = Icons.Outlined.WbTwilight,
                            name = stringResource(R.string.prayer_maghrib),
                            time = prayerTimes.maghrib,
                            use24Hour = use24Hour,
                            isActive = nextPrayer == PrayerName.MAGHRIB,
                            iconTint = Color(0xFFD06A32),
                            modifier = Modifier.weight(1f)
                        )
                        PrayerColumn(
                            icon = Icons.Outlined.Brightness3,
                            name = stringResource(R.string.prayer_isha),
                            time = prayerTimes.isha,
                            use24Hour = use24Hour,
                            isActive = nextPrayer == PrayerName.ISHA,
                            isIsha = true,
                            iconTint = if (colors.isDark) Color(0xFFA8C5FF) else Color(0xFF475B94),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(modifier = Modifier.height(8.dp))
                    val sunriseFormatted = formatPrayerClock(prayerTimes.sunrise, use24Hour).let { (t, amPm) ->
                        if (amPm.isNotEmpty()) "$t $amPm" else t
                    }
                    Text(
                        text = stringResource(R.string.sunrise, sunriseFormatted),
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary
                    )
                }
            }

            // Verse of the Day Card (Section 8.8.6)
            verseAyah?.let { ayah ->
                CardSection(
                    modifier = Modifier
                        .clickable { onOpenReader(ayah.surahId, ayah.number, ayah.page) }
                        .testTag("verse_of_the_day_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_mosque_emblem),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (settings.selectedTranslationId != "none" && !verseTranslation.isNullOrBlank()) {
                                Text(
                                    text = "“${verseTranslation}”",
                                    style = QuranTypographyTokens.QuoteText,
                                    color = colors.textPrimary
                                )
                            } else {
                                val activeScript = LocalArabicScript.current
                                Text(
                                    text = ArabicDiacriticsHelper.formatForScript(ayah.textUthmani, activeScript),
                                    style = QuranTypographyTokens.quranText(22, activeScript),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "— Quran ${ayah.surahId}:${ayah.number}",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .height(LocalBottomChromePadding.current + 12.dp)
                    .navigationBarsPadding()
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
                }
            },
            onSelectCity = { city ->
                locationDeniedNote = false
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
private fun QiblaCompassDial(
    dialRotationDeg: Float,
    qiblaBearingDeg: Float,
    isAligned: Boolean,
    isDark: Boolean,
    isAtmospheric: Boolean = false,
    isClassic: Boolean = false,
    primaryColor: Color,
    surfaceColor: Color,
    ringNeutral: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val haloAlpha by animateFloatAsState(
        targetValue = if (isAligned) 0.34f else 0.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "qibla_halo"
    )
    val bezelStrokeColor by animateColorAsState(
        targetValue = if (isAligned) GoldAccent else primaryColor.copy(alpha = 0.72f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "qibla_bezel_stroke"
    )

    val northLayout = remember(textColor) {
        textMeasurer.measure(
            text = "N",
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE04843))
        )
    }
    val eastLayout = remember(textColor) {
        textMeasurer.measure(
            text = "E",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.86f))
        )
    }
    val southLayout = remember(textColor) {
        textMeasurer.measure(
            text = "S",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.86f))
        )
    }
    val westLayout = remember(textColor) {
        textMeasurer.measure(
            text = "W",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.86f))
        )
    }
    val degreeMarkLayouts = remember(textColor) {
        listOf(30, 60, 120, 150, 210, 240, 300, 330).associateWith { deg ->
            textMeasurer.measure(
                text = deg.toString(),
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.48f),
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val medallionSize = (maxWidth * 0.46f).coerceIn(96.dp, 144.dp)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val radius = size.minDimension * 0.435f
            val liveAzimuth = CompassMath.normalizeDegrees(-dialRotationDeg)
            val liveSweep = CompassMath.shortestAngleDiff(liveAzimuth, qiblaBearingDeg)

            // Alignment ambient halo when pointing toward Qibla
            if (haloAlpha > 0.005f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = haloAlpha),
                            GoldAccent.copy(alpha = haloAlpha * 0.55f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius + 26.dp.toPx()
                    ),
                    radius = radius + 26.dp.toPx(),
                    center = center
                )
            }

            // 3D extruded dial housing shadow (disabled on Atmospheric & Classic)
            if (!isAtmospheric && !isClassic) {
                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    val neuOffset = 5.dp.toPx()
                    val neuBlur = 10.dp.toPx()
                    val darkColor = (if (isDark) NeuShadowDarkDark else NeuShadowDarkLight)
                        .copy(alpha = if (isDark) 0.72f else 0.56f)
                    val lightColor = (if (isDark) NeuShadowLightDark else NeuShadowLightLight)
                        .copy(alpha = if (isDark) 0.44f else 0.64f)

                    val darkPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = darkColor.toArgb()
                        maskFilter = android.graphics.BlurMaskFilter(neuBlur, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                    nativeCanvas.drawCircle(cx + neuOffset, cy + neuOffset, radius, darkPaint)

                    val lightPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = lightColor.toArgb()
                        maskFilter = android.graphics.BlurMaskFilter(neuBlur, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                    nativeCanvas.drawCircle(cx - neuOffset, cy - neuOffset, radius, lightPaint)
                }
            }

            // Dial plate
            drawCircle(
                brush = Brush.linearGradient(
                    colors = when {
                        isAtmospheric && isDark -> listOf(
                            Color(0xD4121C2C),
                            Color(0xD40A101A)
                        )
                        isAtmospheric -> listOf(
                            Color(0xDCFAFDFF),
                            Color(0xCCE8F4FE)
                        )
                        isClassic && isDark -> listOf(
                            Color(0xFF1F2723),
                            Color(0xFF18201C)
                        )
                        isClassic -> listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFFAF7F0)
                        )
                        isDark -> listOf(
                            Color(0xFF252A35),
                            Color(0xFF1E222B)
                        )
                        else -> listOf(
                            Color(0xFFE5EAF0),
                            surfaceColor
                        )
                    },
                    start = Offset(cx - radius * 0.6f, cy - radius),
                    end = Offset(cx + radius * 0.6f, cy + radius)
                ),
                radius = radius,
                center = center
            )

            // Outer bezel stroke
            drawCircle(
                color = bezelStrokeColor,
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 2.8.dp.toPx() else 1.8.dp.toPx())
            )
            // Inner metallic degree track
            drawCircle(
                color = ringNeutral.copy(alpha = 0.55f),
                radius = radius - 16.dp.toPx(),
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )

            // Apple-style center crosshairs
            val crossLen = 10.dp.toPx()
            drawLine(
                color = ringNeutral.copy(alpha = 0.5f),
                start = Offset(cx - crossLen, cy),
                end = Offset(cx + crossLen, cy),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = ringNeutral.copy(alpha = 0.5f),
                start = Offset(cx, cy - crossLen),
                end = Offset(cx, cy + crossLen),
                strokeWidth = 1.dp.toPx()
            )

            // Phase-locked guidance arc from 12 o'clock lubber mark to live Qibla needle
            if (!isAligned && abs(liveSweep) > 1.5f) {
                val arcRadius = radius - 8.dp.toPx()
                drawArc(
                    color = primaryColor.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = liveSweep,
                    useCenter = false,
                    topLeft = Offset(cx - arcRadius, cy - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            } else if (isAligned) {
                val arcRadius = radius - 8.dp.toPx()
                drawCircle(
                    color = GoldAccent.copy(alpha = 0.36f),
                    radius = arcRadius,
                    center = center,
                    style = Stroke(width = 5.dp.toPx())
                )
            }

            // Fixed top 12-o'clock device heading lubber reticle
            drawLine(
                color = if (isAligned) GoldAccent else primaryColor,
                start = Offset(cx, cy - radius - 18.dp.toPx()),
                end = Offset(cx, cy - radius + 5.dp.toPx()),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            val lubberPath = Path().apply {
                moveTo(cx, cy - radius - 20.dp.toPx())
                lineTo(cx - 5.5.dp.toPx(), cy - radius - 8.dp.toPx())
                lineTo(cx + 5.5.dp.toPx(), cy - radius - 8.dp.toPx())
                close()
            }
            drawPath(lubberPath, if (isAligned) GoldAccent else primaryColor)

            // Rotating watchmaker compass rose (180 precision 2-degree ticks + 30° labels + cardinals + Qibla pointer)
            rotate(degrees = dialRotationDeg, pivot = center) {
                for (i in 0 until 180) {
                    val deg = i * 2
                    val angleRad = Math.toRadians(deg.toDouble())
                    val isCardinal = deg % 90 == 0
                    val isMajor30 = deg % 30 == 0
                    val isMid10 = deg % 10 == 0
                    val innerR = radius - when {
                        isCardinal -> 14.5.dp.toPx()
                        isMajor30 -> 11.5.dp.toPx()
                        isMid10 -> 8.dp.toPx()
                        else -> 4.5.dp.toPx()
                    }
                    val outerR = radius - 2.dp.toPx()
                    val sinA = kotlin.math.sin(angleRad).toFloat()
                    val cosA = kotlin.math.cos(angleRad).toFloat()
                    drawLine(
                        color = when {
                            i == 0 -> Color(0xFFE04843)
                            isCardinal -> textColor.copy(alpha = 0.88f)
                            isMajor30 -> textColor.copy(alpha = 0.62f)
                            isMid10 -> textColor.copy(alpha = 0.36f)
                            else -> ringNeutral.copy(alpha = 0.68f)
                        },
                        start = Offset(cx + innerR * sinA, cy - innerR * cosA),
                        end = Offset(cx + outerR * sinA, cy - outerR * cosA),
                        strokeWidth = when {
                            isCardinal -> 2.4.dp.toPx()
                            isMajor30 -> 1.6.dp.toPx()
                            isMid10 -> 1.0.dp.toPx()
                            else -> 0.65.dp.toPx()
                        },
                        cap = StrokeCap.Round
                    )
                }

                // Red North index triangle inside the bezel
                val northTip = Path().apply {
                    moveTo(cx, cy - radius + 15.dp.toPx())
                    lineTo(cx - 4.5.dp.toPx(), cy - radius + 22.dp.toPx())
                    lineTo(cx + 4.5.dp.toPx(), cy - radius + 22.dp.toPx())
                    close()
                }
                drawPath(northTip, Color(0xFFE04843))

                // Upright 30-degree markings
                val degLabelRadius = radius - 26.dp.toPx()
                degreeMarkLayouts.forEach { (deg, layout) ->
                    val rad = Math.toRadians(deg.toDouble())
                    val lx = cx + degLabelRadius * kotlin.math.sin(rad).toFloat()
                    val ly = cy - degLabelRadius * kotlin.math.cos(rad).toFloat()
                    rotate(degrees = -dialRotationDeg, pivot = Offset(lx, ly)) {
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f)
                        )
                    }
                }

                // Cardinal points kept upright
                val cardinalRadius = radius - 30.dp.toPx()
                val cardinals = listOf(
                    0.0 to northLayout,
                    90.0 to eastLayout,
                    180.0 to southLayout,
                    270.0 to westLayout
                )
                cardinals.forEach { (deg, layout) ->
                    val rad = Math.toRadians(deg)
                    val lx = cx + cardinalRadius * kotlin.math.sin(rad).toFloat()
                    val ly = cy - cardinalRadius * kotlin.math.cos(rad).toFloat()
                    rotate(degrees = -dialRotationDeg, pivot = Offset(lx, ly)) {
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(
                                x = lx - layout.size.width / 2f,
                                y = ly - layout.size.height / 2f
                            )
                        )
                    }
                }

                // Precision Qibla pointer needle & Kaaba beacon
                val needleInnerY = cy - medallionSize.toPx() * 0.50f
                rotate(degrees = qiblaBearingDeg, pivot = center) {
                    val pointerColor = if (isAligned) GoldAccent else primaryColor
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(pointerColor, pointerColor.copy(alpha = 0.16f)),
                            startY = cy - radius + 16.dp.toPx(),
                            endY = needleInnerY
                        ),
                        start = Offset(cx, cy - radius + 18.dp.toPx()),
                        end = Offset(cx, needleInnerY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val needleTip = Path().apply {
                        moveTo(cx, cy - radius + 5.dp.toPx())
                        lineTo(cx - 8.dp.toPx(), cy - radius + 24.dp.toPx())
                        lineTo(cx, cy - radius + 19.5.dp.toPx())
                        lineTo(cx + 8.dp.toPx(), cy - radius + 24.dp.toPx())
                        close()
                    }
                    drawPath(needleTip, pointerColor)
                }
            }
        }

        // Center Holy Kaaba medallion scaled proportionally to dial size
        Box(
            modifier = Modifier
                .size(medallionSize)
                .then(
                    if (!isAtmospheric && !isClassic) Modifier.quranOuterShadow(cornerRadius = medallionSize / 2, isDark = isDark)
                    else Modifier
                )
        ) {
            Surface(
                shape = CircleShape,
                color = surfaceColor,
                border = BorderStroke(
                    width = if (isAligned) 2.2.dp else 1.2.dp,
                    color = if (isAligned) GoldAccent else ringNeutral
                ),
                shadowElevation = if (isClassic) 2.dp else 0.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    painter = painterResource(R.drawable.img_kaaba_center),
                    contentDescription = stringResource(R.string.qibla_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun PrayerColumn(
    icon: ImageVector,
    name: String,
    time: LocalTime,
    use24Hour: Boolean,
    isActive: Boolean,
    iconTint: Color,
    isIsha: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val (clock, amPm) = remember(time, use24Hour) { formatPrayerClock(time, use24Hour) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isActive) {
                    Modifier
                        .border(1.dp, colors.primary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .background(
                            when {
                                colors.isAtmospheric || colors.isClassic -> colors.primarySoft
                                else -> neumorphicRecessedColor(colors)
                            }
                        )
                        .then(
                            if (!colors.isAtmospheric && !colors.isClassic) {
                                Modifier.neumorphicInset(
                                    cornerRadius = 16.dp,
                                    isDark = colors.isDark,
                                    offset = 3.dp,
                                    blurRadius = 5.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isIsha) {
            IshaCrescentMoonIcon(
                isActive = isActive,
                isDark = colors.isDark,
                tint = iconTint,
                contentDescription = name,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = name,
            style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = clock,
            style = QuranTypographyTokens.Label.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (amPm.isNotEmpty()) {
            Text(
                text = amPm,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun IshaCrescentMoonIcon(
    isActive: Boolean,
    isDark: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val moonTop = if (isActive || isDark) Color(0xFFFFDF8E) else tint
    val moonBottom = if (isActive || isDark) GoldAccent else tint.copy(alpha = 0.85f)
    val starColor = if (isActive || isDark) Color(0xFFFFE7A8) else GoldAccent
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.44f
            val cy = h * 0.54f
            val outerR = w * 0.36f

            // Soft moonlight glow behind crescent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        moonBottom.copy(alpha = if (isActive) 0.34f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, cy)
            )

            // Full moon disk then clear offset circle to carve crisp crescent
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(moonTop, moonBottom),
                    start = Offset(cx - outerR, cy - outerR),
                    end = Offset(cx + outerR, cy + outerR)
                ),
                radius = outerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.Transparent,
                radius = outerR * 0.80f,
                center = Offset(cx + outerR * 0.46f, cy - outerR * 0.34f),
                blendMode = BlendMode.Clear
            )

            // Four-point jewel star inside the crescent curve
            fun drawFourPointStar(sx: Float, sy: Float, r: Float, alpha: Float) {
                val inner = r * 0.28f
                val starPath = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx + inner, sy - inner)
                    lineTo(sx + r, sy)
                    lineTo(sx + inner, sy + inner)
                    lineTo(sx, sy + r)
                    lineTo(sx - inner, sy + inner)
                    lineTo(sx - r, sy)
                    lineTo(sx - inner, sy - inner)
                    close()
                }
                drawPath(starPath, starColor.copy(alpha = alpha))
            }

            drawFourPointStar(sx = w * 0.78f, sy = h * 0.27f, r = w * 0.14f, alpha = 0.95f)
            drawFourPointStar(sx = w * 0.62f, sy = h * 0.16f, r = w * 0.085f, alpha = 0.72f)
        }
    }
}

private fun formatPrayerClock(time: LocalTime, use24Hour: Boolean): Pair<String, String> {
    if (use24Hour) {
        return "%02d:%02d".format(time.hour, time.minute) to ""
    }
    val h12 = when {
        time.hour == 0 -> 12
        time.hour > 12 -> time.hour - 12
        else -> time.hour
    }
    val amPm = if (time.hour < 12) "AM" else "PM"
    return "$h12:%02d".format(time.minute) to amPm
}
