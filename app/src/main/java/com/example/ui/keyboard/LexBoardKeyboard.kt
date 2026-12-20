package com.example.ui.keyboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipboardEntry
import com.example.model.CorrectionReport
import com.example.model.EnglishVariant
import com.example.model.KeyboardLayer
import com.example.model.KeyboardPanel
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.PostDictationMode
import com.example.model.ShiftState
import com.example.model.VoiceUiState
import com.example.model.WritingProfile

private data class KeySpec(
  val primary: String,
  val secondary: String? = null,
  val alternates: List<String> = emptyList(),
  val weight: Float = 1f,
)

private val numericRow = listOf(
  KeySpec("1", "!", listOf("!")),
  KeySpec("2", "@", listOf("@", "é", "²")),
  KeySpec("3", "#", listOf("#")),
  KeySpec("4", "$", listOf("$", "€")),
  KeySpec("5", "%", listOf("%")),
  KeySpec("6", "^", listOf("^")),
  KeySpec("7", "&", listOf("&", "è")),
  KeySpec("8", "*", listOf("*")),
  KeySpec("9", "(", listOf("(", "ç")),
  KeySpec("0", ")", listOf(")", "à")),
)

private val azertyRow1 = listOf(
  KeySpec("a", alternates = listOf("à", "â", "ä", "æ")),
  KeySpec("z"),
  KeySpec("e", alternates = listOf("é", "è", "ê", "ë", "€")),
  KeySpec("r"),
  KeySpec("t"),
  KeySpec("y", alternates = listOf("ÿ")),
  KeySpec("u", alternates = listOf("ù", "û", "ü")),
  KeySpec("i", alternates = listOf("î", "ï")),
  KeySpec("o", alternates = listOf("ô", "ö", "œ")),
  KeySpec("p"),
)

private val azertyRow2 = listOf(
  KeySpec("q"),
  KeySpec("s"),
  KeySpec("d"),
  KeySpec("f"),
  KeySpec("g"),
  KeySpec("h"),
  KeySpec("j"),
  KeySpec("k"),
  KeySpec("l"),
  KeySpec("m"),
)

private val azertyRow3 = listOf(
  KeySpec("w"),
  KeySpec("x"),
  KeySpec("c", alternates = listOf("ç")),
  KeySpec("v"),
  KeySpec("b"),
  KeySpec("n", alternates = listOf("ñ")),
  KeySpec(",", "\"", listOf("\"", ";", ":")),
  KeySpec(".", "!", listOf("!", "…")),
  KeySpec(".", "?", listOf("?", "'")),
)

private val symbolsPage1Row1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val symbolsPage1Row2 = listOf("+", "×", "÷", "=", "/", "_", "<", ">", "[", "]")
private val symbolsPage1Row3 = listOf("!", "@", "#", "€", "%", "^", "&", "*", "(", ")")
private val symbolsPage1Row4 = listOf("-", "'", "\"", ":", ";", ",", "?", "§", "\\")

private val symbolsPage2Row1 = listOf("°", "•", "○", "●", "□", "■", "♤", "♡", "◇", "♧")
private val symbolsPage2Row2 = listOf("`", "~", "|", "{", "}", "£", "¥", "¢", "±", "≈")
private val symbolsPage2Row3 = listOf("«", "»", "“", "”", "—", "–", "…", "©", "®", "™")
private val symbolsPage2Row4 = listOf("²", "³", "¼", "½", "¾", "≠", "≤", "≥", "μ")

/**
 * Samsung-faithful LexBoard AZERTY keyboard composable.
 * Note: The Emoji icon at the start of the reference screenshot toolbar is intentionally omitted.
 */
