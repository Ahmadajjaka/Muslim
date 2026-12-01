package com.example.util

import java.util.TimeZone

/**
 * Resolves city timezones consistently across all Android API levels and JVM/Robolectric
 * environments — ensuring Syria (Asia/Damascus) uses permanent UTC+03:00 (+3h) with no DST.
 */
object MamoTimeZoneHelper {

  const val SYRIA_TIMEZONE_ID = "Asia/Damascus"
  private const val THREE_HOURS_MS = 3 * 3_600_000

  fun resolveTimeZone(timeZoneId: String?): TimeZone {
    if (timeZoneId.isNullOrBlank()) return TimeZone.getDefault()
    if (timeZoneId == SYRIA_TIMEZONE_ID) {
      val sysTz = TimeZone.getTimeZone(SYRIA_TIMEZONE_ID)
      return if (sysTz.rawOffset == THREE_HOURS_MS && !sysTz.useDaylightTime()) {
        sysTz
      } else {
        TimeZone.getTimeZone("GMT+03:00")
      }
    }
    return TimeZone.getTimeZone(timeZoneId)
  }

  fun formatUtcOffsetLabel(timeZoneId: String?, isArabic: Boolean = true): String {
    val tz = resolveTimeZone(timeZoneId)
    val totalMinutes = tz.getOffset(System.currentTimeMillis()) / 60_000
    val sign = if (totalMinutes >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(totalMinutes)
    val hours = absMinutes / 60
    val mins = absMinutes % 60
    val offsetStr = if (mins == 0) "UTC$sign$hours" else String.format(java.util.Locale.US, "UTC%s%d:%02d", sign, hours, mins)
    return if (timeZoneId == SYRIA_TIMEZONE_ID) {
      if (isArabic) "توقيت سوريا ($offsetStr)" else "Syria Time ($offsetStr)"
    } else {
      offsetStr
    }
  }
}
