package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipboardEntry
import com.example.model.CorrectionReport
import com.example.model.DetectedTokenLanguage
import com.example.model.EnglishVariant
import com.example.model.KeyboardLayer
import com.example.model.KeyboardPanel
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.PostDictationMode
import com.example.model.ShiftState
import com.example.model.VoiceUiState
import com.example.model.WritingProfile
import com.example.ui.keyboard.LexBoardKeyboard
import com.example.ui.theme.LexBlueContainer
import com.example.ui.theme.LexBluePrimary
import com.example.ui.theme.LexBlueStrong
import com.example.ui.theme.LexEmerald
import com.example.ui.theme.LexEmeraldContainer
import com.example.ui.theme.LexOutline
import com.example.ui.theme.LexSurface
import com.example.ui.theme.LexSurfaceVariant
import com.example.ui.theme.LexTextPrimary
import com.example.ui.theme.LexTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardSandboxScreen(
  settings: LexBoardSettings,
  imeStatus: ImeSystemStatus,
  sandboxValue: TextFieldValue,
  shiftState: ShiftState,
  ctrlActive: Boolean,
  layer: KeyboardLayer,
  activePanel: KeyboardPanel,
  suggestions: List<String>,
  clipboardEntries: List<ClipboardEntry>,
  correctionReport: CorrectionReport?,
  voiceState: VoiceUiState,
  activeEngineName: String,
  canUndo: Boolean,
  canRedo: Boolean,
  onOpenImeSettings: () -> Unit,
  onOpenImePicker: () -> Unit,
  isKeyboardMinimized: Boolean,
  onToggleMinimizeBubble: () -> Unit,
  onSandboxValueChange: (TextFieldValue) -> Unit,
  onLoadSample: (String) -> Unit,
  onCharacter: (String) -> Unit,
  onBackspace: () -> Unit,
  onForwardDelete: () -> Unit,
  onEnter: () -> Unit,
  onShiftTap: () -> Unit,
  onShiftDoubleTap: () -> Unit,
  onCtrlToggle: () -> Unit,
  onLayerChange: (KeyboardLayer) -> Unit,
  onSpaceTap: () -> Unit,
  onSpaceLongPress: () -> Unit,
  onCursorLeft: () -> Unit,
  onCursorRight: () -> Unit,
  onToolbarAction: (KeyboardPanel) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onShortcutAction: (Char) -> Unit,
  onOpenSettingsTab: () -> Unit,
  onPasteText: (String) -> Unit,
  onTogglePinClipboard: (String) -> Unit,
  onDeleteClipboard: (String) -> Unit,
  onClearUnpinnedClipboard: () -> Unit,
  onSelectLanguage: (LanguageMode) -> Unit,
  onSelectEnglishVariant: (EnglishVariant) -> Unit,
  onSelectPostMode: (PostDictationMode) -> Unit,
  onApplyCorrection: (String) -> Unit,
  onSuggestionTap: (String) -> Unit,
  onDictationStartStop: () -> Unit,
  onInsertDictatedText: (String) -> Unit,
  onSelectWritingProfile: (WritingProfile) -> Unit,
  onToggleProtectTechnical: (Boolean) -> Unit,
  onToggleFuzzyVoice: (Boolean) -> Unit,
  onAddVoiceAlias: (String, String) -> Unit,
  onRemoveVoiceAlias: (String) -> Unit,
  onOpenVoiceTraining: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    // Scrollable upper sandbox & IME activation area
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Compact Brand Header + Privacy Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "LexBoard",
              style = MaterialTheme.typography.headlineSmall,
              color = LexTextPrimary,
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = LexBlueContainer,
            ) {
              Text(
                text = "0.2.0",
                style = MaterialTheme.typography.labelSmall,
                color = LexBluePrimary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = "Your keyboard. Your languages. Your words.",
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = CircleShape,
          color = if (settings.localOnlyPrivacy) LexEmeraldContainer else LexBlueContainer,
          border = BorderStroke(1.dp, if (settings.localOnlyPrivacy) LexEmerald.copy(alpha = 0.45f) else LexBluePrimary),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = if (settings.localOnlyPrivacy) Icons.Filled.Lock else Icons.Filled.Shield,
              contentDescription = null,
              tint = if (settings.localOnlyPrivacy) LexEmerald else LexBluePrimary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (settings.localOnlyPrivacy) "Local" else "Hybride",
              style = MaterialTheme.typography.labelMedium,
              color = if (settings.localOnlyPrivacy) LexEmerald else LexBluePrimary,
            )
          }
        }
      }

      // System IME Setup Row
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (imeStatus.isSelected) Icons.Filled.CheckCircle else Icons.Filled.Keyboard,
            contentDescription = null,
            tint = if (imeStatus.isSelected) LexEmerald else LexBluePrimary,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when {
                imeStatus.isSelected -> "LexBoard est votre clavier actif"
                imeStatus.isEnabled -> "LexBoard activé — prêt à sélectionner"
                else -> "Activez LexBoard dans Android"
              },
              style = MaterialTheme.typography.labelMedium,
              color = LexTextPrimary,
            )
            Text(
              text = "Testez librement le clavier ci-dessous.",
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextSecondary,
              fontSize = 11.sp,
            )
          }
          if (!imeStatus.isEnabled) {
            Button(
              onClick = onOpenImeSettings,
              colors = ButtonDefaults.buttonColors(containerColor = LexBlueStrong),
              modifier = Modifier.testTag("enable_ime_button"),
            ) {
              Text("Activer", fontSize = 12.sp)
            }
          } else if (!imeStatus.isSelected) {
            OutlinedButton(
              onClick = onOpenImePicker,
              border = BorderStroke(1.dp, LexBluePrimary),
              modifier = Modifier.testTag("select_ime_button"),
            ) {
              Icon(Icons.Filled.SettingsInputComponent, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Choisir", fontSize = 12.sp, color = LexBluePrimary)
            }
          }
        }
      }

      // Floating Bubble Minimize Toggle Card
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("minimize_bubble_card"),
        shape = RoundedCornerShape(12.dp),
        color = if (isKeyboardMinimized) LexBlueContainer.copy(alpha = 0.6f) else LexSurface,
        border = BorderStroke(1.dp, if (isKeyboardMinimized) LexBluePrimary else LexOutline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isKeyboardMinimized) Icons.Filled.Keyboard else Icons.Filled.KeyboardHide,
            contentDescription = null,
            tint = if (isKeyboardMinimized) LexBluePrimary else LexTextSecondary,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isKeyboardMinimized) "Clavier réduit en bulle flottante" else "Mode bulle flottante",
              style = MaterialTheme.typography.labelMedium,
              color = LexTextPrimary,
            )
            Text(
              text = if (isKeyboardMinimized) {
                "Appui court sur la bulle : dicter / arrêter (texte inséré directement). Appui long : réafficher le clavier."
              } else {
                "Réduit le clavier en bulle micro : appui court pour dicter, appui long pour réafficher le clavier."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextSecondary,
              fontSize = 11.sp,
            )
          }
          Button(
            onClick = onToggleMinimizeBubble,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isKeyboardMinimized) LexEmerald else LexBlueStrong,
            ),
            modifier = Modifier.testTag("toggle_minimize_bubble_button"),
          ) {
            Text(if (isKeyboardMinimized) "Réactiver" else "Réduire", fontSize = 12.sp)
          }
        }
      }

      // Live Interactive Editor Area (connected directly to the embedded LexBoard keyboard)
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sandbox_editor_card"),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, if (ctrlActive) LexBluePrimary else LexOutline),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Zone de saisie",
                style = MaterialTheme.typography.labelMedium,
                color = LexTextSecondary,
              )
              if (ctrlActive) {
                Surface(shape = RoundedCornerShape(5.dp), color = LexBlueStrong) {
                  Text(
                    text = "CTRL ACTIF",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexTextPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
            correctionReport?.let { report ->
              Text(
                text = "${report.protectedCount} termes protégés · ${report.dominantLanguage.label}",
                style = MaterialTheme.typography.labelSmall,
                color = LexEmerald,
              )
            }
          }

          BasicTextField(
            value = sandboxValue,
            onValueChange = onSandboxValueChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
              color = LexTextPrimary,
              fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(LexBluePrimary),
            modifier = Modifier
              .fillMaxWidth()
              .height(64.dp)
              .testTag("sandbox_text_field"),
          )

          // Live Bilingual & Technical Protection Token Strip
          if (correctionReport != null && correctionReport.tokens.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              correctionReport.tokens.take(14).forEach { token ->
                val bg = when {
                  token.isProtected -> LexEmeraldContainer
                  token.language == DetectedTokenLanguage.ENGLISH -> LexBlueContainer
                  else -> LexSurfaceVariant
                }
                val fg = when {
                  token.isProtected -> LexEmerald
                  token.language == DetectedTokenLanguage.ENGLISH -> LexBluePrimary
                  else -> LexTextSecondary
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(bg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = "${token.text} [${token.language.label}]",
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    fontSize = 10.sp,
                  )
                }
              }
            }
          }

          // Quick sample chips to showcase FR / EN UK-US / Bilingual protection
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            SampleChip("Bilingue") {
              onSelectLanguage(LanguageMode.BILINGUAL)
              onLoadSample("Je vais modifier le build.gradle.kts avant de lancer GitHub Actions.")
            }
            SampleChip("EN UK/US") {
              onSelectLanguage(LanguageMode.ENGLISH)
              onLoadSample("Please organise the colour palette in the centre.")
            }
            SampleChip("Code") {
              onSelectLanguage(LanguageMode.BILINGUAL)
              onLoadSample("Vérifier BilingualKeyboardService.kt et Ctrl+Shift+Z.")
            }
            Spacer(Modifier.weight(1f))
            Text(
              text = "Effacer",
              style = MaterialTheme.typography.labelMedium,
              color = LexBluePrimary,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onLoadSample("") }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    // Embedded exact Samsung-faithful LexBoard AZERTY Keyboard (always docked & interactive!)
    LexBoardKeyboard(
      settings = settings,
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
      onCharacter = onCharacter,
      onBackspace = onBackspace,
      onForwardDelete = onForwardDelete,
      onEnter = onEnter,
      onShiftTap = onShiftTap,
      onShiftDoubleTap = onShiftDoubleTap,
      onCtrlToggle = onCtrlToggle,
      onLayerChange = onLayerChange,
      onSpaceTap = onSpaceTap,
      onSpaceLongPress = onSpaceLongPress,
      onGlobeTap = onOpenImePicker,
      onCursorLeft = onCursorLeft,
      onCursorRight = onCursorRight,
      onToolbarAction = onToolbarAction,
      onUndo = onUndo,
      onRedo = onRedo,
      onShortcutAction = onShortcutAction,
      onOpenSettings = onOpenSettingsTab,
      onPasteText = onPasteText,
      onTogglePinClipboard = onTogglePinClipboard,
      onDeleteClipboard = onDeleteClipboard,
      onClearUnpinnedClipboard = onClearUnpinnedClipboard,
      onSelectLanguage = onSelectLanguage,
      onSelectEnglishVariant = onSelectEnglishVariant,
      onSelectPostMode = onSelectPostMode,
      onApplyCorrection = onApplyCorrection,
      onSuggestionTap = onSuggestionTap,
      onDictationStartStop = onDictationStartStop,
      onInsertDictatedText = onInsertDictatedText,
      onSelectWritingProfile = onSelectWritingProfile,
      onToggleProtectTechnical = onToggleProtectTechnical,
      onToggleFuzzyVoice = onToggleFuzzyVoice,
      onAddVoiceAlias = onAddVoiceAlias,
      onRemoveVoiceAlias = onRemoveVoiceAlias,
      onOpenVoiceTraining = onOpenVoiceTraining,
      allowAliasTextInputInDictation = true,
      onMinimizeToBubble = onToggleMinimizeBubble,
      modifier = Modifier.testTag("embedded_lexboard_keyboard"),
    )
  }
}

@Composable
private fun SampleChip(label: String, onClick: () -> Unit) {
  Surface(
    modifier = Modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(7.dp),
    color = LexSurfaceVariant,
    border = BorderStroke(1.dp, LexOutline),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = LexTextPrimary,
      fontSize = 11.sp,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
    )
  }
}
