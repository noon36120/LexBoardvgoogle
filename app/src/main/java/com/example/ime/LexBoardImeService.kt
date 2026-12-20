package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.ClipboardRepository
import com.example.data.LexBoardPreferences
import com.example.data.UndoRedoManager
import com.example.linguistics.LocalCorrectionEngine
import com.example.model.CorrectionReport
import com.example.model.KeyboardLayer
import com.example.model.KeyboardPanel
import com.example.model.LexBoardSettings
import com.example.model.ShiftState
import com.example.model.VoiceUiState
import com.example.ui.keyboard.LexBoardKeyboard
import com.example.voice.VoiceEngineManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Independent Android InputMethodService for LexBoard.
 * Hosts Jetpack Compose UI faithfully reproducing the Samsung-style AZERTY layout
 * with real Ctrl shortcuts, bilingual FR/EN handling, local undo/redo, and voice dictation.
 */
class LexBoardImeService :
  InputMethodService(),
  LifecycleOwner,
  ViewModelStoreOwner,
  SavedStateRegistryOwner {

  private val lifecycleRegistry = LifecycleRegistry(this)
  private val store = ViewModelStore()
  private val savedStateRegistryController = SavedStateRegistryController.create(this)
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override val lifecycle: Lifecycle get() = lifecycleRegistry
  override val viewModelStore: ViewModelStore get() = store
  override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

  private lateinit var preferences: LexBoardPreferences
  private lateinit var clipboardRepository: ClipboardRepository
  private lateinit var voiceEngineManager: VoiceEngineManager
  private val undoRedoManager = UndoRedoManager()
  private val correctionEngine = LocalCorrectionEngine()

  private val _settingsFlow = MutableStateFlow(LexBoardSettings())
  private val settingsFlow: StateFlow<LexBoardSettings> = _settingsFlow

  private var shiftState by mutableStateOf(ShiftState.OFF)
  private var ctrlActive by mutableStateOf(false)
  private var keyboardLayer by mutableStateOf(KeyboardLayer.ALPHA)
  private var activePanel by mutableStateOf(KeyboardPanel.NONE)
  private var suggestions by mutableStateOf<List<String>>(emptyList())
  private var correctionReport by mutableStateOf<CorrectionReport?>(null)
  private var voiceState by mutableStateOf<VoiceUiState>(VoiceUiState.Idle)
  private var canUndo by mutableStateOf(false)
  private var canRedo by mutableStateOf(false)

  private fun moveToState(target: Lifecycle.State) {
    if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
      runCatching { lifecycleRegistry.currentState = target }
    }
  }

  override fun onCreate() {
    super.onCreate()
    savedStateRegistryController.performRestore(null)
    moveToState(Lifecycle.State.CREATED)

    preferences = LexBoardPreferences(this)
    clipboardRepository = ClipboardRepository(this)
    voiceEngineManager = VoiceEngineManager(this)
    KeyboardBubbleController.onRestoreRequested = {
      runCatching { requestShowSelf(InputMethodManager.SHOW_IMPLICIT) }
    }
    KeyboardBubbleController.onDictationToggleRequested = {
      toggleDictation(_settingsFlow.value, fromBubble = true)
    }

    serviceScope.launch {
      preferences.settingsFlow.collect { loaded ->
        _settingsFlow.value = loaded
        clipboardRepository.configure(loaded.clipboardHistoryEnabled, loaded.clipboardRetentionCount)
      }
    }
  }

  override fun onEvaluateInputViewShown(): Boolean {
    if (KeyboardBubbleController.isMinimized.value) {
      return false
    }
    return super.onEvaluateInputViewShown()
  }

  override fun onCreateInputView(): View {
    moveToState(Lifecycle.State.RESUMED)

    // Attach ViewTree owners to the SoftInputWindow decorView so Compose popups & ripples never throw.
    window?.window?.decorView?.let { decor ->
      decor.setViewTreeLifecycleOwner(this)
      decor.setViewTreeViewModelStoreOwner(this)
      decor.setViewTreeSavedStateRegistryOwner(this)
    }

    val composeView = ComposeView(this).apply {
      setViewTreeLifecycleOwner(this@LexBoardImeService)
      setViewTreeViewModelStoreOwner(this@LexBoardImeService)
      setViewTreeSavedStateRegistryOwner(this@LexBoardImeService)

      setContent {
        val settings by settingsFlow.collectAsState()
        val clipboardEntries by clipboardRepository.entries.collectAsState()
        val activeEngine = remember(settings.selectedVoiceEngineId, settings.whisperModelTier, settings.voiceOperationMode, settings.localOnlyPrivacy, settings.remoteAudioConsentGranted) {
          voiceEngineManager.resolveActiveEngine(settings).first
        }

        LexBoardKeyboard(
          settings = settings,
          shiftState = shiftState,
          ctrlActive = ctrlActive,
          layer = keyboardLayer,
          activePanel = activePanel,
          suggestions = suggestions,
          clipboardEntries = clipboardEntries,
          correctionReport = correctionReport,
          voiceState = voiceState,
          activeEngineName = activeEngine.name,
          canUndo = canUndo,
          canRedo = canRedo,
          onCharacter = { handleCharacter(it, settings) },
          onBackspace = ::handleBackspace,
          onForwardDelete = ::handleForwardDelete,
          onEnter = ::handleEnter,
          onShiftTap = ::handleShiftTap,
          onShiftDoubleTap = { shiftState = ShiftState.CAPS_LOCK },
          onCtrlToggle = { ctrlActive = !ctrlActive },
          onLayerChange = { keyboardLayer = it },
          onSpaceTap = { handleSpace(settings) },
          onSpaceLongPress = { cycleLanguageMode(settings) },
          onGlobeTap = ::showImePicker,
          onCursorLeft = { moveCursor(-1) },
          onCursorRight = { moveCursor(1) },
          onToolbarAction = { panel -> handleToolbarPanel(panel, settings) },
          onUndo = ::performUndo,
          onRedo = ::performRedo,
          onShortcutAction = ::executeCtrlShortcut,
          onOpenSettings = ::openCompanionApp,
          onPasteText = { commitTextInternal(it, recordUndo = true); activePanel = KeyboardPanel.NONE },
          onTogglePinClipboard = { clipboardRepository.togglePin(it) },
          onDeleteClipboard = { clipboardRepository.delete(it) },
          onClearUnpinnedClipboard = { clipboardRepository.clearUnpinned() },
          onSelectLanguage = { mode ->
            serviceScope.launch { preferences.update { it.copy(languageMode = mode) } }
            refreshLinguisticContext(settings.copy(languageMode = mode))
          },
          onSelectEnglishVariant = { variant ->
            serviceScope.launch { preferences.update { it.copy(englishVariant = variant) } }
          },
          onSelectPostMode = { mode ->
            serviceScope.launch { preferences.update { it.copy(postDictationMode = mode) } }
            refreshLinguisticContext(settings.copy(postDictationMode = mode))
          },
          onApplyCorrection = ::replaceCurrentLineWith,
          onSuggestionTap = { applyWordSuggestion(it) },
          onDictationStartStop = { toggleDictation(settings) },
          onInsertDictatedText = { text ->
            commitTextInternal(text, recordUndo = true)
            voiceState = VoiceUiState.Idle
            activePanel = KeyboardPanel.NONE
          },
          onSelectWritingProfile = { profile ->
            serviceScope.launch { preferences.update { it.copy(writingProfile = profile) } }
          },
          onToggleProtectTechnical = { enabled ->
            serviceScope.launch { preferences.update { it.copy(protectTechnicalTerms = enabled) } }
            refreshLinguisticContext(settings.copy(protectTechnicalTerms = enabled))
          },
          onToggleFuzzyVoice = { enabled ->
            serviceScope.launch { preferences.update { it.copy(enableFuzzyVoiceCorrection = enabled) } }
            refreshLinguisticContext(settings.copy(enableFuzzyVoiceCorrection = enabled))
          },
          onAddVoiceAlias = { heard, target ->
            val cleanHeard = heard.trim().lowercase()
            val cleanTarget = target.trim()
            if (cleanHeard.isNotEmpty() && cleanTarget.isNotEmpty()) {
              val nextAliases = settings.voiceAliases + (cleanHeard to cleanTarget)
              serviceScope.launch {
                preferences.update { it.copy(voiceAliases = it.voiceAliases + (cleanHeard to cleanTarget)) }
              }
              val cur = voiceState
              if (cur is VoiceUiState.Result) {
                val report = correctionEngine.analyzeAndProcess(
                  text = cur.rawText,
                  languageMode = settings.languageMode,
                  englishVariant = settings.englishVariant,
                  postMode = settings.postDictationMode,
                  protectTechnical = settings.protectTechnicalTerms,
                  userDictionary = settings.userDictionary,
                  protectedTerms = settings.protectedTerms,
                  enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
                  voiceAliases = nextAliases,
                )
                voiceState = cur.copy(processedText = report.processedText)
              }
            }
          },
          onRemoveVoiceAlias = { heard ->
            val cleanHeard = heard.trim().lowercase()
            val nextAliases = settings.voiceAliases - cleanHeard
            serviceScope.launch {
              preferences.update { it.copy(voiceAliases = it.voiceAliases - cleanHeard) }
            }
            val cur = voiceState
            if (cur is VoiceUiState.Result) {
              val report = correctionEngine.analyzeAndProcess(
                text = cur.rawText,
                languageMode = settings.languageMode,
                englishVariant = settings.englishVariant,
                postMode = settings.postDictationMode,
                protectTechnical = settings.protectTechnicalTerms,
                userDictionary = settings.userDictionary,
                protectedTerms = settings.protectedTerms,
                enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
                voiceAliases = nextAliases,
              )
              voiceState = cur.copy(processedText = report.processedText)
            }
          },
          onOpenVoiceTraining = ::openVoiceTrainingInApp,
          allowAliasTextInputInDictation = false,
          onMinimizeToBubble = ::minimizeKeyboardToBubble,
        )
      }
    }
    return composeView
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    ctrlActive = false
    activePanel = KeyboardPanel.NONE
    clipboardRepository.syncFromSystem()
    refreshLinguisticContext(_settingsFlow.value)
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    super.onFinishInputView(finishingInput)
    if (::voiceEngineManager.isInitialized) {
      voiceEngineManager.androidSpeechEngine.cancel()
      voiceEngineManager.whisperEngine.cancel()
    }
    voiceState = VoiceUiState.Idle
  }

  override fun onDestroy() {
    KeyboardBubbleController.onRestoreRequested = null
    KeyboardBubbleController.onDictationToggleRequested = null
    if (::voiceEngineManager.isInitialized) {
      voiceEngineManager.releaseAll()
    }
    serviceScope.cancel()
    moveToState(Lifecycle.State.DESTROYED)
    store.clear()
    super.onDestroy()
  }

  private fun handleCharacter(text: String, settings: LexBoardSettings) {
    if (ctrlActive && text.length == 1) {
      val upper = text[0].uppercaseChar()
      ctrlActive = false
      if (upper in listOf('A', 'C', 'V', 'X', 'Z', 'Y')) {
        executeCtrlShortcut(upper)
        return
      } else {
        sendCtrlKeyEvent(upper)
        return
      }
    }
    commitTextInternal(text, recordUndo = true)
    if (shiftState == ShiftState.ON) {
      shiftState = ShiftState.OFF
    }
    refreshLinguisticContext(settings)
  }

  private fun handleSpace(settings: LexBoardSettings) {
    ctrlActive = false
    commitTextInternal(" ", recordUndo = true)
    suggestions = emptyList()
    refreshLinguisticContext(settings)
  }

  private fun handleBackspace() {
    val ic = currentInputConnection ?: return
    val selected = ic.getSelectedText(0)
    if (!selected.isNullOrEmpty()) {
      undoRedoManager.recordDelete(selected.toString())
      ic.commitText("", 1)
    } else {
      val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
      if (before.isNotEmpty()) undoRedoManager.recordDelete(before)
      ic.deleteSurroundingText(1, 0)
    }
    syncUndoFlags()
    refreshLinguisticContext(_settingsFlow.value)
  }

  private fun handleForwardDelete() {
    val ic = currentInputConnection ?: return
    val after = ic.getTextAfterCursor(1, 0)?.toString().orEmpty()
    if (after.isNotEmpty()) {
      undoRedoManager.recordDelete(after)
      ic.deleteSurroundingText(0, 1)
      syncUndoFlags()
      refreshLinguisticContext(_settingsFlow.value)
    } else {
      sendKeyDownUp(KeyEvent.KEYCODE_FORWARD_DEL)
    }
  }

  private fun handleEnter() {
    ctrlActive = false
    val ic = currentInputConnection ?: return
    val imeAction = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
    when (imeAction) {
      EditorInfo.IME_ACTION_SEARCH,
      EditorInfo.IME_ACTION_SEND,
      EditorInfo.IME_ACTION_GO,
      EditorInfo.IME_ACTION_DONE -> ic.performEditorAction(imeAction)
      else -> commitTextInternal("\n", recordUndo = true)
    }
  }

  private fun handleShiftTap() {
    shiftState = when (shiftState) {
      ShiftState.OFF -> ShiftState.ON
      ShiftState.ON -> ShiftState.OFF
      ShiftState.CAPS_LOCK -> ShiftState.OFF
    }
  }

  private fun moveCursor(delta: Int) {
    val ic = currentInputConnection ?: return
    val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
  }

  private fun executeCtrlShortcut(letter: Char) {
    val ic = currentInputConnection ?: return
    when (letter.uppercaseChar()) {
      'A' -> {
        val handled = ic.performContextMenuAction(android.R.id.selectAll)
        if (!handled) sendCtrlKeyEvent('A')
      }
      'C' -> {
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) clipboardRepository.copyToSystem(selected)
        val handled = ic.performContextMenuAction(android.R.id.copy)
        if (!handled) sendCtrlKeyEvent('C')
      }
      'V' -> {
        val handled = ic.performContextMenuAction(android.R.id.paste)
        if (!handled) {
          clipboardRepository.readLatest()?.let { commitTextInternal(it, recordUndo = true) }
        }
      }
      'X' -> {
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
          clipboardRepository.copyToSystem(selected)
          undoRedoManager.recordDelete(selected)
        }
        val handled = ic.performContextMenuAction(android.R.id.cut)
        if (!handled) sendCtrlKeyEvent('X')
        syncUndoFlags()
      }
      'Z' -> performUndo()
      'Y' -> performRedo()
    }
    ctrlActive = false
  }

  private fun performUndo() {
    val ic = currentInputConnection ?: return
    val localOp = undoRedoManager.popUndo()
    if (localOp != null) {
      if (localOp.inserted.isNotEmpty()) {
        ic.deleteSurroundingText(localOp.inserted.length, 0)
      }
      if (localOp.deleted.isNotEmpty()) {
        ic.commitText(localOp.deleted, 1)
      }
      syncUndoFlags()
    } else if (!ic.performContextMenuAction(android.R.id.undo)) {
      sendCtrlKeyEvent('Z')
    }
  }

  private fun performRedo() {
    val ic = currentInputConnection ?: return
    val localOp = undoRedoManager.popRedo()
    if (localOp != null) {
      if (localOp.deleted.isNotEmpty()) {
        ic.deleteSurroundingText(localOp.deleted.length, 0)
      }
      if (localOp.inserted.isNotEmpty()) {
        ic.commitText(localOp.inserted, 1)
      }
      syncUndoFlags()
    } else if (!ic.performContextMenuAction(android.R.id.redo)) {
      sendCtrlKeyEvent('Y')
    }
  }

  private fun sendCtrlKeyEvent(letter: Char) {
    val ic = currentInputConnection ?: return
    val keyCode = KeyEvent.keyCodeFromString("KEYCODE_${letter.uppercaseChar()}")
    if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return
    val now = SystemClock.uptimeMillis()
    ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON))
    ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON))
  }

  private fun sendKeyDownUp(keyCode: Int) {
    val ic = currentInputConnection ?: return
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
  }

  private fun commitTextInternal(text: String, recordUndo: Boolean) {
    val ic = currentInputConnection ?: return
    ic.commitText(text, 1)
    if (recordUndo) {
      undoRedoManager.recordInsert(text)
      syncUndoFlags()
    }
  }

  private fun syncUndoFlags() {
    canUndo = undoRedoManager.canUndo
    canRedo = undoRedoManager.canRedo
  }

  private fun cycleLanguageMode(settings: LexBoardSettings) {
    val next = settings.languageMode.next()
    serviceScope.launch {
      preferences.update { it.copy(languageMode = next) }
    }
  }

  private fun handleToolbarPanel(panel: KeyboardPanel, settings: LexBoardSettings) {
    activePanel = if (activePanel == panel || panel == KeyboardPanel.NONE) KeyboardPanel.NONE else panel
    if (activePanel == KeyboardPanel.CLIPBOARD) {
      clipboardRepository.syncFromSystem()
    } else if (activePanel == KeyboardPanel.WRITING) {
      refreshLinguisticContext(settings)
    } else if (activePanel != KeyboardPanel.DICTATION && voiceState is VoiceUiState.Listening) {
      voiceEngineManager.androidSpeechEngine.cancel()
      voiceEngineManager.whisperEngine.cancel()
      voiceState = VoiceUiState.Idle
    }
  }

  private fun refreshLinguisticContext(settings: LexBoardSettings) {
    val ic = currentInputConnection ?: return
    val before = ic.getTextBeforeCursor(120, 0)?.toString().orEmpty()
    val currentWord = before.takeLastWhile { it.isLetterOrDigit() || it in "'-" }
    suggestions = correctionEngine.suggestWords(
      prefix = currentWord,
      languageMode = settings.languageMode,
      englishVariant = settings.englishVariant,
      userDictionary = settings.userDictionary,
    )
    if (before.isNotBlank()) {
      correctionReport = correctionEngine.analyzeAndProcess(
        text = before,
        languageMode = settings.languageMode,
        englishVariant = settings.englishVariant,
        postMode = settings.postDictationMode,
        protectTechnical = settings.protectTechnicalTerms,
        userDictionary = settings.userDictionary,
        protectedTerms = settings.protectedTerms,
        enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
        voiceAliases = settings.voiceAliases,
      )
    } else {
      correctionReport = null
    }
  }

  private fun applyWordSuggestion(word: String) {
    val ic = currentInputConnection ?: return
    val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
    val currentWord = before.takeLastWhile { it.isLetterOrDigit() || it in "'-" }
    if (currentWord.isNotEmpty()) {
      ic.deleteSurroundingText(currentWord.length, 0)
    }
    commitTextInternal("$word ", recordUndo = true)
    suggestions = emptyList()
  }

  private fun replaceCurrentLineWith(corrected: String) {
    val ic = currentInputConnection ?: return
    val before = ic.getTextBeforeCursor(120, 0)?.toString().orEmpty()
    if (before.isNotEmpty()) {
      ic.deleteSurroundingText(before.length, 0)
    }
    commitTextInternal(corrected, recordUndo = true)
    refreshLinguisticContext(_settingsFlow.value)
  }

  private fun toggleDictation(settings: LexBoardSettings, fromBubble: Boolean = false) {
    if (voiceState is VoiceUiState.Listening) {
      if (voiceEngineManager.whisperEngine.isActive()) {
        voiceEngineManager.whisperEngine.stopRecording()
      } else {
        voiceEngineManager.androidSpeechEngine.stopListening()
      }
      return
    }
    if (voiceState is VoiceUiState.Processing) return
    val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    if (!hasMic) {
      voiceState = VoiceUiState.Error(
        message = "Autorisez le microphone dans LexBoard pour activer la dictée vocale.",
        needsMicPermission = true,
      )
      KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.IDLE)
      if (fromBubble) openCompanionApp()
      return
    }
    val preferred = voiceEngineManager.availableEngines(settings)
      .firstOrNull { it.id == settings.selectedVoiceEngineId }
    val (activeEngine, _) = voiceEngineManager.resolveActiveEngine(settings)
    val shouldAutoCommit = fromBubble || KeyboardBubbleController.isMinimized.value

    if (activeEngine.id == "whisper_cpp") {
      val modelPath = voiceEngineManager.bestWhisperModelPath()
      if (modelPath != null) {
        val fileName = java.io.File(modelPath).name
        val label = "${activeEngine.name} · $fileName"
        voiceState = VoiceUiState.Listening(
          engineName = label,
          isLocal = true,
          partialText = "Enregistrement Whisper en cours… appuyez sur Arrêter pour transcrire.",
        )
        KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.LISTENING)
        voiceEngineManager.whisperEngine.startRecordingAndTranscribe(
          modelPath = modelPath,
          languageMode = settings.languageMode,
          englishVariant = settings.englishVariant,
          onPartial = { status ->
            val current = voiceState
            if (current is VoiceUiState.Listening) {
              voiceState = current.copy(partialText = status)
            }
          },
          onRmsChanged = { rms ->
            val current = voiceState
            if (current is VoiceUiState.Listening) {
              voiceState = current.copy(rmsDb = rms)
            }
          },
          onProcessing = {
            voiceState = VoiceUiState.Processing(
              engineName = label,
              rawText = "Transcription locale en cours avec $fileName…",
            )
            KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.PROCESSING)
          },
          onFinal = { raw, durationMs ->
            val report = correctionEngine.analyzeAndProcess(
              text = raw,
              languageMode = settings.languageMode,
              englishVariant = settings.englishVariant,
              postMode = settings.postDictationMode,
              protectTechnical = settings.protectTechnicalTerms,
              userDictionary = settings.userDictionary,
              protectedTerms = settings.protectedTerms,
              enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
              voiceAliases = settings.voiceAliases,
            )
            KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.IDLE)
            if (shouldAutoCommit && currentInputConnection != null && report.processedText.isNotBlank()) {
              val before = currentInputConnection?.getTextBeforeCursor(1, 0)?.toString().orEmpty()
              val prefix = if (before.isNotEmpty() && !before.endsWith(" ") && !before.endsWith("\n")) " " else ""
              commitTextInternal(prefix + report.processedText, recordUndo = true)
              voiceState = VoiceUiState.Idle
            } else {
              voiceState = VoiceUiState.Result(
                engineName = label,
                rawText = raw,
                processedText = report.processedText,
                isLocal = true,
                processingTimeMs = durationMs,
              )
            }
          },
          onError = { message ->
            KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.IDLE)
            voiceState = VoiceUiState.Error(message = message)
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
    voiceState = VoiceUiState.Listening(engineName = displayEngineName, isLocal = activeEngine.isLocal)
    KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.LISTENING)

    voiceEngineManager.androidSpeechEngine.startListening(
      languageMode = settings.languageMode,
      englishVariant = settings.englishVariant,
      preferOffline = settings.localOnlyPrivacy || settings.voiceOperationMode != com.example.model.VoiceOperationMode.ONLINE,
      onPartial = { partial ->
        voiceState = VoiceUiState.Listening(
          engineName = displayEngineName,
          isLocal = activeEngine.isLocal,
          partialText = partial,
        )
      },
      onRmsChanged = { rms ->
        val current = voiceState
        if (current is VoiceUiState.Listening) {
          voiceState = current.copy(rmsDb = rms)
        }
      },
      onFinal = { raw ->
        val report = correctionEngine.analyzeAndProcess(
          text = raw,
          languageMode = settings.languageMode,
          englishVariant = settings.englishVariant,
          postMode = settings.postDictationMode,
          protectTechnical = settings.protectTechnicalTerms,
          userDictionary = settings.userDictionary,
          protectedTerms = settings.protectedTerms,
          enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
          voiceAliases = settings.voiceAliases,
        )
        KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.IDLE)
        if (shouldAutoCommit && currentInputConnection != null && report.processedText.isNotBlank()) {
          val before = currentInputConnection?.getTextBeforeCursor(1, 0)?.toString().orEmpty()
          val prefix = if (before.isNotEmpty() && !before.endsWith(" ") && !before.endsWith("\n")) " " else ""
          commitTextInternal(prefix + report.processedText, recordUndo = true)
          voiceState = VoiceUiState.Idle
        } else {
          voiceState = VoiceUiState.Result(
            engineName = displayEngineName,
            rawText = raw,
            processedText = report.processedText,
            isLocal = activeEngine.isLocal,
          )
        }
      },
      onError = { message ->
        KeyboardBubbleController.updateVisualState(BubbleVoiceVisualState.IDLE)
        voiceState = VoiceUiState.Error(message = message)
      },
    )
  }

  private fun minimizeKeyboardToBubble() {
    val started = KeyboardBubbleController.minimize(this) {
      runCatching { requestHideSelf(0) }
    }
    if (!started) {
      KeyboardBubbleController.openOverlayPermissionSettings(this)
    }
  }

  private fun showImePicker() {
    runCatching {
      val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
      imm.showInputMethodPicker()
    }
  }

  private fun openCompanionApp() {
    runCatching {
      val intent = Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      startActivity(intent)
    }
  }

  private fun openVoiceTrainingInApp(term: String) {
    runCatching {
      val intent = Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        putExtra(MainActivity.EXTRA_OPEN_TAB, "LANGUAGES")
        if (term.isNotBlank()) {
          putExtra(MainActivity.EXTRA_TRAIN_TERM, term.trim())
        }
      }
      startActivity(intent)
    }
  }
}
