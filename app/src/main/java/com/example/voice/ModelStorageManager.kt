package com.example.voice

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import com.example.data.local.VoiceAssistantDao
import com.example.data.local.VoiceModelRegistryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Manages internal storage (`filesDir/voice_models`), RAM tier classification,
 * one-time on-demand weight downloads (strictly model weights only — zero dynamic code loading),
 * and Room registry persistence.
 */
class ModelStorageManager(
  private val appContext: Context,
  private val dao: VoiceAssistantDao
) {
  private val modelsDir: File by lazy {
    File(appContext.filesDir, "voice_models").apply { mkdirs() }
  }

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()
  }

  private val _downloadProgress = MutableStateFlow<VoiceDownloadProgress?>(null)
  val downloadProgress: StateFlow<VoiceDownloadProgress?> = _downloadProgress.asStateFlow()

  private var activeDownloadJob: Job? = null

  fun observeModels(): Flow<List<VoiceModelRegistryEntity>> = dao.observeModels()

  fun inspectDeviceResources(): DeviceResourceProfile {
    val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    val totalRamMb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else 4096L
    val availRamMb = if (memInfo.availMem > 0L) memInfo.availMem / (1024L * 1024L) else 2048L

    val stat = runCatching { StatFs(modelsDir.absolutePath) }.getOrNull()
    val freeStorageMb = stat?.availableBytes?.div(1024L * 1024L) ?: 2048L

    val tier = when {
      totalRamMb <= 3400L -> DeviceRamTier.LOW
      totalRamMb <= 6800L -> DeviceRamTier.MEDIUM
      else -> DeviceRamTier.HIGH
    }

    val recAsr = when (tier) {
      DeviceRamTier.LOW -> "builtin_arabic_asr"
      DeviceRamTier.MEDIUM -> "whisper_tiny_ar_onnx"
      DeviceRamTier.HIGH -> "sherpa_ar_streaming_onnx"
    }
    val recLlm = when (tier) {
      DeviceRamTier.LOW -> "qwen25_0_5b_q4_gguf"
      DeviceRamTier.MEDIUM -> "qwen25_1_5b_q4_gguf"
      DeviceRamTier.HIGH -> "llama32_3b_q4_gguf"
    }

    return DeviceResourceProfile(
      totalRamMb = totalRamMb,
      availableRamMb = availRamMb,
      freeStorageMb = freeStorageMb,
      ramTier = tier,
      recommendedAsrModelId = recAsr,
      recommendedLlmModelId = recLlm
    )
  }

  suspend fun ensureCatalogSeeded() = withContext(Dispatchers.IO) {
    val existing = dao.getAllModels().associateBy { it.modelId }
    val now = System.currentTimeMillis()
    val catalog = buildDefaultCatalog(now).map { seed ->
      val prev = existing[seed.modelId]
      if (prev != null) {
        val stillOnDisk = prev.localPath.isNotBlank() && File(prev.localPath).exists()
        seed.copy(
          localPath = if (stillOnDisk) prev.localPath else seed.localPath,
          sha256 = if (stillOnDisk) prev.sha256 else seed.sha256,
          isDownloaded = if (seed.sizeBytes == 0L) true else stillOnDisk,
          isActive = prev.isActive,
          updatedAtMillis = prev.updatedAtMillis
        )
      } else {
        seed
      }
    }
    dao.upsertModels(catalog)
  }

  private fun buildDefaultCatalog(now: Long): List<VoiceModelRegistryEntity> = listOf(
    VoiceModelRegistryEntity(
      modelId = "builtin_arabic_asr",
      kind = "ASR",
      displayNameAr = "محرك الكلام العربي المدمج (جاهز فوراً)",
      displayNameEn = "Built-in Arabic Offline ASR",
      versionTag = "v1.0",
      downloadUrl = "",
      sizeBytes = 0L,
      requiredRamMb = 128,
      localPath = "",
      sha256 = "",
      isDownloaded = true,
      isActive = true,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "whisper_tiny_ar_onnx",
      kind = "ASR",
      displayNameAr = "Whisper Tiny Arabic (ONNX محلي)",
      displayNameEn = "Whisper Tiny Arabic ONNX",
      versionTag = "q8-2025",
      downloadUrl = "https://huggingface.co/onnx-community/whisper-tiny/resolve/main/onnx/encoder_model_quantized.onnx",
      sizeBytes = 78L * 1024L * 1024L,
      requiredRamMb = 1500,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "sherpa_ar_streaming_onnx",
      kind = "ASR",
      displayNameAr = "Sherpa-ONNX العربي المباشر",
      displayNameEn = "Sherpa-ONNX Arabic Streaming",
      versionTag = "v2.1",
      downloadUrl = "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-tiny/resolve/main/tiny-encoder.int8.onnx",
      sizeBytes = 115L * 1024L * 1024L,
      requiredRamMb = 2048,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "builtin_rule_hybrid",
      kind = "LLM",
      displayNameAr = "محرك الفهم الدلالي العربي + قاعدة المعرفة المحلية",
      displayNameEn = "Arabic Domain NLU + Offline Knowledge",
      versionTag = "v1.0",
      downloadUrl = "",
      sizeBytes = 0L,
      requiredRamMb = 96,
      localPath = "",
      sha256 = "",
      isDownloaded = true,
      isActive = true,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "qwen25_0_5b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Qwen 2.5 (0.5B Q4 GGUF) — للأجهزة الاقتصادية",
      displayNameEn = "Qwen 2.5 0.5B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
      sizeBytes = 390L * 1024L * 1024L,
      requiredRamMb = 2048,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "qwen25_1_5b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Qwen 2.5 (1.5B Q4 GGUF) — للأجهزة المتوسطة",
      displayNameEn = "Qwen 2.5 1.5B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
      sizeBytes = 980L * 1024L * 1024L,
      requiredRamMb = 3800,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    ),
    VoiceModelRegistryEntity(
      modelId = "llama32_3b_q4_gguf",
      kind = "LLM",
      displayNameAr = "Llama 3.2 (3B Arabic Q4 GGUF) — للأجهزة القوية",
      displayNameEn = "Llama 3.2 3B Q4_K_M GGUF",
      versionTag = "Q4_K_M",
      downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
      sizeBytes = 1920L * 1024L * 1024L,
      requiredRamMb = 6500,
      localPath = "",
      sha256 = "",
      isDownloaded = false,
      isActive = false,
      updatedAtMillis = now
    )
  )

  suspend fun downloadModel(modelId: String): Result<VoiceModelRegistryEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val entry = dao.getModelById(modelId)
        ?: error("النموذج غير مسجل: $modelId")
      if (entry.downloadUrl.isBlank()) {
        dao.setActiveModelForKind(entry.kind, entry.modelId)
        return@runCatching entry.copy(isDownloaded = true, isActive = true)
      }

      val resources = inspectDeviceResources()
      val neededMb = (entry.sizeBytes / (1024L * 1024L)) + 150L
      require(resources.freeStorageMb >= neededMb) {
        "المساحة الحرة (${resources.freeStorageMb} MB) غير كافية لتنزيل ${entry.displayNameAr} ($neededMb MB)."
      }

      val safeExt = if (entry.kind == "LLM") ".gguf" else ".onnx"
      val destFile = File(modelsDir, "${entry.modelId}$safeExt")
      val partFile = File(modelsDir, "${entry.modelId}$safeExt.part")

      _downloadProgress.value = VoiceDownloadProgress(modelId, 0L, entry.sizeBytes.coerceAtLeast(1L), 0f)

      val req = Request.Builder().url(entry.downloadUrl).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          error("تعذر تنزيل النموذج (HTTP ${resp.code}). تحقق من الاتصال بالإنترنت للتنزيل لمرة واحدة فقط.")
        }
        val body = resp.body ?: error("استجابة فارغة من خادم النماذج.")
        val total = body.contentLength().takeIf { it > 0L } ?: entry.sizeBytes.coerceAtLeast(1L)
        var downloaded = 0L
        body.byteStream().use { input ->
          FileOutputStream(partFile).use { output ->
            val buf = ByteArray(32 * 1024)
            while (true) {
              val read = input.read(buf)
              if (read <= 0) break
              output.write(buf, 0, read)
              downloaded += read
              _downloadProgress.value = VoiceDownloadProgress(
                modelId = modelId,
                downloadedBytes = downloaded,
                totalBytes = total,
                fraction = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
              )
            }
          }
        }
      }

      if (entry.kind == "LLM") {
        val inspection = GgufModelInspector.inspectGguf(partFile)
        if (!inspection.isValidGguf) {
          partFile.delete()
          error(inspection.errorReason ?: "ملف GGUF التنزيلي غير صالح.")
        }
      }

      if (destFile.exists()) destFile.delete()
      if (!partFile.renameTo(destFile)) {
        partFile.copyTo(destFile, overwrite = true)
        partFile.delete()
      }

      val sha = GgufModelInspector.computeSha256(destFile)
      val updated = entry.copy(
        localPath = destFile.absolutePath,
        sizeBytes = destFile.length(),
        sha256 = sha,
        isDownloaded = true,
        isActive = true,
        updatedAtMillis = System.currentTimeMillis()
      )
      dao.upsertModel(updated)
      dao.setActiveModelForKind(entry.kind, entry.modelId)
      _downloadProgress.value = null
      updated
    }.onFailure { err ->
      if (err is CancellationException) {
        _downloadProgress.value = null
        throw err
      }
      _downloadProgress.value = null
    }
  }

  suspend fun activateModel(modelId: String): Result<VoiceModelRegistryEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val entry = dao.getModelById(modelId) ?: error("النموذج غير موجود.")
      require(entry.isDownloaded || entry.sizeBytes == 0L) {
        "يرجى تنزيل النموذج محلياً أولاً قبل تفعيله."
      }
      if (entry.kind == "LLM" && entry.localPath.isNotBlank()) {
        val file = File(entry.localPath)
        val inspection = GgufModelInspector.inspectGguf(file)
        require(inspection.isValidGguf) { inspection.errorReason ?: "ملف GGUF تالف." }
      }
      dao.setActiveModelForKind(entry.kind, entry.modelId)
      entry.copy(isActive = true, updatedAtMillis = System.currentTimeMillis())
    }
  }

  suspend fun deleteModel(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val entry = dao.getModelById(modelId) ?: return@runCatching
      if (entry.sizeBytes == 0L) return@runCatching
      if (entry.localPath.isNotBlank()) {
        runCatching { File(entry.localPath).delete() }
      }
      val fallbackId = if (entry.kind == "ASR") "builtin_arabic_asr" else "builtin_rule_hybrid"
      dao.upsertModel(
        entry.copy(
          localPath = "",
          sha256 = "",
          isDownloaded = false,
          isActive = false,
          updatedAtMillis = System.currentTimeMillis()
        )
      )
      dao.setActiveModelForKind(entry.kind, fallbackId)
    }
  }

  fun cancelActiveDownload() {
    activeDownloadJob?.cancel()
    activeDownloadJob = null
    _downloadProgress.value = null
  }
}
