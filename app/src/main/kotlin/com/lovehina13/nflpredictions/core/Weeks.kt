package com.lovehina13.nflpredictions.core

data class WeekRef(val number: Int, val seasonType: Int, val espnWeek: Int, val label: String)

/** Semaines 1-18 de saison régulière, 19-22 pour les playoffs. */
object Weeks {
    val all: List<WeekRef> = (1..18).map { WeekRef(it, 2, it, "Semaine $it") } + listOf(
        WeekRef(19, 3, 1, "Semaine 19 · Wild Card"),
        WeekRef(20, 3, 2, "Semaine 20 · Divisional"),
        WeekRef(21, 3, 3, "Semaine 21 · Finales de conférence"),
        WeekRef(22, 3, 5, "Semaine 22 · Super Bowl"),
    )

    val first get() = all.first().number
    val last get() = all.last().number

    fun byNumber(n: Int): WeekRef = all.first { it.number == n }

    /** Numéro de semaine à partir du type de saison et du numéro de semaine ESPN. */
    fun fromEspn(seasonType: Int, espnWeek: Int): Int = when (seasonType) {
        3 -> all.firstOrNull { it.seasonType == 3 && it.espnWeek == espnWeek }?.number ?: last
        2 -> espnWeek.coerceIn(1, 18)
        1 -> 1
        else -> last
    }
}
