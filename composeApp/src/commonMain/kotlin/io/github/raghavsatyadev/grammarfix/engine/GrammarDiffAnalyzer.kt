package io.github.raghavsatyadev.grammarfix.engine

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

object GrammarDiffAnalyzer {

  fun computeDiff(original: String, corrected: String): List<DiffItem> {
    if (original.trim() == corrected.trim()) {
      return if (original.isNotEmpty()) {
        listOf(DiffItem(DiffType.UNCHANGED, original, corrected))
      } else {
        emptyList()
      }
    }

    val origWords = tokenize(original)
    val corrWords = tokenize(corrected)

    fun clean(w: String): String =
      if (w == "\n") "\n" else w.lowercase().replace(Regex("^[^a-zA-Z0-9']+|[^a-zA-Z0-9']+$"), "")

    val m = origWords.size
    val n = corrWords.size
    val dp = Array(m + 1) { IntArray(n + 1) }

    for (i in 0..m) dp[i][0] = i
    for (j in 0..n) dp[0][j] = j

    for (i in 1..m) {
      for (j in 1..n) {
        if (clean(origWords[i - 1]) == clean(corrWords[j - 1])) {
          dp[i][j] = dp[i - 1][j - 1]
        } else {
          val newlineMismatch = (origWords[i - 1] == "\n") != (corrWords[j - 1] == "\n")
          val replaceCost = dp[i - 1][j - 1] + if (newlineMismatch) 3 else 1
          val deleteCost = dp[i - 1][j] + 1
          val insertCost = dp[i][j - 1] + 1
          dp[i][j] = minOf(replaceCost, minOf(deleteCost, insertCost))
        }
      }
    }

    val result = mutableListOf<DiffItem>()
    var i = m
    var j = n

    while (i > 0 || j > 0) {
      val rc =
        if (i > 0 && j > 0 && (origWords[i - 1] == "\n") != (corrWords[j - 1] == "\n")) 3 else 1
      if (i > 0 && j > 0 && clean(origWords[i - 1]) == clean(corrWords[j - 1])) {
        if (origWords[i - 1] == corrWords[j - 1]) {
          result.add(DiffItem(DiffType.UNCHANGED, origWords[i - 1], corrWords[j - 1]))
        } else {
          result.add(DiffItem(DiffType.REPLACED, origWords[i - 1], corrWords[j - 1]))
        }
        i--
        j--
      } else if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + rc) {
        result.add(DiffItem(DiffType.REPLACED, origWords[i - 1], corrWords[j - 1]))
        i--
        j--
      } else if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
        result.add(DiffItem(DiffType.DELETED, origWords[i - 1], ""))
        i--
      } else if (j > 0) {
        result.add(DiffItem(DiffType.INSERTED, "", corrWords[j - 1]))
        j--
      }
    }

    result.reverse()
    return result
  }

  private val TOKEN_REGEX = Regex("\\r?\\n|\\S+")

  private fun tokenize(text: String): List<String> =
    TOKEN_REGEX.findAll(text).map { if (it.value.endsWith('\n')) "\n" else it.value }.toList()
}
