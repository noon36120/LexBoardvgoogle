package com.example.ui.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClipboardRepository
import com.example.data.LexBoardPreferences
import com.example.data.MemoryMonitor
import com.example.linguistics.LocalCorrectionEngine
import com.example.linguistics.VoiceAliasMatcher
import com.example.model.ClipboardEntry
import com.example.model.CorrectionReport
import com.example.model.EnglishVariant
import com.example.model.InstalledVoiceModel
import com.example.model.KeyboardLayer
import com.example.model.KeyboardPanel
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.MemorySnapshot
import com.example.model.ModelDownloadState
import com.example.model.PostDictationMode
import com.example.model.ShiftState
import com.example.model.VoiceEngineDescriptor
import com.example.model.VoiceModelPreset
import com.example.model.VoiceOperationMode
import com.example.model.VoiceTrainingMode
import com.example.model.VoiceTrainingState
import com.example.model.VoiceTrainingTake
import com.example.model.VoiceUiState
import com.example.model.WritingProfile
import com.example.voice.VoiceEngineManager
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class CompanionTab(val label: String) {
  KEYBOARD("Clavier"),
  LANGUAGES("Langues"),
  VOICE("Voix"),
  PRIVACY("Mémoire"),
  SETTINGS("Réglages"),
}

data class ImeSystemStatus(
  val isEnabled: Boolean = false,
  val isSelected: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val preferences = LexBoardPreferences(application)
  val clipboardRepository = ClipboardRepository(application)
  private val memoryMonitor = MemoryMonitor(application)
  private val voiceEngineManager = VoiceEngineManager(application, memoryMonitor)
  private val correctionEngine = LocalCorrectionEngine()

  private val _settings = MutableStateFlow(LexBoardSettings())
  val settings: StateFlow<LexBoardSettings> = _settings.asStateFlow()

  private val _imeStatus = MutableStateFlow(ImeSystemStatus())
  val imeStatus: StateFlow<ImeSystemStatus> = _imeStatus.asStateFlow()

  private val _memorySnapshot = MutableStateFlow(memoryMonitor.snapshot())
  val memorySnapshot: StateFlow<MemorySnapshot> = _memorySnapshot.asStateFlow()

  private val _engines = MutableStateFlow<List<VoiceEngineDescriptor>>(emptyList())
  val engines: StateFlow<List<VoiceEngineDescriptor>> = _engines.asStateFlow()

  private val _activeEngineName = MutableStateFlow("Android SpeechRecognizer")
  val activeEngineName: StateFlow<String> = _activeEngineName.asStateFlow()

  // Embedded interactive LexBoard keyboard sandbox state
  private val initialSample = "Je vais modifier le build.gradle.kts avant de lancer le workflow GitHub Actions."
  private val _sandboxValue = MutableStateFlow(
    TextFieldValue(text = initialSample, selection = TextRange(initialSample.length))
  )
  val sandboxValue: StateFlow<TextFieldValue> = _sandboxValue.asStateFlow()

  private val sandboxUndo = ArrayDeque<TextFieldValue>()
  private val sandboxRedo = ArrayDeque<TextFieldValue>()
  private val _canUndo = MutableStateFlow(false)
  val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
  private val _canRedo = MutableStateFlow(false)
  val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

  private val _shiftState = MutableStateFlow(ShiftState.OFF)
  val shiftState: StateFlow<ShiftState> = _shiftState.asStateFlow()

  private val _ctrlActive = MutableStateFlow(false)
  val ctrlActive: StateFlow<Boolean> = _ctrlActive.asStateFlow()

  private val _layer = MutableStateFlow(KeyboardLayer.ALPHA)
  val layer: StateFlow<KeyboardLayer> = _layer.asStateFlow()

  private val _activePanel = MutableStateFlow(KeyboardPanel.NONE)
  val activePanel: StateFlow<KeyboardPanel> = _activePanel.asStateFlow()

  private val _suggestions = MutableStateFlow<List<String>>(emptyList())
  val suggestions: StateFlow<List<String>> = _suggestions.asStateFlow()

  private val _correctionReport = MutableStateFlow<CorrectionReport?>(null)
  val correctionReport: StateFlow<CorrectionReport?> = _correctionReport.asStateFlow()

  private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
  val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _showOnlineConsentDialog = MutableStateFlow(false)
  val showOnlineConsentDialog: StateFlow<Boolean> = _showOnlineConsentDialog.asStateFlow()

  private val _voiceTrainingState = MutableStateFlow(VoiceTrainingState())
  val voiceTrainingState: StateFlow<VoiceTrainingState> = _voiceTrainingState.asStateFlow()

  val clipboardEntries: StateFlow<List<ClipboardEntry>> = clipboardRepository.entries
  val installedModels: StateFlow<List<InstalledVoiceModel>> = voiceEngineManager.modelRepository.installedModels
  val modelOperationState: StateFlow<ModelDownloadState> = voiceEngineManager.modelRepository.operationState
  val modelCatalog: List<VoiceModelPreset> = voiceEngineManager.modelRepository.catalog

  private val _selectedModelFileName = MutableStateFlow<String?>(null)
  val selectedModelFileName: StateFlow<String?> = _selectedModelFileName.asStateFlow()

  private var modelDownloadJob: Job? = null

  init {
    viewModelScope.launch {
      preferences.settingsFlow.collect { loaded ->
        _settings.value = loaded
        clipboardRepository.configure(loaded.clipboardHistoryEnabled, loaded.clipboardRetentionCount)
        refreshSystemInfo(loaded)
        recomputeCorrection(loaded, _sandboxValue.value.text)
      }
    }
    refreshImeStatus()
    refreshSystemInfo(_settings.value)
    recomputeCorrection(_settings.value, initialSample)
  }

  override fun onCleared() {
    super.onCleared()
    voiceEngineManager.releaseAll()
  }

  fun refreshImeStatus() {
    val ctx = getApplication<Application>()
    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val pkg = ctx.packageName
    val enabled = imm.enabledInputMethodList.any { it.packageName == pkg }
    val defaultIme = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
    val selected = defaultIme.startsWith("$pkg/")
    _imeStatus.value = ImeSystemStatus(isEnabled = enabled, isSelected = selected)
  }

  fun refreshSystemInfo(current: LexBoardSettings = _settings.value) {
    runCatching {
      val (activeEngine, mem) = voiceEngineManager.resolveActiveEngine(current)
      _memorySnapshot.value = mem
      _engines.value = voiceEngineManager.availableEngines(current)
      _activeEngineName.value = activeEngine.name
    }
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun showToastMessage(message: String) {
    _statusBanner.value = message
  }

  // --- Sandbox editing driven by the embedded exact Samsung-style keyboard ---

  fun updateSandboxDirect(next: TextFieldValue) {
    pushUndoState(_sandboxValue.value)
    _sandboxValue.value = next
    recomputeCorrection(_settings.value, next.text)
  }

  fun onSandboxCharacter(text: String) {
    if (_ctrlActive.value && text.length == 1) {
      val upper = text[0].uppercaseChar()
      _ctrlActive.value = false
      if (upper in listOf('A', 'C', 'V', 'X', 'Z', 'Y')) {
        onSandboxShortcut(upper)
        return
      }
    }
    val current = _sandboxValue.value
    pushUndoState(current)
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(0, current.text.length)
    val nextText = current.text.replaceRange(start, end, text)
    val nextCursor = start + text.length
    _sandboxValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    if (_shiftState.value == ShiftState.ON) {
      _shiftState.value = ShiftState.OFF
    }
    recomputeCorrection(_settings.value, nextText)
  }

  fun onSandboxSpace() {
    _ctrlActive.value = false
    onSandboxCharacter(" ")
    _suggestions.value = emptyList()
  }

  fun onSandboxBackspace() {
    val current = _sandboxValue.value
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(0, current.text.length)
    if (start == 0 && end == 0) return
    pushUndoState(current)
    val nextText: String
    val nextCursor: Int
    if (start != end) {
      nextText = current.text.removeRange(start, end)
      nextCursor = start
    } else {
      nextText = current.text.removeRange(start - 1, start)
      nextCursor = start - 1
    }
    _sandboxValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    recomputeCorrection(_settings.value, nextText)
  }

  fun onSandboxForwardDelete() {
    val current = _sandboxValue.value
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(0, current.text.length)
    if (start == current.text.length && end == current.text.length) return
    pushUndoState(current)
    val nextText: String
    val nextCursor: Int
    if (start != end) {
      nextText = current.text.removeRange(start, end)
      nextCursor = start
    } else {
      nextText = current.text.removeRange(start, start + 1)
      nextCursor = start
    }
    _sandboxValue.value = TextFieldValue(nextText, TextRange(nextCursor))
    recomputeCorrection(_settings.value, nextText)
  }

  fun onSandboxEnter() {
    _ctrlActive.value = false
    onSandboxCharacter("\n")
  }

  fun onSandboxShiftTap() {
    _shiftState.value = when (_shiftState.value) {
      ShiftState.OFF -> ShiftState.ON
      ShiftState.ON -> ShiftState.OFF
      ShiftState.CAPS_LOCK -> ShiftState.OFF
    }
  }

  fun onSandboxShiftDoubleTap() {
    _shiftState.value = ShiftState.CAPS_LOCK
  }

  fun onSandboxCtrlToggle() {
    _ctrlActive.value = !_ctrlActive.value
  }

  fun onSandboxLayerChange(layer: KeyboardLayer) {
    _layer.value = layer
  }

  fun onSandboxMoveCursor(delta: Int) {
    val current = _sandboxValue.value
    val target = (current.selection.end + delta).coerceIn(0, current.text.length)
    _sandboxValue.value = current.copy(selection = TextRange(target))
  }

  fun onSandboxToolbarAction(panel: KeyboardPanel) {
    val next = if (_activePanel.value == panel || panel == KeyboardPanel.NONE) KeyboardPanel.NONE else panel
    _activePanel.value = next
    if (next == KeyboardPanel.CLIPBOARD) {
      clipboardRepository.syncFromSystem()
    } else if (next == KeyboardPanel.WRITING) {
      recomputeCorrection(_settings.value, _sandboxValue.value.text)
    } else if (next != KeyboardPanel.DICTATION && _voiceState.value is VoiceUiState.Listening) {
      voiceEngineManager.androidSpeechEngine.cancel()
      voiceEngineManager.whisperEngine.cancel()
      _voiceState.value = VoiceUiState.Idle
    }
  }

  fun onSandboxShortcut(letter: Char) {
    val current = _sandboxValue.value
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(0, current.text.length)
    when (letter.uppercaseChar()) {
      'A' -> {
        _sandboxValue.value = current.copy(selection = TextRange(0, current.text.length))
        _statusBanner.value = "Ctrl+A : Tout sélectionné"
      }
      'C' -> {
        val textToCopy = if (start != end) current.text.substring(start, end) else current.text
        if (textToCopy.isNotEmpty()) {
          clipboardRepository.copyToSystem(textToCopy)
          _statusBanner.value = "Ctrl+C : Copié dans le presse-papiers"
        }
      }
      'V' -> {
        val clip = clipboardRepository.readLatest()
        if (!clip.isNullOrEmpty()) {
          onSandboxCharacter(clip)
          _statusBanner.value = "Ctrl+V : Collé"
        } else {
          _statusBanner.value = "Presse-papiers vide"
        }
      }
      'X' -> {
        if (start != end) {
          val cutText = current.text.substring(start, end)
          clipboardRepository.copyToSystem(cutText)
          pushUndoState(current)
          _sandboxValue.value = TextFieldValue(current.text.removeRange(start, end), TextRange(start))
          recomputeCorrection(_settings.value, _sandboxValue.value.text)
          _statusBanner.value = "Ctrl+X : Coupé"
        }
      }
      'Z' -> onSandboxUndo()
      'Y' -> onSandboxRedo()
    }
    _ctrlActive.value = false
  }

  fun onSandboxUndo() {
    val prev = sandboxUndo.removeLastOrNull() ?: return
    sandboxRedo.addLast(_sandboxValue.value)
    _sandboxValue.value = prev
    syncUndoFlags()
    recomputeCorrection(_settings.value, prev.text)
  }

  fun onSandboxRedo() {
    val next = sandboxRedo.removeLastOrNull() ?: return
    sandboxUndo.addLast(_sandboxValue.value)
    _sandboxValue.value = next
    syncUndoFlags()
    recomputeCorrection(_settings.value, next.text)
  }

  fun applySandboxCorrection(corrected: String) {
    pushUndoState(_sandboxValue.value)
    _sandboxValue.value = TextFieldValue(corrected, TextRange(corrected.length))
    recomputeCorrection(_settings.value, corrected)
    _statusBanner.value = "Correction appliquée (termes techniques préservés)."
  }

  fun applySandboxSuggestion(word: String) {
    val current = _sandboxValue.value
    val cursor = current.selection.end.coerceIn(0, current.text.length)
    val before = current.text.substring(0, cursor)
    val wordPrefix = before.takeLastWhile { it.isLetterOrDigit() || it in "'-" }
    val start = cursor - wordPrefix.length
    pushUndoState(current)
    val nextText = current.text.replaceRange(start, cursor, "$word ")
    _sandboxValue.value = TextFieldValue(nextText, TextRange(start + word.length + 1))
    _suggestions.value = emptyList()
    recomputeCorrection(_settings.value, nextText)
  }

  fun loadSampleSentence(sample: String) {
    pushUndoState(_sandboxValue.value)
    _sandboxValue.value = TextFieldValue(sample, TextRange(sample.length))
    recomputeCorrection(_settings.value, sample)
  }

  private fun pushUndoState(state: TextFieldValue) {
    sandboxUndo.addLast(state)
    while (sandboxUndo.size > 40) sandboxUndo.removeFirstOrNull()
    sandboxRedo.clear()
    syncUndoFlags()
  }

  private fun syncUndoFlags() {
    _canUndo.value = sandboxUndo.isNotEmpty()
    _canRedo.value = sandboxRedo.isNotEmpty()
  }

  private fun recomputeCorrection(settings: LexBoardSettings, text: String) {
    val cursor = _sandboxValue.value.selection.end.coerceIn(0, text.length)
    val prefix = text.substring(0, cursor).takeLastWhile { it.isLetterOrDigit() || it in "'-" }
    _suggestions.value = correctionEngine.suggestWords(
      prefix = prefix,
      languageMode = settings.languageMode,
      englishVariant = settings.englishVariant,
      userDictionary = settings.userDictionary,
    )
    _correctionReport.value = if (text.isBlank()) {
      null
    } else {
      correctionEngine.analyzeAndProcess(
        text = text,
        languageMode = settings.languageMode,
        englishVariant = settings.englishVariant,
        postMode = settings.postDictationMode,
        protectTechnical = settings.protectTechnicalTerms,
        userDictionary = settings.userDictionary,
        protectedTerms = settings.protectedTerms,
        enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
        voiceAliases = settings.voiceAliases,
      )
    }
  }

  // --- Voice recognition ---

  fun startOrStopDictation(hasMicPermission: Boolean) {
    if (_voiceState.value is VoiceUiState.Listening) {
      if (voiceEngineManager.whisperEngine.isActive()) {
        voiceEngineManager.whisperEngine.stopRecording()
      } else {
        voiceEngineManager.androidSpeechEngine.stopListening()
      }
      return
    }
    if (_voiceState.value is VoiceUiState.Processing) {
      return
    }
    if (!hasMicPermission) {
      _voiceState.value = VoiceUiState.Error(
        message = "Permission microphone requise pour la dictée vocale.",
        needsMicPermission = true,
      )
      return
    }
    val currentSettings = _settings.value
    if (currentSettings.voiceOperationMode == VoiceOperationMode.ONLINE &&
      (currentSettings.localOnlyPrivacy || !currentSettings.remoteAudioConsentGranted)
    ) {
      _showOnlineConsentDialog.value = true
      return
    }

    val preferred = voiceEngineManager.availableEngines(currentSettings)
      .firstOrNull { it.id == currentSettings.selectedVoiceEngineId }
    val (activeEngine, _) = voiceEngineManager.resolveActiveEngine(currentSettings)

    // Real local Whisper.cpp path when runtime + model file are ready
    if (activeEngine.id == "whisper_cpp") {
      val modelPath = voiceEngineManager.bestWhisperModelPath(_selectedModelFileName.value)
      if (modelPath != null) {
        val fileName = java.io.File(modelPath).name
        val label = "${activeEngine.name} · $fileName"
        _voiceState.value = VoiceUiState.Listening(
          engineName = label,
          isLocal = true,
          partialText = "Enregistrement Whisper en cours… appuyez sur Arrêter pour transcrire.",
        )
        voiceEngineManager.whisperEngine.startRecordingAndTranscribe(
          modelPath = modelPath,
          languageMode = currentSettings.languageMode,
          englishVariant = currentSettings.englishVariant,
          onPartial = { status ->
            val cur = _voiceState.value
            if (cur is VoiceUiState.Listening) {
              _voiceState.value = cur.copy(partialText = status)
            }
          },
          onRmsChanged = { rms ->
            val cur = _voiceState.value
            if (cur is VoiceUiState.Listening) {
              _voiceState.value = cur.copy(rmsDb = rms)
            }
          },
          onProcessing = {
            _voiceState.value = VoiceUiState.Processing(
              engineName = label,
              rawText = "Transcription locale en cours avec $fileName…",
            )
          },
          onFinal = { raw, durationMs ->
            val report = correctionEngine.analyzeAndProcess(
              text = raw,
              languageMode = currentSettings.languageMode,
              englishVariant = currentSettings.englishVariant,
              postMode = currentSettings.postDictationMode,
              protectTechnical = currentSettings.protectTechnicalTerms,
              userDictionary = currentSettings.userDictionary,
              protectedTerms = currentSettings.protectedTerms,
              enableFuzzyVoiceCorrection = currentSettings.enableFuzzyVoiceCorrection,
              voiceAliases = currentSettings.voiceAliases,
            )
            _voiceState.value = VoiceUiState.Result(
              engineName = label,
              rawText = raw,
              processedText = report.processedText,
              isLocal = true,
              processingTimeMs = durationMs,
            )
          },
          onError = { message ->
            _voiceState.value = VoiceUiState.Error(message = message)
          },
        )
        return
      }
    }

    val displayEngineName = if (preferred != null && preferred.id != activeEngine.id && !preferred.isInstalled) {
      "${activeEngine.name} (secours : ${preferred.name})"
    } else {
      activeEngine.name
    }
    _voiceState.value = VoiceUiState.Listening(
      engineName = displayEngineName,
      isLocal = activeEngine.isLocal,
    )

    voiceEngineManager.androidSpeechEngine.startListening(
      languageMode = currentSettings.languageMode,
      englishVariant = currentSettings.englishVariant,
      preferOffline = currentSettings.localOnlyPrivacy || currentSettings.voiceOperationMode != VoiceOperationMode.ONLINE,
      onPartial = { partial ->
        _voiceState.value = VoiceUiState.Listening(
          engineName = displayEngineName,
          isLocal = activeEngine.isLocal,
          partialText = partial,
        )
      },
      onRmsChanged = { rms ->
        val cur = _voiceState.value
        if (cur is VoiceUiState.Listening) {
          _voiceState.value = cur.copy(rmsDb = rms)
        }
      },
      onFinal = { raw ->
        val report = correctionEngine.analyzeAndProcess(
          text = raw,
          languageMode = currentSettings.languageMode,
          englishVariant = currentSettings.englishVariant,
          postMode = currentSettings.postDictationMode,
          protectTechnical = currentSettings.protectTechnicalTerms,
          userDictionary = currentSettings.userDictionary,
          protectedTerms = currentSettings.protectedTerms,
          enableFuzzyVoiceCorrection = currentSettings.enableFuzzyVoiceCorrection,
          voiceAliases = currentSettings.voiceAliases,
        )
        _voiceState.value = VoiceUiState.Result(
          engineName = displayEngineName,
          rawText = raw,
          processedText = report.processedText,
          isLocal = activeEngine.isLocal,
        )
      },
      onError = { message ->
        _voiceState.value = VoiceUiState.Error(message = message)
      },
    )
  }

  fun insertDictatedText(text: String) {
    onSandboxCharacter(if (_sandboxValue.value.text.endsWith(" ") || _sandboxValue.value.text.isEmpty()) text else " $text")
    _voiceState.value = VoiceUiState.Idle
    _activePanel.value = KeyboardPanel.NONE
  }

  fun dismissOnlineConsentDialog() {
    _showOnlineConsentDialog.value = false
  }

  fun confirmOnlineConsent() {
    _showOnlineConsentDialog.value = false
    viewModelScope.launch {
      preferences.update {
        it.copy(
          localOnlyPrivacy = false,
          remoteAudioConsentGranted = true,
        )
      }
    }
    _statusBanner.value = "Consentement audio distant enregistré (désactivable à tout moment)."
  }

  // --- Settings & Dictionaries ---

  fun setLanguageMode(mode: LanguageMode) {
    viewModelScope.launch { preferences.update { it.copy(languageMode = mode) } }
  }

  fun cycleLanguageMode() {
    setLanguageMode(_settings.value.languageMode.next())
  }

  fun setEnglishVariant(variant: EnglishVariant) {
    viewModelScope.launch { preferences.update { it.copy(englishVariant = variant) } }
  }

  fun setVoiceOperationMode(mode: VoiceOperationMode) {
    if (mode == VoiceOperationMode.ONLINE && (_settings.value.localOnlyPrivacy || !_settings.value.remoteAudioConsentGranted)) {
      _showOnlineConsentDialog.value = true
      return
    }
    viewModelScope.launch { preferences.update { it.copy(voiceOperationMode = mode) } }
  }

  fun selectVoiceEngine(engineId: String) {
    _selectedModelFileName.value = voiceEngineManager.modelRepository
      .installedForEngine(engineId)
      .firstOrNull()
      ?.fileName
    viewModelScope.launch { preferences.update { it.copy(selectedVoiceEngineId = engineId) } }
  }

  fun selectModelFileForTest(fileName: String?) {
    _selectedModelFileName.value = fileName
  }

  fun setWhisperTier(tier: String) {
    viewModelScope.launch { preferences.update { it.copy(whisperModelTier = tier) } }
  }

  fun setPostDictationMode(mode: PostDictationMode) {
    viewModelScope.launch { preferences.update { it.copy(postDictationMode = mode) } }
  }

  fun setWritingProfile(profile: WritingProfile) {
    viewModelScope.launch { preferences.update { it.copy(writingProfile = profile) } }
  }

  fun updateSetting(transform: (LexBoardSettings) -> LexBoardSettings) {
    viewModelScope.launch { preferences.update(transform) }
  }

  fun addUserTerm(term: String) {
    val clean = term.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch {
      preferences.update { it.copy(userDictionary = it.userDictionary + clean) }
    }
  }

  fun removeUserTerm(term: String) {
    viewModelScope.launch {
      preferences.update { it.copy(userDictionary = it.userDictionary - term) }
    }
  }

  fun addProtectedTerm(term: String) {
    val clean = term.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch {
      preferences.update { it.copy(protectedTerms = it.protectedTerms + clean) }
    }
  }

  fun removeProtectedTerm(term: String) {
    viewModelScope.launch {
      preferences.update { it.copy(protectedTerms = it.protectedTerms - term) }
    }
  }

  fun toggleFuzzyVoiceCorrection(enabled: Boolean) {
    viewModelScope.launch {
      preferences.update { it.copy(enableFuzzyVoiceCorrection = enabled) }
    }
    val updated = _settings.value.copy(enableFuzzyVoiceCorrection = enabled)
    reprocessActiveVoiceResult(updated)
  }

  fun addVoiceAlias(heard: String, target: String) {
    val cleanHeard = heard.trim().lowercase()
    val cleanTarget = target.trim()
    if (cleanHeard.isEmpty() || cleanTarget.isEmpty()) return
    val nextAliases = _settings.value.voiceAliases + (cleanHeard to cleanTarget)
    viewModelScope.launch {
      preferences.update { it.copy(voiceAliases = it.voiceAliases + (cleanHeard to cleanTarget)) }
    }
    reprocessActiveVoiceResult(_settings.value.copy(voiceAliases = nextAliases))
    _statusBanner.value = "Alias mémorisé : « $cleanHeard » → « $cleanTarget »."
  }

  fun removeVoiceAlias(heard: String) {
    val cleanHeard = heard.trim().lowercase()
    val nextAliases = _settings.value.voiceAliases - cleanHeard
    viewModelScope.launch {
      preferences.update { it.copy(voiceAliases = it.voiceAliases - cleanHeard) }
    }
    reprocessActiveVoiceResult(_settings.value.copy(voiceAliases = nextAliases))
  }

  // --- Multi-take voice alias pronunciation training ---

  fun openVoiceTraining(initialTarget: String = "") {
    val (activeEngine, _) = voiceEngineManager.resolveActiveEngine(_settings.value)
    val modelSuffix = if (activeEngine.id == "whisper_cpp") {
      voiceEngineManager.bestWhisperModelPath(_selectedModelFileName.value)
        ?.let { " · ${java.io.File(it).name}" }
        .orEmpty()
    } else {
      ""
    }
    val cleanTarget = initialTarget.trim()
    val suggestions = VoiceAliasMatcher.generateTrainingSentences(cleanTarget)
    _voiceTrainingState.value = VoiceTrainingState(
      isOpen = true,
      targetTerm = cleanTarget,
      suggestedPrompts = suggestions,
      promptSentence = suggestions.firstOrNull().orEmpty(),
      engineLabel = "${activeEngine.name}$modelSuffix",
      statusMessage = "Prêt. Prononcez le mot plusieurs fois ou choisissez un mode phrase.",
    )
  }

  fun closeVoiceTraining() {
    if (_voiceTrainingState.value.isListening || _voiceTrainingState.value.isProcessing) {
      voiceEngineManager.androidSpeechEngine.cancel()
      voiceEngineManager.whisperEngine.cancel()
    }
    _voiceTrainingState.value = VoiceTrainingState()
  }

  fun updateVoiceTrainingTarget(target: String) {
    val st = _voiceTrainingState.value
    val newSuggestions = VoiceAliasMatcher.generateTrainingSentences(target)
    val wasAutoPrompt = st.promptSentence.isBlank() || st.suggestedPrompts.contains(st.promptSentence)
    _voiceTrainingState.value = st.copy(
      targetTerm = target,
      suggestedPrompts = newSuggestions,
      promptSentence = if (wasAutoPrompt) newSuggestions.firstOrNull().orEmpty() else st.promptSentence,
    )
  }

  fun setVoiceTrainingMode(mode: VoiceTrainingMode) {
    val st = _voiceTrainingState.value
    val refreshedSuggestions = if (st.suggestedPrompts.isEmpty() && st.targetTerm.isNotBlank()) {
      VoiceAliasMatcher.generateTrainingSentences(st.targetTerm)
    } else {
      st.suggestedPrompts
    }
    _voiceTrainingState.value = st.copy(
      mode = mode,
      suggestedPrompts = refreshedSuggestions,
      promptSentence = st.promptSentence.ifBlank { refreshedSuggestions.firstOrNull().orEmpty() },
      errorMessage = null,
      statusMessage = mode.hint,
    )
  }

  fun updateVoiceTrainingPrompt(prompt: String) {
    _voiceTrainingState.value = _voiceTrainingState.value.copy(promptSentence = prompt)
  }

  fun toggleVoiceTrainingProtectTarget(protect: Boolean) {
    _voiceTrainingState.value = _voiceTrainingState.value.copy(alsoProtectTarget = protect)
  }

  fun toggleVoiceTrainingTake(takeId: String) {
    _voiceTrainingState.value = _voiceTrainingState.value.copy(
      takes = _voiceTrainingState.value.takes.map { take ->
        if (take.id == takeId) take.copy(selected = !take.selected) else take
      }
    )
  }

  fun removeVoiceTrainingTake(takeId: String) {
    _voiceTrainingState.value = _voiceTrainingState.value.copy(
      takes = _voiceTrainingState.value.takes.filterNot { it.id == takeId }
    )
  }

  fun clearVoiceTrainingTakes() {
    _voiceTrainingState.value = _voiceTrainingState.value.copy(
      takes = emptyList(),
      errorMessage = null,
      statusMessage = "Liste vidée. Appuyez sur Enregistrer pour recommencer.",
    )
  }

  fun splitVoiceTrainingTakeByWords(takeId: String) {
    val state = _voiceTrainingState.value
    val targetTrimmed = state.targetTerm.trim()
    val toSplit = state.takes.firstOrNull { it.id == takeId } ?: return
    val parts = toSplit.rawTranscript
      .split(Regex("""\s+"""))
      .mapNotNull { segment ->
        val norm = normalizeHeardSegment(segment)
        if (norm.isEmpty()) null else norm to segment.trim()
      }
    if (parts.size <= 1) return

    val updated = state.takes.filterNot { it.id == takeId }.toMutableList()
    for ((norm, raw) in parts) {
      val idx = updated.indexOfFirst { it.heardNormalized == norm }
      if (idx >= 0) {
        val existing = updated[idx]
        updated[idx] = existing.copy(count = existing.count + toSplit.count)
      } else {
        updated += VoiceTrainingTake(
          id = UUID.randomUUID().toString(),
          heardNormalized = norm,
          rawTranscript = raw,
          count = toSplit.count,
          selected = !raw.equals(targetTrimmed, ignoreCase = false),
        )
      }
    }
    _voiceTrainingState.value = state.copy(
      takes = updated,
      statusMessage = "${parts.size} variantes extraites de « ${toSplit.heardNormalized} ».",
    )
  }

  fun startOrStopVoiceTrainingRecording(hasMicPermission: Boolean) {
    val current = _voiceTrainingState.value
    if (current.isListening) {
      if (voiceEngineManager.whisperEngine.isActive()) {
        voiceEngineManager.whisperEngine.stopRecording()
      } else {
        voiceEngineManager.androidSpeechEngine.stopListening()
      }
      return
    }
    if (current.isProcessing) return
    if (current.targetTerm.isBlank()) {
      _voiceTrainingState.value = current.copy(errorMessage = "Entrez d'abord le mot cible à entraîner.")
      return
    }
    if (!hasMicPermission) {
      _voiceTrainingState.value = current.copy(errorMessage = "Permission microphone requise pour enregistrer.")
      return
    }

    val currentSettings = _settings.value
    if (currentSettings.voiceOperationMode == VoiceOperationMode.ONLINE &&
      (currentSettings.localOnlyPrivacy || !currentSettings.remoteAudioConsentGranted)
    ) {
      _showOnlineConsentDialog.value = true
      return
    }

    // Avoid overlapping with main dictation test bench
    if (_voiceState.value is VoiceUiState.Listening) {
      voiceEngineManager.androidSpeechEngine.cancel()
      voiceEngineManager.whisperEngine.cancel()
      _voiceState.value = VoiceUiState.Idle
    }

    val (activeEngine, _) = voiceEngineManager.resolveActiveEngine(currentSettings)
    if (activeEngine.id == "whisper_cpp") {
      val modelPath = voiceEngineManager.bestWhisperModelPath(_selectedModelFileName.value)
      if (modelPath != null) {
        val fileName = java.io.File(modelPath).name
        val label = "${activeEngine.name} · $fileName"
        _voiceTrainingState.value = current.copy(
          isListening = true,
          isProcessing = false,
          engineLabel = label,
          errorMessage = null,
          statusMessage = "Écoute Whisper… dites « ${current.targetTerm.trim()} » puis appuyez sur Arrêter.",
        )
        voiceEngineManager.whisperEngine.startRecordingAndTranscribe(
          modelPath = modelPath,
          languageMode = currentSettings.languageMode,
          englishVariant = currentSettings.englishVariant,
          onPartial = { status ->
            val st = _voiceTrainingState.value
            if (st.isOpen && st.isListening) {
              _voiceTrainingState.value = st.copy(statusMessage = status)
            }
          },
          onRmsChanged = { rms ->
            val st = _voiceTrainingState.value
            if (st.isOpen && st.isListening) {
              _voiceTrainingState.value = st.copy(rmsDb = rms)
            }
          },
          onProcessing = {
            val st = _voiceTrainingState.value
            if (st.isOpen) {
              _voiceTrainingState.value = st.copy(
                isListening = false,
                isProcessing = true,
                statusMessage = "Transcription brute en cours avec $fileName…",
              )
            }
          },
          onFinal = { raw, durationMs ->
            appendTrainingTranscript(raw, durationMs)
          },
          onError = { message ->
            val st = _voiceTrainingState.value
            if (st.isOpen) {
              _voiceTrainingState.value = st.copy(
                isListening = false,
                isProcessing = false,
                errorMessage = message,
                statusMessage = "",
              )
            }
          },
        )
        return
      }
    }

    val preferred = voiceEngineManager.availableEngines(currentSettings)
      .firstOrNull { it.id == currentSettings.selectedVoiceEngineId }
    val displayEngineName = if (preferred != null && preferred.id != activeEngine.id && !preferred.isInstalled) {
      "${activeEngine.name} (secours : ${preferred.name})"
    } else {
      activeEngine.name
    }

    _voiceTrainingState.value = current.copy(
      isListening = true,
      isProcessing = false,
      engineLabel = displayEngineName,
      errorMessage = null,
      statusMessage = "Écoute en cours… dites « ${current.targetTerm.trim()} ».",
    )

    voiceEngineManager.androidSpeechEngine.startListening(
      languageMode = currentSettings.languageMode,
      englishVariant = currentSettings.englishVariant,
      preferOffline = currentSettings.localOnlyPrivacy || currentSettings.voiceOperationMode != VoiceOperationMode.ONLINE,
      onPartial = { partial ->
        val st = _voiceTrainingState.value
        if (st.isOpen && st.isListening && partial.isNotBlank()) {
          _voiceTrainingState.value = st.copy(statusMessage = "Entendu : $partial")
        }
      },
      onRmsChanged = { rms ->
        val st = _voiceTrainingState.value
        if (st.isOpen && st.isListening) {
          _voiceTrainingState.value = st.copy(rmsDb = rms)
        }
      },
      onFinal = { raw ->
        appendTrainingTranscript(raw, durationMs = null)
      },
      onError = { message ->
        val st = _voiceTrainingState.value
        if (st.isOpen) {
          _voiceTrainingState.value = st.copy(
            isListening = false,
            isProcessing = false,
            errorMessage = message,
            statusMessage = "",
          )
        }
      },
    )
  }

  private fun appendTrainingTranscript(raw: String, durationMs: Long?) {
    val st = _voiceTrainingState.value
    if (!st.isOpen) return
    val targetTrimmed = if (st.mode == VoiceTrainingMode.FULL_PHRASE) {
      st.promptSentence.trim().ifBlank { st.targetTerm.trim() }
    } else {
      st.targetTerm.trim()
    }

    val segments: List<Pair<String, String>>
    val extractionNote: String?

    when (st.mode) {
      VoiceTrainingMode.ISOLATED_WORD -> {
        segments = raw
          .split(Regex("""[,.;!?\n…]+"""))
          .mapNotNull { seg ->
            val norm = normalizeHeardSegment(seg)
            if (norm.isEmpty()) null else norm to seg.trim().trim('"', '\'', '«', '»', '.', ',', ';', ':', '!', '?', '…')
          }
        extractionNote = null
      }
      VoiceTrainingMode.PHRASE_EXTRACT -> {
        val extracted = VoiceAliasMatcher.extractHeardVariantFromPhrase(
          templateSentence = st.promptSentence,
          targetTerm = st.targetTerm,
          rawTranscript = raw,
        )
        if (!extracted.isNullOrBlank()) {
          val norm = normalizeHeardSegment(extracted)
          segments = if (norm.isNotEmpty()) listOf(norm to extracted.trim()) else emptyList()
          extractionNote = "Extrait de la phrase : « $norm »"
        } else {
          val wholeNorm = normalizeHeardSegment(raw)
          segments = if (wholeNorm.isNotEmpty()) listOf(wholeNorm to raw.trim()) else emptyList()
          extractionNote = "Alignement incertain — touchez l'icône de découpe pour sélectionner le mot."
        }
      }
      VoiceTrainingMode.FULL_PHRASE -> {
        val wholeNorm = normalizeHeardSegment(raw)
        segments = if (wholeNorm.isNotEmpty()) listOf(wholeNorm to raw.trim()) else emptyList()
        extractionNote = null
      }
    }

    if (segments.isEmpty()) {
      _voiceTrainingState.value = st.copy(
        isListening = false,
        isProcessing = false,
        lastFullTranscript = raw.trim(),
        errorMessage = "Aucun mot détecté dans cette prise. Réessayez.",
        statusMessage = "",
      )
      return
    }

    val updated = st.takes.toMutableList()
    for ((norm, cleanRaw) in segments) {
      val idx = updated.indexOfFirst { it.heardNormalized == norm }
      if (idx >= 0) {
        val existing = updated[idx]
        updated[idx] = existing.copy(count = existing.count + 1)
      } else {
        updated += VoiceTrainingTake(
          id = UUID.randomUUID().toString(),
          heardNormalized = norm,
          rawTranscript = cleanRaw,
          count = 1,
          selected = !cleanRaw.equals(targetTrimmed, ignoreCase = false),
        )
      }
    }

    val timing = durationMs?.let { " ($it ms)" }.orEmpty()
    val addedLabel = extractionNote ?: if (segments.size == 1) {
      "Prise ajoutée : « ${segments.first().first} »$timing."
    } else {
      "${segments.size} variantes ajoutées$timing."
    }
    _voiceTrainingState.value = st.copy(
      isListening = false,
      isProcessing = false,
      lastFullTranscript = raw.trim(),
      errorMessage = null,
      takes = updated,
      statusMessage = "$addedLabel Enregistrez encore si vous voulez capturer d'autres prononciations.",
    )
  }

  private fun normalizeHeardSegment(segment: String): String =
    segment
      .trim()
      .trim('"', '\'', '«', '»', '.', ',', ';', ':', '!', '?', '…', '(', ')', '[', ']', '-', '–', '—')
      .replace(Regex("""\s+"""), " ")
      .lowercase()

  fun saveVoiceTrainingAliases() {
    val st = _voiceTrainingState.value
    val targetTrimmed = if (st.mode == VoiceTrainingMode.FULL_PHRASE) {
      st.promptSentence.trim().ifBlank { st.targetTerm.trim() }
    } else {
      st.targetTerm.trim()
    }
    if (targetTrimmed.isEmpty()) return

    val toAdd = st.takes
      .filter { it.selected && it.heardNormalized.isNotEmpty() && !it.rawTranscript.equals(targetTrimmed, ignoreCase = false) }
      .associate { it.heardNormalized to targetTrimmed }

    if (toAdd.isEmpty()) {
      closeVoiceTraining()
      return
    }

    val shouldProtectWord = st.alsoProtectTarget && st.mode != VoiceTrainingMode.FULL_PHRASE
    val protectTarget = st.targetTerm.trim()
    val nextAliases = _settings.value.voiceAliases + toAdd
    val nextProtected = if (shouldProtectWord && protectTarget.isNotEmpty()) {
      _settings.value.protectedTerms + protectTarget
    } else {
      _settings.value.protectedTerms
    }
    viewModelScope.launch {
      preferences.update {
        it.copy(
          voiceAliases = it.voiceAliases + toAdd,
          protectedTerms = if (shouldProtectWord && protectTarget.isNotEmpty()) {
            it.protectedTerms + protectTarget
          } else {
            it.protectedTerms
          },
        )
      }
    }
    reprocessActiveVoiceResult(
      _settings.value.copy(
        voiceAliases = nextAliases,
        protectedTerms = nextProtected,
      )
    )
    _statusBanner.value = if (toAdd.size == 1) {
      "1 alias vocal mémorisé pour « $targetTrimmed »."
    } else {
      "${toAdd.size} alias vocaux mémorisés pour « $targetTrimmed »."
    }
    closeVoiceTraining()
  }

  private fun reprocessActiveVoiceResult(settings: LexBoardSettings) {
    val current = _voiceState.value
    if (current is VoiceUiState.Result) {
      val report = correctionEngine.analyzeAndProcess(
        text = current.rawText,
        languageMode = settings.languageMode,
        englishVariant = settings.englishVariant,
        postMode = settings.postDictationMode,
        protectTechnical = settings.protectTechnicalTerms,
        userDictionary = settings.userDictionary,
        protectedTerms = settings.protectedTerms,
        enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
        voiceAliases = settings.voiceAliases,
      )
      _voiceState.value = current.copy(processedText = report.processedText)
    }
  }

  fun analyzeCustomText(text: String): CorrectionReport =
    correctionEngine.analyzeAndProcess(
      text = text,
      languageMode = _settings.value.languageMode,
      englishVariant = _settings.value.englishVariant,
      postMode = _settings.value.postDictationMode,
      protectTechnical = _settings.value.protectTechnicalTerms,
      userDictionary = _settings.value.userDictionary,
      protectedTerms = _settings.value.protectedTerms,
      enableFuzzyVoiceCorrection = _settings.value.enableFuzzyVoiceCorrection,
      voiceAliases = _settings.value.voiceAliases,
    )

  fun purgeAllPrivacyData() {
    clipboardRepository.clearAll()
    sandboxUndo.clear()
    sandboxRedo.clear()
    syncUndoFlags()
    viewModelScope.launch { preferences.resetAllPrivacyAndData() }
    _statusBanner.value = "Données temporaires, presse-papiers et consentements réinitialisés."
  }

  // --- Voice Model Import & Download (Whisper.cpp / Vosk / sherpa-onnx) ---

  fun importModelFromUri(engineId: String, uri: Uri) {
    viewModelScope.launch {
      voiceEngineManager.modelRepository.importFromUri(engineId, uri)
      refreshSystemInfo(_settings.value)
    }
  }

  fun downloadModelPreset(preset: VoiceModelPreset) {
    modelDownloadJob?.cancel()
    modelDownloadJob = viewModelScope.launch {
      voiceEngineManager.modelRepository.downloadPreset(preset)
      refreshSystemInfo(_settings.value)
    }
  }

  fun cancelModelDownload() {
    modelDownloadJob?.cancel()
    modelDownloadJob = null
    voiceEngineManager.modelRepository.cancelActiveDownload()
  }

  fun deleteInstalledModel(model: InstalledVoiceModel) {
    voiceEngineManager.modelRepository.deleteModel(model)
    refreshSystemInfo(_settings.value)
  }
}
