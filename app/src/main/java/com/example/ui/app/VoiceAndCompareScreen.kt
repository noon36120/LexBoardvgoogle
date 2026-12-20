package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InstalledVoiceModel
import com.example.model.LexBoardSettings
import com.example.model.MemorySnapshot
import com.example.model.ModelDownloadState
import com.example.model.PostDictationMode
import com.example.model.VoiceEngineDescriptor
import com.example.model.VoiceModelPreset
import com.example.model.VoiceOperationMode
import com.example.model.VoiceUiState
import com.example.ui.theme.LexAmber
import com.example.ui.theme.LexAmberContainer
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
fun VoiceAndCompareScreen(
  settings: LexBoardSettings,
  engines: List<VoiceEngineDescriptor>,
  memorySnapshot: MemorySnapshot,
  voiceState: VoiceUiState,
  modelCatalog: List<VoiceModelPreset>,
  installedModels: List<InstalledVoiceModel>,
  modelOperationState: ModelDownloadState,
  onSelectOperationMode: (VoiceOperationMode) -> Unit,
  onSelectEngine: (String) -> Unit,
  onSelectWhisperTier: (String) -> Unit,
  onSelectPostMode: (PostDictationMode) -> Unit,
  onDownloadPreset: (VoiceModelPreset) -> Unit,
  onCancelDownload: () -> Unit,
  onImportForEngine: (String) -> Unit,
  onDeleteModel: (InstalledVoiceModel) -> Unit,
  onStartStopDictation: () -> Unit,
  onInsertDictatedText: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Reconnaissance vocale",
        style = MaterialTheme.typography.headlineSmall,
        color = LexTextPrimary,
      )
      Text(
        text = "Architecture modulaire multi-moteurs. Aucun service payant ni envoi audio sans consentement explicite.",
        style = MaterialTheme.typography.bodyMedium,
        color = LexTextSecondary,
      )

      // 4 Selectable Operation Modes
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        VoiceOperationMode.entries.forEach { mode ->
          val selected = settings.voiceOperationMode == mode
          Surface(
            modifier = Modifier
              .clickable { onSelectOperationMode(mode) }
              .testTag("voice_mode_${mode.name.lowercase()}"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) LexBlueContainer else LexSurface,
            border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
          ) {
            Column(modifier = Modifier.padding(12.dp).widthIn(min = 140.dp, max = 210.dp)) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) LexBluePrimary else LexTextPrimary,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(Modifier.height(3.dp))
              Text(
                text = mode.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = LexTextSecondary,
                fontSize = 11.sp,
              )
            }
          }
        }
      }

      // Live Dictation Test Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Banc de test dictée", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
              Text(
                text = "Post-traitement actif : ${settings.postDictationMode.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = LexTextSecondary,
              )
            }
            Button(
              onClick = onStartStopDictation,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (voiceState is VoiceUiState.Listening) LexRed else LexBlueStrong
              ),
              modifier = Modifier.testTag("lab_dictation_button"),
            ) {
              Icon(
                imageVector = if (voiceState is VoiceUiState.Listening) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(if (voiceState is VoiceUiState.Listening) "Arrêter" else "Dicter")
            }
          }

          when (voiceState) {
            is VoiceUiState.Listening -> Text(
              text = voiceState.partialText.ifBlank { "Écoute en cours avec ${voiceState.engineName}…" },
              style = MaterialTheme.typography.bodyLarge,
              color = LexBluePrimary,
            )
            is VoiceUiState.Result -> {
              Surface(shape = RoundedCornerShape(10.dp), color = LexSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Brut : ${voiceState.rawText}", style = MaterialTheme.typography.bodyMedium, color = LexTextSecondary)
                  Text("Traité : ${voiceState.processedText}", style = MaterialTheme.typography.bodyLarge, color = LexTextPrimary)
                  Button(onClick = { onInsertDictatedText(voiceState.processedText) }) {
                    Text("Envoyer dans la zone de saisie")
                  }
                }
              }
            }
            is VoiceUiState.Error -> Text(
              text = voiceState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = LexAmber,
            )
            else -> Unit
          }
        }
      }

      // Post-dictation processing modes (separate from recognition per spec §7)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Traitement après dictée", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PostDictationMode.entries.forEach { mode ->
              val selected = settings.postDictationMode == mode
              Surface(
                modifier = Modifier.clickable { onSelectPostMode(mode) },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) LexBlueContainer else LexSurfaceVariant,
                border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
              ) {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) LexBluePrimary else LexTextPrimary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }
          }
          Text(
            text = settings.postDictationMode.description,
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
          )
        }
      }

      // Whisper.cpp Model Tier Selector with RAM Guard (6 GB Galaxy Tab S7+)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Memory, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(18.dp))
            Text("Modèle Whisper.cpp (garde mémoire)", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          }
          Text(
            text = "RAM libre actuelle : ${memorySnapshot.availableRamMb} Mo / ${memorySnapshot.totalRamMb} Mo — Recommandé : ${memorySnapshot.recommendedWhisperTier}",
            style = MaterialTheme.typography.labelSmall,
            color = LexEmerald,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Tiny" to "~280 Mo", "Base" to "~520 Mo", "Small" to "~1150 Mo").forEach { (tier, ramLabel) ->
              val selected = settings.whisperModelTier == tier
              val blocked = tier == "Small" && memorySnapshot.availableRamMb < 2600
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clickable { onSelectWhisperTier(tier) },
                shape = RoundedCornerShape(10.dp),
                color = when {
                  selected && blocked -> LexAmberContainer
                  selected -> LexBlueContainer
                  else -> LexSurfaceVariant
                },
                border = BorderStroke(
                  1.dp,
                  when {
                    selected && blocked -> LexAmber
                    selected -> LexBluePrimary
                    else -> LexOutline
                  },
                ),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(tier, style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
                  Text(
                    text = if (blocked) "$ramLabel (alerte RAM)" else ramLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (blocked) LexAmber else LexTextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Whisper.cpp / Vosk / sherpa-onnx Model Import & Download Manager
      VoiceModelsSection(
        catalog = modelCatalog,
        installedModels = installedModels,
        operationState = modelOperationState,
        memorySnapshot = memorySnapshot,
        onDownloadPreset = onDownloadPreset,
        onCancelDownload = onCancelDownload,
        onImportForEngine = onImportForEngine,
        onDeleteModel = onDeleteModel,
      )

      // Engines List & Status
      engines.forEach { engine ->
        val selected = settings.selectedVoiceEngineId == engine.id
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectEngine(engine.id) },
          shape = RoundedCornerShape(14.dp),
          color = if (selected) LexBlueContainer.copy(alpha = 0.6f) else LexSurface,
          border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(
                imageVector = if (engine.isLocal) Icons.Filled.CloudOff else Icons.Filled.Lock,
                contentDescription = null,
                tint = if (engine.isLocal) LexEmerald else LexAmber,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = engine.name,
                style = MaterialTheme.typography.titleMedium,
                color = LexTextPrimary,
                modifier = Modifier.weight(1f),
              )
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (engine.isInstalled) LexEmeraldContainer else LexSurfaceVariant,
              ) {
                Text(
                  text = if (engine.isInstalled) "Disponible" else "Extension prête",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (engine.isInstalled) LexEmerald else LexTextSecondary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            Text(engine.subtitle, style = MaterialTheme.typography.bodyMedium, color = LexTextSecondary)
            Text(engine.statusNote, style = MaterialTheme.typography.labelSmall, color = if (engine.isInstalled) LexEmerald else LexAmber)
          }
        }
      }

      // Comparative Engine Table (§6.3)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Tableau comparatif des moteurs", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Column {
              EngineTableRow("Moteur", "FR", "EN", "Bilingue", "Vitesse", "RAM", "Confidentialité", isHeader = true)
              HorizontalDivider(color = LexOutline)
              engines.forEach { e ->
                EngineTableRow(
                  name = e.name.substringBefore(" ("),
                  fr = e.frenchQuality,
                  en = e.englishQuality,
                  bi = e.bilingualQuality,
                  speed = e.speedLabel,
                  ram = "${e.estimatedRamMb} Mo",
                  privacy = e.privacyLabel,
                  isHeader = false,
                )
                HorizontalDivider(color = LexOutline.copy(alpha = 0.5f))
              }
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun EngineTableRow(
  name: String,
  fr: String,
  en: String,
  bi: String,
  speed: String,
  ram: String,
  privacy: String,
  isHeader: Boolean,
) {
  val color = if (isHeader) LexBluePrimary else LexTextPrimary
  val weight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal
  Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(name, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(145.dp))
    Text(fr, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(85.dp))
    Text(en, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(85.dp))
    Text(bi, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(140.dp))
    Text(speed, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(95.dp))
    Text(ram, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(75.dp))
    Text(privacy, color = color, fontWeight = weight, fontSize = 12.sp, modifier = Modifier.width(150.dp))
  }
}
