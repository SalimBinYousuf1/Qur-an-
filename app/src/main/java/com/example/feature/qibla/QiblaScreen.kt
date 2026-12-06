package com.example.feature.qibla

import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.domain.usecase.AsrMethod
import com.example.domain.usecase.CalculationMethod
import com.example.domain.usecase.HijriDateFormatter
import com.example.domain.usecase.PrayerName
import com.example.domain.usecase.PrayerTimesCalculator
import com.example.domain.usecase.QiblaCalculator
import com.example.domain.usecase.VerseOfTheDay
import com.example.sensors.CompassReading
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    var calibrationShownOnce by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }
    var verseAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var verseSurah by remember { mutableStateOf<SurahEntity?>(null) }
    var verseTranslation by remember { mutableStateOf<String?>(null) }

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

    val relativeAngle = ((qibla.exactBearing.toFloat() - compassReading.azimuthDegrees) + 360f) % 360f
    val angularDiff = minOf(relativeAngle, 360f - relativeAngle)
    val isAligned = compassReading.hasSensor && !qibla.isAtKaaba && angularDiff <= 3.0f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    LaunchedEffect(compassReading.needsCalibration) {
        if (compassReading.needsCalibration) {
            calibrationShownOnce = true
        }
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
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .testTag("qibla_screen")
    ) {
        // Header + Compass area with sunlit mosque sky backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.primary.copy(alpha = 0.05f))
        ) {
            Image(
                painter = painterResource(R.drawable.img_mosque_sky_header),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (colors.isDark) 0.20f else 0.55f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.22f),
                                colors.background.copy(alpha = 0.55f),
                                colors.background
                            )
                        )
                    )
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

                if (compassReading.hasSensor) {
                    QiblaCompassDial(
                        dialRotationDeg = -compassReading.azimuthDegrees,
                        qiblaBearingDeg = qibla.exactBearing.toFloat(),
                        isAligned = isAligned,
                        primaryColor = colors.primary,
                        ringNeutral = colors.divider,
                        textColor = colors.textPrimary,
                        modifier = Modifier
                            .size(280.dp)
                            .testTag("qibla_compass")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(QuranDimens.CardRadius),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_no_sensor),
                            style = QuranTypographyTokens.Body,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.primarySoft,
                    modifier = Modifier.testTag("qibla_bearing_pill")
                ) {
                    val pillText = if (qibla.isAtKaaba) {
                        stringResource(R.string.qibla_at_kaaba)
                    } else {
                        "Qibla: ${formatNumber(qibla.bearingDegrees, isArabic)}° ${qibla.compassDirection}"
                    }
                    Text(
                        text = pillText,
                        style = QuranTypographyTokens.Label,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                if (calibrationShownOnce) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.qibla_calibrate),
                        style = QuranTypographyTokens.Caption,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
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

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showCityPicker = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("qibla_city_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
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
                                    text = ayah.textUthmani,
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

            Spacer(modifier = Modifier.height(12.dp))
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
    primaryColor: Color,
    ringNeutral: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Outer ring with 72 ticks + Qibla needle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension * 0.44f

            // Fixed top alignment triangle
            val tri = Path().apply {
                moveTo(cx, cy - radius - 22.dp.toPx())
                lineTo(cx - 8.dp.toPx(), cy - radius - 6.dp.toPx())
                lineTo(cx + 8.dp.toPx(), cy - radius - 6.dp.toPx())
                close()
            }
            drawPath(tri, primaryColor)

            // Outer ring
            drawCircle(
                color = if (isAligned) primaryColor else primaryColor.copy(alpha = 0.7f),
                radius = radius,
                style = Stroke(width = if (isAligned) 3.dp.toPx() else 2.dp.toPx())
            )

            // Rotating dial ticks
            rotate(degrees = dialRotationDeg, pivot = Offset(cx, cy)) {
                for (i in 0 until 72) {
                    val angleRad = Math.toRadians((i * 5).toDouble())
                    val isMajor = i % 6 == 0
                    val innerR = radius - (if (isMajor) 12.dp.toPx() else 6.dp.toPx())
                    val startX = cx + innerR * kotlin.math.sin(angleRad).toFloat()
                    val startY = cy - innerR * kotlin.math.cos(angleRad).toFloat()
                    val endX = cx + (radius - 2.dp.toPx()) * kotlin.math.sin(angleRad).toFloat()
                    val endY = cy - (radius - 2.dp.toPx()) * kotlin.math.cos(angleRad).toFloat()
                    drawLine(
                        color = if (isMajor) textColor.copy(alpha = 0.65f) else ringNeutral,
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Qibla needle rotating with dial to point to qiblaBearingDeg
                rotate(degrees = qiblaBearingDeg, pivot = Offset(cx, cy)) {
                    val needle = Path().apply {
                        moveTo(cx, cy - radius + 16.dp.toPx())
                        lineTo(cx - 8.dp.toPx(), cy - radius + 36.dp.toPx())
                        lineTo(cx + 8.dp.toPx(), cy - radius + 36.dp.toPx())
                        close()
                    }
                    drawPath(needle, primaryColor)
                }
            }
        }

        // Cardinal letters positioned around inner edge
        Box(modifier = Modifier.size(210.dp)) {
            Text(
                text = "N",
                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Text(
                text = "S",
                style = QuranTypographyTokens.Label,
                color = textColor,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            Text(
                text = "W",
                style = QuranTypographyTokens.Label,
                color = textColor,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            Text(
                text = "E",
                style = QuranTypographyTokens.Label,
                color = textColor,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        // 160dp inner white dial with realistic Holy Kaaba photograph
        Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, ringNeutral),
            modifier = Modifier.size(160.dp)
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
            .background(if (isActive) colors.primarySoft else Color.Transparent)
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
