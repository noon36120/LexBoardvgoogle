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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InstalledVoiceModel
import com.example.model.MemorySnapshot
import com.example.model.ModelDownloadState
import com.example.model.VoiceModelPreset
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

private data class ModelEngineTab(
  val id: String,
  val label: String,
  val formatHint: String,
)

private val engineTabs = listOf(
  ModelEngineTab("whisper_cpp", "Whisper.cpp", ".bin / .gguf"),
  ModelEngineTab("vosk_local", "Vosk", ".zip"),
  ModelEngineTab("sherpa_onnx", "sherpa-onnx", ".tar.bz2 / .onnx / .zip"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceModelsSection(
  catalog: List<VoiceModelPreset>,
  installedModels: List<InstalledVoiceModel>,
  operationState: ModelDownloadState,
  memorySnapshot: MemorySnapshot,
  selectedWhisperTier: String,
  onSelectWhisperTier: (String) -> Unit,
  onDownloadPreset: (VoiceModelPreset) -> Unit,
  onCancelDownload: () -> Unit,
  onImportForEngine: (String) -> Unit,
  onDeleteModel: (InstalledVoiceModel) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedEngineId by remember { mutableStateOf("whisper_cpp") }
  var showAllWhisperTiers by remember { mutableStateOf(false) }
  val activeTab = engineTabs.firstOrNull { it.id == selectedEngineId } ?: engineTabs.first()
  val presets = remember(catalog, selectedEngineId, selectedWhisperTier, showAllWhisperTiers) {
    val forEngine = catalog.filter { it.engineId == selectedEngineId }
    if (selectedEngineId == "whisper_cpp" && !showAllWhisperTiers) {
      val needle = selectedWhisperTier.lowercase()
      forEngine.filter { it.id.contains(needle) || it.displayName.lowercase().contains(needle) }
        .ifEmpty { forEngine }
    } else {
      forEngine
    }
  }
  val installedForTab = remember(installedModels, selectedEngineId) {
    installedModels.filter { it.engineId == selectedEngineId }
  }
  val totalMb = remember(installedModels) {
    installedModels.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
  }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("voice_models_manager_card"),
    shape = RoundedCornerShape(14.dp),
    color = LexSurface,
    border = BorderStroke(1.dp, LexOutline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Storage, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(18.dp))
            Text(
              text = "Gestionnaire de modèles locaux",
              style = MaterialTheme.typography.titleMedium,
              color = LexTextPrimary,
            )
          }
          Text(
            text = "Import SAF sans permission stockage • Téléchargement HTTPS vérifié SHA-256",
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
            fontSize = 12.sp,
          )
        }
        Surface(shape = RoundedCornerShape(8.dp), color = LexSurfaceVariant) {
          Text(
            text = "${"%.1f".format(totalMb)} Mo",
            style = MaterialTheme.typography.labelSmall,
            color = LexEmerald,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      // Engine selector pills (Whisper.cpp / Vosk / sherpa-onnx)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        engineTabs.forEach { tab ->
          val selected = tab.id == selectedEngineId
          val count = installedModels.count { it.engineId == tab.id }
          Surface(
            modifier = Modifier
              .weight(1f)
              .clickable { selectedEngineId = tab.id }
              .testTag("model_tab_${tab.id}"),
            shape = RoundedCornerShape(10.dp),
            color = if (selected) LexBlueContainer else LexSurfaceVariant,
            border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) LexBluePrimary else LexTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (count > 0) "$count présent(s)" else tab.formatHint,
                style = MaterialTheme.typography.labelSmall,
                color = if (count > 0) LexEmerald else LexTextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Live RAM Guard & Model Tier Selector integrated right into the manager
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = LexSurfaceVariant,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.Memory, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(16.dp))
            Text(
              text = "RAM libre : ${memorySnapshot.availableRamMb} / ${memorySnapshot.totalRamMb} Mo — Recommandé : ${memorySnapshot.recommendedWhisperTier}",
              style = MaterialTheme.typography.labelSmall,
              color = LexEmerald,
              modifier = Modifier.weight(1f),
            )
          }

          if (selectedEngineId == "whisper_cpp") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              listOf("Tiny" to "~220–280 Mo", "Base" to "~390–520 Mo", "Small" to "~950 Mo").forEach { (tier, ramLabel) ->
                val isSelected = !showAllWhisperTiers && selectedWhisperTier == tier
                val isRecommended = memorySnapshot.recommendedWhisperTier == tier
                val ramAlert = tier == "Small" && memorySnapshot.availableRamMb < 2600
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .clickable {
                      showAllWhisperTiers = false
                      onSelectWhisperTier(tier)
                    }
                    .testTag("manager_whisper_tier_${tier.lowercase()}"),
                  shape = RoundedCornerShape(8.dp),
                  color = when {
                    isSelected && ramAlert -> LexAmber.copy(alpha = 0.16f)
                    isSelected -> LexBlueContainer
                    else -> LexSurface
                  },
                  border = BorderStroke(
                    1.dp,
                    when {
                      isSelected && ramAlert -> LexAmber
                      isSelected -> LexBluePrimary
                      isRecommended -> LexEmerald.copy(alpha = 0.6f)
                      else -> LexOutline
                    },
                  ),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(
                        text = tier,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) LexBluePrimary else LexTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                      )
                      if (isRecommended) {
                        Text("★", color = LexEmerald, fontSize = 11.sp)
                      }
                    }
                    Text(
                      text = if (ramAlert) "Lourd (alerte)" else ramLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (ramAlert) LexAmber else LexTextSecondary,
                      fontSize = 10.sp,
                      maxLines = 1,
                    )
                  }
                }
              }
              Surface(
                modifier = Modifier
                  .clickable { showAllWhisperTiers = !showAllWhisperTiers }
                  .testTag("manager_whisper_tier_all"),
                shape = RoundedCornerShape(8.dp),
                color = if (showAllWhisperTiers) LexBlueContainer else LexSurface,
                border = BorderStroke(1.dp, if (showAllWhisperTiers) LexBluePrimary else LexOutline),
              ) {
                Text(
                  text = "Tous",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (showAllWhisperTiers) LexBluePrimary else LexTextSecondary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                )
              }
            }
            Text(
              text = if (showAllWhisperTiers) {
                "Affichage de tous les modèles Whisper.cpp disponibles ci-dessous."
              } else {
                "Filtre actif : modèles Whisper $selectedWhisperTier (★ recommandé pour votre RAM libre)."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextSecondary,
              fontSize = 11.sp,
            )
          }
        }
      }

      // Active operation status banner (Downloading / Importing / Success / Error)
      when (operationState) {
        is ModelDownloadState.Downloading -> {
          val presetName = catalog.firstOrNull { it.id == operationState.presetId }?.displayName ?: "Modèle"
          val mbDone = operationState.downloadedBytes / (1024.0 * 1024.0)
          val mbTotal = if (operationState.totalBytes > 0) operationState.totalBytes / (1024.0 * 1024.0) else 0.0
          Surface(shape = RoundedCornerShape(10.dp), color = LexBlueContainer, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = if (mbTotal > 0) {
                    "Téléchargement $presetName… ${"%.1f".format(mbDone)} / ${"%.1f".format(mbTotal)} Mo"
                  } else {
                    "Téléchargement $presetName… ${"%.1f".format(mbDone)} Mo"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = LexTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCancelDownload, modifier = Modifier.testTag("cancel_download_button")) {
                  Icon(Icons.Filled.Close, contentDescription = "Annuler le téléchargement", tint = LexTextPrimary, modifier = Modifier.size(18.dp))
                }
              }
              if (operationState.progressFraction != null) {
                LinearProgressIndicator(
                  progress = { operationState.progressFraction },
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                  color = LexBluePrimary,
                  trackColor = LexSurfaceVariant,
                )
              } else {
                LinearProgressIndicator(
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                  color = LexBluePrimary,
                  trackColor = LexSurfaceVariant,
                )
              }
            }
          }
        }
        is ModelDownloadState.Importing -> {
          Surface(shape = RoundedCornerShape(10.dp), color = LexBlueContainer, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Importation de « ${operationState.fileName} »…", style = MaterialTheme.typography.labelMedium, color = LexTextPrimary)
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)))
            }
          }
        }
        is ModelDownloadState.Success -> {
          Text(operationState.message, style = MaterialTheme.typography.labelSmall, color = LexEmerald)
        }
        is ModelDownloadState.Error -> {
          Text(operationState.message, style = MaterialTheme.typography.labelSmall, color = LexRed)
        }
        ModelDownloadState.Idle -> Unit
      }

      // Direct Local Import Button (zero-permission SAF)
      OutlinedButton(
        onClick = { onImportForEngine(activeTab.id) },
        border = BorderStroke(1.dp, LexBluePrimary),
        modifier = Modifier.fillMaxWidth().testTag("import_model_${activeTab.id}"),
        enabled = operationState !is ModelDownloadState.Downloading && operationState !is ModelDownloadState.Importing,
      ) {
        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Importer un fichier local ${activeTab.label} (${activeTab.formatHint})",
          color = LexBluePrimary,
          fontSize = 12.sp,
        )
      }

      // Installed files for the selected engine
      if (installedForTab.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Fichiers présents sur l'appareil (${installedForTab.size})",
            style = MaterialTheme.typography.labelMedium,
            color = LexEmerald,
          )
          installedForTab.forEach { model ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              color = LexEmeraldContainer,
              border = BorderStroke(1.dp, LexEmerald.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = model.fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = LexTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${"%.1f".format(model.sizeMb)} Mo · SHA-256 : ${model.sha256Short}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexEmerald,
                    fontSize = 10.sp,
                  )
                }
                IconButton(onClick = { onDeleteModel(model) }) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Supprimer ${model.fileName}", tint = LexTextSecondary, modifier = Modifier.size(20.dp))
                }
              }
            }
          }
        }
      }

      // Official Free Model Download Presets
      val busy = operationState is ModelDownloadState.Downloading || operationState is ModelDownloadState.Importing
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Modèles gratuits prêts au téléchargement",
          style = MaterialTheme.typography.labelMedium,
          color = LexTextSecondary,
        )
        presets.forEach { preset ->
          val alreadyInstalled = installedForTab.any { it.fileName == preset.fileName }
          val ramWarning = preset.estimatedRamMb >= 900 && memorySnapshot.availableRamMb < 2600

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = LexSurfaceVariant,
            border = BorderStroke(1.dp, if (ramWarning) LexAmber.copy(alpha = 0.6f) else LexOutline),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(preset.displayName, style = MaterialTheme.typography.bodyLarge, color = LexTextPrimary, fontWeight = FontWeight.Medium)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (preset.approxSizeMb > 0) {
                      Text("~${preset.approxSizeMb} Mo", style = MaterialTheme.typography.labelSmall, color = LexTextSecondary)
                    }
                    Text("~${preset.estimatedRamMb} Mo RAM", style = MaterialTheme.typography.labelSmall, color = if (ramWarning) LexAmber else LexBluePrimary)
                    Text(preset.languagesLabel, style = MaterialTheme.typography.labelSmall, color = LexTextSecondary)
                  }
                }
                if (preset.downloadUrl != null) {
                  Button(
                    onClick = { onDownloadPreset(preset) },
                    enabled = !busy && !alreadyInstalled,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (alreadyInstalled) LexEmeraldContainer else LexBlueStrong,
                      contentColor = if (alreadyInstalled) LexEmerald else LexTextPrimary,
                    ),
                    modifier = Modifier.testTag("download_${preset.id}"),
                  ) {
                    Icon(
                      imageVector = if (alreadyInstalled) Icons.Filled.CheckCircle else Icons.Filled.CloudDownload,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (alreadyInstalled) "Présent" else "Télécharger", fontSize = 12.sp)
                  }
                } else {
                  OutlinedButton(
                    onClick = { onImportForEngine(preset.engineId) },
                    enabled = !busy,
                  ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Importer", fontSize = 12.sp)
                  }
                }
              }
              Text(preset.notes, style = MaterialTheme.typography.bodyMedium, color = LexTextSecondary, fontSize = 11.sp)
              if (ramWarning) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Filled.Memory, contentDescription = null, tint = LexAmber, modifier = Modifier.size(13.dp))
                  Text(
                    text = "Alerte mémoire : ${memorySnapshot.availableRamMb} Mo libres sur cet appareil.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexAmber,
                    fontSize = 10.sp,
                  )
                }
              }
            }
          }
        }
      }

      Text(
        text = "Note : les fichiers modèles sont stockés en privé dans l'application (aucune permission de stockage large). Le moteur Whisper.cpp (arm64-v8a) est intégré nativement et prêt dès qu'un fichier .bin est présent ; Vosk et sherpa-onnx nécessiteront leurs modules natifs dans une prochaine livraison.",
        style = MaterialTheme.typography.bodyMedium,
        color = LexTextSecondary,
        fontSize = 11.sp,
      )
    }
  }
}
