package com.example.util

/**
 * Bilingual string lookup for MAMO ISLAM supporting Arabic RTL default and English toggle.
 */
object AppStrings {
  fun appBrand(isAr: Boolean) = "MAMO ISLAM"
  fun managerCredit(isAr: Boolean) =
    if (isAr) "بإدارة أحمد نوار المامو • علامة MAMO" else "Managed by Ahmed Nawar Al-Mamo • MAMO"

  fun navHome(isAr: Boolean) = if (isAr) "الرئيسية" else "Home"
  fun navQuran(isAr: Boolean) = if (isAr) "القرآن" else "Quran"
  fun navAudio(isAr: Boolean) = if (isAr) "التلاوات" else "Audio"
  fun navPrayers(isAr: Boolean) = if (isAr) "الصلاة" else "Prayers"
  fun navMore(isAr: Boolean) = if (isAr) "المزيد" else "More"

  fun nextPrayer(isAr: Boolean) = if (isAr) "الصلاة القادمة" else "Next Prayer"
  fun resumeReading(isAr: Boolean) = if (isAr) "متابعة القراءة" else "Resume Reading"
  fun resumeListening(isAr: Boolean) = if (isAr) "متابعة الاستماع" else "Resume Listening"
  fun adhanAlerts(isAr: Boolean) = if (isAr) "تنبيهات الأذان" else "Adhan Alerts"
  fun qiblaCompass(isAr: Boolean) = if (isAr) "اتجاه القبلة" else "Qibla Compass"
  fun adhkarTasbeeh(isAr: Boolean) = if (isAr) "الأذكار والتسبيح" else "Adhkar & Tasbeeh"
  fun hadithLibrary(isAr: Boolean) = if (isAr) "الحديث الشريف" else "Hadith Library"
  fun mamoAiTitle(isAr: Boolean) = if (isAr) "مساعد MAMO AI" else "MAMO AI Assistant"
  fun islamicContent(isAr: Boolean) = if (isAr) "المحتوى الإسلامي" else "Islamic Hub"
  fun mamoPro(isAr: Boolean) = if (isAr) "اشتراك MAMO PRO" else "MAMO PRO"
  fun adminDashboard(isAr: Boolean) = if (isAr) "لوحة تحكم الإدارة" else "Admin Dashboard"
}
