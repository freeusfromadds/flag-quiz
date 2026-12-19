package io.github.freeusfromadds.flagquiz.core

/**
 * Hand-picked groups of flags that are easy to confuse. Hard mode draws the
 * wrong answers from these groups first, then from the automatically computed
 * neighbours in AutoLookalikes.kt (generated from the flag images).
 *
 * A country may appear in several groups. Add groups freely.
 */
val lookalikeGroups: List<List<String>> = listOf(
    listOf("ci", "ie", "it"),          // Côte d'Ivoire, Ireland, Italy
    listOf("it", "mx"),                // Italy, Mexico
    listOf("am", "km"),                // Armenia, Comoros
    listOf("td", "ro", "ad", "md"),    // Chad, Romania, Andorra, Moldova
    listOf("id", "mc", "pl", "sg"),    // Indonesia, Monaco, Poland, Singapore
    listOf("nl", "lu", "fr", "py"),    // Netherlands, Luxembourg, France, Paraguay
    listOf("ru", "sk", "si", "rs", "hr"), // pan-Slavic tricolours
    listOf("au", "nz", "tv", "fj"),    // Union Jack + southern stars
    listOf("no", "is", "dk", "fi", "se"), // Nordic crosses
    listOf("ml", "gn", "sn", "cm"),    // pan-African vertical tricolours
    listOf("gh", "bo", "lt", "et"),    // red / yellow / green stripes
    listOf("be", "de", "ug"),          // black / yellow / red
    listOf("hn", "sv", "ni", "gt"),    // Central American blue-white-blue
    listOf("ar", "uy", "sv", "ni"),    // light blue and white
    listOf("jo", "ps", "sd", "kw", "ae"), // pan-Arab colours with a triangle or band
    listOf("eg", "iq", "ye"),          // red / white / black
    listOf("sy", "ly", "ps"),          // green / white or red / black
    listOf("at", "lv", "lb", "pe"),    // red-white-red
    listOf("hu", "tj", "ir", "bg"),    // red / white / green horizontal
    listOf("ws", "tw", "mm"),          // red field with a blue canton
    listOf("tr", "tn", "dz", "pk"),    // crescent and star
    listOf("my", "us", "lr"),          // stripes and stars
    listOf("gr", "uy", "cu"),          // blue and white stripes
    listOf("cl", "cu", "pa"),          // single star, red / white / blue
    listOf("cn", "vn"),                // yellow star(s) on red
    listOf("qa", "bh"),                // serrated edge
    listOf("jp", "bd", "pw", "kr"),    // central disc
    listOf("ke", "ss", "mw"),          // black / red / green
    listOf("cz", "ph", "bs"),          // triangle at the hoist
    listOf("ch", "to", "dk", "ge"),    // red and white crosses
    listOf("cg", "tz", "cd", "na", "sb"), // diagonal bands
    listOf("sl", "ga", "rw"),          // green / yellow or white / blue
    listOf("co", "ec", "ve"),          // Gran Colombia tricolours
    listOf("ee", "bw", "sl"),          // blue, black and white or green
    listOf("bj", "mg", "gw"),          // vertical band + two horizontal
    listOf("ly", "af", "jo"),
    listOf("ba", "kn", "sb"),          // diagonal with stars
    listOf("nr", "fm", "tv", "mh"),    // Pacific blue fields with stars
    listOf("ad", "md", "ro"),
    listOf("va", "sm", "mc"),
    listOf("xk", "cy"),                // map on a plain field
)

object Lookalikes {
    private val curated: Map<String, Set<String>> = buildMap<String, MutableSet<String>> {
        for (group in lookalikeGroups) for (code in group) {
            getOrPut(code) { linkedSetOf() } += group.filter { it != code }
        }
    }

    /** Curated look-alikes of [code], in group order. */
    fun curatedFor(code: String): List<String> = curated[code]?.toList().orEmpty()

    /** Curated look-alikes first, then the generated ones, without repeats. */
    fun candidatesFor(code: String): List<String> =
        (curatedFor(code) + autoLookalikes[code].orEmpty()).distinct().filter { it != code }
}
