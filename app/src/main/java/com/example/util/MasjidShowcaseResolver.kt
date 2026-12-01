package com.example.util

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.model.PrayerTimesDay
import java.util.Calendar
import java.util.Locale

enum class PrayerTimePeriod(
  val key: String,
  val labelAr: String,
  val labelEn: String
) {
  FAJR("fajr", "توقيت الفجر", "Fajr Dawn"),
  SUNRISE("sunrise", "توقيت الشروق والضحى", "Morning Duha"),
  DHUHR("dhuhr", "توقيت الظهر", "Dhuhr Noon"),
  ASR("asr", "توقيت العصر", "Asr Afternoon"),
  MAGHRIB("maghrib", "توقيت المغرب", "Maghrib Sunset"),
  ISHA("isha", "توقيت العشاء والقيام", "Isha Night")
}

data class MasjidTimingVisual(
  val period: PrayerTimePeriod,
  @param:DrawableRes val drawableResId: Int,
  val titleAr: String,
  val titleEn: String,
  val subtitleAr: String,
  val subtitleEn: String,
  val allowDownloadedHaramPhoto: Boolean = false
)

/**
 * Resolves a distinct mosque scene & architectural visual whenever the active prayer timing window
 * or the user's selected city/timezone schedule changes.
 */
object MasjidShowcaseResolver {

  private fun parseMinutesOfDay(hhmm: String?): Int? {
    val parts = hhmm?.trim()?.split(":") ?: return null
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return h.coerceIn(0, 23) * 60 + m.coerceIn(0, 59)
  }

  fun determinePeriod(
    prayerTimes: PrayerTimesDay?,
    timeZoneId: String,
    nowMillis: Long = System.currentTimeMillis()
  ): PrayerTimePeriod {
    val tz = MamoTimeZoneHelper.resolveTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

    val fajr = parseMinutesOfDay(prayerTimes?.fajr)
    val sunrise = parseMinutesOfDay(prayerTimes?.sunrise)
    val dhuhr = parseMinutesOfDay(prayerTimes?.dhuhr)
    val asr = parseMinutesOfDay(prayerTimes?.asr)
    val maghrib = parseMinutesOfDay(prayerTimes?.maghrib)
    val isha = parseMinutesOfDay(prayerTimes?.isha)

    if (fajr != null && sunrise != null && dhuhr != null && asr != null && maghrib != null && isha != null) {
      return when {
        nowMins < fajr -> PrayerTimePeriod.ISHA
        nowMins < sunrise -> PrayerTimePeriod.FAJR
        nowMins < dhuhr -> PrayerTimePeriod.SUNRISE
        nowMins < asr -> PrayerTimePeriod.DHUHR
        nowMins < maghrib -> PrayerTimePeriod.ASR
        nowMins < isha -> PrayerTimePeriod.MAGHRIB
        else -> PrayerTimePeriod.ISHA
      }
    }

    val hour = cal.get(Calendar.HOUR_OF_DAY)
    return when (hour) {
      in 4..5 -> PrayerTimePeriod.FAJR
      in 6..11 -> PrayerTimePeriod.SUNRISE
      in 12..14 -> PrayerTimePeriod.DHUHR
      in 15..16 -> PrayerTimePeriod.ASR
      in 17..18 -> PrayerTimePeriod.MAGHRIB
      else -> PrayerTimePeriod.ISHA
    }
  }

  fun resolve(
    prayerTimes: PrayerTimesDay?,
    timeZoneId: String,
    cityLabel: String,
    nowMillis: Long = System.currentTimeMillis()
  ): MasjidTimingVisual {
    val period = determinePeriod(prayerTimes, timeZoneId, nowMillis)
    val normalizedCity = cityLabel.lowercase(Locale.ROOT)
    val isSyria = timeZoneId == MamoTimeZoneHelper.SYRIA_TIMEZONE_ID ||
      "دمشق" in cityLabel || "حلب" in cityLabel || "حمص" in cityLabel ||
      "اللاذقية" in cityLabel || "حماة" in cityLabel || "سوريا" in cityLabel ||
      "damascus" in normalizedCity || "syria" in normalizedCity
    val isMadinah = "المدينة" in cityLabel || "madinah" in normalizedCity

    // Guarantee all 6 consecutive timing windows produce distinct mosque visuals,
    // while adapting daytime landmark focus to Damascus (Syria) or Madinah when selected.
    return when {
      isSyria -> resolveSyriaVisual(period, cityLabel)
      isMadinah -> resolveMadinahVisual(period, cityLabel)
      else -> resolveDefaultVisual(period, cityLabel)
    }
  }

