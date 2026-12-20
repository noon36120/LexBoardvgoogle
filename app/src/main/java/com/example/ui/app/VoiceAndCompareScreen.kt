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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
  selectedModelFileName: String?,
  onSelectModelFile: (String?) -> Unit,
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
  onAddVoiceAlias: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var aliasDialogHeard by remember { mutableStateOf<String?>(null) }
  var aliasDialogTarget by remember { mutableStateOf("") }

  aliasDialogHeard?.let { heard ->
    val quickTargets = remember(settings.protectedTerms, settings.userDictionary) {
      (settings.protectedTerms + settings.userDictionary)
        .filter { it.isNotBlank() && it.length <= 24 }
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
        .take(10)
    }
    AlertDialog(
      onDismissRequest = { aliasDialogHeard = null },
      title = { Text("Mémoriser une correction vocale") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Chaque fois que la dictée entend « $heard », LexBoard écrira le mot choisi ci-dessous.",
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
          )
          OutlinedTextField(
            value = aliasDialogTarget,
            onValueChange = { aliasDialogTarget = it },
            label = { Text("Écrire à la place") },
            placeholder = { Text("ex. Gradle, README…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("quick_alias_target_input"),
          )
          if (quickTargets.isNotEmpty()) {
            Text(
              text = "Choix rapide :",
              style = MaterialTheme.typography.labelSmall,
              color = LexTextSecondary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              quickTargets.forEach { term ->
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { aliasDialogTarget = term },
                  shape = RoundedCornerShape(8.dp),
                  color = if (aliasDialogTarget.equals(term, ignoreCase = true)) LexEmeraldContainer else LexSurfaceVariant,
                  border = BorderStroke(1.dp, if (aliasDialogTarget.equals(term, ignoreCase = true)) LexEmerald else LexOutline),
                ) {
                  Text(
                    text = term,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (aliasDialogTarget.equals(term, ignoreCase = true)) LexEmerald else LexTextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddVoiceAlias(heard, aliasDialogTarget)
            aliasDialogHeard = null
            aliasDialogTarget = ""
          },
          enabled = aliasDialogTarget.isNotBlank(),
          modifier = Modifier.testTag("quick_alias_save_button"),
        ) {
          Text("Mémoriser")
        }
      },
      dismissButton = {
        TextButton(onClick = { aliasDialogHeard = null }) {
          Text("Annuler")
        }
      },
    )
  }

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

      // Live Dictation Test Card with embedded engine & model selector
      val selectedEngine = engines.firstOrNull { it.id == settings.selectedVoiceEngineId } ?: engines.firstOrNull()
      val installedForSelected = installedModels.filter { it.engineId == settings.selectedVoiceEngineId }
      val effectiveModelFile = selectedModelFileName
        ?.takeIf { name -> installedForSelected.any { it.fileName == name } }
        ?: installedForSelected.firstOrNull()?.fileName

      Surface(
        modifier = Modifier.fillMaxWidth().testTag("dictation_test_bench_card"),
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

          // Engine selector right inside the test bench (synced with app setting)
          Text(
            text = "Moteur / modèle à tester :",
            style = MaterialTheme.typography.labelMedium,
            color = LexTextSecondary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            engines.forEach { engine ->
              val isSelected = settings.selectedVoiceEngineId == engine.id
              val shortName = engine.name.substringBefore(" (")
              Surface(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clickable { onSelectEngine(engine.id) }
                  .testTag("bench_engine_${engine.id}"),
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) LexBlueContainer else LexSurfaceVariant,
                border = BorderStroke(1.dp, if (isSelected) LexBluePrimary else LexOutline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else if (engine.isLocal) Icons.Filled.CloudOff else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = when {
                      isSelected -> LexBluePrimary
                      engine.isInstalled -> LexEmerald
                      else -> LexAmber
                    },
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = shortName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) LexBluePrimary else LexTextPrimary,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                  )
                }
              }
            }
          }

          // Quick Whisper tier selector when Whisper.cpp is chosen in the bench
          if (settings.selectedVoiceEngineId == "whisper_cpp") {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Taille :", style = MaterialTheme.typography.labelSmall, color = LexTextSecondary)
              listOf("Tiny", "Base", "Small").forEach { tier ->
                val tierSelected = settings.whisperModelTier == tier
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectWhisperTier(tier) }
                    .testTag("bench_whisper_tier_${tier.lowercase()}"),
                  shape = RoundedCornerShape(8.dp),
                  color = if (tierSelected) LexBlueContainer else LexSurfaceVariant,
                  border = BorderStroke(1.dp, if (tierSelected) LexBluePrimary else LexOutline),
                ) {
                  Text(
                    text = tier,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tierSelected) LexBluePrimary else LexTextPrimary,
                    fontWeight = if (tierSelected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }

          // Installed local file selector when present on device for the chosen engine
          if (installedForSelected.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              installedForSelected.forEach { model ->
                val fileSelected = effectiveModelFile == model.fileName
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectModelFile(model.fileName) }
                    .testTag("bench_file_${model.fileName}"),
                  shape = RoundedCornerShape(8.dp),
                  color = if (fileSelected) LexEmeraldContainer else LexSurfaceVariant,
                  border = BorderStroke(1.dp, if (fileSelected) LexEmerald else LexOutline),
                ) {
                  Text(
                    text = "${model.fileName} (${"%.0f".format(model.sizeMb)} Mo)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fileSelected) LexEmerald else LexTextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }

          // Honest runtime note showing what will actually execute when pressing Dicter
          if (selectedEngine != null) {
            val fileSuffix = effectiveModelFile?.let { " · $it" }.orEmpty()
            val runtimeMessage = when {
              selectedEngine.isInstalled && selectedEngine.id == "whisper_cpp" ->
                "Prêt en local (100 % hors ligne) : ${selectedEngine.name}$fileSuffix — appuyez sur Dicter, parlez, puis Arrêter pour transcrire."
              selectedEngine.isInstalled ->
                "Prêt pour le test réel : ${selectedEngine.name}."
              selectedEngine.id == "remote_guarded" ->
                "Service distant non configuré / bloqué : le test en direct utilisera Android SpeechRecognizer."
              selectedEngine.id == "whisper_cpp" && installedForSelected.isEmpty() ->
                "Moteur whisper.cpp intégré — téléchargez ou importez un fichier .bin ci-dessous pour activer la transcription locale."
              else ->
                "Sélection : ${selectedEngine.name}$fileSuffix — module natif non intégré, le test en direct basculera sur Android SpeechRecognizer."
            }
            Text(
              text = runtimeMessage,
              style = MaterialTheme.typography.labelSmall,
              color = if (selectedEngine.isInstalled) LexEmerald else LexAmber,
            )
          }

          when (voiceState) {
            is VoiceUiState.Listening -> Text(
              text = voiceState.partialText.ifBlank { "Écoute en cours avec ${voiceState.engineName}…" },
              style = MaterialTheme.typography.bodyLarge,
              color = LexBluePrimary,
            )
            is VoiceUiState.Processing -> Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = LexBluePrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = voiceState.rawText.ifBlank { "Transcription locale en cours…" },
                style = MaterialTheme.typography.bodyMedium,
                color = LexBluePrimary,
              )
            }
            is VoiceUiState.Result -> {
              val rawWords = remember(voiceState.rawText) {
                Regex("""[\p{L}\p{N}]+""")
                  .findAll(voiceState.rawText)
                  .map { it.value }
                  .filter { it.length >= 2 }
                  .distinctBy { it.lowercase() }
                  .take(12)
                  .toList()
              }
              Surface(shape = RoundedCornerShape(10.dp), color = LexSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  val timing = voiceState.processingTimeMs?.let { " · $it ms" }.orEmpty()
                  Text(
                    text = "Transcrit avec : ${voiceState.engineName}$timing",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (voiceState.isLocal) LexEmerald else LexBluePrimary,
                  )
                  Text("Brut : ${voiceState.rawText}", style = MaterialTheme.typography.bodyMedium, color = LexTextSecondary)
                  Text("Traité : ${voiceState.processedText}", style = MaterialTheme.typography.bodyLarge, color = LexTextPrimary)
                  if (rawWords.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(14.dp))
                        Text(
                          text = "Touchez un mot mal compris pour mémoriser sa correction :",
                          style = MaterialTheme.typography.labelSmall,
                          color = LexTextSecondary,
                        )
                      }
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        rawWords.forEach { word ->
                          val existingAlias = settings.voiceAliases[word.lowercase()]
                          Surface(
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .clickable {
                                aliasDialogHeard = word
                                aliasDialogTarget = existingAlias.orEmpty()
                              }
                              .testTag("learn_word_${word.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (existingAlias != null) LexBlueContainer else LexSurface,
                            border = BorderStroke(1.dp, if (existingAlias != null) LexBluePrimary else LexOutline),
                          ) {
                            Text(
                              text = if (existingAlias != null) "$word → $existingAlias" else word,
                              style = MaterialTheme.typography.labelSmall,
                              color = if (existingAlias != null) LexBluePrimary else LexTextPrimary,
                              modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            )
                          }
                        }
                      }
                    }
                  }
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

      // Whisper.cpp / Vosk / sherpa-onnx Model Import & Download Manager (with integrated RAM guard)
      VoiceModelsSection(
        catalog = modelCatalog,
        installedModels = installedModels,
        operationState = modelOperationState,
        memorySnapshot = memorySnapshot,
        selectedWhisperTier = settings.whisperModelTier,
        onSelectWhisperTier = onSelectWhisperTier,
        onDownloadPreset = onDownloadPreset,
        onCancelDownload = onCancelDownload,
        onImportForEngine = onImportForEngine,
        onDeleteModel = onDeleteModel,
      )

      // Engines List & Status
      Text(
        text = "Moteurs vocaux (touchez une carte pour sélectionner)",
        style = MaterialTheme.typography.titleMedium,
        color = LexTextPrimary,
      )
      engines.forEach { engine ->
        val selected = settings.selectedVoiceEngineId == engine.id
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectEngine(engine.id) }
            .testTag("engine_card_${engine.id}"),
          shape = RoundedCornerShape(14.dp),
          color = if (selected) LexBlueContainer.copy(alpha = 0.6f) else LexSurface,
          border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) LexBluePrimary else LexOutline),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else if (engine.isLocal) Icons.Filled.CloudOff else Icons.Filled.Lock,
                contentDescription = null,
                tint = when {
                  selected -> LexBluePrimary
                  engine.isLocal -> LexEmerald
                  else -> LexAmber
                },
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = engine.name,
                style = MaterialTheme.typography.titleMedium,
                color = LexTextPrimary,
                modifier = Modifier.weight(1f),
              )
              if (selected) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = LexBlueStrong,
                ) {
                  Text(
                    text = "Actif",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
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
