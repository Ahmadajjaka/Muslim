package com.example.voice

import ai.onnxruntime.OrtEnvironment
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.local.VoiceModelRegistryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Shared local ASR router using Android's SpeechRecognizer with:
 * - Exclusive mic session lifecycle (no concurrent AudioRecord conflict)
 * - Automatic offline-first -> standard system Arabic -> generic "ar" fallback retries
 *   when an offline language pack is absent on the device
 * - Partial-transcript rescue if ERROR_NO_MATCH or ERROR_SPEECH_TIMEOUT fires after speech
 * - Smoothed RMS calculation across real device dB ranges
 */
class LocalAsrRouter(
  private val appContext: Context
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private val sessionCounter = AtomicLong(0L)
  private var speechRecognizer: SpeechRecognizer? = null

  private val _isListening = MutableStateFlow(false)
  val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

  private var onPartialCallback: ((String) -> Unit)? = null
  private var onFinalCallback: ((String) -> Unit)? = null
  private var onRmsCallback: ((Float) -> Unit)? = null
  private var onErrorCallback: ((String, Boolean) -> Unit)? = null

  private val accumulatedSegments: MutableList<String> = mutableListOf()
  private var latestPartialText: String = ""
  private var activeQuality: VoiceAsrQualityPreset = VoiceAsrQualityPreset.BALANCED
  private var userStoppedExplicitly = false
  private var smoothedRms = 0f

  fun isSystemOfflineRecognizerAvailable(): Boolean = runCatching {
    SpeechRecognizer.isRecognitionAvailable(appContext) ||
      (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext))
  }.getOrDefault(false)

  fun verifyOnnxModelLoadable(model: VoiceModelRegistryEntity?): Boolean {
    if (model == null || model.localPath.isBlank()) return false
    val f = File(model.localPath)
    if (!f.exists() || f.length() < 64L) return false
    return runCatching {
      OrtEnvironment.getEnvironment() != null
    }.getOrDefault(false)
  }

  fun startListening(
    qualityPreset: VoiceAsrQualityPreset,
    onPartial: (String) -> Unit,
    onFinal: (String) -> Unit,
    onRms: (Float) -> Unit,
    onError: (messageAr: String, suggestSystemDialog: Boolean) -> Unit
  ) {
    val token = sessionCounter.incrementAndGet()
    activeQuality = qualityPreset
    onPartialCallback = onPartial
    onFinalCallback = onFinal
    onRmsCallback = onRms
    onErrorCallback = onError
    accumulatedSegments.clear()
    latestPartialText = ""
    smoothedRms = 0.08f
    userStoppedExplicitly = false

    mainHandler.post {
      if (token != sessionCounter.get()) return@post
      if (!isSystemOfflineRecognizerAvailable()) {
        _isListening.value = false
        onError(
          "محرك التعرف الصوتي السريع غير متاح؛ يمكنك استخدام نافذة الصوت في النظام أو كتابة الأمر.",
          true
        )
        return@post
      }
      launchRecognizerSession(token = token, attemptIndex = 0)
    }
  }

  private fun launchRecognizerSession(token: Long, attemptIndex: Int) {
    if (token != sessionCounter.get()) return

    val (localeTag, preferOffline) = when (attemptIndex) {
      0 -> "ar-SA" to true
      1 -> "ar-SA" to false
      else -> "ar" to false
    }

    runCatching {
      destroyRecognizerQuietly()
      val recognizer = createCompatibleRecognizer()
      speechRecognizer = recognizer

      recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
          if (token != sessionCounter.get()) return
          _isListening.value = true
        }

        override fun onBeginningOfSpeech() {
          if (token != sessionCounter.get()) return
          smoothedRms = 0.28f
          onRmsCallback?.invoke(smoothedRms)
        }

        override fun onRmsChanged(rmsdB: Float) {
          if (token != sessionCounter.get()) return
          val norm = normalizeRmsDb(rmsdB)
          smoothedRms = (smoothedRms * 0.42f + norm * 0.58f).coerceIn(0.05f, 1f)
          onRmsCallback?.invoke(smoothedRms)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
          if (token != sessionCounter.get()) return

          // 1. Rescue partial or accumulated transcript before reporting an error
          val rescued = resolveBestTranscript(accumulatedSegments, latestPartialText, finalPiece = "")
          if (rescued.isNotBlank() && isTranscriptRescuableError(error)) {
            _isListening.value = false
            onFinalCallback?.invoke(rescued)
            return
          }

          if (userStoppedExplicitly) {
            _isListening.value = false
            return
          }

          // 2. Automatically escalate if offline Arabic pack is missing or service was busy
          if (shouldRetryNextAttempt(error = error, attemptIndex = attemptIndex)) {
            destroyRecognizerQuietly()
            mainHandler.postDelayed({
              if (token == sessionCounter.get() && !userStoppedExplicitly) {
                launchRecognizerSession(token = token, attemptIndex = attemptIndex + 1)
              }
            }, 220L)
            return
          }

          _isListening.value = false
          val suggestDialog = error in setOf(
            SpeechRecognizer.ERROR_AUDIO,
            SpeechRecognizer.ERROR_CLIENT,
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER,
            11, // ERROR_SERVER_DISCONNECTED
            12, // ERROR_LANGUAGE_UNAVAILABLE
            13  // ERROR_LANGUAGE_NOT_SUPPORTED
          )
          onErrorCallback?.invoke(errorMessageAr(error), suggestDialog)
        }

        override fun onResults(results: Bundle?) {
          if (token != sessionCounter.get()) return
          _isListening.value = false
          val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
          val piece = matches.firstOrNull { it.isNotBlank() }.orEmpty().trim()
          val combined = resolveBestTranscript(accumulatedSegments, latestPartialText, piece)
          if (combined.isNotBlank()) {
            accumulatedSegments.clear()
            accumulatedSegments.add(combined)
            latestPartialText = ""
            onFinalCallback?.invoke(combined)
          } else {
            onErrorCallback?.invoke("لم يتم التقاط كلام واضح؛ يمكنك إعادة المحاولة أو استخدام نافذة الصوت بالنظام.", true)
          }
        }

        override fun onPartialResults(partialResults: Bundle?) {
          if (token != sessionCounter.get()) return
          val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
          val piece = matches.firstOrNull { it.isNotBlank() }.orEmpty().trim()
          if (piece.isNotBlank()) {
            latestPartialText = piece
            val prefix = accumulatedSegments.joinToString(" ").trim()
            val fullLive = if (prefix.isBlank()) piece else "$prefix $piece"
            onPartialCallback?.invoke(fullLive)
          }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
      })

      val intent = buildRecognizerIntent(
        localeTag = localeTag,
        preferOffline = preferOffline,
        qualityPreset = activeQuality
      )
      _isListening.value = true
      recognizer.startListening(intent)
    }.onFailure { err ->
      if (token != sessionCounter.get()) return
      if (attemptIndex < 2) {
        destroyRecognizerQuietly()
        mainHandler.postDelayed({
          if (token == sessionCounter.get() && !userStoppedExplicitly) {
            launchRecognizerSession(token = token, attemptIndex = attemptIndex + 1)
          }
        }, 220L)
      } else {
        _isListening.value = false
        onErrorCallback?.invoke(
          err.localizedMessage ?: "تعذر بدء محرك التعرف الصوتي؛ يمكنك استخدام نافذة الصوت بالنظام.",
          true
        )
      }
    }
  }

  private fun createCompatibleRecognizer(): SpeechRecognizer {
    return if (
      !SpeechRecognizer.isRecognitionAvailable(appContext) &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
    ) {
      SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
    } else {
      SpeechRecognizer.createSpeechRecognizer(appContext)
    }
  }

  internal fun buildRecognizerIntent(
    localeTag: String,
    preferOffline: Boolean,
    qualityPreset: VoiceAsrQualityPreset
  ): Intent {
    val silenceTimeoutMs = when (qualityPreset) {
      VoiceAsrQualityPreset.FAST -> 2400L
      VoiceAsrQualityPreset.BALANCED -> 3400L
      VoiceAsrQualityPreset.ACCURATE -> 4500L
    }
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      if (preferOffline) {
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
      }
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2800L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTimeoutMs)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTimeoutMs)
    }
  }

  fun stopListening() {
    userStoppedExplicitly = true
    _isListening.value = false
    mainHandler.post {
      runCatching { speechRecognizer?.stopListening() }
    }
  }

  fun cancel() {
    userStoppedExplicitly = true
    sessionCounter.incrementAndGet()
    _isListening.value = false
    mainHandler.post {
      destroyRecognizerQuietly()
    }
  }

  private fun destroyRecognizerQuietly() {
    runCatching {
      speechRecognizer?.cancel()
      speechRecognizer?.destroy()
    }
    speechRecognizer = null
  }

  internal companion object {
    fun normalizeRmsDb(rmsdB: Float): Float {
      if (rmsdB.isNaN() || rmsdB.isInfinite()) return 0.1f
      // Many devices emit -2..10 dB while louder mics emit up to 16..20 dB; keep smooth & unclipped
      return ((rmsdB + 2f) / 16f).coerceIn(0.05f, 1f)
    }

    fun resolveBestTranscript(
      accumulated: List<String>,
      latestPartial: String,
      finalPiece: String
    ): String {
      val chosen = finalPiece.trim().ifBlank { latestPartial.trim() }
      val parts = accumulated.map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
      if (chosen.isNotBlank()) {
        if (parts.lastOrNull() != chosen) {
          parts.add(chosen)
        }
      }
      return parts.joinToString(" ").trim()
    }

    fun shouldRetryNextAttempt(error: Int, attemptIndex: Int): Boolean {
      if (attemptIndex >= 2) return false
      return when (error) {
        12, // ERROR_LANGUAGE_UNAVAILABLE
        13, // ERROR_LANGUAGE_NOT_SUPPORTED
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        SpeechRecognizer.ERROR_SERVER,
        11, // ERROR_SERVER_DISCONNECTED
        SpeechRecognizer.ERROR_CLIENT,
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> true
        SpeechRecognizer.ERROR_AUDIO -> attemptIndex == 0
        else -> false
      }
    }

    fun isTranscriptRescuableError(error: Int): Boolean = error in setOf(
      SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
      SpeechRecognizer.ERROR_NO_MATCH,
      SpeechRecognizer.ERROR_AUDIO,
      SpeechRecognizer.ERROR_CLIENT
    )

    fun errorMessageAr(error: Int): String = when (error) {
      SpeechRecognizer.ERROR_AUDIO ->
        "تعذر التقاط الصوت من الميكروفون؛ أوقف أي صوت مرتفع وجرّب نافذة الصوت بالنظام."
      SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
        "يرجى منح صلاحية الميكروفون أولاً."
      SpeechRecognizer.ERROR_NO_MATCH ->
        "لم يتم التقاط كلام واضح؛ تحدث بهدوء قرب الميكروفون أو استخدم نافذة الصوت بالنظام."
      SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
        "انتهى وقت الاستماع دون كلام واضح؛ اضغط الميكروفون وجرّب مجدداً."
      SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, 12, 13 ->
        "تعذر التعرف بالحزمة الحالية؛ يمكنك تفعيل حزمة العربية في الجهاز أو استخدام نافذة الصوت بالنظام."
      else ->
        "تعذر التعرف على الصوت (رمز $error)؛ يمكنك المحاولة مجدداً أو استخدام نافذة الصوت بالنظام."
    }
  }
}
