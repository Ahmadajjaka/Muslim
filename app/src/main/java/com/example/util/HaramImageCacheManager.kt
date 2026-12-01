package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.remote.NetworkClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class HaramImageState(
  val localFile: File? = null,
  val isCachedPermanently: Boolean = false,
  val isDownloading: Boolean = false,
  val statusMessageAr: String = "صورة المسجد الحرام مدمجة وجاهزة",
  val statusMessageEn: String = "Al-Masjid al-Haram bundled photo ready"
)

/**
 * Downloads a verified photograph of Al-Masjid al-Haram (Makkah) once into permanent internal
 * storage (`filesDir/offline_media/masjid_al_haram_hero.jpg`).
 * Once stored and validated, it never downloads again across app launches and works 100% offline.
 */
class HaramImageCacheManager(private val appContext: Context) {

  private val mutex = Mutex()
  private val _state = MutableStateFlow(buildInitialState())
  val state: StateFlow<HaramImageState> = _state.asStateFlow()

  private fun buildInitialState(): HaramImageState {
    val cached = cachedImageFile(appContext)
    return if (isValidCachedFile(cached)) {
      HaramImageState(
        localFile = cached,
        isCachedPermanently = true,
        isDownloading = false,
        statusMessageAr = "تم تحميل صورة المسجد الحرام لمرة واحدة وتعمل بدون إنترنت ✓",
        statusMessageEn = "Al-Masjid al-Haram photo ready offline ✓"
      )
    } else {
      HaramImageState()
    }
  }

  suspend fun ensureCachedOnce(forceRefresh: Boolean = false): HaramImageState = withContext(Dispatchers.IO) {
    mutex.withLock {
      val target = cachedImageFile(appContext)
      if (!forceRefresh && isValidCachedFile(target)) {
        val ready = HaramImageState(
          localFile = target,
          isCachedPermanently = true,
          isDownloading = false,
          statusMessageAr = "المسجد الحرام • مكة المكرمة ✓",
          statusMessageEn = "Al-Masjid al-Haram • Makkah ✓"
        )
        _state.value = ready
        return@withLock ready
      }

      if (!isNetworkConnected(appContext)) {
        val offlineState = HaramImageState(
          localFile = if (isValidCachedFile(target)) target else null,
          isCachedPermanently = isValidCachedFile(target),
          isDownloading = false,
          statusMessageAr = "بانتظار أول اتصال لحفظ الصورة عالية الدقة (يعرض التصميم المدمج حالياً)",
          statusMessageEn = "Offline • displaying bundled Masjid al-Haram artwork"
        )
        _state.value = offlineState
        return@withLock offlineState
      }

      _state.value = _state.value.copy(
        isDownloading = true,
        statusMessageAr = "جاري تحميل صورة المسجد الحرام لمرة واحدة...",
        statusMessageEn = "Downloading Al-Masjid al-Haram photo once..."
      )

      for (url in HARAM_IMAGE_URLS) {
        val downloaded = runCatching {
          val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MamoIslamAndroid/1.0 (Islamic Companion App)")
            .build()
          NetworkClients.okHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val bytes = resp.body?.bytes() ?: return@runCatching null
            if (bytes.size < MIN_VALID_IMAGE_BYTES) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth < 320 || bounds.outHeight < 180) return@runCatching null

            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
              bytes.let { target.writeBytes(it) }
              tmp.delete()
            }
            target
          }
        }.getOrNull()

        if (downloaded != null && isValidCachedFile(downloaded)) {
          val doneState = HaramImageState(
            localFile = downloaded,
            isCachedPermanently = true,
            isDownloading = false,
            statusMessageAr = "تم تحميل صورة المسجد الحرام وتعمل دائماً بدون إنترنت ✓",
            statusMessageEn = "Al-Masjid al-Haram photo ready offline ✓"
          )
          _state.value = doneState
          return@withLock doneState
        }
      }

      val fallbackState = HaramImageState(
        localFile = null,
        isCachedPermanently = false,
        isDownloading = false,
        statusMessageAr = "تعذر تحميل الصورة السحابية الآن (يعرض التصميم المدمج بدون إنترنت)",
        statusMessageEn = "Using bundled Masjid al-Haram artwork offline"
      )
      _state.value = fallbackState
      fallbackState
    }
  }

  companion object {
    private const val MEDIA_DIR = "offline_media"
    private const val FILE_NAME = "masjid_al_haram_hero.jpg"
    private const val MIN_VALID_IMAGE_BYTES = 16_384L

    val HARAM_IMAGE_URLS = listOf(
      "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba_Masjid_Haraam_Makkah.jpg?width=1280",
      "https://commons.wikimedia.org/wiki/Special:FilePath/Kaaba-Masjid_al-Haram.JPG?width=1280",
      "https://commons.wikimedia.org/wiki/Special:FilePath/The_Kaaba_during_Hajj.jpg?width=1280"
    )

    fun cachedImageFile(context: Context): File =
      File(File(context.applicationContext.filesDir, MEDIA_DIR), FILE_NAME)

    fun isValidCachedFile(file: File): Boolean =
      file.exists() && file.length() >= MIN_VALID_IMAGE_BYTES

    fun isNetworkConnected(context: Context): Boolean {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
  }
}
