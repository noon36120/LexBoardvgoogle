package com.example.linguistics

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max

data class AliasReplacement(
  val from: String,
  val to: String,
  val source: String,
)

data class VoiceAliasResult(
  val text: String,
  val replacements: List<AliasReplacement>,
)

/**
 * Local, deterministic voice-dictation post-processor combining:
 * 1) Explicit user voice aliases ("heard" -> "written"), word-boundary safe.
 * 2) Guarded fuzzy + French-accent phonetic matching against protected and user technical terms.
 */
object VoiceAliasMatcher {

  private val commonSafeWords = setOf(
    // Common French words that must never be rewritten into technical terms
    "pour", "avec", "dans", "plus", "sans", "tout", "tous", "toute", "toutes",
    "mais", "donc", "vous", "nous", "elle", "elles", "etre", "être", "fait",
    "faire", "dire", "voir", "aller", "avoir", "petit", "petite", "grand",
    "grande", "aussi", "comme", "entre", "apres", "après", "avant", "autre",
    "autres", "encore", "jamais", "temps", "place", "monde", "point", "route",
    "garde", "garder", "grade", "grades", "cadre", "libre", "ordre", "table",
    "cable", "câble", "modele", "modèle", "grave", "graves", "grace", "grâce",
    "radio", "media", "média", "credit", "crédit", "reste", "texte", "ligne",
    "mot", "mots", "nom", "noms", "page", "pages", "part", "forme", "note",
    "notes", "liste", "plan", "test", "tests", "aide", "ouvrir", "coder",
    "code", "mode", "modes", "blanc", "noire", "verte", "rouge", "bleue",
    "aller", "allez", "mardi", "jeudi", "lundi", "merci", "salut", "bonjour",
    "bonne", "bon", "bien", "mal", "très", "tres", "trop", "peu", "chez",
    "vers", "sous", "sur", "par", "pas", "non", "oui", "que", "qui", "quoi",
    "dont", "ou", "où", "les", "des", "une", "ces", "ses", "mes", "tes",
    "leur", "leurs", "votre", "notre", "cette", "cet", "son", "mon", "ton",
    "est", "sont", "était", "etait", "sera", "peut", "doit", "veut", "faut",
    // Common English words that must never be rewritten into technical terms
    "read", "reads", "ready", "real", "ream", "mean", "team", "name", "same",
    "game", "home", "some", "come", "time", "line", "file", "type", "list",
    "plan", "data", "user", "help", "open", "save", "edit", "copy", "move",
    "show", "hide", "stop", "play", "send", "back", "next", "last", "more",
    "less", "good", "best", "true", "false", "word", "work", "form", "part",
    "node", "code", "mode", "head", "dead", "lead", "dear", "near", "hear",
    "year", "great", "grade", "grades", "trade", "shade", "blade", "glade",
    "cradle", "cable", "table", "model", "cache", "trace", "space", "dream",
    "cream", "steam", "frame", "blame", "flame", "claim", "remedy", "media",
    "radio", "github", "kotlin", "gradle", "readme", "compose", "android",
  )

  private val wordTokenRegex = Regex("""[\p{L}\p{N}]+""")
  private val combiningMarksRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")

  private data class SpanReplacement(
    val start: Int,
    val end: Int,
    val original: String,
    val target: String,
    val source: String,
  )

