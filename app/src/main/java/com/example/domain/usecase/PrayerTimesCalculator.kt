package com.example.domain.usecase

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class CalculationMethod(
    val id: String,
    val displayName: String,
    val regionDescription: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    MWL("MWL", "Muslim World League", "Europe, Far East, parts of America", 18.0, 17.0),
    ISNA("ISNA", "ISNA", "North America", 15.0, 15.0),
    UMM_AL_QURA("UMM_AL_QURA", "Umm al-Qura University, Makkah", "Arabian Peninsula", 18.5, null, 90),
    EGYPTIAN("EGYPTIAN", "Egyptian General Authority", "Africa, Syria, Lebanon, Malaysia", 19.5, 17.5),
    KARACHI("KARACHI", "University of Islamic Sciences, Karachi", "Pakistan, India, Bangladesh, Afghanistan", 18.0, 18.0);

    companion object {
        fun fromId(id: String): CalculationMethod = entries.firstOrNull { it.id == id } ?: MWL
    }
}

enum class AsrMethod(val id: String, val shadowFactor: Int) {
    STANDARD("STANDARD", 1),
    HANAFI("HANAFI", 2);

    companion object {
        fun fromId(id: String): AsrMethod = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class PrayerName {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA
}

data class DailyPrayerTimes(
    val date: LocalDate,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime,
    val isHighLatitudeAdjusted: Boolean
)

object PrayerTimesCalculator {

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        method: CalculationMethod,
        asrMethod: AsrMethod
    ): DailyPrayerTimes {
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrElse { ZoneId.systemDefault() }
        val tzOffsetHours = zone.rules.getOffset(date.atStartOfDay(zone).toInstant()).totalSeconds / 3600.0

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        val (decl0, eqTime0) = sunPosition(jd + 0.5)

        // Iterative refinement for solar noon and each prayer angle
        val noonHours = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTime0)

        fun computeSunAngleTime(angle: Double, isMorning: Boolean, baseNoon: Double): Double? {
            val offsetFraction = if (isMorning) 0.25 else 0.75
            val (decl, eqTime) = sunPosition(jd + offsetFraction)
            val noon = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTime)
            val latRad = Math.toRadians(latitude)
            val declRad = Math.toRadians(decl)
            val cosHourAngle = (-sin(Math.toRadians(angle)) - sin(latRad) * sin(declRad)) /
                (cos(latRad) * cos(declRad))
            if (cosHourAngle < -1.0 || cosHourAngle > 1.0) return null
            val t = Math.toDegrees(acos(cosHourAngle)) / 15.0
            return if (isMorning) noon - t else noon + t
        }

        val sunriseHour = computeSunAngleTime(0.833, isMorning = true, noonHours)
            ?: (noonHours - 6.0)
        val maghribHour = computeSunAngleTime(0.833, isMorning = false, noonHours)
            ?: (noonHours + 6.0)

