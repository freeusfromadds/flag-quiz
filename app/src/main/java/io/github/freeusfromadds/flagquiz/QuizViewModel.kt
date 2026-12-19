package io.github.freeusfromadds.flagquiz

import android.app.Activity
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

enum class Screen { HOME, QUIZ, RESULTS, SETTINGS, TIPS }

/** Light/dark appearance. SYSTEM follows the phone's setting. */
enum class ThemeChoice(val label: String) { SYSTEM("Auto"), LIGHT("Light"), DARK("Dark") }

/**
 * How long a correct answer stays on screen before the next flag.
 * null means "wait until I tap Next".
 */
val ADVANCE_DELAYS_MS: List<Long?> = listOf(300L, 500L, 800L, 1200L, 1600L, 2000L, 3000L, null)
private const val DEFAULT_DELAY_INDEX = 2

/** A quiz needs at least this many countries, for the 3 choices. */
const val MIN_COUNTRIES = 3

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

    /** Codes of the countries switched off in Settings. Everything else is in the quiz. */
    var excluded: Set<String> by mutableStateOf(prefs.getStringSet(KEY_EXCLUDED, emptySet())!!.toSet())
        private set

    /** Index into [ADVANCE_DELAYS_MS]. */
    var advanceDelayIndex by mutableIntStateOf(
        prefs.getInt(KEY_DELAY, DEFAULT_DELAY_INDEX).coerceIn(0, ADVANCE_DELAYS_MS.lastIndex),
    )
        private set

    val advanceDelayMs: Long? get() = ADVANCE_DELAYS_MS[advanceDelayIndex]

    val pool: List<Country> get() = Countries.pool(excluded)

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

    fun setIncluded(codes: Collection<String>, include: Boolean) {
        excluded = if (include) excluded - codes.toSet() else excluded + codes
        prefs.edit().putStringSet(KEY_EXCLUDED, excluded).apply()
    }

    fun setAdvanceDelay(index: Int) {
        advanceDelayIndex = index.coerceIn(0, ADVANCE_DELAYS_MS.lastIndex)
        prefs.edit().putInt(KEY_DELAY, advanceDelayIndex).apply()
    }

    fun openSettings() {
        screen = Screen.SETTINGS
    }

    // ---- Tips (Google Play) ----

    var tipState: TipState by mutableStateOf(TipState.Loading)
        private set

    /** Thank-you or pending message after a tip, or null. */
    var tipMessage: String? by mutableStateOf(null)
        private set

    /** Created the first time the tip screen opens, so Play billing isn't touched otherwise. */
    private var tipJar: TipJar? = null

    fun openTips() {
        tipMessage = null
        screen = Screen.TIPS
        val jar = tipJar ?: TipJar(
            getApplication(),
            onState = { tipState = it },
            onThanks = { tipMessage = "Thank you so much for the tip! 💛" },
            onPending = { tipMessage = "Your tip is pending. It goes through once the payment is complete. Thank you!" },
        ).also { tipJar = it }
        jar.start()
    }

    fun tip(activity: Activity, option: TipOption) {
        tipMessage = null
        tipJar?.tip(activity, option)
    }

    override fun onCleared() {
        tipJar?.close()
    }

    fun setThemeChoice(choice: ThemeChoice) {
        theme = choice
        prefs.edit().putString(KEY_THEME, choice.name).apply()
    }

    /** Starts a round with every flag, or only [flags] (to practise misses). */
    fun start(mode: Mode, flags: List<Country>? = null) {
        val pool = pool
        if (pool.size < MIN_COUNTRIES) return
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
        // In colour mode, leave a little more time to look at the revealed flag.
        if (correct) scheduleNext(extraMs = if (r.mode == Mode.COLOURS) 800 else 0)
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
        if (correct) scheduleNext(extraMs = if (result == MatchResult.CloseEnough) 800 else 0)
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

    private fun scheduleNext(extraMs: Long = 0) {
        autoAdvance?.cancel()
        val delayMs = advanceDelayMs ?: return // "Tap to continue": wait for Next.
        autoAdvance = viewModelScope.launch {
            delay(delayMs + extraMs)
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
        const val KEY_EXCLUDED = "excluded_countries"
        const val KEY_DELAY = "advance_delay_index"
        const val KEY_THEME = "theme"
    }
}
