package com.example.linguistics

import com.example.model.CorrectionReport
import com.example.model.CorrectionSuggestion
import com.example.model.DetectedTokenLanguage
import com.example.model.EnglishVariant
import com.example.model.LanguageMode
import com.example.model.LexBoardSettings
import com.example.model.PostDictationMode

/**
 * Local, privacy-preserving spelling, grammar, punctuation, UK/US variant,
 * and repetition checker that strictly preserves technical identifiers.
 */
class LocalCorrectionEngine(
  private val protector: TechnicalTokenProtector = TechnicalTokenProtector(),
  private val detector: BilingualLanguageDetector = BilingualLanguageDetector(protector),
) {
  private val frenchCommonTypos = mapOf(
    "langage" to "langage",
    "claver" to "clavier",
    "clavie" to "clavier",
    "francaise" to "française",
    "francais" to "français",
    "dictee" to "dictée",
    "reglage" to "réglage",
    "reglages" to "réglages",
    "memoire" to "mémoire",
    "parametre" to "paramètre",
    "parametres" to "paramètres",
    "bilingu" to "bilingue",
    "telecharger" to "télécharger",
    "verifier" to "vérifier",
    "modifiera" to "modifiera",
    "etait" to "était",
    "tres" to "très",
    "deja" to "déjà",
    "apres" to "après",
    "etre" to "être",
    "a bientot" to "à bientôt",
    "biensur" to "bien sûr",
    "daccord" to "d'accord",
    "parceque" to "parce que",
    "aujourdhui" to "aujourd'hui",
  )

  private val ukToUs = mapOf(
    "colour" to "color",
    "colours" to "colors",
    "organise" to "organize",
    "organised" to "organized",
    "organising" to "organizing",
    "centre" to "center",
    "centres" to "centers",
    "analyse" to "analyze",
    "analysed" to "analyzed",
    "favourite" to "favorite",
    "behaviour" to "behavior",
    "optimise" to "optimize",
    "prioritise" to "prioritize",
    "customise" to "customize",
    "localise" to "localize",
    "recognise" to "recognize",
  )

  private val usToUk = ukToUs.entries.associate { (uk, us) -> us to uk }

  private val englishCommonTypos = mapOf(
    "teh" to "the",
    "recieve" to "receive",
    "seperate" to "separate",
    "definately" to "definitely",
    "occured" to "occurred",
    "wich" to "which",
    "keybord" to "keyboard",
    "languag" to "language",
    "langauge" to "language",
  )

  fun analyzeAndProcess(
    text: String,
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    postMode: PostDictationMode,
    protectTechnical: Boolean = true,
    userDictionary: Set<String> = LexBoardSettings.DEFAULT_USER_TERMS,
    protectedTerms: Set<String> = LexBoardSettings.DEFAULT_PROTECTED_TERMS,
    enableFuzzyVoiceCorrection: Boolean = true,
    voiceAliases: Map<String, String> = LexBoardSettings.DEFAULT_VOICE_ALIASES,
  ): CorrectionReport {
    if (postMode == PostDictationMode.RAW || text.isBlank()) {
      val rawTokens = detector.analyze(text, languageMode, protectTechnical, protectedTerms)
      return CorrectionReport(
        originalText = text,
        processedText = text,
        tokens = rawTokens,
        suggestions = emptyList(),
        protectedCount = rawTokens.count { it.isProtected },
        dominantLanguage = detector.dominantLanguage(rawTokens, languageMode),
      )
    }

    val suggestions = mutableListOf<CorrectionSuggestion>()
    var processed = text

    // Step 0: Explicit personal voice aliases ("heard" -> "written") — active in PUNCTUATED/CORRECTED/FORMATTED
    val aliasResult = VoiceAliasMatcher.applyAliases(processed, voiceAliases)
    processed = aliasResult.text
    aliasResult.replacements.forEach { rep ->
      suggestions += CorrectionSuggestion(
        original = rep.from,
        replacement = rep.to,
        reason = rep.source,
        category = "Alias",
        startIndex = 0,
        endIndex = 0,
      )
    }

    // Step 0b: Guarded fuzzy + French-accent phonetic matching against protected/user terms
    if (enableFuzzyVoiceCorrection) {
      val fuzzyResult = VoiceAliasMatcher.applyFuzzyProtectedMatch(
        text = processed,
        protectedTerms = protectedTerms,
        userDictionary = userDictionary,
      )
      processed = fuzzyResult.text
      fuzzyResult.replacements.forEach { rep ->
        suggestions += CorrectionSuggestion(
          original = rep.from,
          replacement = rep.to,
          reason = rep.source,
          category = "Phonétique",
          startIndex = 0,
          endIndex = 0,
        )
      }
    }

    val tokens = detector.analyze(processed, languageMode, protectTechnical, protectedTerms)
    val dominant = detector.dominantLanguage(tokens, languageMode)
    val protectedCount = tokens.count { it.isProtected }

    // Step 1: Token-level spell & UK/US suggestions (only in CORRECTED / FORMATTED)
    if (postMode == PostDictationMode.CORRECTED || postMode == PostDictationMode.FORMATTED) {
      val stepOneInput = processed
      val tokenSuggestions = mutableListOf<CorrectionSuggestion>()
      val wordRegex = Regex("""[A-Za-zÀ-ÖØ-öø-ÿ0-9_.\-+:/]+""")
      val variantMap = if (englishVariant == EnglishVariant.US) ukToUs else usToUk
      val matches = wordRegex.findAll(stepOneInput).toList()

      var previousCleanWord = ""
      var previousEnd = -1

      for (match in matches) {
        val word = match.value
        val lower = word.lowercase()

        // Never modify protected technical tokens or custom user dictionary terms
        val isProtected = protectTechnical && protector.findProtectedReason(word, protectedTerms) != null
        val isUserKnown = userDictionary.any { it.equals(word, ignoreCase = true) }
        if (isProtected || isUserKnown) {
          previousCleanWord = lower
          previousEnd = match.range.last + 1
          continue
        }

        // Duplicate word check
        if (lower.length >= 2 && lower == previousCleanWord && match.range.first - previousEnd <= 2) {
          tokenSuggestions += CorrectionSuggestion(
            original = word,
            replacement = "",
            reason = "Mot répété consécutivement",
            category = "Répétition",
            startIndex = match.range.first,
            endIndex = match.range.last + 1,
          )
        }

        // French typos (allowed in FRENCH and BILINGUAL)
        if (languageMode != LanguageMode.ENGLISH) {
          val frFix = frenchCommonTypos[lower]
          if (frFix != null && frFix != lower) {
            val cased = matchCase(word, frFix)
            tokenSuggestions += CorrectionSuggestion(
              original = word,
              replacement = cased,
              reason = "Orthographe / accent français",
              category = "FR",
              startIndex = match.range.first,
              endIndex = match.range.last + 1,
            )
          }
        }

        // English typos (allowed in ENGLISH and BILINGUAL)
        if (languageMode != LanguageMode.FRENCH) {
          val enFix = englishCommonTypos[lower]
          if (enFix != null) {
            val cased = matchCase(word, enFix)
            tokenSuggestions += CorrectionSuggestion(
              original = word,
              replacement = cased,
              reason = "Orthographe anglaise",
              category = "EN",
              startIndex = match.range.first,
              endIndex = match.range.last + 1,
            )
          }
        }

        // UK / US variant enforcement (in ENGLISH and BILINGUAL)
        if (languageMode == LanguageMode.ENGLISH || languageMode == LanguageMode.BILINGUAL) {
          val variantFix = variantMap[lower]
          if (variantFix != null) {
            val cased = matchCase(word, variantFix)
            tokenSuggestions += CorrectionSuggestion(
              original = word,
              replacement = cased,
              reason = "Variante ${englishVariant.label}",
              category = englishVariant.code.uppercase(),
              startIndex = match.range.first,
              endIndex = match.range.last + 1,
            )
          }
        }

        previousCleanWord = lower
        previousEnd = match.range.last + 1
      }

      // Apply non-empty Step 1 replacement suggestions from end to start
      val sb = StringBuilder(processed)
      tokenSuggestions
        .filter { it.replacement.isNotEmpty() }
        .sortedByDescending { it.startIndex }
        .forEach { suggestion ->
          if (suggestion.startIndex >= 0 && suggestion.startIndex <= suggestion.endIndex && suggestion.endIndex <= sb.length) {
            sb.replace(suggestion.startIndex, suggestion.endIndex, suggestion.replacement)
          }
        }
      processed = sb.toString()
      suggestions += tokenSuggestions
    }

    // Step 2: Punctuation spacing & basic final punctuation
    processed = processed.replace(Regex("""[ \t]+"""), " ").trim()
    if (languageMode == LanguageMode.FRENCH || (languageMode == LanguageMode.BILINGUAL && dominant == DetectedTokenLanguage.FRENCH)) {
      // French non-breaking thin space before ; ! ? (fixed-length lookbehinds for Android ICU safety)
      processed = processed.replace(Regex("""(?<!https)(?<!http)(?<=[A-Za-zÀ-ÖØ-öø-ÿ0-9)])([;!?])"""), " $1")
    } else {
      processed = processed.replace(Regex("""\s+([.,;!?])"""), "$1")
    }
    processed = processed.replace(Regex("""\s+([.,])"""), "$1")

    // Step 3: Formatting (capitalization & trailing period)
    if (postMode == PostDictationMode.FORMATTED) {
      processed = processed.replaceFirstChar { ch ->
        if (ch.isLowerCase() && !isFirstTokenProtected(processed, protectTechnical, protectedTerms)) {
          ch.uppercase()
        } else {
          ch.toString()
        }
      }
      if (processed.isNotEmpty() && processed.last() !in ".!?…;:") {
        processed += "."
      }
    } else if (postMode == PostDictationMode.PUNCTUATED) {
      if (processed.isNotEmpty() && processed.last() !in ".!?…;:") {
        processed += "."
      }
    }

    return CorrectionReport(
      originalText = text,
      processedText = processed,
      tokens = tokens,
      suggestions = suggestions,
      protectedCount = protectedCount,
      dominantLanguage = dominant,
    )
  }

  fun suggestWords(
    prefix: String,
    languageMode: LanguageMode,
    englishVariant: EnglishVariant,
    userDictionary: Set<String>,
  ): List<String> {
    val clean = prefix.trim().lowercase()
    if (clean.isEmpty()) return emptyList()

    val baseFr = listOf(
      "bonjour", "clavier", "bilingue", "français", "anglais", "dictée", "réglages",
      "correction", "modifier", "lancer", "workflow", "fichier", "paramètres",
      "mémoire", "confidentialité", "localement", "raccourci", "presse-papiers",
      "tablette", "version", "suggestion", "ponctuation", "dictionnaire",
    )
    val baseEn = if (englishVariant == EnglishVariant.UK) {
      listOf("colour", "organise", "centre", "analyse", "keyboard", "language", "local", "hybrid", "voice", "update", "workflow", "privacy", "memory", "build")
    } else {
      listOf("color", "organize", "center", "analyze", "keyboard", "language", "local", "hybrid", "voice", "update", "workflow", "privacy", "memory", "build")
    }
    val pool = buildList {
      addAll(userDictionary)
      if (languageMode != LanguageMode.ENGLISH) addAll(baseFr)
      if (languageMode != LanguageMode.FRENCH) addAll(baseEn)
    }
    return pool
      .distinctBy { it.lowercase() }
      .filter { it.lowercase().startsWith(clean) && !it.equals(prefix, ignoreCase = false) }
      .take(4)
  }

  private fun isFirstTokenProtected(
    text: String,
    protectTechnical: Boolean,
    protectedTerms: Set<String>,
  ): Boolean {
    if (!protectTechnical) return false
    val first = text.substringBefore(' ')
    return protector.findProtectedReason(first, protectedTerms) != null
  }

  private fun matchCase(original: String, replacement: String): String =
    when {
      original.all { it.isUpperCase() } -> replacement.uppercase()
      original.firstOrNull()?.isUpperCase() == true -> replacement.replaceFirstChar { it.uppercase() }
      else -> replacement
    }
}
