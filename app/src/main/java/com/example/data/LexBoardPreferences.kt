package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.PostDictationMode
import com.example.model.VoiceOperationMode
import com.example.model.WritingProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.lexBoardDataStore: DataStore<Preferences> by preferencesDataStore(name = "lexboard_preferences")

class LexBoardPreferences(private val context: Context) {

  private object Keys {
    val LANGUAGE_MODE = stringPreferencesKey("language_mode")
    val ENGLISH_VARIANT = stringPreferencesKey("english_variant")
    val VOICE_OPERATION_MODE = stringPreferencesKey("voice_operation_mode")
    val SELECTED_VOICE_ENGINE_ID = stringPreferencesKey("selected_voice_engine_id")
    val WHISPER_MODEL_TIER = stringPreferencesKey("whisper_model_tier")
    val POST_DICTATION_MODE = stringPreferencesKey("post_dictation_mode")
    val WRITING_PROFILE = stringPreferencesKey("writing_profile")
    val LOCAL_ONLY_PRIVACY = booleanPreferencesKey("local_only_privacy")
    val REMOTE_AUDIO_CONSENT = booleanPreferencesKey("remote_audio_consent")
    val PROTECT_TECHNICAL_TERMS = booleanPreferencesKey("protect_technical_terms")
    val SHOW_UNDO_IN_TOOLBAR = booleanPreferencesKey("show_undo_in_toolbar")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val KEY_HEIGHT_SCALE = floatPreferencesKey("key_height_scale")
    val KEY_SPACING_DP = intPreferencesKey("key_spacing_dp")
    val CLIPBOARD_HISTORY_ENABLED = booleanPreferencesKey("clipboard_history_enabled")
    val CLIPBOARD_RETENTION_COUNT = intPreferencesKey("clipboard_retention_count")
    val AUTO_UNLOAD_LOW_RAM = booleanPreferencesKey("auto_unload_low_ram")
    val RESOURCE_SAVER_MODE = booleanPreferencesKey("resource_saver_mode")
    val USER_DICTIONARY = stringSetPreferencesKey("user_dictionary")
    val PROTECTED_TERMS = stringSetPreferencesKey("protected_terms")
  }