  private fun resolveDefaultVisual(period: PrayerTimePeriod, cityLabel: String): MasjidTimingVisual {
    val cityDisplay = cityLabel.ifBlank { "مكة المكرمة" }
    return when (period) {
      PrayerTimePeriod.FAJR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_fajr_dawn,
        titleAr = "المسجد الحرام • فجر السكينة",
        titleEn = "Al-Masjid al-Haram • Fajr Dawn",
        subtitleAr = "تتبدل الصورة تلقائياً مع كل توقيت • $cityDisplay",
        subtitleEn = "Updates automatically every prayer time • $cityDisplay"
      )
      PrayerTimePeriod.SUNRISE -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_al_haram_fallback,
        titleAr = "المسجد الحرام • إشراقة الضحى",
        titleEn = "Al-Masjid al-Haram • Morning Light",
        subtitleAr = "إطلالة الكعبة المشرفة في وقت الشروق • $cityDisplay",
        subtitleEn = "Sacred Kaaba sanctuary at morning • $cityDisplay",
        allowDownloadedHaramPhoto = true
      )
      PrayerTimePeriod.DHUHR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_nabawi_dhuhr,
        titleAr = "المسجد النبوي الشريف • توقيت الظهر",
        titleEn = "Al-Masjid an-Nabawi • Dhuhr Noon",
        subtitleAr = "القبة الخضراء ومظلات الحرم النبوي • $cityDisplay",
        subtitleEn = "The Green Dome at midday • $cityDisplay"
      )
      PrayerTimePeriod.ASR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_umayyad_asr,
        titleAr = "الجامع الأموي الكبير • أصيل العصر",
        titleEn = "Umayyad Mosque • Asr Sunlight",
        subtitleAr = "نسمات العصر الذهبية • $cityDisplay",
        subtitleEn = "Warm afternoon sunlight • $cityDisplay"
      )
      PrayerTimePeriod.MAGHRIB -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_maghrib_sunset,
        titleAr = "المسجد الحرام • أذان المغرب والغروب",
        titleEn = "Sacred Sanctuary • Maghrib Sunset",
        subtitleAr = "شفق الغروب ومناجاة الدعاء • $cityDisplay",
        subtitleEn = "Golden sunset twilight prayer • $cityDisplay"
      )
      PrayerTimePeriod.ISHA -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_isha_night,
        titleAr = "المسجد المبارك • سكون العشاء والقيام",
        titleEn = "Illuminated Mosque • Isha Night",
        subtitleAr = "أنوار المساجد في جوف الليل • $cityDisplay",
        subtitleEn = "Tranquil illuminated night sky • $cityDisplay"
      )
    }
  }

  private fun resolveSyriaVisual(period: PrayerTimePeriod, cityLabel: String): MasjidTimingVisual {
    val cityDisplay = cityLabel.ifBlank { "دمشق - سوريا" }
    return when (period) {
      PrayerTimePeriod.FAJR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_fajr_dawn,
        titleAr = "مساجد الشام • صلاة الفجر",
        titleEn = "Levant Mosques • Fajr Dawn",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay"
      )
      PrayerTimePeriod.SUNRISE -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_nabawi_dhuhr,
        titleAr = "المسجد النبوي • إشراقة الصباح",
        titleEn = "Prophet's Mosque • Morning",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay"
      )
      PrayerTimePeriod.DHUHR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_umayyad_asr,
        titleAr = "الجامع الأموي بدمشق • توقيت الظهر",
        titleEn = "Umayyad Mosque Damascus • Dhuhr",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay"
      )
      PrayerTimePeriod.ASR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_al_haram_fallback,
        titleAr = "المسجد الحرام • توقيت العصر",
        titleEn = "Al-Masjid al-Haram • Asr",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay",
        allowDownloadedHaramPhoto = true
      )
      PrayerTimePeriod.MAGHRIB -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_maghrib_sunset,
        titleAr = "غروب الشام والحرم • صلاة المغرب",
        titleEn = "Sunset Sanctuary • Maghrib",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay"
      )
      PrayerTimePeriod.ISHA -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_isha_night,
        titleAr = "مساجد الشام • قيام العشاء",
        titleEn = "Night Sanctuary • Isha",
        subtitleAr = "توقيت سوريا • $cityDisplay",
        subtitleEn = "Syria Time • $cityDisplay"
      )
    }
  }

  private fun resolveMadinahVisual(period: PrayerTimePeriod, cityLabel: String): MasjidTimingVisual {
    val cityDisplay = cityLabel.ifBlank { "المدينة المنورة" }
    return when (period) {
      PrayerTimePeriod.FAJR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_fajr_dawn,
        titleAr = "المسجد النبوي • فجر المدينة",
        titleEn = "Madinah • Fajr Dawn",
        subtitleAr = "المدينة المنورة • $cityDisplay",
        subtitleEn = "Madinah • $cityDisplay"
      )
      PrayerTimePeriod.SUNRISE -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_umayyad_asr,
        titleAr = "رحاب المدينة • شروق الضحى",
        titleEn = "Morning Courtyard • Duha",
        subtitleAr = "المدينة المنورة • $cityDisplay",
        subtitleEn = "Madinah • $cityDisplay"
      )
      PrayerTimePeriod.DHUHR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_nabawi_dhuhr,
        titleAr = "المسجد النبوي الشريف • القبة الخضراء",
        titleEn = "Al-Masjid an-Nabawi • Green Dome",
        subtitleAr = "توقيت الظهر في $cityDisplay",
        subtitleEn = "Dhuhr in $cityDisplay"
      )
      PrayerTimePeriod.ASR -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_al_haram_fallback,
        titleAr = "الحرم المكي والمدني • توقيت العصر",
        titleEn = "Two Holy Mosques • Asr",
        subtitleAr = "المدينة المنورة • $cityDisplay",
        subtitleEn = "Madinah • $cityDisplay",
        allowDownloadedHaramPhoto = true
      )
      PrayerTimePeriod.MAGHRIB -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_maghrib_sunset,
        titleAr = "المسجد النبوي • أذان المغرب",
        titleEn = "Madinah Sunset • Maghrib",
        subtitleAr = "غروب طيبة المباركة • $cityDisplay",
        subtitleEn = "Maghrib Sunset • $cityDisplay"
      )
      PrayerTimePeriod.ISHA -> MasjidTimingVisual(
        period = period,
        drawableResId = R.drawable.img_masjid_isha_night,
        titleAr = "المسجد النبوي • سكون العشاء",
        titleEn = "Madinah Night • Isha",
        subtitleAr = "أنوار المسجد النبوي ليلاً • $cityDisplay",
        subtitleEn = "Illuminated at night • $cityDisplay"
      )
    }
  }
}
