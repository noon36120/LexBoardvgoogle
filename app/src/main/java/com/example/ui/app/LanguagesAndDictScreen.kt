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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.model.CorrectionReport
import com.example.model.DetectedTokenLanguage
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.ui.theme.LexAmber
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
fun LanguagesAndDictScreen(
  settings: LexBoardSettings,
  onSelectLanguage: (LanguageMode) -> Unit,
  onSelectEnglishVariant: (EnglishVariant) -> Unit,
  onToggleProtectTechnical: (Boolean) -> Unit,
  onAddUserTerm: (String) -> Unit,
  onRemoveUserTerm: (String) -> Unit,
  onAddProtectedTerm: (String) -> Unit,
  onRemoveProtectedTerm: (String) -> Unit,
  onToggleFuzzyVoice: (Boolean) -> Unit,
  onAddVoiceAlias: (String, String) -> Unit,
  onRemoveVoiceAlias: (String) -> Unit,
  onOpenVoiceTraining: (String) -> Unit,
  onAnalyzeText: (String) -> CorrectionReport,
  modifier: Modifier = Modifier,
) {
  var analyzerInput by remember {
    mutableStateOf("Je lance gradol et j'ouvre le ragme dans build.gradle.kts.")
  }
  var newProtectedTerm by remember { mutableStateOf("") }
  var newUserTerm by remember { mutableStateOf("") }
  var newAliasHeard by remember { mutableStateOf("") }
  var newAliasTarget by remember { mutableStateOf("") }

  val report = remember(
    analyzerInput,
    settings.languageMode,
    settings.englishVariant,
    settings.postDictationMode,
    settings.protectTechnicalTerms,
    settings.protectedTerms,
    settings.userDictionary,
    settings.enableFuzzyVoiceCorrection,
    settings.voiceAliases,
  ) {
    onAnalyzeText(analyzerInput)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Langues & dictionnaires",
        style = MaterialTheme.typography.headlineSmall,
        color = LexTextPrimary,
      )
      Text(
        text = "Trois modes linguistiques indépendants de la disposition physique AZERTY.",
        style = MaterialTheme.typography.bodyMedium,
        color = LexTextSecondary,
      )

      // Language Modes
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LanguageMode.entries.forEach { mode ->
          val selected = settings.languageMode == mode
          Surface(
            modifier = Modifier
              .weight(1f)
              .clickable { onSelectLanguage(mode) }
              .testTag("lang_card_${mode.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) LexBlueContainer else LexSurface,
            border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = mode.shortLabel,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) LexBluePrimary else LexTextPrimary,
              )
              Text(
                text = mode.spaceLabel,
                style = MaterialTheme.typography.labelMedium,
                color = LexTextPrimary,
              )
              Text(
                text = mode.description,
                style = MaterialTheme.typography.bodyMedium,
                color = LexTextSecondary,
              )
            }
          }
        }
      }

      // English UK / US variant
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Translate, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(18.dp))
            Text("Variante anglaise", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            EnglishVariant.entries.forEach { variant ->
              val selected = settings.englishVariant == variant
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clickable { onSelectEnglishVariant(variant) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) LexBlueContainer else LexSurfaceVariant,
                border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = variant.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) LexBluePrimary else LexTextPrimary,
                  )
                  Text(
                    text = variant.example,
                    style = MaterialTheme.typography.labelSmall,
                    color = LexTextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Live Bilingual & Technical Protection Analyzer
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(
              text = "Protection des termes techniques",
              style = MaterialTheme.typography.titleMedium,
              color = LexTextPrimary,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = settings.protectTechnicalTerms,
              onCheckedChange = onToggleProtectTechnical,
            )
          }
          OutlinedTextField(
            value = analyzerInput,
            onValueChange = { analyzerInput = it },
            label = { Text("Tester une phrase bilingue ou technique") },
            modifier = Modifier.fillMaxWidth().testTag("bilingual_analyzer_input"),
            minLines = 2,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            report.tokens.forEach { token ->
              val bg = when {
                token.isProtected -> LexEmeraldContainer
                token.language == DetectedTokenLanguage.ENGLISH -> LexBlueContainer
                else -> LexSurfaceVariant
              }
              val fg = when {
                token.isProtected -> LexEmerald
                token.language == DetectedTokenLanguage.ENGLISH -> LexBluePrimary
                else -> LexTextPrimary
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 4.dp),
              ) {
                Text(
                  text = "${token.text} · ${token.language.label}",
                  style = MaterialTheme.typography.labelSmall,
                  color = fg,
                )
              }
            }
          }
          Surface(shape = RoundedCornerShape(10.dp), color = LexSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Sortie (${settings.postDictationMode.label}) — ${report.protectedCount} termes protégés",
                style = MaterialTheme.typography.labelMedium,
                color = LexEmerald,
              )
              Text(
                text = report.processedText,
                style = MaterialTheme.typography.bodyLarge,
                color = LexTextPrimary,
              )
            }
          }
        }
      }

      // Voice Fuzzy + Phonetic Correction Toggle
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("fuzzy_voice_card"),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(20.dp))
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Correction floue & phonétique (dictée)",
              style = MaterialTheme.typography.titleMedium,
              color = LexTextPrimary,
            )
            Text(
              text = "Corrige automatiquement les variantes proches (ex. gradel / gradul → Gradle) d'après vos mots protégés et votre dictionnaire, sans toucher aux mots courants.",
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextSecondary,
            )
          }
          Switch(
            checked = settings.enableFuzzyVoiceCorrection,
            onCheckedChange = onToggleFuzzyVoice,
            modifier = Modifier.testTag("fuzzy_voice_switch"),
          )
        }
      }

      // Personal Voice Aliases Editor ("heard" -> "written")
      VoiceAliasEditorCard(
        aliases = settings.voiceAliases,
        heardValue = newAliasHeard,
        targetValue = newAliasTarget,
        onHeardChange = { newAliasHeard = it },
        onTargetChange = { newAliasTarget = it },
        onAdd = {
          onAddVoiceAlias(newAliasHeard, newAliasTarget)
          newAliasHeard = ""
          newAliasTarget = ""
        },
        onRemove = onRemoveVoiceAlias,
        onTrainTerm = { onOpenVoiceTraining(newAliasTarget) },
        onTrainSpecificTarget = onOpenVoiceTraining,
      )

      // Protected Terms Dictionary
      DictionaryEditorCard(
        title = "Mots protégés (jamais modifiés)",
        placeholder = "Ex. BilingualKeyboardService.kt",
        terms = settings.protectedTerms.sorted(),
        inputValue = newProtectedTerm,
        accentIsEmerald = true,
        onInputChange = { newProtectedTerm = it },
        onAdd = {
          onAddProtectedTerm(newProtectedTerm)
          newProtectedTerm = ""
        },
        onRemove = onRemoveProtectedTerm,
      )

      // User Dictionary
      DictionaryEditorCard(
        title = "Dictionnaire utilisateur",
        placeholder = "Ajouter un mot ou nom propre…",
        terms = settings.userDictionary.sorted(),
        inputValue = newUserTerm,
        accentIsEmerald = false,
        onInputChange = { newUserTerm = it },
        onAdd = {
          onAddUserTerm(newUserTerm)
          newUserTerm = ""
        },
        onRemove = onRemoveUserTerm,
      )

      // Honest status note for Whisper.cpp initial_prompt
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurfaceVariant,
        border = BorderStroke(1.dp, LexAmber.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(Icons.Filled.Info, contentDescription = null, tint = LexAmber, modifier = Modifier.size(18.dp))
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Indice lexical Whisper (initial_prompt) non disponible",
              style = MaterialTheme.typography.labelMedium,
              color = LexAmber,
            )
            Text(
              text = "La bibliothèque précompilée whisper-android 1.0.0 n'expose pas de paramètre de vocabulaire initial. Les couches 1 (flou / phonétique) et 2 (alias vocaux) sont actives dès maintenant ; le prompt natif nécessitera une compilation NDK personnalisée de whisper.cpp.",
              style = MaterialTheme.typography.bodyMedium,
              color = LexTextSecondary,
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceAliasEditorCard(
  aliases: Map<String, String>,
  heardValue: String,
  targetValue: String,
  onHeardChange: (String) -> Unit,
  onTargetChange: (String) -> Unit,
  onAdd: () -> Unit,
  onRemove: (String) -> Unit,
  onTrainTerm: () -> Unit,
  onTrainSpecificTarget: (String) -> Unit,
) {
  val groupedAliases = remember(aliases) {
    aliases.entries
      .groupBy({ it.value }, { it.key })
      .entries
      .sortedBy { it.key.lowercase() }
      .map { (target, variants) -> target to variants.sortedBy { it.lowercase() } }
  }
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("voice_aliases_card"),
    shape = RoundedCornerShape(14.dp),
    color = LexSurface,
    border = BorderStroke(1.dp, LexOutline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = "Alias vocaux regroupés (${groupedAliases.size} termes · ${aliases.size} variantes)",
        style = MaterialTheme.typography.titleMedium,
        color = LexTextPrimary,
      )
      Text(
        text = "Remplace automatiquement les erreurs récurrentes de dictée (ex. gradol → Gradle, ragme → README). Vous pouvez entraîner un mot isolé ou des phrases naturelles.",
        style = MaterialTheme.typography.bodyMedium,
        color = LexTextSecondary,
      )
      OutlinedButton(
        onClick = onTrainTerm,
        border = BorderStroke(1.dp, LexBluePrimary),
        modifier = Modifier.fillMaxWidth().testTag("open_voice_training_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Mic,
          contentDescription = null,
          tint = LexBluePrimary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(
          text = if (targetValue.isNotBlank()) {
            "Entraîner « ${targetValue.trim()} » (mots ou phrases)"
          } else {
            "Entraîner un mot ou une phrase à la voix"
          },
          color = LexBluePrimary,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        OutlinedTextField(
          value = heardValue,
          onValueChange = onHeardChange,
          label = { Text("Entendu") },
          placeholder = { Text("ex. ragme") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("alias_heard_input"),
        )
        OutlinedTextField(
          value = targetValue,
          onValueChange = onTargetChange,
          label = { Text("Écrit") },
          placeholder = { Text("ex. README") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("alias_target_input"),
        )
        Button(
          onClick = onAdd,
          enabled = heardValue.isNotBlank() && targetValue.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = LexBlueStrong),
          modifier = Modifier.testTag("alias_add_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Ajouter un alias vocal", modifier = Modifier.size(18.dp))
        }
      }
      if (groupedAliases.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          groupedAliases.forEach { (target, variants) ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = LexSurfaceVariant,
              border = BorderStroke(1.dp, LexOutline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = target,
                    style = MaterialTheme.typography.titleSmall,
                    color = LexTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = if (variants.size > 1) "${variants.size} variantes" else "1 variante",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexTextSecondary,
                  )
                  IconButton(onClick = { onTrainSpecificTarget(target) }) {
                    Icon(
                      imageVector = Icons.Filled.Mic,
                      contentDescription = "Entraîner $target",
                      tint = LexBluePrimary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  variants.forEach { heard ->
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = LexBlueContainer,
                      border = BorderStroke(1.dp, LexBluePrimary.copy(alpha = 0.45f)),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                      ) {
                        Text(
                          text = heard,
                          style = MaterialTheme.typography.labelSmall,
                          color = LexBluePrimary,
                          fontWeight = FontWeight.Medium,
                        )
                        IconButton(onClick = { onRemove(heard) }) {
                          Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Supprimer l'alias $heard",
                            tint = LexTextSecondary,
                            modifier = Modifier.size(16.dp),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DictionaryEditorCard(
  title: String,
  placeholder: String,
  terms: List<String>,
  inputValue: String,
  accentIsEmerald: Boolean,
  onInputChange: (String) -> Unit,
  onAdd: () -> Unit,
  onRemove: (String) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = LexSurface,
    border = BorderStroke(1.dp, LexOutline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(text = "$title (${terms.size})", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = inputValue,
          onValueChange = onInputChange,
          placeholder = { Text(placeholder) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        Button(
          onClick = onAdd,
          colors = ButtonDefaults.buttonColors(containerColor = LexBlueStrong),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Ajouter", modifier = Modifier.size(18.dp))
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        terms.forEach { term ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (accentIsEmerald) LexEmeraldContainer else LexSurfaceVariant,
            border = BorderStroke(1.dp, if (accentIsEmerald) LexEmerald.copy(alpha = 0.4f) else LexOutline),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 10.dp, end = 2.dp),
            ) {
              Text(
                text = term,
                style = MaterialTheme.typography.labelSmall,
                color = if (accentIsEmerald) LexEmerald else LexTextPrimary,
                fontWeight = FontWeight.Medium,
              )
              IconButton(onClick = { onRemove(term) }) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Supprimer $term",
                  tint = LexTextSecondary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
