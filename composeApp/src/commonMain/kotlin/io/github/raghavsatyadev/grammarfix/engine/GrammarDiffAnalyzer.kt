package io.github.raghavsatyadev.grammarfix.engine

import kotlin.math.abs

enum class DiffType {
  UNCHANGED,
  INSERTED,
  DELETED,
  REPLACED,
}

data class DiffItem(
  val type: DiffType,
  val originalText: String,
  val correctedText: String,
  val startIndex: Int = -1,
  val endIndex: Int = -1,
)

/**
 * Aligns two texts word by word.
 *
 * One item is one change the user can take on its own, so a word the model split ("alot" -> "a
 * lot") or joined ("every one" -> "everyone") is a single [DiffType.REPLACED] item holding several
 * words on one side, joined by single spaces. Every other item holds one word per side.
 */
object GrammarDiffAnalyzer {

  fun computeDiff(original: String, corrected: String): List<DiffItem> {
    if (original.trim() == corrected.trim()) {
      return if (original.isNotEmpty()) {
        listOf(DiffItem(DiffType.UNCHANGED, original, corrected))
      } else {
        emptyList()
      }
    }

    val orig = tokenize(original).map(::Word)
    val corr = tokenize(corrected).map(::Word)
    val m = orig.size
    val n = corr.size
    // cost[i][j] is the cheapest way to turn the first i words into the first j; the step that got
    // there took `fromOrig` words of one and `fromCorr` of the other.
    val cost = Array(m + 1) { IntArray(n + 1) }
    val fromOrig = Array(m + 1) { ByteArray(n + 1) }
    val fromCorr = Array(m + 1) { ByteArray(n + 1) }

    for (i in 0..m) {
      for (j in 0..n) {
        if (i == 0 && j == 0) continue
        var best = Int.MAX_VALUE
        fun offer(di: Int, dj: Int, stepCost: Int) {
          val total = cost[i - di][j - dj] + stepCost
          if (total < best) {
            best = total
            fromOrig[i][j] = di.toByte()
            fromCorr[i][j] = dj.toByte()
          }
        }

        if (i > 0 && j > 0) {
          val o = orig[i - 1]
          val c = corr[j - 1]
          // Letters are compared only near the diagonal, where a real correction lies; it is far
          // too slow for every pair of words in a long text.
          val near = abs(i - j) <= abs(m - n) + LETTER_BAND
          when {
            o.clean == c.clean -> offer(1, 1, 0)
            o.isNewline != c.isNewline -> offer(1, 1, 3 * EDIT)
            else -> offer(1, 1, EDIT + if (near) difference(o.letters, c.letters) else PERCENT)
          }
          if (near && o.clean != c.clean) {
            for (k in 2..MAX_PARTS) {
              if (j >= k) partsCost(o, corr.subList(j - k, j))?.let { offer(1, k, it) }
              if (i >= k) partsCost(c, orig.subList(i - k, i))?.let { offer(k, 1, it) }
            }
          }
        }
        if (i > 0) offer(1, 0, EDIT)
        if (j > 0) offer(0, 1, EDIT)
        cost[i][j] = best
      }
    }

    val result = mutableListOf<DiffItem>()
    var i = m
    var j = n
    while (i > 0 || j > 0) {
      val di = fromOrig[i][j].toInt()
      val dj = fromCorr[i][j].toInt()
      val before = orig.subList(i - di, i).joinToString(" ") { it.text }
      val after = corr.subList(j - dj, j).joinToString(" ") { it.text }
      val type =
        when {
          di == 0 -> DiffType.INSERTED
          dj == 0 -> DiffType.DELETED
          before == after -> DiffType.UNCHANGED
          else -> DiffType.REPLACED
        }
      result.add(DiffItem(type, before, after))
      i -= di
      j -= dj
    }
    result.reverse()
    return result
  }

  /**
   * What it costs to turn [one] into [parts], or back, as a single change; null when the parts do
   * not belong together. They do when [one] is a short form of them ("wanna", "want to"), when none
   * of them is recognisably [one] ("go", "went to"), so no part could be accepted without the
   * others, or when they spell [one] at least as well together as any of them does alone ("alot",
   * "a lot").
   *
   * "eats" -> "eat an" is neither: "eat" is the fix and "an" is a missing word of its own.
   */
  private fun partsCost(one: Word, parts: List<Word>): Int? {
    if (one.isNewline || parts.any { it.isNewline }) return null
    val together = parts.joinToString("") { it.letters }
    if (SHORT_FORMS[one.letters] == together) return EDIT + difference(one.letters, together)
    // Dearer than changing the words one by one, for when both take the same number of changes.
    if (parts.all { difference(one.letters, it.letters) >= UNRELATED }) {
      return EDIT + parts.size * PERCENT
    }
    val apart = distance(one.letters, together)
    val belongTogether =
      if (parts.size == 2) {
        parts.all { apart <= distance(one.letters, it.letters) }
      } else {
        // Every part has to earn its place, or a changed neighbour would be drawn in.
        apart < distance(one.letters, together.removePrefix(parts.first().letters)) &&
          apart < distance(one.letters, together.removeSuffix(parts.last().letters))
      }
    return if (belongTogether) EDIT + difference(one.letters, together) else null
  }

  /** How unlike two words are, from 0 (same letters) to [PERCENT] (none in common). */
  private fun difference(a: String, b: String): Int =
    if (a.isEmpty() && b.isEmpty()) 0 else distance(a, b) * PERCENT / (a.length + b.length)

  /** Letters to take out and put in to turn [a] into [b]. */
  private fun distance(a: String, b: String): Int {
    val row = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
      var diagonal = row[0]
      row[0] = i
      for (j in 1..b.length) {
        val above = row[j]
        row[j] = if (a[i - 1] == b[j - 1]) diagonal else minOf(above, row[j - 1]) + 1
        diagonal = above
      }
    }
    return row[b.length]
  }

  private class Word(val text: String) {
    val isNewline = text == "\n"
    /** Words equal here differ only in case or in the punctuation around them. */
    val clean = if (isNewline) text else text.lowercase().replace(EDGE_PUNCTUATION, "")
    val letters = text.lowercase().filter { it.isLetterOrDigit() }
  }

  /** One word changed. Far above [PERCENT], so likeness only ever decides between equal counts. */
  private const val EDIT = 100_000
  private const val PERCENT = 100
  private const val UNRELATED = 40
  private const val MAX_PARTS = 3
  private const val LETTER_BAND = 16

  /**
   * Short forms whose first long word looks enough like them to pass for a fix of its own ("their"
   * -> "they" + "are"), as letters only. This only groups words the model wrote into one change; it
   * never writes or corrects any text.
   */
  private val SHORT_FORMS =
    mapOf(
      "cant" to "cannot",
      "coulda" to "couldhave",
      "ill" to "iwill",
      "kinda" to "kindof",
      "lotta" to "lotof",
      "outta" to "outof",
      "shoulda" to "shouldhave",
      "sorta" to "sortof",
      "their" to "theyare",
      "tryna" to "tryingto",
      "wanna" to "wantto",
      "woulda" to "wouldhave",
      "your" to "youare",
    )

  private val EDGE_PUNCTUATION = Regex("^[^a-zA-Z0-9']+|[^a-zA-Z0-9']+$")
  private val TOKEN_REGEX = Regex("\\r?\\n|\\S+")

  private fun tokenize(text: String): List<String> =
    TOKEN_REGEX.findAll(text).map { if (it.value.endsWith('\n')) "\n" else it.value }.toList()
}
