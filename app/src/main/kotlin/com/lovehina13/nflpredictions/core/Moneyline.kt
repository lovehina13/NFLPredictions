package com.lovehina13.nflpredictions.core

import kotlin.math.roundToInt

object Moneyline {
    /** Probabilité brute implicite d'une cote américaine (marge du bookmaker incluse). */
    fun implied(ml: Int): Double = if (ml < 0) -ml / (-ml + 100.0) else 100.0 / (ml + 100.0)

    /** Probabilités de victoire sans la marge du bookmaker, arrondies, somme = 100. */
    fun percent(mlAway: Int, mlHome: Int): Pct {
        val a = implied(mlAway)
        val h = implied(mlHome)
        return fromAway(a / (a + h) * 100)
    }

    fun fromAway(awayPct: Double): Pct {
        val away = awayPct.roundToInt().coerceIn(0, 100)
        return Pct(away, 100 - away)
    }
}
