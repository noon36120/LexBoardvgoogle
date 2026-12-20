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
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
  onAnalyzeText: (String) -> CorrectionReport,
  modifier: Modifier = Modifier,
) {
  var analyzerInput by remember {
    mutableStateOf("Je vais modifier le build.gradle.kts et organise the colour palette avant GitHub Actions.")
  }
  var newProtectedTerm by remember { mutableStateOf("") }
  var newUserTerm by remember { mutableStateOf("") }

  val report = remember(
    analyzerInput,
    settings.languageMode,
    settings.englishVariant,
    settings.postDictationMode,
    settings.protectTechnicalTerms,
    settings.protectedTerms,
    settings.userDictionary,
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

      Spacer(Modifier.height(12.dp))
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
