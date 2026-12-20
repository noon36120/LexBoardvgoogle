package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.VoiceTrainingMode
import com.example.model.VoiceTrainingState
import com.example.ui.theme.LexAmber
import com.example.ui.theme.LexBlueContainer
import com.example.ui.theme.LexBluePrimary
import com.example.ui.theme.LexBlueStrong
import com.example.ui.theme.LexEmerald
import com.example.ui.theme.LexEmeraldContainer
import com.example.ui.theme.LexOutline
import com.example.ui.theme.LexRed
import com.example.ui.theme.LexSurface
import com.example.ui.theme.LexSurfaceVariant
import com.example.ui.theme.LexTextPrimary
import com.example.ui.theme.LexTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAliasTrainingDialog(
  state: VoiceTrainingState,
  activeEngineName: String,
  existingAliases: Map<String, String>,
  onTargetChange: (String) -> Unit,
  onModeChange: (VoiceTrainingMode) -> Unit,
  onPromptChange: (String) -> Unit,
  onToggleProtectTarget: (Boolean) -> Unit,
  onStartStopRecording: () -> Unit,
  onToggleTake: (String) -> Unit,
  onRemoveTake: (String) -> Unit,
  onSplitTakeByWords: (String) -> Unit,
  onClearTakes: () -> Unit,
  onSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!state.isOpen) return

  val effectiveTarget = if (state.mode == VoiceTrainingMode.FULL_PHRASE) {
    state.promptSentence.trim().ifBlank { state.targetTerm.trim() }
  } else {
    state.targetTerm.trim()
  }
  val targetTrimmed = state.targetTerm.trim()
  val targetLower = effectiveTarget.lowercase()
  val selectedToSaveCount = state.takes.count { take ->
    take.selected && take.heardNormalized.isNotEmpty() && !take.rawTranscript.equals(effectiveTarget, ignoreCase = false)
  }
  val totalRecordingsCount = state.takes.sumOf { it.count }
  val canRecord = when (state.mode) {
    VoiceTrainingMode.ISOLATED_WORD -> targetTrimmed.isNotEmpty()
    VoiceTrainingMode.PHRASE_EXTRACT -> targetTrimmed.isNotEmpty() && state.promptSentence.isNotBlank()
    VoiceTrainingMode.FULL_PHRASE -> effectiveTarget.isNotEmpty()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = LexSurface,
    title = {
      Text(
        text = "Entraîner la prononciation",
        style = MaterialTheme.typography.titleLarge,
        color = LexTextPrimary,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 500.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // 3 Training Modes
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          VoiceTrainingMode.entries.forEach { mode ->
            val selected = state.mode == mode
            Surface(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(enabled = !state.isListening && !state.isProcessing) { onModeChange(mode) }
                .testTag("training_mode_${mode.name.lowercase()}"),
              shape = RoundedCornerShape(8.dp),
              color = if (selected) LexBlueContainer else LexSurfaceVariant,
              border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) LexBluePrimary else LexTextPrimary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
          }
        }

        Text(
          text = state.mode.hint,
          style = MaterialTheme.typography.bodyMedium,
          color = LexTextSecondary,
        )

        OutlinedTextField(
          value = state.targetTerm,
          onValueChange = onTargetChange,
          label = { Text("Mot cible (orthographe exacte)") },
          placeholder = { Text("ex. Gradle, README, LexBoard") },
          singleLine = true,
          enabled = !state.isListening && !state.isProcessing,
          modifier = Modifier.fillMaxWidth().testTag("training_target_input"),
        )

        // Natural sentence prompt editor (editable + suggested chips) for phrase modes
        if (state.mode != VoiceTrainingMode.ISOLATED_WORD) {
          OutlinedTextField(
            value = state.promptSentence,
            onValueChange = onPromptChange,
            label = {
              Text(
                if (state.mode == VoiceTrainingMode.PHRASE_EXTRACT) {
                  "Phrase à lire (contenant le mot cible)"
                } else {
                  "Phrase cible complète à écrire"
                }
              )
            },
            placeholder = { Text("ex. Je vais utiliser Gradle maintenant.") },
            minLines = 2,
            enabled = !state.isListening && !state.isProcessing,
            modifier = Modifier.fillMaxWidth().testTag("training_prompt_input"),
          )

          if (state.suggestedPrompts.isNotEmpty()) {
            Text(
              text = "Phrases proposées (touchez pour utiliser ou modifier) :",
              style = MaterialTheme.typography.labelSmall,
              color = LexTextSecondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              state.suggestedPrompts.forEach { suggestion ->
                val isSelected = state.promptSentence.trim() == suggestion
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !state.isListening && !state.isProcessing) {
                      onPromptChange(suggestion)
                    },
                  shape = RoundedCornerShape(8.dp),
                  color = if (isSelected) LexBlueContainer else LexSurfaceVariant,
                  border = BorderStroke(1.dp, if (isSelected) LexBluePrimary else LexOutline),
                ) {
                  Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSelected) LexBluePrimary else LexTextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        // Recorder block (manual stop, no time cutoff)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = LexSurfaceVariant,
          border = BorderStroke(1.dp, LexOutline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Moteur actif : ${state.engineLabel.ifBlank { activeEngineName }}",
              style = MaterialTheme.typography.labelSmall,
              color = LexEmerald,
            )

            if (state.mode != VoiceTrainingMode.ISOLATED_WORD && state.promptSentence.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = LexBlueContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "À dire : « ${state.promptSentence.trim()} »",
                  style = MaterialTheme.typography.bodyMedium,
                  color = LexTextPrimary,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
              }
            }

            Button(
              onClick = onStartStopRecording,
              enabled = canRecord && !state.isProcessing,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isListening) LexRed else LexBlueStrong,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("training_record_button"),
            ) {
              when {
                state.isProcessing -> {
                  CircularProgressIndicator(
                    color = LexTextPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text("Transcription en cours…")
                }
                state.isListening -> {
                  Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Arrêter et ajouter la prise")
                }
                else -> {
                  Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(if (state.takes.isEmpty()) "Enregistrer (arrêt manuel)" else "Enregistrer une autre prise")
                }
              }
            }

            if (state.statusMessage.isNotBlank()) {
              Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isListening || state.isProcessing) LexBluePrimary else LexTextSecondary,
              )
            }

            if (state.lastFullTranscript.isNotBlank() && state.mode != VoiceTrainingMode.ISOLATED_WORD) {
              Text(
                text = "Dernière transcription brute : « ${state.lastFullTranscript} »",
                style = MaterialTheme.typography.labelSmall,
                color = LexTextSecondary,
              )
            }

            state.errorMessage?.let { err ->
              Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = LexAmber,
              )
            }
          }
        }

        if (state.takes.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Entendu (${state.takes.size} distinctes · $totalRecordingsCount prises)",
              style = MaterialTheme.typography.labelMedium,
              color = LexTextPrimary,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = onClearTakes,
              modifier = Modifier.testTag("training_clear_takes_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = "Tout effacer",
                tint = LexTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            state.takes.forEach { take ->
              val isExactAlready = take.rawTranscript.equals(effectiveTarget, ignoreCase = false)
              val isSameCaseInsensitive = take.heardNormalized == targetLower
              val alreadySavedForTarget = existingAliases[take.heardNormalized]?.equals(effectiveTarget, ignoreCase = false) == true
              val canSplitWords = state.mode != VoiceTrainingMode.FULL_PHRASE &&
                !targetTrimmed.contains(' ') && take.heardNormalized.contains(' ')

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                  isExactAlready -> LexEmeraldContainer
                  take.selected -> LexBlueContainer
                  else -> LexSurfaceVariant
                },
                border = BorderStroke(
                  1.dp,
                  when {
                    isExactAlready -> LexEmerald.copy(alpha = 0.5f)
                    take.selected -> LexBluePrimary
                    else -> LexOutline
                  },
                ),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !isExactAlready) { onToggleTake(take.id) }
                    .padding(start = 8.dp, end = 2.dp),
                ) {
                  if (take.selected && !isExactAlready) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = null,
                      tint = LexBluePrimary,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                  }
                  Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    val countSuffix = if (take.count > 1) " ×${take.count}" else ""
                    Text(
                      text = "${take.heardNormalized}$countSuffix",
                      style = MaterialTheme.typography.labelSmall,
                      color = when {
                        isExactAlready -> LexEmerald
                        take.selected -> LexBluePrimary
                        else -> LexTextSecondary
                      },
                      fontWeight = FontWeight.Medium,
                    )
                    val hint = when {
                      isExactAlready -> "Déjà reconnu exact"
                      alreadySavedForTarget -> "Déjà enregistré"
                      isSameCaseInsensitive -> "Casse → $effectiveTarget"
                      else -> null
                    }
                    if (hint != null) {
                      Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = LexTextSecondary,
                      )
                    }
                  }
                  if (canSplitWords) {
                    IconButton(onClick = { onSplitTakeByWords(take.id) }) {
                      Icon(
                        imageVector = Icons.Filled.CallSplit,
                        contentDescription = "Découper « ${take.heardNormalized} » mot par mot",
                        tint = LexBluePrimary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  IconButton(onClick = { onRemoveTake(take.id) }) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Retirer « ${take.heardNormalized} »",
                      tint = LexTextSecondary,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
              }
            }
          }
        }

        if (targetTrimmed.isNotEmpty() && state.mode != VoiceTrainingMode.FULL_PHRASE) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onToggleProtectTarget(!state.alsoProtectTarget) },
          ) {
            Checkbox(
              checked = state.alsoProtectTarget,
              onCheckedChange = onToggleProtectTarget,
            )
            Text(
              text = "Protéger aussi « $targetTrimmed » pour la correction phonétique",
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextPrimary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSave,
        enabled = effectiveTarget.isNotEmpty() && selectedToSaveCount > 0 && !state.isListening && !state.isProcessing,
        colors = ButtonDefaults.buttonColors(containerColor = LexBlueStrong),
        modifier = Modifier.testTag("training_save_button"),
      ) {
        Text(
          if (selectedToSaveCount > 0) "Enregistrer ($selectedToSaveCount)" else "Enregistrer"
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Fermer")
      }
    },
  )
}
