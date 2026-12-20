package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.VoiceEngineDescriptor

class AndroidSpeechRecognizerEngine(
  context: Context,
) : VoiceRecognitionEngine {

  private val appContext = context.applicationContext
  private val mainHandler = Handler(Looper.getMainLooper())
  private var recognizer: SpeechRecognizer? = null

  private val onDeviceSupported: Boolean
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false)
    } else {
      false
    }

  private fun isRecognitionAvailableSafe(): Boolean =
    runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)

  override val descriptor: VoiceEngineDescriptor
    get() {
      val available = isRecognitionAvailableSafe()
      val onDevice = onDeviceSupported
      return VoiceEngineDescriptor(
        id = "android_speech",
        name = "Android SpeechRecognizer",
        subtitle = if (onDevice) "Service système avec mode hors ligne" else "Service système Android",
        isLocal = onDevice,
        isInstalled = available,
        supportsOffline = onDevice,
        estimatedRamMb = 90,
        frenchQuality = "Bonne",
        englishQuality = "Bonne",
        bilingualQuality = "Variable selon le service installé",
        speedLabel = "Rapide",
        batteryLabel = "Faible",
        privacyLabel = if (onDevice) "Local si pack téléchargé" else "Dépend du fournisseur système",
        isFree = true,
        statusNote = if (available) {
          if (onDevice) "Prêt (reconnaissance locale détectée)." else "Prêt (préférence hors ligne activée)."
        } else {
          "Aucun service SpeechRecognizer détecté sur cet appareil."
        },
      )
    }

  override fun isAvailable(): Boolean = isRecognitionAvailableSafe()

  private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      block()
    } else {
      mainHandler.post(block)
    }
  }

  override fun startListening(
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    preferOffline: Boolean,
    onPartial: (String) -> Unit,
    onRmsChanged: (Float) -> Unit,
    onFinal: (String) -> Unit,
    onError: (String) -> Unit,
  ) {
    runOnMain {
      if (!isAvailable()) {
        onError("Aucun service de reconnaissance vocale Android disponible sur cet appareil.")
        return@runOnMain
      }

      runCatching { recognizer?.destroy() }
      recognizer = null

      val speechRecognizer = runCatching {
        if (preferOffline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && onDeviceSupported) {
          SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
          SpeechRecognizer.createSpeechRecognizer(appContext)
        }
      }.recoverCatching {
        SpeechRecognizer.createSpeechRecognizer(appContext)
      }.getOrElse { err ->
        onError(err.localizedMessage ?: "Impossible d'initialiser la reconnaissance vocale.")
        return@runOnMain
      }

      recognizer = speechRecognizer

      val localeTag = when (languageMode) {
        LanguageMode.FRENCH -> "fr-FR"
        LanguageMode.ENGLISH -> englishVariant.localeTag
        LanguageMode.BILINGUAL -> "fr-FR"
      }

      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
      }

      speechRecognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) {
          runCatching { onRmsChanged(rmsdB) }
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onError(error: Int) {
          val msg = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Erreur d'enregistrement audio."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission microphone requise."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
              "Réseau indisponible pour la reconnaissance en ligne."
            SpeechRecognizer.ERROR_NO_MATCH -> "Aucune parole reconnue."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Le moteur vocal est occupé."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Temps d'écoute écoulé sans parole détectée."
            else -> "Erreur de reconnaissance vocale (code $error)."
          }
          runCatching { onError(msg) }
        }

        override fun onPartialResults(partialResults: Bundle?) {
          val matches = runCatching {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          }.getOrNull()
          val first = matches?.firstOrNull().orEmpty()
          if (first.isNotEmpty()) runCatching { onPartial(first) }
        }

        override fun onResults(results: Bundle?) {
          val matches = runCatching {
            results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          }.getOrNull()
          val text = matches?.firstOrNull().orEmpty()
          runCatching { onFinal(text) }
        }
      })

      runCatching {
        speechRecognizer.startListening(intent)
      }.onFailure { err ->
        onError(err.localizedMessage ?: "Impossible de démarrer la dictée vocale.")
      }
    }
  }

  override fun stopListening() {
    runOnMain { runCatching { recognizer?.stopListening() } }
  }

  override fun cancel() {
    runOnMain { runCatching { recognizer?.cancel() } }
  }

  override fun release() {
    runOnMain {
      runCatching { recognizer?.destroy() }
      recognizer = null
    }
  }
}
