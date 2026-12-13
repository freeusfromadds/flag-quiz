package io.github.freeusfromadds.flagquiz.core

import kotlin.random.Random

enum class Mode {
    /** Flag + 3 random country names. */
    EASY,

    /** Flag + 3 names of countries whose flags look alike. */
    HARD,

    /** Flag + type the country's name. */
    TYPE,

    /** A pie chart of the flag's colours + 3 random country names. */
    COLOURS,
}

data class Question(
    val country: Country,
    /** The three choices in display order, or empty in [Mode.TYPE]. */
    val options: List<Country>,
)

const val OPTIONS_PER_QUESTION = 3

/** Builds the wrong answers shown next to the correct one. */
class OptionPicker(
    private val pool: List<Country>,
    private val random: Random,
) {
    private val poolCodes = pool.map { it.code }.toSet()

    fun options(target: Country, mode: Mode): List<Country> {
        if (mode == Mode.TYPE) return emptyList()
        val wrong = when (mode) {
            Mode.EASY, Mode.COLOURS -> randomOthers(target, OPTIONS_PER_QUESTION - 1, emptySet())
            Mode.HARD -> lookalikes(target)
            Mode.TYPE -> emptyList()
        }
        return (wrong + target).shuffled(random)
    }

    private fun lookalikes(target: Country): List<Country> {
        val needed = OPTIONS_PER_QUESTION - 1
        val curated = Lookalikes.curatedFor(target.code).filter { it in poolCodes }.shuffled(random)
        // Take a little variety from the closest generated neighbours too.
        val auto = Lookalikes.candidatesFor(target.code)
            .filter { it in poolCodes && it !in curated }
            .take(4)
            .shuffled(random)
        val picked = (curated + auto).take(needed).mapNotNull { Countries.byCode(it) }
        return picked + randomOthers(target, needed - picked.size, picked.map { it.code }.toSet())
    }

    private fun randomOthers(target: Country, count: Int, exclude: Set<String>): List<Country> {
        if (count <= 0) return emptyList()
        return pool.filter { it.code != target.code && it.code !in exclude }
            .shuffled(random)
            .take(count)
    }
}

/**
 * One pass through a set of flags. Every flag appears exactly once, in random
 * order. Wrong answers are remembered so they can be practised afterwards.
 */
class QuizRound(
    val mode: Mode,
    /** The flags asked in this round. */
    flags: List<Country>,
    /** The countries that may appear as wrong options. */
    optionPool: List<Country>,
    private val random: Random = Random.Default,
) {
    private val deck: List<Country> = flags.shuffled(random)
    private val picker = OptionPicker(optionPool, random)

    var index: Int = 0
        private set
    var correct: Int = 0
        private set
    var streak: Int = 0
        private set
    var bestStreak: Int = 0
        private set
    private val _missed = mutableListOf<Country>()
    val missed: List<Country> get() = _missed

    val total: Int get() = deck.size
    val isFinished: Boolean get() = index >= deck.size

    var current: Question? = if (deck.isEmpty()) null else Question(deck[0], picker.options(deck[0], mode))
        private set

    /** Records an answer for the current question and returns whether it was right. */
    fun answer(isCorrect: Boolean): Boolean {
        val q = checkNotNull(current) { "Round is finished" }
        if (isCorrect) {
            correct++
            streak++
            if (streak > bestStreak) bestStreak = streak
        } else {
            streak = 0
            _missed += q.country
        }
        return isCorrect
    }

    /** Moves on to the next flag. */
    fun next() {
        index++
        current = if (isFinished) null else deck[index].let { Question(it, picker.options(it, mode)) }
    }
}
