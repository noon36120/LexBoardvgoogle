package com.example.voice

import android.content.Context
import com.example.data.MemoryMonitor
import com.example.model.LexBoardSettings
import com.example.model.MemorySnapshot
import com.example.model.VoiceEngineDescriptor
import com.example.model.VoiceOperationMode

/**
 * Manages interchangeable local & remote speech engines with memory-aware selection
 * tuned for Galaxy Tab S7+ (6 GB RAM) and strict privacy consent gates.
 */
class VoiceEngineManager(
  context: Context,
  private val memoryMonitor: MemoryMonitor = MemoryMonitor(context),
  val modelRepository: VoiceModelRepository = VoiceModelRepository(context.applicationContext),
) {
  val androidSpeechEngine = AndroidSpeechRecognizerEngine(context.applicationContext)
  val whisperEngine = WhisperCppEngine(context.applicationContext)

  fun bestWhisperModelPath(preferredFileName: String? = null): String? {
    val models = modelRepository.installedForEngine("whisper_cpp")
    if (models.isEmpty()) return null
    val picked = preferredFileName?.let { target -> models.firstOrNull { it.fileName == target } }
    return (picked ?: models.first()).absolutePath
  }

  fun availableEngines(settings: LexBoardSettings): List<VoiceEngineDescriptor> {
    val memory = memoryMonitor.snapshot()
    val whisperRam = when (settings.whisperModelTier) {
      "Base" -> 520
      "Small" -> 1150
      else -> 280
    }
    val smallTooHeavy = settings.whisperModelTier == "Small" && memory.availableRamMb < 2600
    val whisperModels = modelRepository.installedForEngine("whisper_cpp")
    val voskModels = modelRepository.installedForEngine("vosk_local")
    val sherpaModels = modelRepository.installedForEngine("sherpa_onnx")
    val whisperNativeReady = whisperEngine.isNativeRuntimeAvailable()
    val whisperReady = whisperNativeReady && whisperModels.isNotEmpty() && !smallTooHeavy

    return listOf(
      androidSpeechEngine.descriptor,
      VoiceEngineDescriptor(
        id = "whisper_cpp",
        name = "Whisper.cpp (${settings.whisperModelTier})",
        subtitle = "Moteur local multilingue FR/EN quantifié (whisper.cpp natif)",
        isLocal = true,
        isInstalled = whisperReady,
        supportsOffline = true,
        estimatedRamMb = whisperRam,
        frenchQuality = if (settings.whisperModelTier == "Small") "Très bonne" else "Bonne",
        englishQuality = "Très bonne",
        bilingualQuality = "Excellente (code-switching)",
        speedLabel = when (settings.whisperModelTier) {
          "Tiny" -> "Rapide"
          "Base" -> "Moyenne"
          else -> "Lente"
        },
        batteryLabel = when (settings.whisperModelTier) {
          "Tiny" -> "Modérée"
          else -> "Élevée"
        },
        privacyLabel = "100 % local",
        isFree = true,
        statusNote = when {
          !whisperNativeReady ->
            "Binaire whisper.cpp arm64-v8a non compatible avec ce processeur — Android SpeechRecognizer reste disponible."
          smallTooHeavy ->
            "Modèle Small bloqué par garde mémoire (${memory.availableRamMb} Mo libres). Choisissez Tiny ou Base."
          whisperModels.isNotEmpty() -> {
            val latest = whisperModels.first()
            "Prêt en local : ${latest.fileName} (${"%.1f".format(latest.sizeMb)} Mo · SHA-256 ${latest.sha256Short}…) — moteur whisper.cpp arm64-v8a intégré."
          }
          else ->
            "Moteur whisper.cpp intégré — téléchargez ou importez un fichier .bin ci-dessous."
        },
        modelTier = settings.whisperModelTier,
      ),
      VoiceEngineDescriptor(
        id = "vosk_local",
        name = "Vosk Local",
        subtitle = "Reconnaissance hors ligne légère et faible latence",
        isLocal = true,
        isInstalled = false,
        supportsOffline = true,
        estimatedRamMb = 180,
        frenchQuality = "Correcte",
        englishQuality = "Bonne",
        bilingualQuality = "Limitée (1 langue par modèle)",
        speedLabel = "Très rapide",
        batteryLabel = "Faible",
        privacyLabel = "100 % local",
        isFree = true,
        statusNote = if (voskModels.isNotEmpty()) {
          val latest = voskModels.first()
          "Modèle présent : ${latest.fileName} (${"%.1f".format(latest.sizeMb)} Mo). SDK natif Vosk non encore intégré."
        } else {
          "Aucun modèle installé. Importez une archive .zip Vosk ou téléchargez-la ci-dessous."
        },
      ),
      VoiceEngineDescriptor(
        id = "sherpa_onnx",
        name = "sherpa-onnx",
        subtitle = "Pipeline ONNX local évolutif (streaming)",
        isLocal = true,
        isInstalled = false,
        supportsOffline = true,
        estimatedRamMb = 310,
        frenchQuality = "Bonne",
        englishQuality = "Très bonne",
        bilingualQuality = "Bonne",
        speedLabel = "Rapide",
        batteryLabel = "Modérée",
        privacyLabel = "100 % local",
        isFree = true,
        statusNote = if (sherpaModels.isNotEmpty()) {
          val latest = sherpaModels.first()
          "Modèle présent : ${latest.fileName} (${"%.1f".format(latest.sizeMb)} Mo). Bibliothèque ONNX Runtime non encore intégrée."
        } else {
          "Aucun modèle installé. Importez un fichier .onnx/.tar.bz2 ou téléchargez le bundle ci-dessous."
        },
      ),
      VoiceEngineDescriptor(
        id = "remote_guarded",
        name = "Service distant (désactivé par défaut)",
        subtitle = "Traitement en ligne soumis à consentement explicite",
        isLocal = false,
        isInstalled = false,
        supportsOffline = false,
        estimatedRamMb = 25,
        frenchQuality = "Élevée",
        englishQuality = "Élevée",
        bilingualQuality = "Élevée",
        speedLabel = "Dépend du réseau",
        batteryLabel = "Faible",
        privacyLabel = "Audio transmis à un serveur",
        isFree = true,
        statusNote = if (settings.localOnlyPrivacy) {
          "Bloqué par le mode « Local uniquement »."
        } else if (!settings.remoteAudioConsentGranted) {
          "Consentement explicite requis avant toute transmission audio."
        } else {
          "Aucun fournisseur distant payant configuré (gratuité prioritaire)."
        },
      ),
    )
  }

  fun resolveActiveEngine(settings: LexBoardSettings): Pair<VoiceEngineDescriptor, MemorySnapshot> {
    val memory = memoryMonitor.snapshot()
    val engines = availableEngines(settings)
    val preferred = engines.firstOrNull { it.id == settings.selectedVoiceEngineId } ?: engines.first()

    val resolved = when (settings.voiceOperationMode) {
      VoiceOperationMode.LOCAL -> if (preferred.isLocal && preferred.isInstalled) preferred else engines.first()
      VoiceOperationMode.ONLINE -> {
        if (!settings.localOnlyPrivacy && settings.remoteAudioConsentGranted) {
          engines.firstOrNull { !it.isLocal } ?: engines.first()
        } else {
          engines.first()
        }
      }
      VoiceOperationMode.HYBRID -> if (preferred.isLocal && preferred.isInstalled) preferred else engines.first()
      VoiceOperationMode.AUTO -> {
        val localReady = engines.filter { it.isLocal && it.isInstalled }
        when {
          memory.lowMemory -> localReady.minByOrNull { it.estimatedRamMb } ?: engines.first()
          preferred.isLocal && preferred.isInstalled -> preferred
          else -> localReady.firstOrNull() ?: engines.first()
        }
      }
    }
    return resolved to memory
  }

  fun canUseRemoteAudio(settings: LexBoardSettings): Boolean =
    !settings.localOnlyPrivacy && settings.remoteAudioConsentGranted && memoryMonitor.isInternetAvailable()

  fun releaseAll() {
    androidSpeechEngine.release()
    whisperEngine.release()
  }
}
