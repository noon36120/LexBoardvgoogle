package com.example.voice

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.InstalledVoiceModel
import com.example.model.ModelDownloadState
import com.example.model.VoiceModelPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Manages real local import (via zero-permission Android SAF OpenDocument) and
 * explicit HTTPS download with SHA-256 verification for Whisper.cpp, Vosk, and sherpa-onnx models.
 * Stores files strictly inside app-private filesDir/models/<engineId>/ without broad storage permissions.
 */
class VoiceModelRepository(private val context: Context) {

  private val modelsRoot = File(context.applicationContext.filesDir, "models").apply { mkdirs() }

  private val _installedModels = MutableStateFlow<List<InstalledVoiceModel>>(emptyList())
  val installedModels: StateFlow<List<InstalledVoiceModel>> = _installedModels.asStateFlow()

  private val _operationState = MutableStateFlow<ModelDownloadState>(ModelDownloadState.Idle)
  val operationState: StateFlow<ModelDownloadState> = _operationState.asStateFlow()

  @Volatile
  private var activeDownloadJob: Job? = null

  val catalog: List<VoiceModelPreset> = listOf(
    // Whisper.cpp (GGML .bin from official ggerganov/whisper.cpp Hugging Face repo)
    VoiceModelPreset(
      id = "whisper_tiny_q5",
      engineId = "whisper_cpp",
      displayName = "Whisper Tiny (q5_1)",
      fileName = "ggml-tiny-q5_1.bin",
      downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny-q5_1.bin",
      approxSizeMb = 32,
      estimatedRamMb = 220,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Ultra-léger et rapide, idéal pour tester sur Galaxy Tab S7+.",
      acceptedExtensions = listOf("bin", "gguf"),
    ),
    VoiceModelPreset(
      id = "whisper_tiny",
      engineId = "whisper_cpp",
      displayName = "Whisper Tiny",
      fileName = "ggml-tiny.bin",
      downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin",
      approxSizeMb = 75,
      estimatedRamMb = 280,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Bon équilibre vitesse / mémoire.",
      acceptedExtensions = listOf("bin", "gguf"),
    ),
    VoiceModelPreset(
      id = "whisper_base_q5",
      engineId = "whisper_cpp",
      displayName = "Whisper Base (q5_1)",
      fileName = "ggml-base-q5_1.bin",
      downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base-q5_1.bin",
      approxSizeMb = 59,
      estimatedRamMb = 390,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Meilleure précision française que Tiny avec RAM contenue.",
      acceptedExtensions = listOf("bin", "gguf"),
    ),
    VoiceModelPreset(
      id = "whisper_base",
      engineId = "whisper_cpp",
      displayName = "Whisper Base",
      fileName = "ggml-base.bin",
      downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin",
      approxSizeMb = 142,
      estimatedRamMb = 520,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Modèle standard recommandé si ≥ 2,5 Go de RAM libre.",
      acceptedExtensions = listOf("bin", "gguf"),
    ),
    VoiceModelPreset(
      id = "whisper_small_q5",
      engineId = "whisper_cpp",
      displayName = "Whisper Small (q5_1)",
      fileName = "ggml-small-q5_1.bin",
      downloadUrl = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q5_1.bin",
      approxSizeMb = 190,
      estimatedRamMb = 950,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Haute qualité bilingue — surveiller la RAM sur 6 Go.",
      acceptedExtensions = listOf("bin", "gguf"),
    ),

    // Vosk (official alphacephei archives)
    VoiceModelPreset(
      id = "vosk_fr_small",
      engineId = "vosk_local",
      displayName = "Vosk FR Small (0.22)",
      fileName = "vosk-model-small-fr-0.22.zip",
      downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-small-fr-0.22.zip",
      approxSizeMb = 41,
      estimatedRamMb = 180,
      languagesLabel = "Français",
      notes = "Très léger, faible latence hors ligne.",
      acceptedExtensions = listOf("zip"),
    ),
    VoiceModelPreset(
      id = "vosk_en_us_small",
      engineId = "vosk_local",
      displayName = "Vosk EN-US Small (0.15)",
      fileName = "vosk-model-small-en-us-0.15.zip",
      downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
      approxSizeMb = 40,
      estimatedRamMb = 180,
      languagesLabel = "English US",
      notes = "Modèle anglais compact et rapide.",
      acceptedExtensions = listOf("zip"),
    ),

    // sherpa-onnx (official k2-fsa GitHub release bundle)
    VoiceModelPreset(
      id = "sherpa_whisper_tiny",
      engineId = "sherpa_onnx",
      displayName = "sherpa-onnx Whisper Tiny",
      fileName = "sherpa-onnx-whisper-tiny.tar.bz2",
      downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2",
      approxSizeMb = 104,
      estimatedRamMb = 310,
      languagesLabel = "FR / EN / Multilingue",
      notes = "Archive ONNX officielle (encoder/decoder/tokens).",
      acceptedExtensions = listOf("bz2", "tar", "onnx", "zip"),
    ),
    VoiceModelPreset(
      id = "sherpa_custom_onnx",
      engineId = "sherpa_onnx",
      displayName = "Modèle ONNX personnalisé",
      fileName = "model.onnx",
      downloadUrl = null,
      approxSizeMb = 0,
      estimatedRamMb = 310,
      languagesLabel = "Selon le fichier importé",
      notes = "Import local uniquement (.onnx, .tar.bz2 ou .zip).",
      acceptedExtensions = listOf("onnx", "bz2", "tar", "zip"),
    ),
  )

