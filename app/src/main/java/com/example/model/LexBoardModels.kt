package com.example.model

enum class LanguageMode(
  val code: String,
  val spaceLabel: String,
  val shortLabel: String,
  val description: String,
) {
  FRENCH(
    code = "fr",
    spaceLabel = "Français (FR)",
    shortLabel = "FR",
    description = "Français principal, accords et ponctuation française.",
  ),
  ENGLISH(
    code = "en",
    spaceLabel = "English (EN)",
    shortLabel = "EN",
    description = "Anglais principal avec variante UK ou US.",
  ),
  BILINGUAL(
    code = "fr+en",
    spaceLabel = "Français + English",
    shortLabel = "FR+EN",
    description = "Saisie bilingue simultanée sans traduire ni altérer les termes techniques.",
  );

  fun next(): LanguageMode =
    when (this) {
      FRENCH -> ENGLISH
      ENGLISH -> BILINGUAL
      BILINGUAL -> FRENCH
    }

  fun displaySpaceLabel(englishVariant: EnglishVariant): String =
    when (this) {
      FRENCH -> "Français (FR)"
      ENGLISH -> "English (${englishVariant.code.uppercase()})"
      BILINGUAL -> "Français + English"
    }
}

enum class EnglishVariant(
  val code: String,
  val label: String,
  val localeTag: String,
  val example: String,
) {
  UK("uk", "English UK", "en-GB", "colour, organise, centre"),
  US("us", "English US", "en-US", "color, organize, center"),
}

enum class VoiceOperationMode(
  val label: String,
  val shortLabel: String,
  val summary: String,
  val requiresConsent: Boolean,
) {
  LOCAL(
    label = "Entièrement local",
    shortLabel = "Local",
    summary = "Traitement sur l'appareil uniquement. Aucun audio transmis.",
    requiresConsent = false,
  ),
  ONLINE(
    label = "En ligne",
    shortLabel = "En ligne",
    summary = "Service distant. Connexion requise et consentement explicite obligatoire.",
    requiresConsent = true,
  ),
  HYBRID(
    label = "Hybride (local puis accord)",
    shortLabel = "Hybride",
    summary = "Dictée locale prioritaire ; passage en ligne uniquement sur validation.",
    requiresConsent = true,
  ),
  AUTO(
    label = "Automatique intelligent",
    shortLabel = "Auto",
    summary = "Sélectionne le moteur selon la RAM libre, le mode hors ligne et la langue.",
    requiresConsent = false,
  ),
}

enum class PostDictationMode(
  val label: String,
  val description: String,
) {
  RAW("Transcription brute", "Aucune modification du texte reconnu."),
  PUNCTUATED("Avec ponctuation", "Ajoute la ponctuation et les espaces typographiques."),
  CORRECTED("Corrigée", "Orthographe, accords et variantes UK/US sans toucher aux termes techniques."),
  FORMATTED("Corrigée et mise en forme", "Majuscules, ponctuation, répétitions et paragraphes."),
}

enum class WritingProfile(
  val label: String,
  val description: String,
) {
  CONVERSATION("Conversation", "Naturel et rapide, suggestions légères."),
  PROFESSIONAL("Professionnel", "Ton soigné, grammaire et accords stricts."),
  TECHNICAL("Technique / Code", "Protection renforcée des fichiers, identifiants et commandes."),
  LITERARY("Littéraire", "Typographie française soignée et détection des répétitions."),
  ADMINISTRATIVE("Administratif", "Orthographe formelle et ponctuation complète."),
}

enum class ShiftState {
  OFF,
  ON,
  CAPS_LOCK,
}

enum class KeyboardLayer {
  ALPHA,
  SYMBOLS_1,
  SYMBOLS_2,
}

enum class KeyboardPanel {
  NONE,
  CLIPBOARD,
  TOOLS,
  LAYOUT,
  WRITING,
  DICTATION,
  MORE_MENU,
}

enum class DetectedTokenLanguage(val label: String) {
  FRENCH("FR"),
  ENGLISH("EN"),
  TECHNICAL("TECH"),
  NEUTRAL("•"),
}

data class AnalyzedToken(
  val text: String,
  val language: DetectedTokenLanguage,
  val isProtected: Boolean,
  val reason: String? = null,
)

data class CorrectionSuggestion(
  val original: String,
  val replacement: String,
  val reason: String,
  val category: String,
  val startIndex: Int,
  val endIndex: Int,
)

data class CorrectionReport(
  val originalText: String,
  val processedText: String,
  val tokens: List<AnalyzedToken>,
  val suggestions: List<CorrectionSuggestion>,
  val protectedCount: Int,
  val dominantLanguage: DetectedTokenLanguage,
)

data class ClipboardEntry(
  val id: String,
  val text: String,
  val timestampMillis: Long,
  val isPinned: Boolean = false,
)

data class VoiceEngineDescriptor(
  val id: String,
  val name: String,
  val subtitle: String,
  val isLocal: Boolean,
  val isInstalled: Boolean,
  val supportsOffline: Boolean,
  val estimatedRamMb: Int,
  val frenchQuality: String,
  val englishQuality: String,
  val bilingualQuality: String,
  val speedLabel: String,
  val batteryLabel: String,
  val privacyLabel: String,
  val isFree: Boolean,
  val statusNote: String,
  val modelTier: String? = null,
)

data class EngineBenchmarkResult(
  val engineId: String,
  val engineName: String,
  val transcript: String,
  val durationMs: Long,
  val estimatedRamMb: Int,
  val offlineReady: Boolean,
  val accuracyNote: String,
  val isLiveResult: Boolean,
)

