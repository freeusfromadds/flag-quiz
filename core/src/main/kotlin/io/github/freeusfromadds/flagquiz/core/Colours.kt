package io.github.freeusfromadds.flagquiz.core

/** One colour of a flag: [argb] colour and the [share] (0..1) of the flag's area it covers. */
data class ColourShare(val argb: Long, val share: Float)

object Colours {
    /** The flag's colours, largest area first. Shares add up to 1. */
    fun of(code: String): List<ColourShare> = colourCompositions[code].orEmpty()
}
