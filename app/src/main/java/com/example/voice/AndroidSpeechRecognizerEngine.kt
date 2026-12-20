package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.VoiceEngineDescriptor

class AndroidSpeechRecognizerEngine(
  private val context: Context,
) : VoiceRecognitionEngine {

  private var recognizer: SpeechRecognizer? = null

  private val onDeviceSupported: Boolean
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
    } else {
      false
    }

  override val descriptor: VoiceEngineDescriptor
    get() = VoiceEngineDescriptor(
      id = "android_speech",
      name = "Android SpeechRecognizer",
      subtitle = if (onDeviceSupported) "Service système avec mode hors ligne" else "Service système Android",
      isLocal = onDeviceSupported,
      isInstalled = SpeechRecognizer.isRecognitionAvailable(context),
      supportsOffline = onDeviceSupported,
      estimatedRamMb = 90,
      frenchQuality = "Bonne",
      englishQuality = "Bonne",
      bilingualQuality = "Variable selon le service installé",
      speedLabel = "Rapide",
      batteryLabel = "Faible",
      privacyLabel = if (onDeviceSupported) "Local si pack téléchargé" else "Dépend du fournisseur système",
      isFree = true,
      statusNote = if (SpeechRecognizer.isRecognitionAvailable(context)) {
        if (onDeviceSupported) "Prêt (reconnaissance locale détectée)." else "Prêt (préférence hors ligne activée)."
      } else {
        "Aucun service SpeechRecognizer détecté sur cet appareil."
      },
    )

  override fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

  override fun startListening(
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    preferOffline: Boolean,
    onPartial: (String) -> Unit,
    onRmsChanged: (Float) -> Unit,
    onFinal: (String) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (!isAvailable()) {
      onError("Aucun service de reconnaissance vocale Android disponible sur cet appareil.")
      return
    }

    release()

    val speechRecognizer = runCatching {
      if (preferOffline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && onDeviceSupported) {
        SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
      } else {
        SpeechRecognizer.createSpeechRecognizer(context)
      }
    }.getOrElse {
      SpeechRecognizer.createSpeechRecognizer(context)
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
      putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    }

    speechRecognizer.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) = Unit
      override fun onBeginningOfSpeech() = Unit
      override fun onRmsChanged(rmsdB: Float) = onRmsChanged(rmsdB)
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
        onError(msg)
      }

      override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val first = matches?.firstOrNull().orEmpty()
        if (first.isNotEmpty()) onPartial(first)
      }

      override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val text = matches?.firstOrNull().orEmpty()
        onFinal(text)
      }
    })

    runCatching {
      speechRecognizer.startListening(intent)
    }.onFailure { err ->
      onError(err.localizedMessage ?: "Impossible de démarrer la dictée vocale.")
    }
  }

  override fun stopListening() {
    runCatching { recognizer?.stopListening() }
  }

  override fun cancel() {
    runCatching { recognizer?.cancel() }
  }

  override fun release() {
    runCatching { recognizer?.destroy() }
    recognizer = null
  }
}
