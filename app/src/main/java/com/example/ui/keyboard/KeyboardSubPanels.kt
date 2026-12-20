package com.example.ui.keyboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipboardEntry
import com.example.model.CorrectionReport
import com.example.model.DetectedTokenLanguage
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.PostDictationMode
import com.example.model.VoiceOperationMode
import com.example.model.VoiceUiState
import com.example.model.WritingProfile

@Composable
fun KeyboardSubPanelHeader(
  title: String,
  badge: String? = null,
  onClose: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(SamsungKeyboardColors.ToolbarBackground)
      .padding(horizontal = 12.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      color = SamsungKeyboardColors.KeyTextPrimary,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
    )
    if (badge != null) {
      Spacer(Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(SamsungKeyboardColors.ShiftBlueContainer)
          .padding(horizontal = 6.dp, vertical = 2.dp),
      ) {
        Text(
          text = badge,
          color = SamsungKeyboardColors.ShiftBlue,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
    Spacer(Modifier.weight(1f))
    IconButton(
      onClick = onClose,
      modifier = Modifier.testTag("panel_close_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Fermer le panneau",
        tint = SamsungKeyboardColors.KeyTextSecondary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
  HorizontalDivider(color = SamsungKeyboardColors.ToolbarDivider, thickness = 1.dp)
}

@Composable
fun ClipboardPanel(
  entries: List<ClipboardEntry>,
  historyEnabled: Boolean,
  onPasteText: (String) -> Unit,
  onTogglePin: (String) -> Unit,
  onDelete: (String) -> Unit,
  onClearUnpinned: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 190.dp, max = 260.dp)
      .background(SamsungKeyboardColors.PanelSurface),
  ) {
    KeyboardSubPanelHeader(
      title = "Presse-papiers",
      badge = if (historyEnabled) "${entries.size} éléments" else "Historique désactivé",
      onClose = onClose,
    )
    if (entries.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Aucun extrait enregistré localement.\nCopiez un texte (Ctrl+C) pour le retrouver ici.",
          color = SamsungKeyboardColors.KeyTextSecondary,
          fontSize = 13.sp,
        )
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        Text(
          text = "Effacer non épinglés",
          color = SamsungKeyboardColors.ShiftBlue,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClearUnpinned() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(entries, key = { it.id }) { entry ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(SamsungKeyboardColors.PanelCardBg)
              .border(
                width = 1.dp,
                color = if (entry.isPinned) SamsungKeyboardColors.ShiftBlueBorder else Color.Transparent,
                shape = RoundedCornerShape(8.dp),
              )
              .clickable { onPasteText(entry.text) }
              .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = entry.text,
              color = SamsungKeyboardColors.KeyTextPrimary,
              fontSize = 13.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onTogglePin(entry.id) }) {
              Icon(
                imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (entry.isPinned) "Désépingler" else "Épingler",
                tint = if (entry.isPinned) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(onClick = { onDelete(entry.id) }) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Supprimer cet extrait",
                tint = SamsungKeyboardColors.KeyTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ToolsPanel(
  canUndo: Boolean,
  canRedo: Boolean,
  onShortcutAction: (Char) -> Unit,
  onCommitText: (String) -> Unit,
  onBackspace: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 190.dp, max = 260.dp)
      .background(SamsungKeyboardColors.PanelSurface),
  ) {
    KeyboardSubPanelHeader(
      title = "Outils & raccourcis",
      badge = "Ctrl actif",
      onClose = onClose,
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Left: Quick editing actions
      Column(
        modifier = Modifier.weight(1.2f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          ToolActionButton("Tout", Icons.Filled.SelectAll, Modifier.weight(1f)) { onShortcutAction('A') }
          ToolActionButton("Copier", Icons.Filled.ContentCopy, Modifier.weight(1f)) { onShortcutAction('C') }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          ToolActionButton("Coller", Icons.Filled.ContentPaste, Modifier.weight(1f)) { onShortcutAction('V') }
          ToolActionButton("Couper", Icons.Filled.ContentCut, Modifier.weight(1f)) { onShortcutAction('X') }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          ToolActionButton("Annuler", Icons.AutoMirrored.Outlined.Undo, Modifier.weight(1f), enabled = canUndo) { onShortcutAction('Z') }
          ToolActionButton("Rétablir", Icons.AutoMirrored.Outlined.Redo, Modifier.weight(1f), enabled = canRedo) { onShortcutAction('Y') }
        }
      }
      // Right: Compact numeric pad
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val rows = listOf(
          listOf("7", "8", "9"),
          listOf("4", "5", "6"),
          listOf("1", "2", "3"),
        )
        rows.forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            row.forEach { digit ->
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .height(42.dp)
                  .clickable { onCommitText(digit) },
                shape = RoundedCornerShape(8.dp),
                color = SamsungKeyboardColors.KeyPrimaryBg,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(digit, color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
              }
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clickable { onCommitText(",") },
            shape = RoundedCornerShape(8.dp),
            color = SamsungKeyboardColors.KeySpecialBg,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(",", color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 16.sp)
            }
          }
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clickable { onCommitText("0") },
            shape = RoundedCornerShape(8.dp),
            color = SamsungKeyboardColors.KeyPrimaryBg,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text("0", color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
          }
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clickable { onBackspace() },
            shape = RoundedCornerShape(8.dp),
            color = SamsungKeyboardColors.KeySpecialBg,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Effacer",
                tint = SamsungKeyboardColors.KeyTextPrimary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ToolActionButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  onClick: () -> Unit,
) {
  Surface(
    modifier = modifier
      .height(50.dp)
      .clickable(enabled = enabled, onClick = onClick),
    shape = RoundedCornerShape(8.dp),
    color = if (enabled) SamsungKeyboardColors.PanelCardBg else SamsungKeyboardColors.KeySpecialBg.copy(alpha = 0.6f),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (enabled) SamsungKeyboardColors.KeyTextPrimary else SamsungKeyboardColors.KeyTextSecondary.copy(alpha = 0.5f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        color = if (enabled) SamsungKeyboardColors.KeyTextPrimary else SamsungKeyboardColors.KeyTextSecondary.copy(alpha = 0.5f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun LayoutLanguagePanel(
  settings: LexBoardSettings,
  onSelectLanguage: (LanguageMode) -> Unit,
  onSelectEnglishVariant: (EnglishVariant) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(SamsungKeyboardColors.PanelSurface)
      .padding(bottom = 12.dp),
  ) {
    KeyboardSubPanelHeader(
      title = "Modes linguistiques (AZERTY)",
      badge = if (settings.localOnlyPrivacy) "Local" else "Hybride autorisé",
      onClose = onClose,
    )
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LanguageMode.entries.forEach { mode ->
        val selected = settings.languageMode == mode
        Surface(
          modifier = Modifier
            .weight(1f)
            .clickable { onSelectLanguage(mode) }
            .testTag("lang_mode_${mode.name.lowercase()}"),
          shape = RoundedCornerShape(10.dp),
          color = if (selected) SamsungKeyboardColors.ShiftBlueContainer else SamsungKeyboardColors.PanelCardBg,
          border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (selected) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyBorderSubtle,
          ),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = mode.shortLabel,
              color = if (selected) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = mode.spaceLabel,
              color = SamsungKeyboardColors.KeyTextSecondary,
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Variante anglaise :",
        color = SamsungKeyboardColors.KeyTextSecondary,
        fontSize = 12.sp,
      )
      EnglishVariant.entries.forEach { variant ->
        val selected = settings.englishVariant == variant
        Surface(
          modifier = Modifier
            .clickable { onSelectEnglishVariant(variant) }
            .testTag("english_variant_${variant.code}"),
          shape = RoundedCornerShape(8.dp),
          color = if (selected) SamsungKeyboardColors.CtrlActiveBg else SamsungKeyboardColors.PanelCardBg,
        ) {
          Text(
            text = "${variant.label} (${variant.example.substringBefore(',')})",
            color = SamsungKeyboardColors.KeyTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingToolsPanel(
  report: CorrectionReport?,
  postMode: PostDictationMode,
  onSelectPostMode: (PostDictationMode) -> Unit,
  onApplyCorrection: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 180.dp, max = 260.dp)
      .background(SamsungKeyboardColors.PanelSurface),
  ) {
    KeyboardSubPanelHeader(
      title = "Rédaction & correction locale",
      badge = report?.let { "${it.protectedCount} protégés" },
      onClose = onClose,
    )
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PostDictationMode.entries.forEach { mode ->
          val selected = mode == postMode
          Surface(
            modifier = Modifier.clickable { onSelectPostMode(mode) },
            shape = RoundedCornerShape(8.dp),
            color = if (selected) SamsungKeyboardColors.ShiftBlueContainer else SamsungKeyboardColors.PanelCardBg,
            border = androidx.compose.foundation.BorderStroke(
              width = 1.dp,
              color = if (selected) SamsungKeyboardColors.ShiftBlue else Color.Transparent,
            ),
          ) {
            Text(
              text = mode.label,
              color = if (selected) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (report != null && report.originalText.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = SamsungKeyboardColors.PanelCardBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              report.tokens.take(16).forEach { token ->
                val bg = when {
                  token.isProtected -> SamsungKeyboardColors.ProtectedGreenBg
                  token.language == DetectedTokenLanguage.ENGLISH -> SamsungKeyboardColors.ShiftBlueContainer
                  else -> SamsungKeyboardColors.KeyPrimaryBg
                }
                val fg = when {
                  token.isProtected -> SamsungKeyboardColors.ProtectedGreen
                  token.language == DetectedTokenLanguage.ENGLISH -> SamsungKeyboardColors.BilingualBlue
                  else -> SamsungKeyboardColors.KeyTextPrimary
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(bg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = if (token.isProtected) "🛡 ${token.text}" else token.text,
                    color = fg,
                    fontSize = 11.sp,
                  )
                }
              }
            }
            if (report.processedText != report.originalText) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = report.processedText,
                  color = SamsungKeyboardColors.KeyTextPrimary,
                  fontSize = 12.sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Button(
                  onClick = { onApplyCorrection(report.processedText) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = SamsungKeyboardColors.CtrlActiveBg,
                    contentColor = Color.White,
                  ),
                ) {
                  Text("Appliquer", fontSize = 12.sp)
                }
              }
            } else {
              Text(
                text = "Aucune modification nécessaire — texte et termes techniques préservés.",
                color = SamsungKeyboardColors.ProtectedGreen,
                fontSize = 12.sp,
              )
            }
          }
        }
      } else {
        Text(
          text = "Saisissez ou dictez une phrase pour analyser la langue et préserver les termes techniques.",
          color = SamsungKeyboardColors.KeyTextSecondary,
          fontSize = 12.sp,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictationPanel(
  voiceState: VoiceUiState,
  operationMode: VoiceOperationMode,
  engineName: String,
  isLocalOnly: Boolean,
  postMode: PostDictationMode,
  writingProfile: WritingProfile,
  protectTechnicalTerms: Boolean,
  enableFuzzyVoiceCorrection: Boolean,
  voiceAliases: Map<String, String>,
  protectedTerms: Set<String>,
  clipboardLatestText: String?,
  allowAliasTextInput: Boolean,
  onStartStop: () -> Unit,
  onInsertText: (String) -> Unit,
  onSelectPostMode: (PostDictationMode) -> Unit,
  onSelectWritingProfile: (WritingProfile) -> Unit,
  onToggleProtectTechnical: (Boolean) -> Unit,
  onToggleFuzzyVoice: (Boolean) -> Unit,
  onAddVoiceAlias: (String, String) -> Unit,
  onRemoveVoiceAlias: (String) -> Unit,
  onOpenVoiceTraining: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "dictation_wave")
  val pulse by infinite.animateFloat(
    initialValue = 0.4f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(550, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "wave_pulse",
  )

  var heardDraft by remember { mutableStateOf("") }
  var targetDraft by remember { mutableStateOf("") }

  val groupedAliases = remember(voiceAliases) {
    voiceAliases.entries
      .groupBy({ it.value }, { it.key })
      .entries
      .sortedBy { it.key.lowercase() }
      .map { (target, variants) -> target to variants.sortedBy { it.lowercase() } }
  }

  val targetCandidates = remember(voiceAliases, protectedTerms) {
    (groupedAliases.map { it.first } + protectedTerms.filter { it.length <= 24 })
      .distinctBy { it.lowercase() }
      .sortedBy { it.lowercase() }
      .take(10)
  }

  val rawResultWords = remember(voiceState) {
    if (voiceState is VoiceUiState.Result) {
      Regex("""[\p{L}\p{N}]+""")
        .findAll(voiceState.rawText)
        .map { it.value }
        .filter { it.length >= 2 }
        .distinctBy { it.lowercase() }
        .take(10)
        .toList()
    } else {
      emptyList()
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 240.dp, max = 380.dp)
      .background(SamsungKeyboardColors.PanelSurface),
  ) {
    KeyboardSubPanelHeader(
      title = "Dictée vocale",
      badge = "${operationMode.shortLabel} · $engineName",
      onClose = onClose,
    )
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .verticalScroll(rememberScrollState())
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1) Microphone / Listening / Result section
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (isLocalOnly) Icons.Filled.Lock else Icons.Filled.Shield,
            contentDescription = null,
            tint = if (isLocalOnly) SamsungKeyboardColors.ProtectedGreen else SamsungKeyboardColors.WarningAmber,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (isLocalOnly) {
              "Audio local uniquement · Arrêt manuel"
            } else {
              "Mode ${operationMode.shortLabel} · Arrêt manuel"
            },
            color = if (isLocalOnly) SamsungKeyboardColors.ProtectedGreen else SamsungKeyboardColors.WarningAmber,
            fontSize = 11.sp,
          )
        }

        when (voiceState) {
          is VoiceUiState.Listening -> {
            Row(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.height(32.dp),
            ) {
              val baseHeights = listOf(0.4f, 0.8f, 1f, 0.7f, 0.9f, 0.5f, 0.85f)
              baseHeights.forEachIndexed { idx, base ->
                val dynamic = ((voiceState.rmsDb + 2f) / 12f).coerceIn(0.25f, 1f)
                val factor = (base * dynamic * (if (idx % 2 == 0) pulse else 1.2f - pulse * 0.4f)).coerceIn(0.2f, 1f)
                Box(
                  modifier = Modifier
                    .width(6.dp)
                    .height((28 * factor).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SamsungKeyboardColors.ShiftBlue),
                )
              }
            }
            Text(
              text = voiceState.partialText.ifBlank { "Écoute en cours… parlez en français ou en anglais." },
              color = SamsungKeyboardColors.KeyTextPrimary,
              fontSize = 12.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Button(
              onClick = onStartStop,
              colors = ButtonDefaults.buttonColors(containerColor = SamsungKeyboardColors.DangerRed),
              modifier = Modifier.testTag("dictation_stop_button"),
            ) {
              Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Arrêter")
            }
          }
          is VoiceUiState.Processing -> {
            CircularProgressIndicator(
              color = SamsungKeyboardColors.ShiftBlue,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(26.dp),
            )
            Text(
              text = voiceState.rawText.ifBlank { "Transcription locale en cours…" },
              color = SamsungKeyboardColors.ShiftBlue,
              fontSize = 12.sp,
            )
          }
          is VoiceUiState.Result -> {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = SamsungKeyboardColors.PanelCardBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = voiceState.processedText,
                  color = SamsungKeyboardColors.KeyTextPrimary,
                  fontSize = 13.sp,
                  maxLines = 4,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = { onInsertText(voiceState.rawText) }) {
                    Text("Brut", color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 12.sp)
                  }
                  Button(
                    onClick = { onInsertText(voiceState.processedText) },
                    colors = ButtonDefaults.buttonColors(containerColor = SamsungKeyboardColors.CtrlActiveBg),
                  ) {
                    Text("Insérer", fontSize = 12.sp)
                  }
                }
                if (rawResultWords.isNotEmpty()) {
                  Text(
                    text = "Touchez un mot entendu pour l'ajouter comme alias :",
                    color = SamsungKeyboardColors.KeyTextSecondary,
                    fontSize = 11.sp,
                  )
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    rawResultWords.forEach { word ->
                      val selectedHeard = heardDraft.equals(word, ignoreCase = true)
                      Surface(
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clickable { heardDraft = word },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedHeard) SamsungKeyboardColors.ShiftBlueContainer else SamsungKeyboardColors.KeyPrimaryBg,
                        border = androidx.compose.foundation.BorderStroke(
                          1.dp,
                          if (selectedHeard) SamsungKeyboardColors.ShiftBlue else Color.Transparent,
                        ),
                      ) {
                        Text(
                          text = word,
                          color = if (selectedHeard) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextPrimary,
                          fontSize = 11.sp,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
          is VoiceUiState.Error -> {
            Text(
              text = voiceState.message,
              color = SamsungKeyboardColors.WarningAmber,
              fontSize = 12.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = onOpenSettings) {
                Text("Réglages", color = SamsungKeyboardColors.KeyTextPrimary, fontSize = 12.sp)
              }
              Button(
                onClick = onStartStop,
                colors = ButtonDefaults.buttonColors(containerColor = SamsungKeyboardColors.ShiftBlue),
              ) {
                Text("Réessayer", fontSize = 12.sp)
              }
            }
          }
          else -> {
            Box(
              modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(SamsungKeyboardColors.CtrlActiveBg)
                .clickable { onStartStop() }
                .testTag("dictation_start_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Démarrer la dictée vocale",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
            Text(
              text = "Appuyez sur le micro pour dicter",
              color = SamsungKeyboardColors.KeyTextSecondary,
              fontSize = 11.sp,
            )
          }
        }
      }

      HorizontalDivider(color = SamsungKeyboardColors.ToolbarDivider, thickness = 1.dp)

      // 2) Post-processing mode selector
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Post-traitement",
          color = SamsungKeyboardColors.KeyTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PostDictationMode.entries.forEach { mode ->
            val selected = mode == postMode
            DictationOptionChip(
              label = mode.label,
              selected = selected,
              onClick = { onSelectPostMode(mode) },
              tag = "dictation_post_${mode.name.lowercase()}",
            )
          }
        }
      }

      // 3) Correction toggles
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Options de correction",
          color = SamsungKeyboardColors.KeyTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DictationToggleChip(
            label = "Protéger termes techniques",
            checked = protectTechnicalTerms,
            onClick = { onToggleProtectTechnical(!protectTechnicalTerms) },
            tag = "dictation_toggle_protect_tech",
          )
          DictationToggleChip(
            label = "Correction phonétique",
            checked = enableFuzzyVoiceCorrection,
            onClick = { onToggleFuzzyVoice(!enableFuzzyVoiceCorrection) },
            tag = "dictation_toggle_fuzzy",
          )
        }
      }

      // 4) Writing profile selector
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Profil de rédaction",
          color = SamsungKeyboardColors.KeyTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          WritingProfile.entries.forEach { profile ->
            DictationOptionChip(
              label = profile.label,
              selected = profile == writingProfile,
              onClick = { onSelectWritingProfile(profile) },
              tag = "dictation_profile_${profile.name.lowercase()}",
            )
          }
        }
      }

      HorizontalDivider(color = SamsungKeyboardColors.ToolbarDivider, thickness = 1.dp)

      // 5) Quick Voice Aliases grouped by written target term
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Alias vocaux (${groupedAliases.size} termes · ${voiceAliases.size} variantes)",
            color = SamsungKeyboardColors.KeyTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = { onOpenVoiceTraining(targetDraft.trim()) },
            modifier = Modifier.testTag("dictation_open_training_button"),
          ) {
            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (allowAliasTextInput) "Phrases / Entraîner" else "Ouvrir l'entraînement",
              color = SamsungKeyboardColors.ShiftBlue,
              fontSize = 11.sp,
            )
          }
        }

        if (allowAliasTextInput) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = heardDraft,
              onValueChange = { heardDraft = it },
              label = { Text("Entendu", fontSize = 11.sp) },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("dictation_alias_heard_input"),
            )
            OutlinedTextField(
              value = targetDraft,
              onValueChange = { targetDraft = it },
              label = { Text("Écrit", fontSize = 11.sp) },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("dictation_alias_target_input"),
            )
            Button(
              onClick = {
                onAddVoiceAlias(heardDraft, targetDraft)
                heardDraft = ""
              },
              enabled = heardDraft.isNotBlank() && targetDraft.isNotBlank(),
              colors = ButtonDefaults.buttonColors(containerColor = SamsungKeyboardColors.CtrlActiveBg),
              modifier = Modifier.testTag("dictation_alias_add_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Ajouter l'alias", modifier = Modifier.size(18.dp))
            }
          }
        } else {
          // Inside real Android IME we avoid nested text fields and offer 1-tap selection instead
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = SamsungKeyboardColors.PanelCardBg,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Ajout rapide : entendu = ${heardDraft.ifBlank { "touchez un mot ci-dessus ou le presse-papiers" }} · écrit = ${targetDraft.ifBlank { "choisissez ci-dessous" }}",
                color = SamsungKeyboardColors.KeyTextSecondary,
                fontSize = 11.sp,
              )
              if (!clipboardLatestText.isNullOrBlank()) {
                val clipClean = clipboardLatestText.trim().take(28)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  DictationOptionChip(
                    label = "Presse-papiers : $clipClean",
                    selected = heardDraft == clipboardLatestText.trim(),
                    onClick = { heardDraft = clipboardLatestText.trim() },
                    tag = "dictation_pick_clipboard_heard",
                  )
                }
              }
              if (targetCandidates.isNotEmpty()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                  verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  targetCandidates.forEach { term ->
                    DictationOptionChip(
                      label = term,
                      selected = targetDraft.equals(term, ignoreCase = false),
                      onClick = { targetDraft = term },
                      tag = "dictation_pick_target_${term.lowercase()}",
                    )
                  }
                }
              }
              Button(
                onClick = {
                  onAddVoiceAlias(heardDraft, targetDraft)
                  heardDraft = ""
                },
                enabled = heardDraft.isNotBlank() && targetDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SamsungKeyboardColors.CtrlActiveBg),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Enregistrer cet alias", fontSize = 12.sp)
              }
            }
          }
        }

        // Grouped Alias List (grouped by written target term)
        groupedAliases.forEach { (target, variants) ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = SamsungKeyboardColors.PanelCardBg,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = target,
                  color = SamsungKeyboardColors.KeyTextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "${variants.size}",
                  color = SamsungKeyboardColors.KeyTextSecondary,
                  fontSize = 11.sp,
                )
                IconButton(onClick = { onOpenVoiceTraining(target) }) {
                  Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Entraîner $target",
                    tint = SamsungKeyboardColors.ShiftBlue,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                variants.forEach { heard ->
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SamsungKeyboardColors.ShiftBlueContainer,
                    border = androidx.compose.foundation.BorderStroke(
                      1.dp,
                      SamsungKeyboardColors.ShiftBlue.copy(alpha = 0.4f),
                    ),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(start = 8.dp, end = 2.dp),
                    ) {
                      Text(
                        text = heard,
                        color = SamsungKeyboardColors.ShiftBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                      )
                      IconButton(onClick = { onRemoveVoiceAlias(heard) }) {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "Supprimer $heard",
                          tint = SamsungKeyboardColors.KeyTextSecondary,
                          modifier = Modifier.size(14.dp),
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
    }
  }
}