  val settingsFlow: Flow<LexBoardSettings> = context.lexBoardDataStore.data
    .catch { error ->
      if (error is IOException || error is androidx.datastore.core.CorruptionException) {
        emit(androidx.datastore.preferences.core.emptyPreferences())
      } else {
        throw error
      }
    }
    .map { prefs ->
      LexBoardSettings(
        languageMode = prefs[Keys.LANGUAGE_MODE]?.let { runCatching { LanguageMode.valueOf(it) }.getOrNull() }
          ?: LanguageMode.FRENCH,
        englishVariant = prefs[Keys.ENGLISH_VARIANT]?.let { runCatching { EnglishVariant.valueOf(it) }.getOrNull() }
          ?: EnglishVariant.UK,
        voiceOperationMode = prefs[Keys.VOICE_OPERATION_MODE]?.let { runCatching { VoiceOperationMode.valueOf(it) }.getOrNull() }
          ?: VoiceOperationMode.LOCAL,
        selectedVoiceEngineId = prefs[Keys.SELECTED_VOICE_ENGINE_ID] ?: "android_speech",
        whisperModelTier = prefs[Keys.WHISPER_MODEL_TIER] ?: "Tiny",
        postDictationMode = prefs[Keys.POST_DICTATION_MODE]?.let { runCatching { PostDictationMode.valueOf(it) }.getOrNull() }
          ?: PostDictationMode.CORRECTED,
        writingProfile = prefs[Keys.WRITING_PROFILE]?.let { runCatching { WritingProfile.valueOf(it) }.getOrNull() }
          ?: WritingProfile.TECHNICAL,
        localOnlyPrivacy = prefs[Keys.LOCAL_ONLY_PRIVACY] ?: true,
        remoteAudioConsentGranted = prefs[Keys.REMOTE_AUDIO_CONSENT] ?: false,
        protectTechnicalTerms = prefs[Keys.PROTECT_TECHNICAL_TERMS] ?: true,
        showUndoInToolbar = prefs[Keys.SHOW_UNDO_IN_TOOLBAR] ?: true,
        hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        keyHeightScale = (prefs[Keys.KEY_HEIGHT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        keySpacingDp = (prefs[Keys.KEY_SPACING_DP] ?: 5).coerceIn(2, 10),
        clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_HISTORY_ENABLED] ?: true,
        clipboardRetentionCount = (prefs[Keys.CLIPBOARD_RETENTION_COUNT] ?: 20).coerceIn(5, 50),
        autoUnloadModelsOnLowRam = prefs[Keys.AUTO_UNLOAD_LOW_RAM] ?: true,
        resourceSaverMode = prefs[Keys.RESOURCE_SAVER_MODE] ?: false,
        userDictionary = prefs[Keys.USER_DICTIONARY] ?: LexBoardSettings.DEFAULT_USER_TERMS,
        protectedTerms = prefs[Keys.PROTECTED_TERMS] ?: LexBoardSettings.DEFAULT_PROTECTED_TERMS,
      )
    }

  suspend fun update(transform: (LexBoardSettings) -> LexBoardSettings) {
    context.lexBoardDataStore.edit { prefs ->
      val current = LexBoardSettings(
        languageMode = prefs[Keys.LANGUAGE_MODE]?.let { runCatching { LanguageMode.valueOf(it) }.getOrNull() }
          ?: LanguageMode.FRENCH,
        englishVariant = prefs[Keys.ENGLISH_VARIANT]?.let { runCatching { EnglishVariant.valueOf(it) }.getOrNull() }
          ?: EnglishVariant.UK,
        voiceOperationMode = prefs[Keys.VOICE_OPERATION_MODE]?.let { runCatching { VoiceOperationMode.valueOf(it) }.getOrNull() }
          ?: VoiceOperationMode.LOCAL,
        selectedVoiceEngineId = prefs[Keys.SELECTED_VOICE_ENGINE_ID] ?: "android_speech",
        whisperModelTier = prefs[Keys.WHISPER_MODEL_TIER] ?: "Tiny",
        postDictationMode = prefs[Keys.POST_DICTATION_MODE]?.let { runCatching { PostDictationMode.valueOf(it) }.getOrNull() }
          ?: PostDictationMode.CORRECTED,
        writingProfile = prefs[Keys.WRITING_PROFILE]?.let { runCatching { WritingProfile.valueOf(it) }.getOrNull() }
          ?: WritingProfile.TECHNICAL,
        localOnlyPrivacy = prefs[Keys.LOCAL_ONLY_PRIVACY] ?: true,
        remoteAudioConsentGranted = prefs[Keys.REMOTE_AUDIO_CONSENT] ?: false,
        protectTechnicalTerms = prefs[Keys.PROTECT_TECHNICAL_TERMS] ?: true,
        showUndoInToolbar = prefs[Keys.SHOW_UNDO_IN_TOOLBAR] ?: true,
        hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        keyHeightScale = (prefs[Keys.KEY_HEIGHT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        keySpacingDp = (prefs[Keys.KEY_SPACING_DP] ?: 5).coerceIn(2, 10),
        clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_HISTORY_ENABLED] ?: true,
        clipboardRetentionCount = (prefs[Keys.CLIPBOARD_RETENTION_COUNT] ?: 20).coerceIn(5, 50),
        autoUnloadModelsOnLowRam = prefs[Keys.AUTO_UNLOAD_LOW_RAM] ?: true,
        resourceSaverMode = prefs[Keys.RESOURCE_SAVER_MODE] ?: false,
        userDictionary = prefs[Keys.USER_DICTIONARY] ?: LexBoardSettings.DEFAULT_USER_TERMS,
        protectedTerms = prefs[Keys.PROTECTED_TERMS] ?: LexBoardSettings.DEFAULT_PROTECTED_TERMS,
      )
      val next = transform(current)
      prefs[Keys.LANGUAGE_MODE] = next.languageMode.name
      prefs[Keys.ENGLISH_VARIANT] = next.englishVariant.name
      prefs[Keys.VOICE_OPERATION_MODE] = next.voiceOperationMode.name
      prefs[Keys.SELECTED_VOICE_ENGINE_ID] = next.selectedVoiceEngineId
      prefs[Keys.WHISPER_MODEL_TIER] = next.whisperModelTier
      prefs[Keys.POST_DICTATION_MODE] = next.postDictationMode.name
      prefs[Keys.WRITING_PROFILE] = next.writingProfile.name
      prefs[Keys.LOCAL_ONLY_PRIVACY] = next.localOnlyPrivacy
      prefs[Keys.REMOTE_AUDIO_CONSENT] = next.remoteAudioConsentGranted
      prefs[Keys.PROTECT_TECHNICAL_TERMS] = next.protectTechnicalTerms
      prefs[Keys.SHOW_UNDO_IN_TOOLBAR] = next.showUndoInToolbar
      prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
      prefs[Keys.KEY_HEIGHT_SCALE] = next.keyHeightScale
      prefs[Keys.KEY_SPACING_DP] = next.keySpacingDp
      prefs[Keys.CLIPBOARD_HISTORY_ENABLED] = next.clipboardHistoryEnabled
      prefs[Keys.CLIPBOARD_RETENTION_COUNT] = next.clipboardRetentionCount
      prefs[Keys.AUTO_UNLOAD_LOW_RAM] = next.autoUnloadModelsOnLowRam
      prefs[Keys.RESOURCE_SAVER_MODE] = next.resourceSaverMode
      prefs[Keys.USER_DICTIONARY] = next.userDictionary
      prefs[Keys.PROTECTED_TERMS] = next.protectedTerms
    }
  }

  suspend fun resetAllPrivacyAndData() {
    context.lexBoardDataStore.edit { prefs ->
      prefs[Keys.LOCAL_ONLY_PRIVACY] = true
      prefs[Keys.REMOTE_AUDIO_CONSENT] = false
      prefs[Keys.USER_DICTIONARY] = LexBoardSettings.DEFAULT_USER_TERMS
      prefs[Keys.PROTECTED_TERMS] = LexBoardSettings.DEFAULT_PROTECTED_TERMS
    }
  }
}