  fun applyAliases(
    text: String,
    aliases: Map<String, String>,
  ): VoiceAliasResult {
    if (text.isBlank() || aliases.isEmpty()) {
      return VoiceAliasResult(text, emptyList())
    }

    val cleanedEntries = aliases.entries
      .mapNotNull { (k, v) ->
        val heard = k.trim()
        val target = v.trim()
        if (heard.isEmpty() || target.isEmpty() || heard.equals(target, ignoreCase = false)) {
          null
        } else {
          heard to target
        }
      }
      .sortedByDescending { it.first.length }

    if (cleanedEntries.isEmpty()) {
      return VoiceAliasResult(text, emptyList())
    }

    val spans = mutableListOf<SpanReplacement>()
    for ((heard, target) in cleanedEntries) {
      val pattern = Regex(
        pattern = """(?<![\p{L}\p{N}_])${Regex.escape(heard)}(?![\p{L}\p{N}_])""",
        option = RegexOption.IGNORE_CASE,
      )
      for (match in pattern.findAll(text)) {
        val start = match.range.first
        val end = match.range.last + 1
        // Skip overlaps so longer/earlier aliases win and targets are never double-replaced
        val overlaps = spans.any { start < it.end && end > it.start }
        if (!overlaps && match.value != target) {
          spans += SpanReplacement(
            start = start,
            end = end,
            original = match.value,
            target = target,
            source = "Alias vocal",
          )
        }
      }
    }

    if (spans.isEmpty()) {
      return VoiceAliasResult(text, emptyList())
    }

    val sb = StringBuilder(text)
    spans.sortedByDescending { it.start }.forEach { span ->
      if (span.start >= 0 && span.start <= span.end && span.end <= sb.length) {
        sb.replace(span.start, span.end, span.target)
      }
    }

    val replacements = spans
      .sortedBy { it.start }
      .map { AliasReplacement(from = it.original, to = it.target, source = it.source) }

    return VoiceAliasResult(sb.toString(), replacements)
  }

  fun applyFuzzyProtectedMatch(
    text: String,
    protectedTerms: Set<String>,
    userDictionary: Set<String>,
  ): VoiceAliasResult {
    if (text.isBlank()) {
      return VoiceAliasResult(text, emptyList())
    }

    val candidates = (protectedTerms + userDictionary)
      .asSequence()
      .map { it.trim() }
      .filter { term ->
        term.length >= 4 &&
          term.none { it.isWhitespace() || it in "./\\:+@#\$%^&*()[]{}<>" } &&
          term.count { it.isLetter() } >= 3
      }
      .distinctBy { it.lowercase() }
      .map { term ->
        val norm = normalizePlain(term)
        Candidate(
          original = term,
          normalized = norm,
          phonetic = frenchEnglishPhoneticKey(norm),
        )
      }
      .toList()

    if (candidates.isEmpty()) {
      return VoiceAliasResult(text, emptyList())
    }

    val exactLowerSet = candidates.map { it.normalized }.toSet()
    val spans = mutableListOf<SpanReplacement>()

    for (match in wordTokenRegex.findAll(text)) {
      val start = match.range.first
      val end = match.range.last + 1
      val rawWord = match.value

      // Never alter parts of filenames, URLs, emails, paths, or hyphenated identifiers
      val prevChar = if (start > 0) text[start - 1] else ' '
      val nextChar = if (end < text.length) text[end] else ' '
      if (prevChar in "./\\:+_-@" || nextChar in "./\\:+_-@") continue

      // Only single words of sufficient length with letters (skip pure numbers)
      if (rawWord.length < 4 || rawWord.none { it.isLetter() } || rawWord.any { it.isDigit() }) continue

      val normWord = normalizePlain(rawWord)
      if (normWord in exactLowerSet) continue
      if (normWord in commonSafeWords) continue
      if (rawWord.lowercase() in commonSafeWords) continue

      val phonWord = frenchEnglishPhoneticKey(normWord)

      var bestCandidate: Candidate? = null
      var bestScore = 0.0

      for (candidate in candidates) {
        val lenDiff = abs(normWord.length - candidate.normalized.length)
        if (lenDiff > 2) continue

        val firstLetterMatches = normWord.firstOrNull() == candidate.normalized.firstOrNull() ||
          phonWord.firstOrNull() == candidate.phonetic.firstOrNull()

        val editSim = similarity(normWord, candidate.normalized)
        val phonExact = phonWord.length >= 4 && phonWord == candidate.phonetic
        val phonSim = if (phonWord.length >= 4 && candidate.phonetic.length >= 4) {
          similarity(phonWord, candidate.phonetic)
        } else {
          0.0
        }

        val accepted = when {
          phonExact && lenDiff <= 2 -> true
          firstLetterMatches && phonSim >= 0.80 && lenDiff <= 2 -> true
          firstLetterMatches && editSim >= 0.75 && lenDiff <= 2 -> true
          editSim >= 0.82 && lenDiff <= 1 -> true
          else -> false
        }

        if (accepted) {
          val score = (if (phonExact) 1.0 else 0.0) + max(editSim, phonSim)
          if (score > bestScore) {
            bestScore = score
            bestCandidate = candidate
          }
        }
      }

      if (bestCandidate != null && rawWord != bestCandidate.original) {
        spans += SpanReplacement(
          start = start,
          end = end,
          original = rawWord,
          target = bestCandidate.original,
          source = "Correction phonétique",
        )
      }
    }

    if (spans.isEmpty()) {
      return VoiceAliasResult(text, emptyList())
    }

    val sb = StringBuilder(text)
    spans.sortedByDescending { it.start }.forEach { span ->
      if (span.start >= 0 && span.start <= span.end && span.end <= sb.length) {
        sb.replace(span.start, span.end, span.target)
      }
    }

    val replacements = spans
      .sortedBy { it.start }
      .map { AliasReplacement(from = it.original, to = it.target, source = it.source) }

    return VoiceAliasResult(sb.toString(), replacements)
  }

