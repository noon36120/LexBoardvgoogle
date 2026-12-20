package com.example.ui.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ime.KeyboardBubbleController
import com.example.ui.theme.LexBackground
import com.example.ui.theme.LexSurface

@Composable
fun LexBoardCompanionApp(
  requestedTab: String? = null,
  requestedTrainTerm: String? = null,
  launchRequestToken: Int = 0,
  onConsumeLaunchRequest: () -> Unit = {},
  viewModel: MainViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
  val memorySnapshot by viewModel.memorySnapshot.collectAsStateWithLifecycle()
  val engines by viewModel.engines.collectAsStateWithLifecycle()
  val activeEngineName by viewModel.activeEngineName.collectAsStateWithLifecycle()
  val sandboxValue by viewModel.sandboxValue.collectAsStateWithLifecycle()
  val shiftState by viewModel.shiftState.collectAsStateWithLifecycle()
  val ctrlActive by viewModel.ctrlActive.collectAsStateWithLifecycle()
  val layer by viewModel.layer.collectAsStateWithLifecycle()
  val activePanel by viewModel.activePanel.collectAsStateWithLifecycle()
  val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
  val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
  val installedModels by viewModel.installedModels.collectAsStateWithLifecycle()
  val modelOperationState by viewModel.modelOperationState.collectAsStateWithLifecycle()
  val selectedModelFileName by viewModel.selectedModelFileName.collectAsStateWithLifecycle()
  val correctionReport by viewModel.correctionReport.collectAsStateWithLifecycle()
  val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
  val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
  val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val showOnlineConsent by viewModel.showOnlineConsentDialog.collectAsStateWithLifecycle()
  val voiceTrainingState by viewModel.voiceTrainingState.collectAsStateWithLifecycle()
  val isKeyboardMinimized by KeyboardBubbleController.isMinimized.collectAsStateWithLifecycle()

  var pendingModelImportEngineId by remember { mutableStateOf<String?>(null) }
  var pendingTrainingMicRequest by remember { mutableStateOf(false) }
  var showOverlayPermissionDialog by remember { mutableStateOf(false) }

  val modelFilePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    val targetEngine = pendingModelImportEngineId
    pendingModelImportEngineId = null
    if (uri != null && targetEngine != null) {
      viewModel.importModelFromUri(targetEngine, uri)
    }
  }

  var currentTab by remember { mutableStateOf(CompanionTab.KEYBOARD) }
  val snackbarHostState = remember { SnackbarHostState() }

  // Runtime permission launcher for RECORD_AUDIO
  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    val forTraining = pendingTrainingMicRequest
    pendingTrainingMicRequest = false
    if (granted) {
      if (forTraining) {
        viewModel.startOrStopVoiceTrainingRecording(hasMicPermission = true)
      } else {
        viewModel.startOrStopDictation(hasMicPermission = true)
      }
    } else {
      viewModel.showToastMessage("Permission microphone refusée — la dictée reste inactive.")
    }
  }

  fun triggerDictation() {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    if (granted) {
      viewModel.startOrStopDictation(hasMicPermission = true)
    } else {
      pendingTrainingMicRequest = false
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  fun triggerTrainingRecording() {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    if (granted) {
      viewModel.startOrStopVoiceTrainingRecording(hasMicPermission = true)
    } else {
      pendingTrainingMicRequest = true
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  // Refresh IME enabled/selected status whenever app resumes
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus()
        viewModel.refreshSystemInfo()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(statusBanner) {
    statusBanner?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusBanner()
    }
  }

  LaunchedEffect(launchRequestToken) {
    if (launchRequestToken > 0) {
      if (requestedTab == "LANGUAGES") {
        currentTab = CompanionTab.LANGUAGES
      }
      if (requestedTrainTerm != null || requestedTab == "LANGUAGES") {
        viewModel.openVoiceTraining(requestedTrainTerm.orEmpty())
      }
      onConsumeLaunchRequest()
    }
  }

  // Back returns to Keyboard sandbox from secondary tabs
  BackHandler(enabled = currentTab != CompanionTab.KEYBOARD) {
    currentTab = CompanionTab.KEYBOARD
  }

  if (showOnlineConsent) {
    AlertDialog(
      onDismissRequest = viewModel::dismissOnlineConsentDialog,
      title = { Text("Autoriser un traitement vocal distant ?") },
      text = {
        Text(
          "Par défaut, LexBoard garde vos données localement. Activer le mode en ligne ou hybride peut transmettre votre audio à un service externe lorsque vous l'acceptez. Aucun service payant n'est activé sans votre accord."
        )
      },
      confirmButton = {
        Button(onClick = viewModel::confirmOnlineConsent) {
          Text("Autoriser explicitement")
        }
      },
      dismissButton = {
        TextButton(onClick = viewModel::dismissOnlineConsentDialog) {
          Text("Rester local")
        }
      },
    )
  }

  if (showOverlayPermissionDialog) {
    AlertDialog(
      onDismissRequest = { showOverlayPermissionDialog = false },
      title = { Text("Autoriser le rond surimprimé ?") },
      text = {
        Text(
          "Pour afficher la bulle flottante permettant de réactiver LexBoard par-dessus les autres applications, autorisez « Superposition / Afficher par-dessus » pour LexBoard."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showOverlayPermissionDialog = false
            KeyboardBubbleController.openOverlayPermissionSettings(context)
          }
        ) {
          Text("Ouvrir le réglage")
        }
      },
      dismissButton = {
        TextButton(onClick = { showOverlayPermissionDialog = false }) {
          Text("Annuler")
        }
      },
    )
  }

  fun toggleMinimizeBubble() {
    if (isKeyboardMinimized) {
      KeyboardBubbleController.restore(context)
      viewModel.showToastMessage("LexBoard réactivé.")
    } else if (KeyboardBubbleController.canDrawOverlays(context)) {
      KeyboardBubbleController.minimize(context)
      viewModel.showToastMessage("Clavier réduit en bulle flottante.")
    } else {
      showOverlayPermissionDialog = true
    }
  }

  VoiceAliasTrainingDialog(
    state = voiceTrainingState,
    activeEngineName = activeEngineName,
    existingAliases = settings.voiceAliases,
    onTargetChange = viewModel::updateVoiceTrainingTarget,
    onModeChange = viewModel::setVoiceTrainingMode,
    onPromptChange = viewModel::updateVoiceTrainingPrompt,
    onToggleProtectTarget = viewModel::toggleVoiceTrainingProtectTarget,
    onStartStopRecording = ::triggerTrainingRecording,
    onToggleTake = viewModel::toggleVoiceTrainingTake,
    onRemoveTake = viewModel::removeVoiceTrainingTake,
    onSplitTakeByWords = viewModel::splitVoiceTrainingTakeByWords,
    onClearTakes = viewModel::clearVoiceTrainingTakes,
    onSave = viewModel::saveVoiceTrainingAliases,
    onDismiss = viewModel::closeVoiceTraining,
  )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 760.dp

    Scaffold(
      containerColor = LexBackground,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = LexSurface) {
            CompanionTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(containerColor = LexSurface) {
            CompanionTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (currentTab) {
            CompanionTab.KEYBOARD -> KeyboardSandboxScreen(
              settings = settings,
              imeStatus = imeStatus,
              sandboxValue = sandboxValue,
              shiftState = shiftState,
              ctrlActive = ctrlActive,
              layer = layer,
              activePanel = activePanel,
              suggestions = suggestions,
              clipboardEntries = clipboardEntries,
              correctionReport = correctionReport,
              voiceState = voiceState,
              activeEngineName = activeEngineName,
              canUndo = canUndo,
              canRedo = canRedo,
              onOpenImeSettings = {
                runCatching {
                  context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }.onFailure {
                  viewModel.showToastMessage("Impossible d'ouvrir les paramètres clavier.")
                }
              },
              onOpenImePicker = {
                runCatching {
                  val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                  imm.showInputMethodPicker()
                }.onFailure {
                  viewModel.showToastMessage("Impossible d'ouvrir le sélecteur de clavier.")
                }
              },
              isKeyboardMinimized = isKeyboardMinimized,
              onToggleMinimizeBubble = ::toggleMinimizeBubble,
              onSandboxValueChange = viewModel::updateSandboxDirect,
              onLoadSample = viewModel::loadSampleSentence,
              onCharacter = viewModel::onSandboxCharacter,
              onBackspace = viewModel::onSandboxBackspace,
              onForwardDelete = viewModel::onSandboxForwardDelete,
              onEnter = viewModel::onSandboxEnter,
              onShiftTap = viewModel::onSandboxShiftTap,
              onShiftDoubleTap = viewModel::onSandboxShiftDoubleTap,
              onCtrlToggle = viewModel::onSandboxCtrlToggle,
              onLayerChange = viewModel::onSandboxLayerChange,
              onSpaceTap = viewModel::onSandboxSpace,
              onSpaceLongPress = viewModel::cycleLanguageMode,
              onCursorLeft = { viewModel.onSandboxMoveCursor(-1) },
              onCursorRight = { viewModel.onSandboxMoveCursor(1) },
              onToolbarAction = viewModel::onSandboxToolbarAction,
              onUndo = viewModel::onSandboxUndo,
              onRedo = viewModel::onSandboxRedo,
              onShortcutAction = viewModel::onSandboxShortcut,
              onOpenSettingsTab = { currentTab = CompanionTab.SETTINGS },
              onPasteText = {
                viewModel.onSandboxCharacter(it)
                viewModel.onSandboxToolbarAction(com.example.model.KeyboardPanel.NONE)
              },
              onTogglePinClipboard = viewModel.clipboardRepository::togglePin,
              onDeleteClipboard = viewModel.clipboardRepository::delete,
              onClearUnpinnedClipboard = viewModel.clipboardRepository::clearUnpinned,
              onSelectLanguage = viewModel::setLanguageMode,
              onSelectEnglishVariant = viewModel::setEnglishVariant,
              onSelectPostMode = viewModel::setPostDictationMode,
              onApplyCorrection = viewModel::applySandboxCorrection,
              onSuggestionTap = viewModel::applySandboxSuggestion,
              onDictationStartStop = ::triggerDictation,
              onInsertDictatedText = viewModel::insertDictatedText,
              onSelectWritingProfile = viewModel::setWritingProfile,
              onToggleProtectTechnical = { enabled ->
                viewModel.updateSetting { it.copy(protectTechnicalTerms = enabled) }
              },
              onToggleFuzzyVoice = viewModel::toggleFuzzyVoiceCorrection,
              onAddVoiceAlias = viewModel::addVoiceAlias,
              onRemoveVoiceAlias = viewModel::removeVoiceAlias,
              onOpenVoiceTraining = viewModel::openVoiceTraining,
            )

            CompanionTab.LANGUAGES -> LanguagesAndDictScreen(
              settings = settings,
              onSelectLanguage = viewModel::setLanguageMode,
              onSelectEnglishVariant = viewModel::setEnglishVariant,
              onToggleProtectTechnical = { enabled ->
                viewModel.updateSetting { it.copy(protectTechnicalTerms = enabled) }
              },
              onAddUserTerm = viewModel::addUserTerm,
              onRemoveUserTerm = viewModel::removeUserTerm,
              onAddProtectedTerm = viewModel::addProtectedTerm,
              onRemoveProtectedTerm = viewModel::removeProtectedTerm,
              onToggleFuzzyVoice = viewModel::toggleFuzzyVoiceCorrection,
              onAddVoiceAlias = viewModel::addVoiceAlias,
              onRemoveVoiceAlias = viewModel::removeVoiceAlias,
              onOpenVoiceTraining = viewModel::openVoiceTraining,
              onAnalyzeText = viewModel::analyzeCustomText,
            )

            CompanionTab.VOICE -> VoiceAndCompareScreen(
              settings = settings,
              engines = engines,
              memorySnapshot = memorySnapshot,
              voiceState = voiceState,
              modelCatalog = viewModel.modelCatalog,
              installedModels = installedModels,
              modelOperationState = modelOperationState,
              selectedModelFileName = selectedModelFileName,
              onSelectModelFile = viewModel::selectModelFileForTest,
              onSelectOperationMode = viewModel::setVoiceOperationMode,
              onSelectEngine = viewModel::selectVoiceEngine,
              onSelectWhisperTier = viewModel::setWhisperTier,
              onSelectPostMode = viewModel::setPostDictationMode,
              onDownloadPreset = viewModel::downloadModelPreset,
              onCancelDownload = viewModel::cancelModelDownload,
              onImportForEngine = { engineId ->
                pendingModelImportEngineId = engineId
                runCatching {
                  modelFilePickerLauncher.launch(arrayOf("*/*"))
                }.onFailure {
                  pendingModelImportEngineId = null
                  viewModel.showToastMessage("Aucun sélecteur de fichiers disponible sur l'appareil.")
                }
              },
              onDeleteModel = viewModel::deleteInstalledModel,
              onStartStopDictation = ::triggerDictation,
              onInsertDictatedText = { text ->
                viewModel.insertDictatedText(text)
                currentTab = CompanionTab.KEYBOARD
              },
              onAddVoiceAlias = viewModel::addVoiceAlias,
            )

            CompanionTab.PRIVACY -> PrivacyAndMemoryScreen(
              settings = settings,
              memorySnapshot = memorySnapshot,
              clipboardCount = clipboardEntries.size,
              onRefreshMemory = { viewModel.refreshSystemInfo() },
              onUpdateSetting = viewModel::updateSetting,
              onRequestOnlineConsent = { viewModel.setVoiceOperationMode(com.example.model.VoiceOperationMode.ONLINE) },
              onPurgeData = viewModel::purgeAllPrivacyData,
            )

            CompanionTab.SETTINGS -> SettingsScreen(
              settings = settings,
              onUpdateSetting = viewModel::updateSetting,
              onSelectWritingProfile = viewModel::setWritingProfile,
            )
          }
        }
      }
    }
  }
}

private fun tabIcon(tab: CompanionTab, selected: Boolean): ImageVector =
  when (tab) {
    CompanionTab.KEYBOARD -> if (selected) Icons.Filled.Keyboard else Icons.Outlined.Keyboard
    CompanionTab.LANGUAGES -> if (selected) Icons.Filled.Translate else Icons.Outlined.Translate
    CompanionTab.VOICE -> if (selected) Icons.Filled.Mic else Icons.Outlined.Mic
    CompanionTab.PRIVACY -> if (selected) Icons.Filled.Lock else Icons.Outlined.Lock
    CompanionTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
  }
