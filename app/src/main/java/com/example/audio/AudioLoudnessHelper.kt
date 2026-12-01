package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.util.Log

/**
 * Manages Android [LoudnessEnhancer] attachment across ExoPlayer audio session changes
 * and provides safe stream-volume elevation so both Adhan and Quran recitation remain loud and clear.
 */
class ManagedLoudnessController {
  private var enhancer: LoudnessEnhancer? = null
  private var boundSessionId: Int = 0

  @Synchronized
  fun update(audioSessionId: Int, enabled: Boolean, gainMb: Int) {
    if (audioSessionId <= 0) return
    val clampedGain = gainMb.coerceIn(0, 2000)

    if (boundSessionId != audioSessionId) {
      release()
      runCatching {
        enhancer = LoudnessEnhancer(audioSessionId).apply {
          setTargetGain(if (enabled) clampedGain else 0)
          this.enabled = enabled && clampedGain > 0
        }
        boundSessionId = audioSessionId
      }.onFailure { err ->
        Log.w(TAG, "LoudnessEnhancer init failed for session $audioSessionId: ${err.message}")
        enhancer = null
        boundSessionId = 0
      }
      return
    }

    runCatching {
      enhancer?.setTargetGain(if (enabled) clampedGain else 0)
      enhancer?.enabled = enabled && clampedGain > 0
    }.onFailure { err ->
      Log.w(TAG, "LoudnessEnhancer update failed: ${err.message}")
    }
  }

  @Synchronized
  fun release() {
    runCatching {
      enhancer?.enabled = false
      enhancer?.release()
    }
    enhancer = null
    boundSessionId = 0
  }

  companion object {
    private const val TAG = "AudioLoudnessHelper"

    fun ensureMinimumStreamVolume(
      context: Context,
      streamType: Int,
      minFraction: Float
    ) {
      runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxVol = am.getStreamMaxVolume(streamType)
        if (maxVol <= 0) return
        val curVol = am.getStreamVolume(streamType)
        val targetVol = (maxVol * minFraction.coerceIn(0.1f, 1.0f)).toInt().coerceIn(1, maxVol)
        if (curVol < targetVol) {
          am.setStreamVolume(streamType, targetVol, 0)
        }
      }.onFailure { err ->
        Log.w(TAG, "Could not adjust stream $streamType volume: ${err.message}")
      }
    }
  }
}