  /**
   * Generates natural French/bilingual sample sentences containing the exact target term
   * so users can train pronunciation in context rather than saying isolated words.
   */
  fun generateTrainingSentences(targetTerm: String): List<String> {
    val clean = targetTerm.trim()
    if (clean.isEmpty()) return emptyList()
    return listOf(
      "Je vais utiliser $clean maintenant.",
      "Peux-tu vérifier $clean sur la tablette ?",
      "J'ouvre $clean pour continuer le projet.",
    )
  }

  /**
   * Aligns a spoken transcript against a template sentence containing [targetTerm] and extracts
   * the word(s) actually heard in place of [targetTerm]. Returns null if alignment is ambiguous.
   */
  fun extractHeardVariantFromPhrase(
    templateSentence: String,
    targetTerm: String,
    rawTranscript: String,
  ): String? {
    val target = targetTerm.trim()
    val template = templateSentence.trim()
    if (target.isEmpty() || template.isEmpty() || rawTranscript.isBlank()) return null

    val targetIdx = template.indexOf(target, ignoreCase = true)
    if (targetIdx < 0) return null

    val beforeRaw = template.substring(0, targetIdx)
    val afterRaw = template.substring(targetIdx + target.length)

    val prefixWords = wordTokenRegex.findAll(beforeRaw).map { normalizePlain(it.value) }.toList()
    val suffixWords = wordTokenRegex.findAll(afterRaw).map { normalizePlain(it.value) }.toList()
    val targetWordCount = wordTokenRegex.findAll(target).count().coerceAtLeast(1)

    val rawTokens = wordTokenRegex.findAll(rawTranscript)
      .map { it.value to normalizePlain(it.value) }
      .toList()
    if (rawTokens.isEmpty()) return null

    val prefixAnchor = prefixWords.takeLast(2)
    val suffixAnchor = suffixWords.take(2)

    val extractStart: Int = if (prefixAnchor.isEmpty()) {
      0
    } else {
      val anchorLen = prefixAnchor.size
      var matchedEnd: Int? = null
      var bestScore = -1.0
      for (i in 0..(rawTokens.size - anchorLen)) {
        val score = sequenceMatchScore(prefixAnchor, rawTokens.subList(i, i + anchorLen).map { it.second })
        if (score >= 0.78 && score > bestScore) {
          bestScore = score
          matchedEnd = i + anchorLen
        }
      }
      // Fall back to matching just the single word immediately before target
      if (matchedEnd == null && prefixAnchor.size > 1) {
        val lastWord = prefixAnchor.last()
        var bestSingle = -1.0
        for (i in rawTokens.indices) {
          val s = similarity(lastWord, rawTokens[i].second)
          if (s >= 0.80 && s > bestSingle) {
            bestSingle = s
            matchedEnd = i + 1
          }
        }
      }
      matchedEnd ?: return null
    }

    val extractEnd: Int = if (suffixAnchor.isEmpty()) {
      rawTokens.size
    } else {
      val anchorLen = suffixAnchor.size
      var matchedStart: Int? = null
      var bestScore = -1.0
      for (i in extractStart..(rawTokens.size - anchorLen)) {
        val score = sequenceMatchScore(suffixAnchor, rawTokens.subList(i, i + anchorLen).map { it.second })
        if (score >= 0.78 && score > bestScore) {
          bestScore = score
          matchedStart = i
        }
      }
      // Fall back to matching just the single word immediately after target
      if (matchedStart == null && suffixAnchor.size > 1) {
        val firstWord = suffixAnchor.first()
        var bestSingle = -1.0
        for (i in extractStart until rawTokens.size) {
          val s = similarity(firstWord, rawTokens[i].second)
          if (s >= 0.80 && s > bestSingle) {
            bestSingle = s
            matchedStart = i
          }
        }
      }
      matchedStart ?: return null
    }

    if (extractStart >= extractEnd || extractEnd > rawTokens.size) return null
    val spanLength = extractEnd - extractStart
    if (spanLength > targetWordCount + 4) return null

    return rawTokens.subList(extractStart, extractEnd).joinToString(" ") { it.first }
  }