@Composable
private fun DictationOptionChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag(tag),
    shape = RoundedCornerShape(8.dp),
    color = if (selected) SamsungKeyboardColors.ShiftBlueContainer else SamsungKeyboardColors.PanelCardBg,
    border = androidx.compose.foundation.BorderStroke(
      width = 1.dp,
      color = if (selected) SamsungKeyboardColors.ShiftBlue else Color.Transparent,
    ),
  ) {
    Text(
      text = label,
      color = if (selected) SamsungKeyboardColors.ShiftBlue else SamsungKeyboardColors.KeyTextPrimary,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
    )
  }
}

@Composable
private fun DictationToggleChip(
  label: String,
  checked: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag(tag),
    shape = RoundedCornerShape(8.dp),
    color = if (checked) SamsungKeyboardColors.ProtectedGreenBg else SamsungKeyboardColors.PanelCardBg,
    border = androidx.compose.foundation.BorderStroke(
      width = 1.dp,
      color = if (checked) SamsungKeyboardColors.ProtectedGreen.copy(alpha = 0.6f) else Color.Transparent,
    ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
      if (checked) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = SamsungKeyboardColors.ProtectedGreen,
          modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
      }
      Text(
        text = label,
        color = if (checked) SamsungKeyboardColors.ProtectedGreen else SamsungKeyboardColors.KeyTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun OverflowMenuPanel(
  canUndo: Boolean,
  canRedo: Boolean,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onOpenSettings: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(SamsungKeyboardColors.PanelSurface)
      .padding(bottom = 12.dp),
  ) {
    KeyboardSubPanelHeader(title = "Menu LexBoard", onClose = onClose)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ToolActionButton("Annuler", Icons.AutoMirrored.Outlined.Undo, Modifier.weight(1f), enabled = canUndo, onClick = onUndo)
      ToolActionButton("Rétablir", Icons.AutoMirrored.Outlined.Redo, Modifier.weight(1f), enabled = canRedo, onClick = onRedo)
      ToolActionButton("Réglages", Icons.Filled.Settings, Modifier.weight(1f), enabled = true, onClick = onOpenSettings)
    }
  }
}