        // Asr shadow length
        val (declAsr, eqTimeAsr) = sunPosition(jd + 0.625)
        val asrNoon = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTimeAsr)
        val latRad = Math.toRadians(latitude)
        val declAsrRad = Math.toRadians(declAsr)
        val asrAlt = Math.toDegrees(atan(1.0 / (asrMethod.shadowFactor + tan(kotlin.math.abs(latRad - declAsrRad)))))
        val cosAsr = (sin(Math.toRadians(asrAlt)) - sin(latRad) * sin(declAsrRad)) /
            (cos(latRad) * cos(declAsrRad))
        val asrHour = if (cosAsr in -1.0..1.0) {
            asrNoon + Math.toDegrees(acos(cosAsr)) / 15.0
        } else {
            asrNoon + 3.5
        }

        var highLatAdjusted = false
        val nightDuration = fixHour(sunriseHour + 24.0 - maghribHour)

        var fajrHour = computeSunAngleTime(method.fajrAngle, isMorning = true, noonHours)
        if (fajrHour == null) {
            // Middle-of-the-night fallback
            fajrHour = sunriseHour - nightDuration / 2.0
            highLatAdjusted = true
        } else if (sunriseHour - fajrHour > nightDuration / 2.0) {
            fajrHour = sunriseHour - nightDuration / 2.0
            highLatAdjusted = true
        }

        var ishaHour = when {
            method.ishaMinutesAfterMaghrib != null -> maghribHour + method.ishaMinutesAfterMaghrib / 60.0
            method.ishaAngle != null -> computeSunAngleTime(method.ishaAngle, isMorning = false, noonHours)
            else -> maghribHour + 1.5
        }
        if (ishaHour == null) {
            ishaHour = maghribHour + nightDuration / 2.0
            highLatAdjusted = true
        } else if (method.ishaMinutesAfterMaghrib == null && (ishaHour - maghribHour) > nightDuration / 2.0) {
            ishaHour = maghribHour + nightDuration / 2.0
            highLatAdjusted = true
        }

        return DailyPrayerTimes(
            date = date,
            fajr = hoursToLocalTime(fajrHour),
            sunrise = hoursToLocalTime(sunriseHour),
            dhuhr = hoursToLocalTime(noonHours + 1.0 / 60.0),
            asr = hoursToLocalTime(asrHour),
            maghrib = hoursToLocalTime(maghribHour),
            isha = hoursToLocalTime(ishaHour),
            isHighLatitudeAdjusted = highLatAdjusted
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d

        val ra = Math.toDegrees(
            atan2(
                cos(Math.toRadians(e)) * sin(Math.toRadians(l)),
                cos(Math.toRadians(l))
            )
        ) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        return decl to eqTime
    }

    private fun fixAngle(a: Double): Double {
        var res = a % 360.0
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h % 24.0
        if (res < 0) res += 24.0
        return res
    }

    private fun hoursToLocalTime(hours: Double): LocalTime {
        val totalMinutes = kotlin.math.round(fixHour(hours) * 60.0).toInt() % (24 * 60)
        return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
    }

    fun currentOrNextPrayer(times: DailyPrayerTimes, now: LocalTime): PrayerName {
        return when {
            now.isBefore(times.fajr) -> PrayerName.FAJR
            now.isBefore(times.dhuhr) -> PrayerName.DHUHR
            now.isBefore(times.asr) -> PrayerName.ASR
            now.isBefore(times.maghrib) -> PrayerName.MAGHRIB
            now.isBefore(times.isha) -> PrayerName.ISHA
            else -> PrayerName.FAJR
        }
    }

    fun calculateDetailed(times: DailyPrayerTimes): DetailedSalahTimes {
        val sehriEnds = times.fajr.minusMinutes(10)
        val ishraqStart = times.sunrise.plusMinutes(15)
        val ishraqEnd = times.sunrise.plusMinutes(30)
        val chashtStart = times.sunrise.plusMinutes(20)
        val zawalStart = times.dhuhr.minusMinutes(10)
        val chashtEnd = zawalStart.minusMinutes(5)
        val sunset = times.maghrib
        val makruhSunsetStart = sunset.minusMinutes(15)
        val awwabinStart = times.maghrib.plusMinutes(10)

        // Night duration from sunset (Maghrib) to Fajr
        val maghribMin = sunset.hour * 60 + sunset.minute
        val fajrMin = times.fajr.hour * 60 + times.fajr.minute
        val nightMinutes = ((fajrMin + 24 * 60) - maghribMin) % (24 * 60)
        val safeNight = if (nightMinutes <= 0) 600 else nightMinutes
        val islamicMidnight = sunset.plusMinutes((safeNight / 2).toLong())
        val tahajjudStart = sunset.plusMinutes(((safeNight * 2) / 3).toLong())

        return DetailedSalahTimes(
            sehriEnds = sehriEnds,
            fajr = times.fajr,
            sunrise = times.sunrise,
            makruhSunriseEnd = ishraqStart,
            ishraqStart = ishraqStart,
            ishraqEnd = ishraqEnd,
            chashtStart = chashtStart,
            chashtEnd = chashtEnd,
            zawalStart = zawalStart,
            zawalEnd = times.dhuhr,
            dhuhr = times.dhuhr,
            asr = times.asr,
            makruhSunsetStart = makruhSunsetStart,
            sunset = sunset,
            maghribIftar = times.maghrib,
            awwabinStart = awwabinStart,
            isha = times.isha,
            islamicMidnight = islamicMidnight,
            tahajjudStart = tahajjudStart,
            nightDurationMinutes = safeNight
        )
    }
}

data class DetailedSalahTimes(
    val sehriEnds: LocalTime,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val makruhSunriseEnd: LocalTime,
    val ishraqStart: LocalTime,
    val ishraqEnd: LocalTime,
    val chashtStart: LocalTime,
    val chashtEnd: LocalTime,
    val zawalStart: LocalTime,
    val zawalEnd: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val makruhSunsetStart: LocalTime,
    val sunset: LocalTime,
    val maghribIftar: LocalTime,
    val awwabinStart: LocalTime,
    val isha: LocalTime,
    val islamicMidnight: LocalTime,
    val tahajjudStart: LocalTime,
    val nightDurationMinutes: Int
)

object HijriDateFormatter {
    private val HIJRI_MONTHS_EN = arrayOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )
    private val HIJRI_MONTHS_AR = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun format(date: LocalDate, isArabic: Boolean): String {
        val hijri = HijrahChronology.INSTANCE.date(date)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val year = hijri.get(ChronoField.YEAR_OF_ERA)
        return if (isArabic) {
            val mName = HIJRI_MONTHS_AR[(month - 1).coerceIn(0, 11)]
            "${ArabicNormalizer.toArabicIndic(day)} $mName ${ArabicNormalizer.toArabicIndic(year)}"
        } else {
            val mName = HIJRI_MONTHS_EN[(month - 1).coerceIn(0, 11)]
            "$day $mName $year"
        }
    }
}
