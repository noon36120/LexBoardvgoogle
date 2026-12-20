package com.example.linguistics

import com.example.model.AnalyzedToken
import com.example.model.DetectedTokenLanguage
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings

/**
 * Lightweight local bilingual FR/EN token and phrase detector.
 * Keeps French and English natural inside the same sentence without translating.
 */
class BilingualLanguageDetector(
  private val protector: TechnicalTokenProtector = TechnicalTokenProtector(),
) {
  private val frenchWords = setOf(
    "je", "tu", "il", "elle", "on", "nous", "vous", "ils", "elles",
    "le", "la", "les", "un", "une", "des", "du", "de", "au", "aux",
    "et", "ou", "mais", "donc", "car", "ni", "or", "que", "qui", "quoi",
    "dans", "sur", "sous", "avec", "sans", "pour", "par", "vers", "chez",
    "avant", "après", "pendant", "entre", "ce", "cet", "cette", "ces",
    "mon", "ton", "son", "ma", "ta", "sa", "mes", "tes", "ses", "notre",
    "votre", "leur", "ne", "pas", "plus", "très", "bien", "aussi", "tout",
    "tous", "est", "sont", "suis", "vais", "va", "aller", "faire", "fait",
    "avoir", "être", "modifier", "lancer", "tester", "corrigé", "clavier",
    "langue", "langues", "français", "anglais", "texte", "phrase", "dictée",
    "voici", "bonjour", "merci", "oui", "non", "ici", "là", "comme", "quand",
    "si", "en", "y", "se", "me", "te", "lui", "peux", "peut", "doit", "faut",
    "cahier", "charges", "réglages", "touches", "touche", "barre", "espace",
  )

  private val englishWords = setOf(
    "the", "and", "or", "but", "for", "with", "without", "from", "into",
    "this", "that", "these", "those", "is", "are", "was", "were", "be",
    "have", "has", "had", "will", "would", "can", "could", "should", "must",
    "to", "of", "in", "on", "at", "by", "as", "it", "its", "my", "your",
    "our", "their", "we", "you", "they", "i", "he", "she", "not", "very",
    "good", "great", "keyboard", "language", "languages", "words", "run",
    "build", "test", "update", "file", "files", "branch", "commit", "push",
    "pull", "merge", "release", "version", "dark", "mode", "local", "online",
    "hybrid", "auto", "voice", "speech", "engine", "model", "memory",
    "colour", "color", "organise", "organize", "centre", "center",
    "analyse", "analyze", "favourite", "favorite", "behaviour", "behavior",
    "please", "hello", "thanks", "before", "after", "when", "where", "how",
  )

  private val frenchSuffixes = listOf("tion", "ment", "able", "euse", "eurs", "aient", "ions", "quez", "iser")
  private val englishSuffixes = listOf("ing", "tion", "ness", "less", "ful", "ship", "ed")

  fun analyze(
    text: String,
    mode: LanguageMode,
    protectTechnical: Boolean = true,
    customProtected: Set<String> = LexBoardSettings.DEFAULT_PROTECTED_TERMS,
  ): List<AnalyzedToken> {
    if (text.isBlank()) return emptyList()
    val rawTokens = text.split(Regex("""\s+""")).filter { it.isNotEmpty() }
    return rawTokens.map { token ->
      val protectedReason = if (protectTechnical) protector.findProtectedReason(token, customProtected) else null
      if (protectedReason != null) {
        return@map AnalyzedToken(
          text = token,
          language = DetectedTokenLanguage.TECHNICAL,
          isProtected = true,
          reason = protectedReason,
        )
      }

      val clean = token.lowercase().trim(',', '.', ';', ':', '!', '?', '«', '»', '"', '\'', '(', ')', '[', ']')
      if (clean.isEmpty() || clean.all { !it.isLetter() }) {
        return@map AnalyzedToken(token, DetectedTokenLanguage.NEUTRAL, false)
      }

      val hasFrenchAccent = clean.any { it in "éèêëàâäîïôöùûüÿçœæ" }
      val lang = when {
        hasFrenchAccent -> DetectedTokenLanguage.FRENCH
        clean in frenchWords && clean !in englishWords -> DetectedTokenLanguage.FRENCH
        clean in englishWords && clean !in frenchWords -> DetectedTokenLanguage.ENGLISH
        englishSuffixes.any { clean.length > 5 && clean.endsWith(it) } &&
          !frenchSuffixes.any { clean.endsWith(it) } -> DetectedTokenLanguage.ENGLISH
        frenchSuffixes.any { clean.length > 5 && clean.endsWith(it) } -> DetectedTokenLanguage.FRENCH
        mode == LanguageMode.FRENCH -> DetectedTokenLanguage.FRENCH
        mode == LanguageMode.ENGLISH -> DetectedTokenLanguage.ENGLISH
        else -> DetectedTokenLanguage.FRENCH
      }
      AnalyzedToken(text = token, language = lang, isProtected = false)
    }
  }

  fun dominantLanguage(tokens: List<AnalyzedToken>, fallback: LanguageMode): DetectedTokenLanguage {
    val frCount = tokens.count { it.language == DetectedTokenLanguage.FRENCH }
    val enCount = tokens.count { it.language == DetectedTokenLanguage.ENGLISH }
    return when {
      frCount == 0 && enCount == 0 -> when (fallback) {
        LanguageMode.ENGLISH -> DetectedTokenLanguage.ENGLISH
        else -> DetectedTokenLanguage.FRENCH
      }
      enCount > frCount -> DetectedTokenLanguage.ENGLISH
      else -> DetectedTokenLanguage.FRENCH
    }
  }
}