@Composable
fun LexBoardKeyboard(
  settings: LexBoardSettings,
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
  onGlobeTap: () -> Unit,
  onCursorLeft: () -> Unit,
  onCursorRight: () -> Unit,
  onToolbarAction: (KeyboardPanel) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onShortcutAction: (Char) -> Unit,
  onOpenSettings: () -> Unit,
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
  onSelectWritingProfile: (WritingProfile) -> Unit = {},
  onToggleProtectTechnical: (Boolean) -> Unit = {},
  onToggleFuzzyVoice: (Boolean) -> Unit = {},
  onAddVoiceAlias: (String, String) -> Unit = { _, _ -> },
  onRemoveVoiceAlias: (String) -> Unit = {},
  onOpenVoiceTraining: (String) -> Unit = {},
  allowAliasTextInputInDictation: Boolean = true,
  onMinimizeToBubble: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  var longPressPopupKey by remember { mutableStateOf<KeySpec?>(null) }

  fun haptic() {
    if (settings.hapticFeedback) {
      view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .background(SamsungKeyboardColors.KeyboardBackground),
  ) {
    val isWide = maxWidth >= 600.dp
    val baseKeyHeight = (if (isWide) 52.dp else 48.dp) * settings.keyHeightScale
    val keyGap = settings.keySpacingDp.dp
    val sidePad = if (isWide) 10.dp else 4.dp
    val keyCorner = if (isWide) 8.dp else 6.dp
    val keyFontSize = if (isWide) 21.sp else 19.sp
    val subFontSize = if (isWide) 11.sp else 10.sp
    val toolbarHeight = if (isWide) 50.dp else 48.dp

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = if (isWide) 6.dp else 4.dp),
    ) {
      // Top Samsung-style Toolbar (NO Emoji icon!)
      LexBoardToolbar(
        height = toolbarHeight,
        activePanel = activePanel,
        showUndo = settings.showUndoInToolbar,
        canUndo = canUndo,
        isDictating = voiceState is VoiceUiState.Listening,
        onClipboard = { haptic(); onToolbarAction(KeyboardPanel.CLIPBOARD) },
        onUndo = { haptic(); onUndo() },
        onTools = { haptic(); onToolbarAction(KeyboardPanel.TOOLS) },
        onLayout = { haptic(); onToolbarAction(KeyboardPanel.LAYOUT) },
        onWriting = { haptic(); onToolbarAction(KeyboardPanel.WRITING) },
        onSettings = { haptic(); onOpenSettings() },
        onDictation = { haptic(); onToolbarAction(KeyboardPanel.DICTATION) },
        onMinimizeToBubble = onMinimizeToBubble?.let { cb -> { haptic(); cb() } },
        onMoreMenu = { haptic(); onToolbarAction(KeyboardPanel.MORE_MENU) },
      )

      // Inline suggestion strip appears only when relevant so idle view matches screenshot
      AnimatedVisibility(visible = suggestions.isNotEmpty() && activePanel == KeyboardPanel.NONE) {
        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .background(SamsungKeyboardColors.ToolbarBackground)
            .padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(suggestions) { suggestion ->
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(SamsungKeyboardColors.PanelCardBg)
                .clickable { haptic(); onSuggestionTap(suggestion) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Text(
                text = suggestion,
                color = SamsungKeyboardColors.KeyTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }

      // Popup strip for long-press accents or secondary symbols
      AnimatedVisibility(visible = longPressPopupKey != null) {
        longPressPopupKey?.let { key ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(SamsungKeyboardColors.PanelCardBg)
              .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            key.alternates.forEach { alt ->
              val output = if (shiftState != ShiftState.OFF) alt.uppercase() else alt
              Box(
                modifier = Modifier
                  .padding(horizontal = 4.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(SamsungKeyboardColors.KeyPrimaryBg)
                  .clickable {
                    haptic()
                    onCharacter(output)
                    longPressPopupKey = null
                  }
                  .padding(horizontal = 14.dp, vertical = 8.dp),
              ) {
                Text(
                  text = output,
                  color = SamsungKeyboardColors.KeyTextPrimary,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Fermer",
              color = SamsungKeyboardColors.KeyTextSecondary,
              fontSize = 12.sp,
              modifier = Modifier
                .clickable { longPressPopupKey = null }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            )
          }
        }
      }

      // Active sub-panel or main key grid
      when (activePanel) {
        KeyboardPanel.CLIPBOARD -> ClipboardPanel(
          entries = clipboardEntries,
          historyEnabled = settings.clipboardHistoryEnabled,
          onPasteText = { haptic(); onPasteText(it) },
          onTogglePin = onTogglePinClipboard,
          onDelete = onDeleteClipboard,
          onClearUnpinned = onClearUnpinnedClipboard,
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.TOOLS -> ToolsPanel(
          canUndo = canUndo,
          canRedo = canRedo,
          onShortcutAction = { haptic(); onShortcutAction(it) },
          onCommitText = { haptic(); onCharacter(it) },
          onBackspace = { haptic(); onBackspace() },
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.LAYOUT -> LayoutLanguagePanel(
          settings = settings,
          onSelectLanguage = { haptic(); onSelectLanguage(it) },
          onSelectEnglishVariant = { haptic(); onSelectEnglishVariant(it) },
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.WRITING -> WritingToolsPanel(
          report = correctionReport,
          postMode = settings.postDictationMode,
          onSelectPostMode = onSelectPostMode,
          onApplyCorrection = { haptic(); onApplyCorrection(it) },
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.DICTATION -> DictationPanel(
          voiceState = voiceState,
          operationMode = settings.voiceOperationMode,
          engineName = activeEngineName,
          isLocalOnly = settings.localOnlyPrivacy,
          postMode = settings.postDictationMode,
          writingProfile = settings.writingProfile,
          protectTechnicalTerms = settings.protectTechnicalTerms,
          enableFuzzyVoiceCorrection = settings.enableFuzzyVoiceCorrection,
          voiceAliases = settings.voiceAliases,
          protectedTerms = settings.protectedTerms,
          clipboardLatestText = clipboardEntries.firstOrNull()?.text,
          allowAliasTextInput = allowAliasTextInputInDictation,
          onStartStop = { haptic(); onDictationStartStop() },
          onInsertText = { haptic(); onInsertDictatedText(it) },
          onSelectPostMode = { haptic(); onSelectPostMode(it) },
          onSelectWritingProfile = { haptic(); onSelectWritingProfile(it) },
          onToggleProtectTechnical = { haptic(); onToggleProtectTechnical(it) },
          onToggleFuzzyVoice = { haptic(); onToggleFuzzyVoice(it) },
          onAddVoiceAlias = { heard, target -> haptic(); onAddVoiceAlias(heard, target) },
          onRemoveVoiceAlias = { heard -> haptic(); onRemoveVoiceAlias(heard) },
          onOpenVoiceTraining = { target -> haptic(); onOpenVoiceTraining(target) },
          onOpenSettings = onOpenSettings,
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.MORE_MENU -> OverflowMenuPanel(
          canUndo = canUndo,
          canRedo = canRedo,
          onUndo = { haptic(); onUndo() },
          onRedo = { haptic(); onRedo() },
          onOpenSettings = onOpenSettings,
          onClose = { onToolbarAction(KeyboardPanel.NONE) },
        )
        KeyboardPanel.NONE -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = sidePad, vertical = keyGap),
            verticalArrangement = Arrangement.spacedBy(keyGap),
          ) {
            if (layer == KeyboardLayer.ALPHA) {
              // Row 1: Numeric 1..0 + Del
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
              ) {
                numericRow.forEach { spec ->
                  KeyboardKeySurface(
                    modifier = Modifier
                      .weight(spec.weight)
                      .height(baseKeyHeight)
                      .testTag("key_${spec.primary}"),
                    cornerRadius = keyCorner,
                    isSpecial = false,
                    onClick = {
                      haptic()
                      longPressPopupKey = null
                      onCharacter(spec.primary)
                    },
                    onLongClick = {
                      haptic()
                      if (spec.alternates.size == 1) {
                        onCharacter(spec.alternates.first())
                      } else if (spec.alternates.isNotEmpty()) {
                        longPressPopupKey = spec
                      }
                    },
                  ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
                      spec.secondary?.let { sub ->
                        Text(
                          text = sub,
                          color = SamsungKeyboardColors.KeyTextSecondary,
                          fontSize = subFontSize,
                          modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp, top = 1.dp),
                        )
                      }
                      Text(
                        text = spec.primary,
                        color = SamsungKeyboardColors.KeyTextPrimary,
                        fontSize = keyFontSize,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.align(Alignment.Center),
                      )
                    }
                  }
                }
                KeyboardKeySurface(
                  modifier = Modifier
                    .weight(1.3f)
                    .height(baseKeyHeight)
                    .testTag("key_del"),
                  cornerRadius = keyCorner,
                  isSpecial = true,
                  onClick = { haptic(); onForwardDelete() },
                ) {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                      text = "Del",
                      color = SamsungKeyboardColors.KeyTextPrimary,
                      fontSize = if (isWide) 17.sp else 14.sp,
                      fontWeight = FontWeight.Normal,
                    )
                  }
                }
              }

              // Row 2: A Z E R T Y U I O P + Backspace
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
              ) {
                azertyRow1.forEach { spec ->
                  val display = if (shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary.lowercase()
                  val output = if (shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary.lowercase()
                  KeyboardKeySurface(
                    modifier = Modifier
                      .weight(spec.weight)
                      .height(baseKeyHeight)
                      .testTag("key_${spec.primary}"),
                    cornerRadius = keyCorner,
                    isSpecial = false,
                    onClick = {
                      haptic()
                      longPressPopupKey = null
                      onCharacter(output)
                    },
                    onLongClick = {
                      if (spec.alternates.isNotEmpty()) {
                        haptic()
                        longPressPopupKey = spec
                      }
                    },
                  ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                      Text(
                        text = display,
                        color = if (ctrlActive && spec.primary in listOf("a", "c", "v", "x", "z", "y")) {
                          SamsungKeyboardColors.ShiftBlue
                        } else {
                          SamsungKeyboardColors.KeyTextPrimary
                        },
                        fontSize = keyFontSize,
                        fontWeight = FontWeight.Normal,
                      )
                    }
                  }
                }
                KeyboardKeySurface(
                  modifier = Modifier
                    .weight(1.55f)
                    .height(baseKeyHeight)
                    .testTag("key_backspace"),
                  cornerRadius = keyCorner,
                  isSpecial = true,
                  onClick = { haptic(); onBackspace() },
                ) {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.Backspace,
                      contentDescription = "Effacer à gauche",
                      tint = SamsungKeyboardColors.KeyTextPrimary,
                      modifier = Modifier.size(if (isWide) 24.dp else 21.dp),
                    )
                  }
                }
              }

              // Row 3: slight indent + Q S D F G H J K L M + Enter
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
              ) {
                if (isWide) Spacer(Modifier.weight(0.28f))
                azertyRow2.forEach { spec ->
                  val display = if (shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary.lowercase()
                  val output = if (shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary.lowercase()
                  KeyboardKeySurface(
                    modifier = Modifier
                      .weight(spec.weight)
                      .height(baseKeyHeight)
                      .testTag("key_${spec.primary}"),
                    cornerRadius = keyCorner,
                    isSpecial = false,
                    onClick = {
                      haptic()
                      longPressPopupKey = null
                      onCharacter(output)
                    },
                  ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                      Text(
                        text = display,
                        color = SamsungKeyboardColors.KeyTextPrimary,
                        fontSize = keyFontSize,
                        fontWeight = FontWeight.Normal,
                      )
                    }
                  }
                }
                KeyboardKeySurface(
                  modifier = Modifier
                    .weight(1.55f)
                    .height(baseKeyHeight)
                    .testTag("key_enter"),
                  cornerRadius = keyCorner,
                  isSpecial = true,
                  onClick = { haptic(); onEnter() },
                ) {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.KeyboardReturn,
                      contentDescription = "Entrée",
                      tint = SamsungKeyboardColors.KeyTextPrimary,
                      modifier = Modifier.size(if (isWide) 24.dp else 21.dp),
                    )
                  }
                }
              }

              // Row 4: Shift + W X C V B N , . . + Shift
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
              ) {
                ShiftKey(
                  shiftState = shiftState,
                  cornerRadius = keyCorner,
                  isWide = isWide,
                  modifier = Modifier
                    .weight(1.22f)
                    .height(baseKeyHeight)
                    .testTag("key_shift_left"),
                  onClick = { haptic(); onShiftTap() },
                  onDoubleClick = { haptic(); onShiftDoubleTap() },
                  onLongClick = { haptic(); onShiftDoubleTap() },
                )
                azertyRow3.forEach { spec ->
                  val isLetter = spec.primary.length == 1 && spec.primary[0].isLetter()
                  val output = if (isLetter && shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary
                  KeyboardKeySurface(
                    modifier = Modifier
                      .weight(spec.weight)
                      .height(baseKeyHeight)
                      .testTag("key_${if (spec.secondary != null) "punct_${spec.secondary}" else spec.primary}"),
                    cornerRadius = keyCorner,
                    isSpecial = false,
                    onClick = {
                      haptic()
                      longPressPopupKey = null
                      onCharacter(output)
                    },
                    onLongClick = {
                      haptic()
                      val secondary = spec.secondary
                      if (secondary != null) {
                        onCharacter(secondary)
                      } else if (spec.alternates.isNotEmpty()) {
                        longPressPopupKey = spec
                      }
                    },
                  ) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
                      spec.secondary?.let { sub ->
                        Text(
                          text = sub,
                          color = SamsungKeyboardColors.KeyTextSecondary,
                          fontSize = if (isWide) 13.sp else 11.sp,
                          modifier = Modifier.align(Alignment.TopEnd).padding(end = 3.dp, top = 2.dp),
                        )
                      }
                      Text(
                        text = if (isLetter) {
                          if (shiftState != ShiftState.OFF) spec.primary.uppercase() else spec.primary.lowercase()
                        } else {
                          spec.primary
                        },
                        color = if (ctrlActive && spec.primary in listOf("c", "v", "x", "z")) {
                          SamsungKeyboardColors.ShiftBlue
                        } else {
                          SamsungKeyboardColors.KeyTextPrimary
                        },
                        fontSize = keyFontSize,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.align(Alignment.Center),
                      )
                    }
                  }
                }
                ShiftKey(
                  shiftState = shiftState,
                  cornerRadius = keyCorner,
                  isWide = isWide,
                  modifier = Modifier
                    .weight(1.22f)
                    .height(baseKeyHeight)
                    .testTag("key_shift_right"),
                  onClick = { haptic(); onShiftTap() },
                  onDoubleClick = { haptic(); onShiftDoubleTap() },
                  onLongClick = { haptic(); onShiftDoubleTap() },
                )
              }
            } else {
              // Symbols layer (1/2 or 2/2)
              val r1 = if (layer == KeyboardLayer.SYMBOLS_1) symbolsPage1Row1 else symbolsPage2Row1
              val r2 = if (layer == KeyboardLayer.SYMBOLS_1) symbolsPage1Row2 else symbolsPage2Row2
              val r3 = if (layer == KeyboardLayer.SYMBOLS_1) symbolsPage1Row3 else symbolsPage2Row3
              val r4 = if (layer == KeyboardLayer.SYMBOLS_1) symbolsPage1Row4 else symbolsPage2Row4

              SymbolRow(r1, baseKeyHeight, keyGap, keyCorner, keyFontSize, hasTrailingDel = true, onChar = { haptic(); onCharacter(it) }, onTrailing = { haptic(); onForwardDelete() })
              SymbolRow(r2, baseKeyHeight, keyGap, keyCorner, keyFontSize, hasTrailingBackspace = true, onChar = { haptic(); onCharacter(it) }, onTrailing = { haptic(); onBackspace() })
              SymbolRow(r3, baseKeyHeight, keyGap, keyCorner, keyFontSize, hasTrailingEnter = true, onChar = { haptic(); onCharacter(it) }, onTrailing = { haptic(); onEnter() })
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
              ) {
                KeyboardKeySurface(
                  modifier = Modifier.weight(1.3f).height(baseKeyHeight).testTag("key_symbols_page"),
                  cornerRadius = keyCorner,
                  isSpecial = true,
                  onClick = {
                    haptic()
                    onLayerChange(
                      if (layer == KeyboardLayer.SYMBOLS_1) KeyboardLayer.SYMBOLS_2 else KeyboardLayer.SYMBOLS_1
                    )
                  },
                ) {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                      text = if (layer == KeyboardLayer.SYMBOLS_1) "1/2" else "2/2",
                      color = SamsungKeyboardColors.KeyTextPrimary,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Medium,
                    )
                  }
                }
                r4.forEach { sym ->
                  KeyboardKeySurface(
                    modifier = Modifier.weight(1f).height(baseKeyHeight),
                    cornerRadius = keyCorner,
                    isSpecial = false,
                    onClick = { haptic(); onCharacter(sym) },
                  ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                      Text(sym, color = SamsungKeyboardColors.KeyTextPrimary, fontSize = keyFontSize)
                    }
                  }
                }
                KeyboardKeySurface(
                  modifier = Modifier.weight(1.3f).height(baseKeyHeight),
                  cornerRadius = keyCorner,
                  isSpecial = true,
                  onClick = { haptic(); onBackspace() },
                ) {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                      Icons.AutoMirrored.Outlined.Backspace,
                      contentDescription = "Effacer",
                      tint = SamsungKeyboardColors.KeyTextPrimary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }

            // Row 5 (Bottom Row): Ctrl | !#1 | Large Spacebar | Globe | < | >
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(keyGap),
            ) {
              // Ctrl key (lights up blue when active)
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(1.05f)
                  .height(baseKeyHeight)
                  .testTag("key_ctrl"),
                cornerRadius = keyCorner,
                isSpecial = true,
                isHighlighted = ctrlActive,
                highlightColor = SamsungKeyboardColors.CtrlActiveBg,
                highlightBorder = SamsungKeyboardColors.CtrlActiveBorder,
                onClick = { haptic(); onCtrlToggle() },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = "Ctrl",
                    color = if (ctrlActive) Color.White else SamsungKeyboardColors.KeyTextPrimary,
                    fontSize = if (isWide) 17.sp else 14.sp,
                    fontWeight = if (ctrlActive) FontWeight.SemiBold else FontWeight.Normal,
                  )
                }
              }

              // !#1 / ABC layer toggle
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(1.05f)
                  .height(baseKeyHeight)
                  .testTag("key_symbols_toggle"),
                cornerRadius = keyCorner,
                isSpecial = true,
                onClick = {
                  haptic()
                  onLayerChange(
                    if (layer == KeyboardLayer.ALPHA) KeyboardLayer.SYMBOLS_1 else KeyboardLayer.ALPHA
                  )
                },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = if (layer == KeyboardLayer.ALPHA) "!#1" else "ABC",
                    color = SamsungKeyboardColors.KeyTextPrimary,
                    fontSize = if (isWide) 17.sp else 14.sp,
                    fontWeight = FontWeight.Normal,
                  )
                }
              }

              // Large Spacebar showing current language mode (perfectly centered)
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(if (isWide) 6.3f else 4.9f)
                  .height(baseKeyHeight)
                  .testTag("key_spacebar"),
                cornerRadius = keyCorner,
                isSpecial = false,
                onClick = { haptic(); onSpaceTap() },
                onLongClick = { haptic(); onSpaceLongPress() },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = settings.languageMode.displaySpaceLabel(settings.englishVariant),
                    color = SamsungKeyboardColors.KeyTextPrimary,
                    fontSize = if (isWide) 16.sp else 13.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              // Globe (switches Android Input Method, NOT language mode)
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(1.0f)
                  .height(baseKeyHeight)
                  .testTag("key_globe"),
                cornerRadius = keyCorner,
                isSpecial = true,
                onClick = { haptic(); onGlobeTap() },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = "Changer de clavier Android",
                    tint = SamsungKeyboardColors.KeyTextPrimary,
                    modifier = Modifier.size(if (isWide) 24.dp else 20.dp),
                  )
                }
              }

              // Left Arrow
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(0.95f)
                  .height(baseKeyHeight)
                  .testTag("key_arrow_left"),
                cornerRadius = keyCorner,
                isSpecial = true,
                onClick = { haptic(); onCursorLeft() },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Déplacer le curseur à gauche",
                    tint = SamsungKeyboardColors.KeyTextPrimary,
                    modifier = Modifier.size(if (isWide) 26.dp else 22.dp),
                  )
                }
              }

              // Right Arrow
              KeyboardKeySurface(
                modifier = Modifier
                  .weight(0.95f)
                  .height(baseKeyHeight)
                  .testTag("key_arrow_right"),
                cornerRadius = keyCorner,
                isSpecial = true,
                onClick = { haptic(); onCursorRight() },
              ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Déplacer le curseur à droite",
                    tint = SamsungKeyboardColors.KeyTextPrimary,
                    modifier = Modifier.size(if (isWide) 26.dp else 22.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LexBoardToolbar(
  height: Dp,
  activePanel: KeyboardPanel,
  showUndo: Boolean,
  canUndo: Boolean,
  isDictating: Boolean,
  onClipboard: () -> Unit,
  onUndo: () -> Unit,
  onTools: () -> Unit,
  onLayout: () -> Unit,
  onWriting: () -> Unit,
  onSettings: () -> Unit,
  onDictation: () -> Unit,
  onMinimizeToBubble: (() -> Unit)?,
  onMoreMenu: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(height)
      .background(SamsungKeyboardColors.ToolbarBackground)
      .padding(horizontal = 8.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // 1. Coller / Presse-papiers (Emoji icon removed per user instruction)
    ToolbarIconButton(
      icon = Icons.Outlined.ContentPaste,
      contentDescription = "Presse-papiers",
      active = activePanel == KeyboardPanel.CLIPBOARD,
      tag = "toolbar_clipboard",
      onClick = onClipboard,
    )
    // 2. Annuler (spec §2.2, toggleable)
    if (showUndo) {
      ToolbarIconButton(
        icon = Icons.AutoMirrored.Outlined.Undo,
        contentDescription = "Annuler",
        active = false,
        enabled = canUndo,
        tag = "toolbar_undo",
        onClick = onUndo,
      )
    }
    // 3. Outils du clavier / pavé numérique
    ToolbarIconButton(
      icon = Icons.Outlined.Dialpad,
      contentDescription = "Outils du clavier",
      active = activePanel == KeyboardPanel.TOOLS,
      tag = "toolbar_tools",
      onClick = onTools,
    )
    // 4. Gestion du clavier et des langues
    ToolbarIconButton(
      icon = Icons.Outlined.Keyboard,
      contentDescription = "Gestion du clavier et des langues",
      active = activePanel == KeyboardPanel.LAYOUT,
      tag = "toolbar_layout",
      onClick = onLayout,
    )
    // 5. Outils de rédaction / correction
    ToolbarIconButton(
      icon = Icons.Outlined.AutoFixHigh,
      contentDescription = "Outils de rédaction",
      active = activePanel == KeyboardPanel.WRITING,
      tag = "toolbar_writing",
      onClick = onWriting,
    )
    // 6. Réglages
    ToolbarIconButton(
      icon = Icons.Outlined.Settings,
      contentDescription = "Réglages",
      active = false,
      tag = "toolbar_settings",
      onClick = onSettings,
    )
    // 7. Dictée vocale
    ToolbarIconButton(
      icon = Icons.Outlined.Mic,
      contentDescription = "Dictée vocale",
      active = activePanel == KeyboardPanel.DICTATION || isDictating,
      tag = "toolbar_dictation",
      onClick = onDictation,
    )
    // 8. Réduire le clavier en bulle flottante
    if (onMinimizeToBubble != null) {
      ToolbarIconButton(
        icon = Icons.Outlined.KeyboardHide,
        contentDescription = "Réduire le clavier en bulle",
        active = false,
        tag = "toolbar_minimize_bubble",
        onClick = onMinimizeToBubble,
      )
    }
    // 9. Menu supplémentaire
    ToolbarIconButton(
      icon = Icons.Filled.MoreHoriz,
      contentDescription = "Menu supplémentaire",
      active = activePanel == KeyboardPanel.MORE_MENU,
      tag = "toolbar_more",
      onClick = onMoreMenu,
    )
  }
}

@Composable
private fun ToolbarIconButton(
  icon: ImageVector,
  contentDescription: String,
  active: Boolean,
  enabled: Boolean = true,
  tag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(48.dp)
      .clip(CircleShape)
      .background(if (active) SamsungKeyboardColors.ToolbarIconActiveBg else Color.Transparent)
      .clickable(enabled = enabled, onClick = onClick)
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = when {
        active -> SamsungKeyboardColors.ShiftBlue
        !enabled -> SamsungKeyboardColors.KeyTextSecondary.copy(alpha = 0.45f)
        else -> SamsungKeyboardColors.ToolbarIconTint
      },
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
private fun ShiftKey(
  shiftState: ShiftState,
  cornerRadius: Dp,
  isWide: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
  onDoubleClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
) {
  val isActive = shiftState != ShiftState.OFF
  KeyboardKeySurface(
    modifier = modifier,
    cornerRadius = cornerRadius,
    isSpecial = true,
    isHighlighted = isActive,
    highlightColor = if (shiftState == ShiftState.CAPS_LOCK) {
      SamsungKeyboardColors.ShiftBlueContainer
    } else {
      SamsungKeyboardColors.KeySpecialBg
    },
    highlightBorder = if (shiftState == ShiftState.CAPS_LOCK) {
      SamsungKeyboardColors.ShiftBlue
    } else {
      SamsungKeyboardColors.ShiftBlueBorder.copy(alpha = 0.65f)
    },
    onClick = onClick,
    onDoubleClick = onDoubleClick,
    onLongClick = onLongClick,
  ) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Filled.ArrowUpward,
        contentDescription = when (shiftState) {
          ShiftState.OFF -> "Majuscule (minuscules actives)"
          ShiftState.ON -> "Majuscule activée (1 caractère)"
          ShiftState.CAPS_LOCK -> "Verr. Maj activé"
        },
        tint = if (isActive) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextPrimary,
        modifier = Modifier.size(if (isWide) 24.dp else 21.dp),
      )
      if (shiftState == ShiftState.CAPS_LOCK) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 6.dp)
            .width(14.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(SamsungKeyboardColors.ShiftBlue),
        )
      }
    }
  }
}

