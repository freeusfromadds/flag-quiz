package io.github.freeusfromadds.flagquiz.core

enum class Region(val label: String) {
    AFRICA("Africa"),
    ASIA("Asia"),
    EUROPE("Europe"),
    NORTH_AMERICA("North & Central America"),
    SOUTH_AMERICA("South America"),
    OCEANIA("Oceania"),
}

/**
 * Which region each country is listed under in Settings. Countries that span
 * two continents are placed where most quizzes put them (Russia in Europe,
 * Türkiye and the Caucasus in Asia, Cyprus in Europe). Move them freely.
 */
object Regions {
    val codes: Map<Region, List<String>> = mapOf(
        Region.AFRICA to listOf(
            "dz", "ao", "bj", "bw", "bf", "bi", "cv", "cm", "cf", "td", "km", "cg", "cd", "ci",
            "dj", "eg", "gq", "er", "sz", "et", "ga", "gm", "gh", "gn", "gw", "ke", "ls", "lr",
            "ly", "mg", "mw", "ml", "mr", "mu", "ma", "mz", "na", "ne", "ng", "rw", "st", "sn",
            "sc", "sl", "so", "za", "ss", "sd", "tz", "tg", "tn", "ug", "zm", "zw",
        ),
        Region.ASIA to listOf(
            "af", "am", "az", "bh", "bd", "bt", "bn", "kh", "cn", "ge", "in", "id", "ir", "iq",
            "il", "jp", "jo", "kz", "kw", "kg", "la", "lb", "my", "mv", "mn", "mm", "np", "kp",
            "om", "pk", "ps", "ph", "qa", "sa", "sg", "kr", "lk", "sy", "tw", "tj", "th", "tl",
            "tr", "tm", "ae", "uz", "vn", "ye",
        ),
        Region.EUROPE to listOf(
            "al", "ad", "at", "by", "be", "ba", "bg", "hr", "cy", "cz", "dk", "ee", "fi", "fr",
            "de", "gr", "hu", "is", "ie", "it", "xk", "lv", "li", "lt", "lu", "mt", "md", "mc",
            "me", "nl", "mk", "no", "pl", "pt", "ro", "ru", "sm", "rs", "sk", "si", "es", "se",
            "ch", "ua", "gb", "va",
        ),
        Region.NORTH_AMERICA to listOf(
            "ag", "bs", "bb", "bz", "ca", "cr", "cu", "dm", "do", "sv", "gd", "gt", "ht", "hn",
            "jm", "mx", "ni", "pa", "kn", "lc", "vc", "tt", "us",
        ),
        Region.SOUTH_AMERICA to listOf(
            "ar", "bo", "br", "cl", "co", "ec", "gy", "py", "pe", "sr", "uy", "ve",
        ),
        Region.OCEANIA to listOf(
            "au", "fj", "ki", "mh", "fm", "nr", "nz", "pw", "pg", "ws", "sb", "to", "tv", "vu",
        ),
    )

    private val regionOf: Map<String, Region> =
        codes.flatMap { (region, list) -> list.map { it to region } }.toMap()

    fun of(code: String): Region? = regionOf[code]
}