data class MemorySnapshot(
  val totalRamMb: Long,
  val availableRamMb: Long,
  val lowMemory: Boolean,
  val activeModelRamMb: Int,
  val recommendedWhisperTier: String,
) {
  val usedRamMb: Long get() = (totalRamMb - availableRamMb).coerceAtLeast(0L)
  val usedFraction: Float get() = if (totalRamMb > 0) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class LexBoardSettings(
  val languageMode: LanguageMode = LanguageMode.FRENCH,
  val englishVariant: EnglishVariant = EnglishVariant.UK,
  val voiceOperationMode: VoiceOperationMode = VoiceOperationMode.LOCAL,
  val selectedVoiceEngineId: String = "android_speech",
  val whisperModelTier: String = "Tiny",
  val postDictationMode: PostDictationMode = PostDictationMode.CORRECTED,
  val writingProfile: WritingProfile = WritingProfile.TECHNICAL,
  val localOnlyPrivacy: Boolean = true,
  val remoteAudioConsentGranted: Boolean = false,
  val protectTechnicalTerms: Boolean = true,
  val showUndoInToolbar: Boolean = true,
  val hapticFeedback: Boolean = true,
  val keyHeightScale: Float = 1.0f,
  val keySpacingDp: Int = 5,
  val clipboardHistoryEnabled: Boolean = true,
  val clipboardRetentionCount: Int = 20,
  val autoUnloadModelsOnLowRam: Boolean = true,
  val resourceSaverMode: Boolean = false,
  val userDictionary: Set<String> = DEFAULT_USER_TERMS,
  val protectedTerms: Set<String> = DEFAULT_PROTECTED_TERMS,
  val enableFuzzyVoiceCorrection: Boolean = true,
  val voiceAliases: Map<String, String> = DEFAULT_VOICE_ALIASES,
) {
  companion object {
    val DEFAULT_USER_TERMS = setOf(
      "LexBoard",
      "AZERTY",
      "Galaxy Tab S7+",
      "SM-T970",
      "bilingue",
      "dictée",
    )

    val DEFAULT_PROTECTED_TERMS = setOf(
      "BilingualKeyboardService.kt",
      "build.gradle.kts",
      "Ctrl+Shift+Z",
      "GitHub Actions",
      "Gradle",
      "LexBoardImeService",
      "README",
      "Whisper.cpp",
      "sherpa-onnx",
      "SpeechRecognizer",
      "Jetpack Compose",
      "InputMethodService",
      "versionCode",
      "versionName",
    )

    val DEFAULT_VOICE_ALIASES = linkedMapOf(
      "gradol" to "Gradle",
      "ragme" to "README",
      "lex bord" to "LexBoard",
    )
  }
}

sealed interface VoiceUiState {
  data object Idle : VoiceUiState
  data class Listening(
    val engineName: String,
    val isLocal: Boolean,
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val elapsedSeconds: Int = 0,
  ) : VoiceUiState
  data class Processing(val engineName: String, val rawText: String) : VoiceUiState
  data class Result(
    val engineName: String,
    val rawText: String,
    val processedText: String,
    val isLocal: Boolean,
    val suggestRemoteFallback: Boolean = false,
    val processingTimeMs: Long? = null,
  ) : VoiceUiState
  data class Error(
    val message: String,
    val needsMicPermission: Boolean = false,
    val needsOnlineConsent: Boolean = false,
  ) : VoiceUiState
}

enum class VoiceTrainingMode(
  val label: String,
  val hint: String,
) {
  ISOLATED_WORD(
    label = "Mot isolé",
    hint = "Prononcez le mot plusieurs fois, prise par prise ou séparé par des pauses.",
  ),
  PHRASE_EXTRACT(
    label = "Phrase → mot",
    hint = "Lisez la phrase naturellement : LexBoard extrait ce qui a été entendu à la place du mot cible.",
  ),
  FULL_PHRASE(
    label = "Phrase complète",
    hint = "Prononcez la phrase entière : tout ce qui est entendu sera remplacé par la phrase cible.",
  ),
}

data class VoiceTrainingTake(
  val id: String,
  val heardNormalized: String,
  val rawTranscript: String,
  val count: Int = 1,
  val selected: Boolean = true,
)

data class VoiceTrainingState(
  val isOpen: Boolean = false,
  val targetTerm: String = "",
  val mode: VoiceTrainingMode = VoiceTrainingMode.ISOLATED_WORD,
  val promptSentence: String = "",
  val suggestedPrompts: List<String> = emptyList(),
  val lastFullTranscript: String = "",
  val isListening: Boolean = false,
  val isProcessing: Boolean = false,
  val statusMessage: String = "",
  val engineLabel: String = "",
  val errorMessage: String? = null,
  val takes: List<VoiceTrainingTake> = emptyList(),
  val alsoProtectTarget: Boolean = true,
  val rmsDb: Float = 0f,
)

data class VoiceModelPreset(
  val id: String,
  val engineId: String,
  val displayName: String,
  val fileName: String,
  val downloadUrl: String?,
  val approxSizeMb: Int,
  val estimatedRamMb: Int,
  val languagesLabel: String,
  val notes: String,
  val acceptedExtensions: List<String>,
)

data class InstalledVoiceModel(
  val engineId: String,
  val presetId: String?,
  val fileName: String,
  val sizeBytes: Long,
  val sha256Short: String,
  val absolutePath: String,
  val importedAtMillis: Long,
) {
  val sizeMb: Double get() = sizeBytes / (1024.0 * 1024.0)
}

sealed interface ModelDownloadState {
  data object Idle : ModelDownloadState
  data class Downloading(
    val presetId: String,
    val progressFraction: Float?,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : ModelDownloadState
  data class Importing(val engineId: String, val fileName: String) : ModelDownloadState
  data class Success(val message: String) : ModelDownloadState
  data class Error(val message: String) : ModelDownloadState
}

