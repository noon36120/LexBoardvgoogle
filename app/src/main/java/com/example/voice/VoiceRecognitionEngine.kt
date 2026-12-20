package com.example.voice

import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.VoiceEngineDescriptor

interface VoiceRecognitionEngine {
  val descriptor: VoiceEngineDescriptor

  fun isAvailable(): Boolean

  fun startListening(
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    preferOffline: Boolean,
    onPartial: (String) -> Unit,
    onRmsChanged: (Float) -> Unit,
    onFinal: (String) -> Unit,
    onError: (String) -> Unit,
  )

  fun stopListening()

  fun cancel()

  fun release()
}
