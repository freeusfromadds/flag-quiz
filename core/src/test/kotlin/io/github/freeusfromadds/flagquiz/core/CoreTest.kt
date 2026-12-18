package io.github.freeusfromadds.flagquiz.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CountriesTest {
    @Test
    fun `there are 193 UN members with unique codes`() {
        assertEquals(193, Countries.unMembers.size)
        assertEquals(Countries.all.size, Countries.all.map { it.code }.toSet().size)
    }

    @Test
    fun `every country is in exactly one region`() {
        assertEquals(Countries.all.map { it.code }.sorted(), Region.entries.flatMap { Countries.inRegion(it) }.map { it.code }.sorted())
        assertEquals(Countries.all.size, Regions.codes.values.sumOf { it.size })
    }

    @Test
    fun `every lookalike code is a known country`() {
        for (code in lookalikeGroups.flatten() + autoLookalikes.keys + autoLookalikes.values.flatten()) {
            assertTrue(Countries.byCode(code) != null, "unknown code $code")
        }
    }

    @Test
    fun `every country has generated lookalikes`() {
        for (c in Countries.all) assertTrue(autoLookalikes[c.code].orEmpty().isNotEmpty(), c.code)
    }
}

class ColoursTest {
    @Test
    fun `every flag has a colour composition that adds up to 1`() {
        for (c in Countries.all) {
            val shares = Colours.of(c.code)
            assertTrue(shares.size >= 2, "${c.code} has ${shares.size} colours")
            assertEquals(1f, shares.sumOf { it.share.toDouble() }.toFloat(), 0.01f, c.code)
            assertEquals(shares.sortedByDescending { it.share }, shares, c.code)
        }
    }

    @Test
    fun `simple tricolours split into thirds`() {
        for (code in listOf("fr", "ci", "it")) {
            val shares = Colours.of(code)
            assertEquals(3, shares.size, code)
            shares.forEach { assertEquals(1f / 3, it.share, 0.01f, code) }
        }
    }
}

class QuizTest {
    @Test
    fun `options contain the answer and no duplicates in every mode`() {
        for (mode in listOf(Mode.EASY, Mode.HARD, Mode.COLOURS)) {
            for (excluded in listOf(emptySet(), Countries.nonMembers.map { it.code }.toSet())) {
                val pool = Countries.pool(excluded)
                val picker = OptionPicker(pool, Random(1))
                for (c in pool) {
                    val opts = picker.options(c, mode)
                    assertEquals(3, opts.size, "$mode ${c.code}")
                    assertEquals(3, opts.map { it.code }.toSet().size, "$mode ${c.code}")
                    assertTrue(c in opts)
                    assertTrue(opts.all { it in pool }, "$mode ${c.code} used a country outside the pool")
                }
            }
        }
    }

    @Test
    fun `hard mode prefers curated lookalikes`() {
        val picker = OptionPicker(Countries.all, Random(7))
        repeat(20) {
            val opts = picker.options(Countries.byCode("ci")!!, Mode.HARD).map { it.code }.toSet()
            assertEquals(setOf("ci", "ie", "it"), opts)
        }
    }

    @Test
    fun `a round asks every flag once and tracks misses`() {
        val flags = Countries.unMembers.take(10)
        val round = QuizRound(Mode.EASY, flags, Countries.all, Random(3))
        val seen = mutableListOf<String>()
        var i = 0
        while (!round.isFinished) {
            seen += round.current!!.country.code
            round.answer(i % 3 != 0)
            round.next()
            i++
        }
        assertEquals(flags.map { it.code }.sorted(), seen.sorted())
        assertEquals(4, round.missed.size)
        assertEquals(6, round.correct)
        assertEquals(2, round.bestStreak)
    }

    @Test
    fun `type mode has no options`() {
        val round = QuizRound(Mode.TYPE, Countries.all, Countries.all)
        assertTrue(round.current!!.options.isEmpty())
    }
}

class AnswerMatcherTest {
    private val m = AnswerMatcher()
    private fun c(code: String) = Countries.byCode(code)!!

    @Test
    fun `exact names, aliases, accents and punctuation`() {
        assertEquals(MatchResult.Exact, m.check("ivory coast", c("ci")))
        assertEquals(MatchResult.Exact, m.check("Cote d'Ivoire", c("ci")))
        assertEquals(MatchResult.Exact, m.check("  côte  d’ivoire ", c("ci")))
        assertEquals(MatchResult.Exact, m.check("Turkey", c("tr")))
        assertEquals(MatchResult.Exact, m.check("St. Lucia", c("lc")))
        assertEquals(MatchResult.Exact, m.check("the gambia", c("gm")))
        assertEquals(MatchResult.Exact, m.check("Antigua & Barbuda", c("ag")))
        assertEquals(MatchResult.Exact, m.check("usa", c("us")))
        assertEquals(MatchResult.Exact, m.check("Sao Tome and Principe", c("st")))
    }

    @Test
    fun `small typos are accepted`() {
        assertEquals(MatchResult.CloseEnough, m.check("Columbia", c("co")))
        assertEquals(MatchResult.CloseEnough, m.check("Phillipines", c("ph")))
        assertEquals(MatchResult.CloseEnough, m.check("Liechtenstien", c("li")))
        assertEquals(MatchResult.CloseEnough, m.check("Kyrgystan", c("kg")))
    }

    @Test
    fun `other countries are never accepted`() {
        assertEquals(MatchResult.Wrong(c("ng")), m.check("Nigeria", c("ne")))
        assertEquals(MatchResult.Wrong(c("ir")), m.check("Iran", c("iq")))
        assertEquals(MatchResult.Wrong(c("at")), m.check("Austria", c("au")))
        assertEquals(MatchResult.Wrong(c("sk")), m.check("Slovakia", c("si")))
        assertEquals(MatchResult.Wrong(c("ml")), m.check("Mali", c("mw")))
        assertEquals(MatchResult.Wrong(c("dm")), m.check("Dominica", c("do")))
        assertEquals(MatchResult.Wrong(c("gn")), m.check("Guinea", c("gw")))
        assertFalse(m.check("", c("fr")).isCorrect)
        assertFalse(m.check("Irak", c("ir")).isCorrect)
    }
}
