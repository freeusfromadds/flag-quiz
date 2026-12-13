package io.github.freeusfromadds.flagquiz

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.freeusfromadds.flagquiz.core.AnswerMatcher
import io.github.freeusfromadds.flagquiz.core.Countries
import io.github.freeusfromadds.flagquiz.core.Country
import io.github.freeusfromadds.flagquiz.core.MatchResult
import io.github.freeusfromadds.flagquiz.core.Mode
import io.github.freeusfromadds.flagquiz.core.QuizRound
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { HOME, QUIZ, RESULTS }

/** Light/dark appearance. SYSTEM follows the phone's setting. */
enum class ThemeChoice(val label: String) { SYSTEM("Auto"), LIGHT("Light"), DARK("Dark") }

/** What the player just answered, shown until they move on. */
data class Feedback(
    val correct: Boolean,
    /** The option tapped (choice modes) or null (type mode). */
    val chosen: Country? = null,
    /** Extra line for type mode, e.g. "Close enough: Colombia". */
    val message: String? = null,
    /** Type mode: the other country the player typed, so its flag can be shown for comparison. */
    val guessed: Country? = null,
)

/**
 * Holds the app's state. Survives screen rotation. Stores only settings and
 * best streaks on the phone.
 */
class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("flag_quiz", Context.MODE_PRIVATE)
    private val matcher = AnswerMatcher()
    private var autoAdvance: Job? = null

    var screen by mutableStateOf(Screen.HOME)
        private set

    var includeOtherTerritories by mutableStateOf(prefs.getBoolean(KEY_INCLUDE_OTHERS, true))
        private set

    var theme by mutableStateOf(
        ThemeChoice.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeChoice.SYSTEM,
    )
        private set

    var round: QuizRound? by mutableStateOf(null)
        private set

    var feedback: Feedback? by mutableStateOf(null)
        private set

    /** Bumped after every change to [round], which is not observable itself. */
    var roundVersion by mutableIntStateOf(0)
        private set

    var newBest by mutableStateOf(false)
        private set

    fun bestStreak(mode: Mode): Int = prefs.getInt(bestKey(mode), 0)

    fun setIncludeOthers(include: Boolean) {
        includeOtherTerritories = include
        prefs.edit().putBoolean(KEY_INCLUDE_OTHERS, include).apply()
    }

    fun setThemeChoice(choice: ThemeChoice) {
        theme = choice
        prefs.edit().putString(KEY_THEME, choice.name).apply()
    }

    /** Starts a round with every flag, or only [flags] (to practise misses). */
    fun start(mode: Mode, flags: List<Country>? = null) {
        val pool = Countries.pool(includeOtherTerritories)
        round = QuizRound(mode, flags ?: pool, pool)
        feedback = null
        newBest = false
        roundVersion++
        screen = Screen.QUIZ
    }

    fun choose(option: Country) {
        val r = round ?: return
        val q = r.current ?: return
        if (feedback != null) return
        val correct = option.code == q.country.code
        r.answer(correct)
        feedback = Feedback(correct = correct, chosen = option)
        roundVersion++
        // In colour mode, leave time to look at the flag that is revealed.
        if (correct) scheduleNext(if (r.mode == Mode.COLOURS) 1600 else 700)
    }

    fun submitTyped(text: String) {
        val r = round ?: return
        val q = r.current ?: return
        if (feedback != null || text.isBlank()) return
        val result = matcher.check(text, q.country)
        val correct = result !is MatchResult.Wrong
        r.answer(correct)
        feedback = when (result) {
            MatchResult.Exact -> Feedback(true)
            MatchResult.CloseEnough -> Feedback(true, message = "Close enough: ${q.country.name}")
            is MatchResult.Wrong -> Feedback(
                false,
                message = "It's ${q.country.name}.",
                guessed = result.guessed,
            )
        }
        roundVersion++
        if (correct) scheduleNext(if (result == MatchResult.CloseEnough) 1500 else 700)
    }

    /** "I don't know" in type mode. */
    fun giveUp() {
        val r = round ?: return
        val q = r.current ?: return
        if (feedback != null) return
        r.answer(false)
        feedback = Feedback(false, message = "It's ${q.country.name}.")
        roundVersion++
    }

    fun next() {
        autoAdvance?.cancel()
        val r = round ?: return
        if (feedback == null) return
        feedback = null
        r.next()
        roundVersion++
        if (r.isFinished) finish(r)
    }

    fun goHome() {
        autoAdvance?.cancel()
        feedback = null
        screen = Screen.HOME
    }

    private fun scheduleNext(delayMs: Long = 700) {
        autoAdvance?.cancel()
        autoAdvance = viewModelScope.launch {
            delay(delayMs)
            next()
        }
    }

    private fun finish(r: QuizRound) {
        if (r.bestStreak > bestStreak(r.mode)) {
            prefs.edit().putInt(bestKey(r.mode), r.bestStreak).apply()
            newBest = true
        }
        screen = Screen.RESULTS
    }

    private fun bestKey(mode: Mode) = "best_streak_${mode.name}"

    private companion object {
        const val KEY_INCLUDE_OTHERS = "include_other_territories"
        const val KEY_THEME = "theme"
    }
}