@Composable
private fun SymbolRow(
  symbols: List<String>,
  height: Dp,
  gap: Dp,
  cornerRadius: Dp,
  fontSize: TextUnit,
  hasTrailingDel: Boolean = false,
  hasTrailingBackspace: Boolean = false,
  hasTrailingEnter: Boolean = false,
  onChar: (String) -> Unit,
  onTrailing: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(gap),
  ) {
    symbols.forEach { sym ->
      KeyboardKeySurface(
        modifier = Modifier.weight(1f).height(height),
        cornerRadius = cornerRadius,
        isSpecial = false,
        onClick = { onChar(sym) },
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(sym, color = SamsungKeyboardColors.KeyTextPrimary, fontSize = fontSize)
        }
      }
    }
    if (hasTrailingDel) {
      KeyboardKeySurface(
        modifier = Modifier.weight(1.3f).height(height),
        cornerRadius = cornerRadius,
        isSpecial = true,
        onClick = onTrailing,
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("Del", color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 14.sp)
        }
      }
    } else if (hasTrailingBackspace) {
      KeyboardKeySurface(
        modifier = Modifier.weight(1.3f).height(height),
        cornerRadius = cornerRadius,
        isSpecial = true,
        onClick = onTrailing,
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Icon(
            Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = "Effacer",
            tint = SamsungKeyboardColors.KeyTextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    } else if (hasTrailingEnter) {
      KeyboardKeySurface(
        modifier = Modifier.weight(1.3f).height(height),
        cornerRadius = cornerRadius,
        isSpecial = true,
        onClick = onTrailing,
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Icon(
            Icons.AutoMirrored.Outlined.KeyboardReturn,
            contentDescription = "Entrée",
            tint = SamsungKeyboardColors.KeyTextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardKeySurface(
  modifier: Modifier = Modifier,
  cornerRadius: Dp,
  isSpecial: Boolean,
  isHighlighted: Boolean = false,
  highlightColor: Color = SamsungKeyboardColors.ShiftBlueContainer,
  highlightBorder: Color = SamsungKeyboardColors.ShiftBlueBorder,
  onClick: () -> Unit,
  onDoubleClick: (() -> Unit)? = null,
  onLongClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()

  val backgroundBrush = when {
    pressed -> Brush.verticalGradient(listOf(SamsungKeyboardColors.KeyPressedBg, SamsungKeyboardColors.KeyPressedBg))
    isHighlighted -> Brush.verticalGradient(listOf(highlightColor, highlightColor))
    isSpecial -> Brush.verticalGradient(listOf(SamsungKeyboardColors.KeySpecialBg, SamsungKeyboardColors.KeySpecialBg))
    else -> Brush.verticalGradient(listOf(SamsungKeyboardColors.KeyPrimaryBg, SamsungKeyboardColors.KeyPrimaryBgBottom))
  }

  val borderColor = when {
    isHighlighted -> highlightBorder
    pressed -> SamsungKeyboardColors.KeyBorderSubtle
    else -> Color.Transparent
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(cornerRadius))
      .background(backgroundBrush)
      .border(width = if (isHighlighted || pressed) 1.dp else 0.5.dp, color = if (isHighlighted || pressed) borderColor else Color(0xFF1A1C20), shape = RoundedCornerShape(cornerRadius))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
        onDoubleClick = onDoubleClick,
        onLongClick = onLongClick,
      ),
  ) {
    content()
  }
}
