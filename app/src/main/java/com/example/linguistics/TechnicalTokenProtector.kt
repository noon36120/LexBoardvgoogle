package com.example.linguistics

import com.example.model.LexBoardSettings

/**
 * Protects software identifiers, filenames, URLs, shortcuts, CLI flags,
 * camelCase/snake_case tokens, and user-defined technical terms so the
 * bilingual corrector never alters them.
 */
class TechnicalTokenProtector(
  private val defaultTerms: Set<String> = LexBoardSettings.DEFAULT_PROTECTED_TERMS,
) {
  private val filenameRegex = Regex("""^[A-Za-z0-9_.\-]+\.(kt|kts|java|xml|yml|yaml|json|md|txt|gradle|py|ts|tsx|js|cpp|h|so|onnx|bin|apk|aab|zip)$""", RegexOption.IGNORE_CASE)
  private val urlRegex = Regex("""^(https?://|www\.)\S+$""", RegexOption.IGNORE_CASE)
  private val shortcutRegex = Regex("""^(Ctrl|Alt|Shift|Meta|Cmd)(\+(Ctrl|Alt|Shift|Meta|Cmd|[A-Za-z0-9]))+$""", RegexOption.IGNORE_CASE)
  private val codeIdentifierRegex = Regex("""^([a-z]+[A-Z][A-Za-z0-9]*|[A-Z][a-z]+[A-Z][A-Za-z0-9]*|[a-zA-Z]+_[a-zA-Z0-9_]+|--?[a-zA-Z][a-zA-Z0-9\-]*|[A-Za-z0-9]+::[A-Za-z0-9]+|[A-Za-z0-9]+\(\))$""")
  private val versionRegex = Regex("""^v?\d+\.\d+(\.\d+)?$""")

  private val builtInTechKeywords = setOf(
    "github", "actions", "workflow", "gradle", "kotlin", "compose", "android",
    "whisper", "whisper.cpp", "vosk", "sherpa-onnx", "onnx", "ime", "ram",
    "api", "sdk", "apk", "aab", "xml", "yaml", "json", "datastore", "viewmodel",
    "stateflow", "keyevent", "ctrl", "shift", "alt", "tab", "s7+", "sm-t970",
    "lexboard", "azerty", "qwerty", "utf-8", "offline", "speechrecognizer",
    "build.gradle", "build.gradle.kts", "version.txt", "versioncode", "versionname",
  )

  fun findProtectedReason(rawToken: String, customProtected: Set<String> = defaultTerms): String? {
    val cleaned = rawToken.trim(' ', ',', ';', ':', '«', '»', '"', '\'', '(', ')', '[', ']')
    if (cleaned.isEmpty()) return null
    val lower = cleaned.lowercase()

    if (customProtected.any { it.equals(cleaned, ignoreCase = true) || (it.contains(' ') && it.split(' ').any { part -> part.equals(cleaned, ignoreCase = true) }) }) {
      return "Terme protégé (liste utilisateur)"
    }
    if (urlRegex.matches(cleaned)) return "URL protégée"
    if (filenameRegex.matches(cleaned)) return "Nom de fichier / extension"
    if (shortcutRegex.matches(cleaned)) return "Raccourci clavier"
    if (versionRegex.matches(cleaned)) return "Numéro de version"
    if (lower in builtInTechKeywords) return "Terme technique / informatique"
    if (cleaned.contains('.') && cleaned.any { it.isLetter() } && !cleaned.endsWith('.')) {
      return "Identifiant ou module pointé"
    }
    if (codeIdentifierRegex.matches(cleaned)) return "Identifiant code / commande"
    if (cleaned.length >= 2 && cleaned.all { it.isUpperCase() || it.isDigit() || it == '-' || it == '_' }) {
      return "Acronyme ou constante technique"
    }
    return null
  }
}
