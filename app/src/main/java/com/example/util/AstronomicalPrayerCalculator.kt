package com.example.util

import com.example.data.model.PrayerTimesDay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure astronomical solar calculation for Islamic prayer times (offline fallback)
 * and spherical trigonometry bearing to the Kaaba in Makkah.
 */
object AstronomicalPrayerCalculator {

  private const val KAABA_LAT = 21.422487
  private const val KAABA_LNG = 39.826206

  fun calculateQiblaBearingDegrees(latitude: Double, longitude: Double): Double {
    val latRad = Math.toRadians(latitude)
    val kaabaLatRad = Math.toRadians(KAABA_LAT)
    val deltaLngRad = Math.toRadians(KAABA_LNG - longitude)
    val y = sin(deltaLngRad)
    val x = cos(latRad) * tan(kaabaLatRad) - sin(latRad) * cos(deltaLngRad)
    val bearing = Math.toDegrees(atan2(y, x))
    return (bearing + 360.0) % 360.0
  }

  fun calculateDayTimes(
    calendar: Calendar,
    latitude: Double,
    longitude: Double,
    cityLabel: String,
    methodId: Int,
    school: Int
  ): PrayerTimesDay {
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH) + 1
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val timeZoneHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0

    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
    val (fajrAngle, ishaAngle) = when (methodId) {
      1 -> 18.0 to 18.0 // University of Islamic Sciences, Karachi
      2 -> 15.0 to 15.0 // ISNA
      3 -> 18.0 to 17.0 // Muslim World League
      5 -> 19.5 to 17.5 // Egyptian General Authority
      100 -> 18.0 to 17.5 // Syrian Ministry of Awqaf (Damascus & Levant)
      else -> 18.5 to 18.5 // Umm al-Qura / Gulf default angle approximation
    }

    val dhuhrTime = computeMidDay(jd, 0.5)
    val sunriseTime = computeSunAngleTime(jd, latitude, 0.833, ccw = true, t = 6.0 / 24.0)
    val sunsetTime = computeSunAngleTime(jd, latitude, 0.833, ccw = false, t = 18.0 / 24.0)
    val fajrTime = computeSunAngleTime(jd, latitude, fajrAngle, ccw = true, t = 5.0 / 24.0)
    val ishaTime = computeSunAngleTime(jd, latitude, ishaAngle, ccw = false, t = 19.0 / 24.0)
    val asrFactor = if (school == 1) 2.0 else 1.0
    val asrTime = computeAsrTime(jd, latitude, asrFactor, t = 13.0 / 24.0)

    fun adjustAndFormat(rawHours: Double): String {
      var h = rawHours + timeZoneHours - longitude / 15.0
      h = ((h % 24.0) + 24.0) % 24.0
      val totalMinutes = floor(h * 60.0 + 0.5).toInt()
      val hh = (totalMinutes / 60) % 24
      val mm = totalMinutes % 60
      return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    val dateKey = String.format(Locale.US, "%02d-%02d-%04d", day, month, year)
    return PrayerTimesDay(
      dateKey = dateKey,
      cityLabel = cityLabel,
      fajr = adjustAndFormat(fajrTime),
      sunrise = adjustAndFormat(sunriseTime),
      dhuhr = adjustAndFormat(dhuhrTime),
      asr = adjustAndFormat(asrTime),
      maghrib = adjustAndFormat(sunsetTime),
      isha = adjustAndFormat(ishaTime),
      hijriDateAr = approxHijriStringAr(calendar),
      hijriDateEn = approxHijriStringEn(calendar),
      methodName = "حساب فلكي محلي (دون إنترنت)",
      isOfflineCalculated = true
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
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
    val e = 23.439 - 0.00000036 * d
    val ra = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val eqt = q / 15.0 - fixHour(ra)
    val decl = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
    return decl to eqt
  }

  private fun computeMidDay(jd: Double, t: Double): Double {
    val (_, eqt) = sunPosition(jd + t)
    return fixHour(12.0 - eqt)
  }

  private fun computeSunAngleTime(
    jd: Double,
    latitude: Double,
    angle: Double,
    ccw: Boolean,
    t: Double
  ): Double {
    val (decl, _) = sunPosition(jd + t)
    val noon = computeMidDay(jd, t)
    val cosVal = (-sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)) /
      (cosDeg(decl) * cosDeg(latitude))
    val clamped = cosVal.coerceIn(-1.0, 1.0)
    val v = Math.toDegrees(acos(clamped)) / 15.0
    return noon + if (ccw) -v else v
  }

  private fun computeAsrTime(jd: Double, latitude: Double, step: Double, t: Double): Double {
    val (decl, _) = sunPosition(jd + t)
    val angle = -Math.toDegrees(atan2(1.0, step + tan(Math.toRadians(kotlin.math.abs(latitude - decl)))))
    return computeSunAngleTime(jd, latitude, angle, ccw = false, t = t)
  }

  private fun sinDeg(deg: Double) = sin(deg * PI / 180.0)
  private fun cosDeg(deg: Double) = cos(deg * PI / 180.0)
  private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
  private fun fixHour(a: Double): Double = ((a % 24.0) + 24.0) % 24.0

  private fun approxHijriStringAr(cal: Calendar): String {
    val jd = julianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    val l = (jd - 1948439.5).toLong() + 10632
    val n = (l - 1) / 10631
    val l2 = l - 10631 * n + 354
    val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
    val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
    val month = ((24 * l3) / 709).toInt()
    val day = (l3 - (709 * month) / 24).toInt()
    val year = (30 * n + j - 30).toInt()
    val monthsAr = listOf(
      "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
      "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    val mName = monthsAr.getOrElse(month - 1) { "جمادى" }
    return "$day $mName $year هـ"
  }

  private fun approxHijriStringEn(cal: Calendar): String {
    val jd = julianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    val l = (jd - 1948439.5).toLong() + 10632
    val n = (l - 1) / 10631
    val l2 = l - 10631 * n + 354
    val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
    val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
    val month = ((24 * l3) / 709).toInt()
    val day = (l3 - (709 * month) / 24).toInt()
    val year = (30 * n + j - 30).toInt()
    val monthsEn = listOf(
      "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
      "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )
    val mName = monthsEn.getOrElse(month - 1) { "Jumada" }
    return "$day $mName $year AH"
  }
}
