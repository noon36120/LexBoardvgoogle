package com.example.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import dev.ffmpegkit.whisper.Whisper
import dev.ffmpegkit.whisper.WhisperConfig
import dev.ffmpegkit.whisper.WhisperModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Real on-device Whisper.cpp transcription engine backed by dev.ffmpegkit-maintained:whisper-android.
 * Captures 16 kHz mono 16-bit PCM WAV via AudioRecord, runs Whisper.transcribe() on Dispatchers.IO,
 * and deletes the temporary WAV file immediately after transcription (local-first privacy).
 */
class WhisperCppEngine(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val modelMutex = Mutex()

  private var cachedModel: WhisperModel? = null
  private var cachedModelPath: String? = null

  @Volatile
  private var isRecording: Boolean = false
  @Volatile
  private var cancelled: Boolean = false
  private var activeJob: Job? = null

  private val nativeSupported: Boolean by lazy {
    val isArm64 = Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }
    if (!isArm64) return@lazy false
    runCatching {
      Whisper.getSystemInfo().isNotEmpty()
    }.getOrDefault(false)
  }

  fun isNativeRuntimeAvailable(): Boolean = nativeSupported

  fun isActive(): Boolean = isRecording || activeJob?.isActive == true

  @SuppressLint("MissingPermission")
  fun startRecordingAndTranscribe(
    modelPath: String,
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    onPartial: (String) -> Unit,
    onRmsChanged: (Float) -> Unit,
    onProcessing: () -> Unit,
    onFinal: (text: String, processingTimeMs: Long) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (!isNativeRuntimeAvailable()) {
      onError("Ce processeur ne prend pas en charge le binaire whisper.cpp (arm64-v8a requis).")
      return
    }
    val modelFile = File(modelPath)
    if (!modelFile.exists() || !modelFile.isFile || modelFile.length() == 0L) {
      onError("Fichier modèle Whisper introuvable sur l'appareil.")
      return
    }

    cancel()
    cancelled = false
    isRecording = true

    val wavFile = File(appContext.cacheDir, "lexboard_whisper_input.wav")
    activeJob = scope.launch {
      var audioRecord: AudioRecord? = null
      var recordedBytes = 0L

      try {
        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
          .coerceAtLeast(4096)
        val bufferSize = minBuf * 2

        audioRecord = runCatching {
          AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            channelConfig,
            encoding,
            bufferSize,
          ).takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: AudioRecord(
              MediaRecorder.AudioSource.MIC,
              sampleRate,
              channelConfig,
              encoding,
              bufferSize,
            )
        }.getOrNull()

        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
          withContext(Dispatchers.Main) {
            onError("Impossible d'accéder au microphone pour Whisper.cpp.")
          }
          return@launch
        }

        if (wavFile.exists()) wavFile.delete()
        val pcmBuffer = ShortArray(minBuf / 2)
        val byteBuffer = ByteArray(pcmBuffer.size * 2)
        val startedAt = System.currentTimeMillis()
        var lastUiTick = 0L

        FileOutputStream(wavFile).use { out ->
          // Reserve 44-byte RIFF/WAVE header
          out.write(ByteArray(44))
          audioRecord.startRecording()

          while (isActive && isRecording && !cancelled) {
            val read = audioRecord.read(pcmBuffer, 0, pcmBuffer.size)
            if (read > 0) {
              var sumSquares = 0.0
              for (i in 0 until read) {
                val sample = pcmBuffer[i]
                sumSquares += sample.toDouble() * sample.toDouble()
                byteBuffer[i * 2] = (sample.toInt() and 0xFF).toByte()
                byteBuffer[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
              }
              out.write(byteBuffer, 0, read * 2)
              recordedBytes += read * 2L

              val now = System.currentTimeMillis()
              if (now - lastUiTick >= 120L) {
                lastUiTick = now
                val rms = sqrt(sumSquares / read.toDouble())
                val db = if (rms > 1.0) (20.0 * log10(rms / 32768.0) + 60.0).toFloat() else 0f
                val elapsedSec = ((now - startedAt) / 1000L).toInt()
                val timerText = if (elapsedSec >= 60) {
                  val mins = elapsedSec / 60
                  val secs = elapsedSec % 60
                  "%02d:%02d".format(mins, secs)
                } else {
                  "$elapsedSec s"
                }
                withContext(Dispatchers.Main) {
                  onRmsChanged(db.coerceIn(0f, 12f))
                  onPartial("Enregistrement Whisper ($timerText) — arrêt manuel uniquement.")
                }
              }
            }
          }
        }

        runCatching { audioRecord.stop() }
        runCatching { audioRecord.release() }
        audioRecord = null

        if (cancelled) return@launch
        if (recordedBytes < sampleRate / 2L) { // < 0.25s audio
          withContext(Dispatchers.Main) {
            onError("Enregistrement trop court pour Whisper.cpp.")
          }
          return@launch
        }

        writeWavHeader(wavFile, recordedBytes, sampleRate, 1, 16)

        withContext(Dispatchers.Main) { onProcessing() }

        val model = getOrLoadModel(modelFile.absolutePath)
        val langCode = when (languageMode) {
          LanguageMode.FRENCH -> "fr"
          LanguageMode.ENGLISH -> "en"
          LanguageMode.BILINGUAL -> "auto"
        }
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
        val config = WhisperConfig(
          language = langCode,
          translate = false,
          threads = threads,
          maxSegmentLength = 0,
          printTimestamps = false,
        )

        val result = Whisper.transcribe(model, wavFile.absolutePath, config)
        val text = result.text.trim()
        val durationMs = result.processingTimeMs

        if (cancelled) return@launch
        withContext(Dispatchers.Main) {
          if (text.isEmpty()) {
            onError("Whisper.cpp n'a détecté aucune parole exploitable.")
          } else {
            onFinal(text, durationMs)
          }
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (err: Throwable) {
        if (!cancelled) {
          withContext(Dispatchers.Main) {
            onError(err.localizedMessage ?: "Erreur lors de la transcription Whisper.cpp.")
          }
        }
      } finally {
        isRecording = false
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        // Privacy-first: always delete temporary recording file immediately
        runCatching { if (wavFile.exists()) wavFile.delete() }
      }
    }
  }

  fun stopRecording() {
    isRecording = false
  }

  fun cancel() {
    cancelled = true
    isRecording = false
    activeJob?.cancel()
    activeJob = null
  }

  fun unloadModel() {
    scope.launch {
      modelMutex.withLock {
        cachedModel?.let { model ->
          runCatching { Whisper.releaseModel(model) }
        }
        cachedModel = null
        cachedModelPath = null
      }
    }
  }

  fun release() {
    cancel()
    modelMutex.tryLock().let { locked ->
      if (locked) {
        try {
          cachedModel?.let { runCatching { Whisper.releaseModel(it) } }
          cachedModel = null
          cachedModelPath = null
        } finally {
          modelMutex.unlock()
        }
      }
    }
    scope.cancel()
  }

  private suspend fun getOrLoadModel(modelPath: String): WhisperModel = modelMutex.withLock {
    val existing = cachedModel
    if (existing != null && cachedModelPath == modelPath && existing.isValid) {
      return@withLock existing
    }
    existing?.let { runCatching { Whisper.releaseModel(it) } }
    cachedModel = null
    cachedModelPath = null

    val loaded = Whisper.loadModel(appContext, modelPath)
    cachedModel = loaded
    cachedModelPath = modelPath
    loaded
  }

  private fun writeWavHeader(
    wavFile: File,
    pcmDataBytes: Long,
    sampleRate: Int,
    channels: Int,
    bitsPerSample: Int,
  ) {
    val totalDataLen = pcmDataBytes + 36L
    val byteRate = (sampleRate * channels * bitsPerSample / 8).toLong()
    val blockAlign = (channels * bitsPerSample / 8).toShort()
    val header = ByteArray(44)

    // RIFF chunk
    header[0] = 'R'.code.toByte()
    header[1] = 'I'.code.toByte()
    header[2] = 'F'.code.toByte()
    header[3] = 'F'.code.toByte()
    writeIntLE(header, 4, totalDataLen.toInt())
    header[8] = 'W'.code.toByte()
    header[9] = 'A'.code.toByte()
    header[10] = 'V'.code.toByte()
    header[11] = 'E'.code.toByte()
    // fmt subchunk
    header[12] = 'f'.code.toByte()
    header[13] = 'm'.code.toByte()
    header[14] = 't'.code.toByte()
    header[15] = ' '.code.toByte()
    writeIntLE(header, 16, 16) // PCM subchunk size
    writeShortLE(header, 20, 1) // AudioFormat = PCM
    writeShortLE(header, 22, channels.toShort())
    writeIntLE(header, 24, sampleRate)
    writeIntLE(header, 28, byteRate.toInt())
    writeShortLE(header, 32, blockAlign)
    writeShortLE(header, 34, bitsPerSample.toShort())
    // data subchunk
    header[36] = 'd'.code.toByte()
    header[37] = 'a'.code.toByte()
    header[38] = 't'.code.toByte()
    header[39] = 'a'.code.toByte()
    writeIntLE(header, 40, pcmDataBytes.toInt())

    RandomAccessFile(wavFile, "rw").use { raf ->
      raf.seek(0)
      raf.write(header)
    }
  }

  private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
    buf[offset] = (value and 0xFF).toByte()
    buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
    buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
  }

  private fun writeShortLE(buf: ByteArray, offset: Int, value: Short) {
    buf[offset] = (value.toInt() and 0xFF).toByte()
    buf[offset + 1] = ((value.toInt() shr 8) and 0xFF).toByte()
  }
}
