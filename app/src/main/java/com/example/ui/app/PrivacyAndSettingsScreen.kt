package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.LexBoardSettings
import com.example.model.MemorySnapshot
import com.example.model.WritingProfile
import com.example.ui.theme.LexAmber
import com.example.ui.theme.LexBlueContainer
import com.example.ui.theme.LexBluePrimary
import com.example.ui.theme.LexEmerald
import com.example.ui.theme.LexOutline
import com.example.ui.theme.LexRed
import com.example.ui.theme.LexSurface
import com.example.ui.theme.LexSurfaceVariant
import com.example.ui.theme.LexTextPrimary
import com.example.ui.theme.LexTextSecondary
import kotlin.math.roundToInt

@Composable
fun PrivacyAndMemoryScreen(
  settings: LexBoardSettings,
  memorySnapshot: MemorySnapshot,
  clipboardCount: Int,
  onRefreshMemory: () -> Unit,
  onUpdateSetting: ((LexBoardSettings) -> LexBoardSettings) -> Unit,
  onRequestOnlineConsent: () -> Unit,
  onPurgeData: () -> Unit,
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
      modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Confidentialité & mémoire",
        style = MaterialTheme.typography.headlineSmall,
        color = LexTextPrimary,
      )
      Text(
        text = "Optimisé pour la Galaxy Tab S7+ (SM-T970 · 6 Go de RAM) avec traitement local prioritaire.",
        style = MaterialTheme.typography.bodyMedium,
        color = LexTextSecondary,
      )

      // Live RAM Monitor
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Memory, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text("Mémoire Android en direct", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefreshMemory) {
              Icon(Icons.Filled.Refresh, contentDescription = "Actualiser la mémoire", tint = LexBluePrimary)
            }
          }
          LinearProgressIndicator(
            progress = { memorySnapshot.usedFraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(6.dp)),
            color = if (memorySnapshot.lowMemory) LexAmber else LexBluePrimary,
            trackColor = LexSurfaceVariant,
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
              text = "Utilisée : ${memorySnapshot.usedRamMb} Mo",
              style = MaterialTheme.typography.labelSmall,
              color = LexTextSecondary,
            )
            Text(
              text = "Libre : ${memorySnapshot.availableRamMb} Mo / ${memorySnapshot.totalRamMb} Mo",
              style = MaterialTheme.typography.labelSmall,
              color = LexEmerald,
            )
          }
          Text(
            text = "Niveau Whisper.cpp recommandé : ${memorySnapshot.recommendedWhisperTier}",
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextPrimary,
          )
        }
      }

      // Privacy toggles
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = LexEmerald, modifier = Modifier.size(18.dp))
            Text("Contrôles de confidentialité", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          }
          SettingSwitchRow(
            title = "Mode local uniquement",
            subtitle = "Bloque toute transmission audio ou texte vers un service distant.",
            checked = settings.localOnlyPrivacy,
            onCheckedChange = { localOnly ->
              if (!localOnly && !settings.remoteAudioConsentGranted) {
                onRequestOnlineConsent()
              } else {
                onUpdateSetting { it.copy(localOnlyPrivacy = localOnly) }
              }
            },
          )
          SettingSwitchRow(
            title = "Historique du presse-papiers",
            subtitle = "$clipboardCount extraits conservés localement en mémoire.",
            checked = settings.clipboardHistoryEnabled,
            onCheckedChange = { enabled -> onUpdateSetting { it.copy(clipboardHistoryEnabled = enabled) } },
          )
          SettingSwitchRow(
            title = "Décharger les modèles si RAM faible",
            subtitle = "Préserve la fluidité du clavier sur les appareils 6 Go.",
            checked = settings.autoUnloadModelsOnLowRam,
            onCheckedChange = { enabled -> onUpdateSetting { it.copy(autoUnloadModelsOnLowRam = enabled) } },
          )
          SettingSwitchRow(
            title = "Mode économie de ressources",
            subtitle = "Charge les modules à la demande et privilégie la réactivité.",
            checked = settings.resourceSaverMode,
            onCheckedChange = { enabled -> onUpdateSetting { it.copy(resourceSaverMode = enabled) } },
          )
        }
      }

      // Data purge
      Button(
        onClick = onPurgeData,
        colors = ButtonDefaults.buttonColors(containerColor = LexRed.copy(alpha = 0.2f), contentColor = LexRed),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text("Effacer presse-papiers, historique et révoquer consentements")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: LexBoardSettings,
  onUpdateSetting: ((LexBoardSettings) -> LexBoardSettings) -> Unit,
  onSelectWritingProfile: (WritingProfile) -> Unit,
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
      modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Réglages LexBoard",
        style = MaterialTheme.typography.headlineSmall,
        color = LexTextPrimary,
      )

      // Keyboard Geometry & Toolbar
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Tune, contentDescription = null, tint = LexBluePrimary, modifier = Modifier.size(18.dp))
            Text("Clavier & ergonomie Samsung", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          }

          Column {
            Text(
              text = "Hauteur des touches : ${(settings.keyHeightScale * 100).roundToInt()} %",
              style = MaterialTheme.typography.labelMedium,
              color = LexTextPrimary,
            )
            Slider(
              value = settings.keyHeightScale,
              onValueChange = { value -> onUpdateSetting { it.copy(keyHeightScale = value) } },
              valueRange = 0.85f..1.25f,
            )
          }

          Column {
            Text(
              text = "Espacement des touches : ${settings.keySpacingDp} dp",
              style = MaterialTheme.typography.labelMedium,
              color = LexTextPrimary,
            )
            Slider(
              value = settings.keySpacingDp.toFloat(),
              onValueChange = { value -> onUpdateSetting { it.copy(keySpacingDp = value.roundToInt()) } },
              valueRange = 2f..9f,
              steps = 6,
            )
          }

          SettingSwitchRow(
            title = "Afficher « Annuler » dans la barre supérieure",
            subtitle = "Désactivez pour reproduire exactement les 7 icônes de la capture.",
            checked = settings.showUndoInToolbar,
            onCheckedChange = { show -> onUpdateSetting { it.copy(showUndoInToolbar = show) } },
          )

          SettingSwitchRow(
            title = "Retour haptique (vibrations)",
            subtitle = "Vibration légère à chaque pression de touche.",
            checked = settings.hapticFeedback,
            onCheckedChange = { enabled -> onUpdateSetting { it.copy(hapticFeedback = enabled) } },
          )
        }
      }

      // Writing Profile
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Profil de rédaction", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WritingProfile.entries.forEach { profile ->
              val selected = settings.writingProfile == profile
              Surface(
                modifier = Modifier.clickable { onSelectWritingProfile(profile) },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) LexBlueContainer else LexSurfaceVariant,
                border = BorderStroke(1.dp, if (selected) LexBluePrimary else LexOutline),
              ) {
                Text(
                  text = profile.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) LexBluePrimary else LexTextPrimary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }
          }
          Text(
            text = settings.writingProfile.description,
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
          )
        }
      }

      // Version Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LexSurface,
        border = BorderStroke(1.dp, LexOutline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("LexBoard — Version 0.1.9 (versionCode 10)", style = MaterialTheme.typography.titleMedium, color = LexTextPrimary)
          Text("Your keyboard. Your languages. Your words.", style = MaterialTheme.typography.bodyMedium, color = LexBluePrimary)
          Text(
            text = "Référence matérielle : Samsung Galaxy Tab S7+ (SM-T970 · 6 Go RAM). Sans emoji, 100 % gratuit, local-first.",
            style = MaterialTheme.typography.bodyMedium,
            color = LexTextSecondary,
          )
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, color = LexTextPrimary)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LexTextSecondary)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
