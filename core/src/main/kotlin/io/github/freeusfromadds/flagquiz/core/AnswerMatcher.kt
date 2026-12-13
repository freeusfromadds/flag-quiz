package io.github.freeusfromadds.flagquiz.core

import java.text.Normalizer

sealed interface MatchResult {
    /** The typed text matches the name or one of its aliases. */
    data object Exact : MatchResult

    /** A small typo; counted as correct, and the right spelling is shown. */
    data object CloseEnough : MatchResult

    /** Wrong. [guessed] is set when the text is clearly another country. */
    data class Wrong(val guessed: Country?) : MatchResult
}

val MatchResult.isCorrect: Boolean get() = this !is MatchResult.Wrong

/**
 * Checks typed answers. Ignores case, accents, punctuation, spacing, a leading
 * "the", and treats "St"/"Saint" and "&"/"and" the same. Allows small typos,
 * but never accepts text that is closer to (or exactly) another country.
 */
class AnswerMatcher(private val countries: List<Country> = Countries.all) {

    private val namesByCode: Map<String, List<String>> =
        countries.associate { c -> c.code to (listOf(c.name) + c.aliases).map(::normalize).distinct() }

    fun check(input: String, target: Country): MatchResult {
        val typed = normalize(input)
        if (typed.isEmpty()) return MatchResult.Wrong(null)

        val targetNames = namesByCode[target.code] ?: listOf(normalize(target.name))
        if (typed in targetNames) return MatchResult.Exact

        // Exactly another country's name: wrong, even if it is only a letter away.
        countries.firstOrNull { it.code != target.code && typed in namesByCode.getValue(it.code) }
            ?.let { return MatchResult.Wrong(it) }

        val toTarget = targetNames.minOf { levenshtein(typed, it) }
        val allowed = allowedTypos(targetNames.filter { levenshtein(typed, it) == toTarget }.minOf { it.length })
        if (toTarget > allowed) return MatchResult.Wrong(null)

        // The typo must be closer to the target than to any other country.
        val closerOther = countries.any { other ->
            other.code != target.code && namesByCode.getValue(other.code).any { levenshtein(typed, it) <= toTarget }
        }
        return if (closerOther) MatchResult.Wrong(null) else MatchResult.CloseEnough
    }

    companion object {
        fun allowedTypos(length: Int): Int = when {
            length <= 4 -> 0
            length <= 8 -> 1
            else -> 2
        }

        fun normalize(s: String): String {
            val noAccents = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            return noAccents.lowercase()
                .replace("&", " and ")
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
                .removePrefix("the ")
                .split(' ')
                .filter { it.isNotEmpty() }
                .joinToString(" ") { if (it == "st") "saint" else it }
        }

        fun levenshtein(a: String, b: String): Int {
            if (a == b) return 0
            var prev = IntArray(b.length + 1) { it }
            var cur = IntArray(b.length + 1)
            for (i in 1..a.length) {
                cur[0] = i
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                }
                val t = prev; prev = cur; cur = t
            }
            return prev[b.length]
        }
    }
}