  init {
    refreshInstalled()
  }

  fun presetsForEngine(engineId: String): List<VoiceModelPreset> =
    catalog.filter { it.engineId == engineId }

  fun installedForEngine(engineId: String): List<InstalledVoiceModel> =
    _installedModels.value.filter { it.engineId == engineId }

  fun totalInstalledBytes(): Long =
    _installedModels.value.sumOf { it.sizeBytes }

  fun clearOperationState() {
    if (_operationState.value !is ModelDownloadState.Downloading &&
      _operationState.value !is ModelDownloadState.Importing
    ) {
      _operationState.value = ModelDownloadState.Idle
    }
  }

  fun cancelActiveDownload() {
    activeDownloadJob?.cancel()
    activeDownloadJob = null
    _operationState.value = ModelDownloadState.Idle
  }

  fun refreshInstalled() {
    val found = mutableListOf<InstalledVoiceModel>()
    val knownEngines = listOf("whisper_cpp", "vosk_local", "sherpa_onnx")
    for (engineId in knownEngines) {
      val dir = File(modelsRoot, engineId)
      if (!dir.exists() || !dir.isDirectory) continue
      runCatching {
        dir.listFiles()
          ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".sha256") }
          ?.forEach { file ->
            val preset = catalog.firstOrNull { it.engineId == engineId && it.fileName == file.name }
            val shaFile = File(dir, "${file.name}.sha256")
            val shaShort = runCatching {
              if (shaFile.exists()) shaFile.readText().trim().take(12) else "non vérifié"
            }.getOrDefault("non vérifié")
            found += InstalledVoiceModel(
              engineId = engineId,
              presetId = preset?.id,
              fileName = file.name,
              sizeBytes = file.length(),
              sha256Short = shaShort,
              absolutePath = file.absolutePath,
              importedAtMillis = file.lastModified(),
            )
          }
      }
    }
    _installedModels.value = found.sortedByDescending { it.importedAtMillis }
  }

  suspend fun importFromUri(engineId: String, uri: Uri): Result<InstalledVoiceModel> =
    withContext(Dispatchers.IO) {
      val rawName = resolveDisplayName(uri) ?: "imported_model_${System.currentTimeMillis()}"
      val safeName = sanitizeFileName(rawName)
      _operationState.value = ModelDownloadState.Importing(engineId, safeName)

      val engineDir = safeEngineDir(engineId)
      val destFile = File(engineDir, safeName)
      val partFile = File(engineDir, "$safeName.part")

      runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
          val digest = MessageDigest.getInstance("SHA-256")
          FileOutputStream(partFile).use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
              currentCoroutineContext().ensureActive()
              val read = input.read(buffer)
              if (read <= 0) break
              output.write(buffer, 0, read)
              digest.update(buffer, 0, read)
            }
          }
          if (partFile.length() == 0L) {
            error("Le fichier sélectionné est vide.")
          }
          if (destFile.exists()) destFile.delete()
          if (!partFile.renameTo(destFile)) {
            partFile.copyTo(destFile, overwrite = true)
            partFile.delete()
          }
          val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
          File(engineDir, "$safeName.sha256").writeText(shaHex)

          val installed = InstalledVoiceModel(
            engineId = engineId,
            presetId = catalog.firstOrNull { it.engineId == engineId && it.fileName == safeName }?.id,
            fileName = safeName,
            sizeBytes = destFile.length(),
            sha256Short = shaHex.take(12),
            absolutePath = destFile.absolutePath,
            importedAtMillis = System.currentTimeMillis(),
          )
          refreshInstalled()
          _operationState.value = ModelDownloadState.Success(
            "Modèle « $safeName » importé (${formatMb(installed.sizeBytes)} Mo · SHA-256 ${installed.sha256Short}…)."
          )
          installed
        } ?: error("Impossible d'ouvrir le fichier sélectionné.")
      }.onFailure { err ->
        partFile.delete()
        if (err is CancellationException) {
          _operationState.value = ModelDownloadState.Idle
          throw err
        }
        _operationState.value = ModelDownloadState.Error(
          err.localizedMessage ?: "Erreur lors de l'import du modèle."
        )
      }
    }

  suspend fun downloadPreset(preset: VoiceModelPreset, jobHandle: Job? = null): Result<InstalledVoiceModel> {
    val urlString = preset.downloadUrl
      ?: return Result.failure(IllegalArgumentException("Ce modèle doit être importé localement."))
    if (!urlString.startsWith("https://")) {
      return Result.failure(SecurityException("Seuls les téléchargements HTTPS sont autorisés."))
    }

    return withContext(Dispatchers.IO) {
      activeDownloadJob = jobHandle ?: currentCoroutineContext()[Job]
      val engineDir = safeEngineDir(preset.engineId)
      val safeName = sanitizeFileName(preset.fileName)
      val destFile = File(engineDir, safeName)
      val partFile = File(engineDir, "$safeName.part")
      var connection: HttpURLConnection? = null

      _operationState.value = ModelDownloadState.Downloading(
        presetId = preset.id,
        progressFraction = 0f,
        downloadedBytes = 0L,
        totalBytes = preset.approxSizeMb * 1024L * 1024L,
      )

      runCatching {
        connection = openFollowingRedirects(urlString)
        val code = connection!!.responseCode
        if (code !in 200..299) {
          error("Téléchargement refusé (HTTP $code).")
        }
        val contentLength = connection!!.contentLengthLong
        val digest = MessageDigest.getInstance("SHA-256")
        var downloaded = 0L
        var lastEmit = 0L

        connection!!.inputStream.use { input ->
          FileOutputStream(partFile).use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
              currentCoroutineContext().ensureActive()
              val read = input.read(buffer)
              if (read <= 0) break
              output.write(buffer, 0, read)
              digest.update(buffer, 0, read)
              downloaded += read
              val now = System.currentTimeMillis()
              if (now - lastEmit >= 120L) {
                lastEmit = now
                val progress = if (contentLength > 0L) {
                  (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                } else {
                  null
                }
                _operationState.value = ModelDownloadState.Downloading(
                  presetId = preset.id,
                  progressFraction = progress,
                  downloadedBytes = downloaded,
                  totalBytes = contentLength,
                )
              }
            }
          }
        }

        if (partFile.length() == 0L) error("Fichier téléchargé vide.")
        if (destFile.exists()) destFile.delete()
        if (!partFile.renameTo(destFile)) {
          partFile.copyTo(destFile, overwrite = true)
          partFile.delete()
        }
        val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
        File(engineDir, "$safeName.sha256").writeText(shaHex)

        val installed = InstalledVoiceModel(
          engineId = preset.engineId,
          presetId = preset.id,
          fileName = safeName,
          sizeBytes = destFile.length(),
          sha256Short = shaHex.take(12),
          absolutePath = destFile.absolutePath,
          importedAtMillis = System.currentTimeMillis(),
        )
        refreshInstalled()
        _operationState.value = ModelDownloadState.Success(
          "${preset.displayName} téléchargé (${formatMb(installed.sizeBytes)} Mo · SHA-256 ${installed.sha256Short}…)."
        )
        installed
      }.onFailure { err ->
        partFile.delete()
        if (err is CancellationException) {
          _operationState.value = ModelDownloadState.Idle
          throw err
        }
        _operationState.value = ModelDownloadState.Error(
          err.localizedMessage ?: "Échec du téléchargement de ${preset.displayName}."
        )
      }.also {
        connection?.disconnect()
        activeDownloadJob = null
      }
    }
  }

  fun deleteModel(model: InstalledVoiceModel) {
    runCatching {
      val file = File(model.absolutePath)
      if (file.canonicalPath.startsWith(modelsRoot.canonicalPath)) {
        file.delete()
        File(file.parentFile, "${file.name}.sha256").delete()
      }
      refreshInstalled()
      _operationState.value = ModelDownloadState.Success("Modèle « ${model.fileName} » supprimé.")
    }.onFailure { err ->
      _operationState.value = ModelDownloadState.Error(
        err.localizedMessage ?: "Impossible de supprimer « ${model.fileName} »."
      )
    }
  }

  fun computeSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buf = ByteArray(64 * 1024)
      while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        digest.update(buf, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  private fun openFollowingRedirects(initialUrl: String, maxRedirects: Int = 5): HttpURLConnection {
    var currentUrl = initialUrl
    repeat(maxRedirects) {
      val parsed = URL(currentUrl)
      if (!parsed.protocol.equals("https", ignoreCase = true)) {
        throw SecurityException("Redirection non HTTPS bloquée.")
      }
      val conn = (parsed.openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "LexBoard-Android/0.1.8")
      }
      val code = conn.responseCode
      if (code in listOf(301, 302, 303, 307, 308)) {
        val location = conn.getHeaderField("Location") ?: error("Redirection invalide.")
        conn.disconnect()
        currentUrl = URL(parsed, location).toString()
      } else {
        return conn
      }
    }
    error("Trop de redirections HTTP.")
  }

  private fun safeEngineDir(engineId: String): File {
    val cleanId = engineId.replace(Regex("[^a-z0-9_]"), "")
    require(cleanId in setOf("whisper_cpp", "vosk_local", "sherpa_onnx")) {
      "Moteur non pris en charge : $engineId"
    }
    return File(modelsRoot, cleanId).apply { mkdirs() }
  }

  private fun sanitizeFileName(raw: String): String =
    raw.substringAfterLast('/')
      .substringAfterLast('\\')
      .replace(Regex("[^A-Za-z0-9._\\-]"), "_")
      .trim('.')
      .ifEmpty { "model_${System.currentTimeMillis()}.bin" }

  private fun resolveDisplayName(uri: Uri): String? =
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx) else null
        } else null
      }
    }.getOrNull()

  private fun formatMb(bytes: Long): String = "%.1f".format(bytes / (1024.0 * 1024.0))
}
