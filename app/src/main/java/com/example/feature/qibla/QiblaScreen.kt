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
import androidx.compose.runtime.SideEffect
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
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranGlassCard
import com.example.ui.components.appleBackdropBrush
import com.example.ui.components.appleGlassBorderBrush
import com.example.ui.components.appleGlassFillBrush
import com.example.ui.components.appleOuterShadow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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

    // Keep True North magnetic declination synced to the active city/device coordinates
    LaunchedEffect(settings.selectedLat, settings.selectedLon) {
        container.compassSensor.updateLocation(settings.selectedLat, settings.selectedLon)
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
            verseTranslation = container.quranRepository.getTranslationText(settings.selectedTranslationId, ayah.globalIndex)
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
                    container.preferences.setCity(
                        cityId = -1,
                        cityName = "Current Location",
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
            .background(appleBackdropBrush())
            .verticalScroll(rememberScrollState())
            .testTag("qibla_screen")
    ) {
        // Header + Compass area with sunlit mosque sky backdrop fading seamlessly
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.img_mosque_sky_header),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (colors.isDark) 0.22f else 0.55f,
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                var unwrappedDialDeg by remember { mutableFloatStateOf(targetDialTarget) }
                SideEffect {
                    unwrappedDialDeg = CompassMath.unwrapRotation(unwrappedDialDeg, targetDialTarget)
                }
                val animatedDialRotation by animateFloatAsState(
                    targetValue = unwrappedDialDeg,
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = 480f
                    ),
                    label = "qibla_dial_rotation"
                )
                val animatedSweep by animateFloatAsState(
                    targetValue = signedTurnDiff,
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = 480f
                    ),
                    label = "qibla_guidance_sweep"
                )

                if (compassReading.hasSensor) {
                    QiblaCompassDial(
                        dialRotationDeg = animatedDialRotation,
                        qiblaBearingDeg = qibla.exactBearing.toFloat(),
                        guidanceSweepDeg = animatedSweep,
                        isAligned = isAligned,
                        isDark = colors.isDark,
                        primaryColor = colors.primary,
                        surfaceColor = colors.surface,
                        ringNeutral = colors.divider,
                        textColor = colors.textPrimary,
                        modifier = Modifier
                            .size(296.dp)
                            .testTag("qibla_compass")
                    )
                } else {
                    QuranGlassCard(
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
                    targetValue = if (isAligned) colors.primary.copy(alpha = 0.92f) else colors.primarySoft.copy(alpha = 0.84f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "qibla_pill_bg"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (isAligned) Color.White else colors.primary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "qibla_pill_fg"
                )
                Box(
                    modifier = Modifier.appleOuterShadow(cornerRadius = 22.dp, isDark = colors.isDark)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (isAligned) GoldAccent else colors.primary.copy(alpha = 0.30f)
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier.testTag("qibla_bearing_pill")
                    ) {
                        val turnRounded = angularDiff.roundToInt()
                        val pillText = when {
                            qibla.isAtKaaba -> stringResource(R.string.qibla_at_kaaba)
                            isAligned -> "${stringResource(R.string.qibla_aligned)} • ${formatNumber(qibla.bearingDegrees, isArabic)}° ${qibla.compassDirection}"
                            compassReading.hasSensor && signedTurnDiff > 3f -> "Turn ${formatNumber(turnRounded, isArabic)}° Right ▸  •  Qibla ${formatNumber(qibla.bearingDegrees, isArabic)}°"
                            compassReading.hasSensor && signedTurnDiff < -3f -> "◂ Turn ${formatNumber(turnRounded, isArabic)}° Left  •  Qibla ${formatNumber(qibla.bearingDegrees, isArabic)}°"
                            else -> "Qibla: ${formatNumber(qibla.bearingDegrees, isArabic)}° ${qibla.compassDirection}"
                        }
                        Text(
                            text = pillText,
                            style = QuranTypographyTokens.Label.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = pillFg,
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(pillBg, pillBg.copy(alpha = (pillBg.alpha - 0.10f).coerceAtLeast(0.55f)))
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!qibla.isAtKaaba) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val distRounded = qibla.distanceKm.roundToInt()
                    Text(
                        text = "Qibla ${formatNumber(qibla.bearingDegrees, isArabic)}° ${qibla.compassDirection} • ${formatNumber(distRounded, isArabic)} km to Makkah",
                        style = QuranTypographyTokens.Caption.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }

                if (compassReading.hasSensor && compassReading.needsCalibration) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surface.copy(alpha = 0.78f),
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f)),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_calibrate),
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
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

                        Box(
                            modifier = Modifier.appleOuterShadow(cornerRadius = 18.dp, isDark = colors.isDark)
                        ) {
                            Surface(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = BorderStroke(0.85.dp, appleGlassBorderBrush()),
                                shadowElevation = 0.dp,
                                modifier = Modifier.testTag("qibla_city_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            appleGlassFillBrush(
                                                topAlphaLight = 0.78f,
                                                bottomAlphaLight = 0.62f,
                                                topAlphaDark = 0.68f,
                                                bottomAlphaDark = 0.52f
                                            )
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
                            iconTint = colors.textSecondary,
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
                                Text(
                                    text = ArabicDiacriticsHelper.formatSilkDisplay(ayah.textUthmani),
                                    style = QuranTypographyTokens.quranText(22),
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
    guidanceSweepDeg: Float,
    isAligned: Boolean,
    isDark: Boolean,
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
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.84f))
        )
    }
    val southLayout = remember(textColor) {
        textMeasurer.measure(
            text = "S",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.84f))
        )
    }
    val westLayout = remember(textColor) {
        textMeasurer.measure(
            text = "W",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor.copy(alpha = 0.84f))
        )
    }
    val degreeMarkLayouts = remember(textColor) {
        listOf(30, 60, 120, 150, 210, 240, 300, 330).associateWith { deg ->
            textMeasurer.measure(
                text = deg.toString(),
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.44f),
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val radius = size.minDimension * 0.435f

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

            // Soft exterior drop glow around circular bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (isDark) 0.34f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy + 3.dp.toPx()),
                    radius = radius + 12.dp.toPx()
                ),
                radius = radius + 12.dp.toPx(),
                center = Offset(cx, cy + 3.dp.toPx())
            )

            // Frosted sapphire-glass dial plate with top specular sheen
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF232C26).copy(alpha = 0.88f),
                            Color(0xFF151C18).copy(alpha = 0.78f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            surfaceColor.copy(alpha = 0.72f)
                        )
                    },
                    start = Offset(cx - radius * 0.6f, cy - radius),
                    end = Offset(cx + radius * 0.6f, cy + radius)
                ),
                radius = radius,
                center = center
            )

            // Precision frosted glass outer rim
            drawCircle(
                color = bezelStrokeColor,
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 2.8.dp.toPx() else 1.8.dp.toPx())
            )
            // Hairline metallic inner bezel track
            drawCircle(
                color = ringNeutral.copy(alpha = 0.52f),
                radius = radius - 16.dp.toPx(),
                center = center,
                style = Stroke(width = 0.75.dp.toPx())
            )

            // Real-time sweeping guidance arc from 12 o'clock lubber mark to Qibla needle
            if (!isAligned && kotlin.math.abs(guidanceSweepDeg) > 1.5f) {
                val arcRadius = radius - 8.dp.toPx()
                drawArc(
                    color = primaryColor.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = guidanceSweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - arcRadius, cy - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            } else if (isAligned) {
                val arcRadius = radius - 8.dp.toPx()
                drawCircle(
                    color = GoldAccent.copy(alpha = 0.34f),
                    radius = arcRadius,
                    center = center,
                    style = Stroke(width = 5.dp.toPx())
                )
            }

            // Fixed top 12-o'clock lubber mark (device heading hairline + pointer)
            drawLine(
                color = if (isAligned) GoldAccent else primaryColor,
                start = Offset(cx, cy - radius - 18.dp.toPx()),
                end = Offset(cx, cy - radius + 4.dp.toPx()),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            val lubberPath = Path().apply {
                moveTo(cx, cy - radius - 20.dp.toPx())
                lineTo(cx - 5.5.dp.toPx(), cy - radius - 8.dp.toPx())
                lineTo(cx + 5.5.dp.toPx(), cy - radius - 8.dp.toPx())
                close()
            }
            drawPath(lubberPath, if (isAligned) GoldAccent else primaryColor)

            // Rotating watchmaker compass rose (ticks + 30 deg labels + cardinal points + Qibla needle)
            rotate(degrees = dialRotationDeg, pivot = center) {
                for (i in 0 until 72) {
                    val deg = i * 5
                    val angleRad = Math.toRadians(deg.toDouble())
                    val isCardinal = i % 18 == 0
                    val isMajor30 = i % 6 == 0
                    val isMid15 = i % 3 == 0
                    val innerR = radius - when {
                        isCardinal -> 14.dp.toPx()
                        isMajor30 -> 11.dp.toPx()
                        isMid15 -> 7.5.dp.toPx()
                        else -> 5.dp.toPx()
                    }
                    val outerR = radius - 2.dp.toPx()
                    val sinA = kotlin.math.sin(angleRad).toFloat()
                    val cosA = kotlin.math.cos(angleRad).toFloat()
                    drawLine(
                        color = when {
                            i == 0 -> Color(0xFFE04843)
                            isCardinal -> textColor.copy(alpha = 0.88f)
                            isMajor30 -> textColor.copy(alpha = 0.56f)
                            isMid15 -> textColor.copy(alpha = 0.34f)
                            else -> ringNeutral.copy(alpha = 0.80f)
                        },
                        start = Offset(cx + innerR * sinA, cy - innerR * cosA),
                        end = Offset(cx + outerR * sinA, cy - outerR * cosA),
                        strokeWidth = when {
                            isCardinal -> 2.3.dp.toPx()
                            isMajor30 -> 1.5.dp.toPx()
                            isMid15 -> 1.05.dp.toPx()
                            else -> 0.8.dp.toPx()
                        },
                        cap = StrokeCap.Round
                    )
                }

                // Crisp upright 30-degree markings
                val degLabelRadius = radius - 25.dp.toPx()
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

                // Cardinal points kept upright for effortless reading at any rotation
                val cardinalRadius = radius - 28.dp.toPx()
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

                // Sleek precision Qibla pointer needle & Kaaba beacon diamond
                rotate(degrees = qiblaBearingDeg, pivot = center) {
                    val pointerColor = if (isAligned) GoldAccent else primaryColor
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(pointerColor, pointerColor.copy(alpha = 0.14f)),
                            startY = cy - radius + 16.dp.toPx(),
                            endY = cy - 72.dp.toPx()
                        ),
                        start = Offset(cx, cy - radius + 18.dp.toPx()),
                        end = Offset(cx, cy - 72.dp.toPx()),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val needleTip = Path().apply {
                        moveTo(cx, cy - radius + 6.dp.toPx())
                        lineTo(cx - 7.5.dp.toPx(), cy - radius + 24.dp.toPx())
                        lineTo(cx, cy - radius + 20.dp.toPx())
                        lineTo(cx + 7.5.dp.toPx(), cy - radius + 24.dp.toPx())
                        close()
                    }
                    drawPath(needleTip, pointerColor)
                }
            }
        }

        // Inner frosted double-beveled glass dial with realistic Holy Kaaba centerpiece
        Box(
            modifier = Modifier
                .size(142.dp)
                .appleOuterShadow(cornerRadius = 71.dp, isDark = isDark)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isAligned) 2.2.dp else 1.2.dp,
                    color = if (isAligned) GoldAccent else Color.White.copy(alpha = if (isDark) 0.25f else 0.90f)
                ),
                shadowElevation = 0.dp,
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
                        .border(0.85.dp, colors.primary.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                        .background(colors.primarySoft.copy(alpha = 0.78f))
                } else {
                    Modifier
                }
            )
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = name,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = name,
            style = QuranTypographyTokens.Caption,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = clock,
            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1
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