  private fun sequenceMatchScore(expected: List<String>, actual: List<String>): Double {
    if (expected.isEmpty() || expected.size != actual.size) return 0.0
    return expected.indices.map { similarity(expected[it], actual[it]) }.average()
  }

  private data class Candidate(
    val original: String,
    val normalized: String,
    val phonetic: String,
  )

  private fun normalizePlain(raw: String): String {
    val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
    return combiningMarksRegex.replace(decomposed, "")
  }

  /**
   * Lightweight phonetic folding tailored for English technical words spoken with a French accent.
   * Examples: "gradol" / "gradel" / "gradle" -> "gradl", "redmi" / "ridmi" -> "ridmi", "readme" -> "ridm".
   */
  internal fun frenchEnglishPhoneticKey(normalized: String): String {
    if (normalized.isEmpty()) return ""
    var s = normalized
    s = s.replace("ph", "f")
    s = s.replace("qu", "k")
    s = s.replace("ck", "k")
    s = s.replace("ch", "sh")
    s = s.replace(Regex("""gu([ei])"""), "g$1")
    s = s.replace("th", "t")
    s = s.replace("ea", "i")
    s = s.replace("ee", "i")
    s = s.replace("oo", "u")
    s = s.replace("ou", "u")
    s = s.replace("y", "i")
    s = s.replace("w", "v")
    s = s.replace(Regex("""c([ei])"""), "s$1")
    s = s.replace("c", "k")

    // Collapse repeated consecutive letters
    val dedup = StringBuilder(s.length)
    for (ch in s) {
      if (dedup.isEmpty() || dedup.last() != ch) {
        dedup.append(ch)
      }
    }
    var out = dedup.toString()

    // Normalize common French/English phonetic word endings
    out = out.replace(Regex("""(le|el|ol|ul)$"""), "l")
    out = out.replace(Regex("""(re|er)$"""), "r")
    if (out.length >= 4 && out.endsWith("e")) {
      out = out.dropLast(1)
    }
    if (out.length >= 5 && out.endsWith("s")) {
      out = out.dropLast(1)
    }
    return out
  }

  private fun similarity(a: String, b: String): Double {
    val maxLen = max(a.length, b.length)
    if (maxLen == 0) return 1.0
    return 1.0 - (levenshtein(a, b).toDouble() / maxLen.toDouble())
  }

  private fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length

    var prev = IntArray(b.length + 1) { it }
    var curr = IntArray(b.length + 1)

    for (i in 1..a.length) {
      curr[0] = i
      val ca = a[i - 1]
      for (j in 1..b.length) {
        val cost = if (ca == b[j - 1]) 0 else 1
        curr[j] = minOf(
          curr[j - 1] + 1,
          prev[j] + 1,
          prev[j - 1] + cost,
        )
      }
      val tmp = prev
      prev = curr
      curr = tmp
    }
    return prev[b.length]
  }
}
