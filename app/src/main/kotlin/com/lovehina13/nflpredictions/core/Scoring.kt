package com.lovehina13.nflpredictions.core

data class Score(val good: Int = 0, val total: Int = 0) {
    val percent: Int get() = if (total == 0) 0 else Math.round(100.0 * good / total).toInt()
    operator fun plus(o: Score) = Score(good + o.good, total + o.total)
    fun add(isGood: Boolean) = Score(good + if (isGood) 1 else 0, total + 1)
}

data class Tally(val me: Score = Score(), val espn: Score = Score(), val fpi: Score = Score(), val ai: Score = Score()) {
    operator fun plus(o: Tally) = Tally(me + o.me, espn + o.espn, fpi + o.fpi, ai + o.ai)
}

object Scoring {
    /** Bilan sur les matchs terminés. Un favori ESPN/FPI/IA = équipe au pourcentage le plus élevé. */
    fun tally(games: List<Game>, picks: Map<String, Side>, snapshots: Map<String, Snapshot>): Tally {
        var t = Tally()
        for (g in games) {
            val winner = g.winner ?: continue
            picks[g.id]?.let { t = t.copy(me = t.me.add(it == winner)) }
            val s = snapshots[g.id]
            s?.espn?.favorite?.let { t = t.copy(espn = t.espn.add(it == winner)) }
            s?.fpi?.favorite?.let { t = t.copy(fpi = t.fpi.add(it == winner)) }
            s?.aiPct?.favorite?.let { t = t.copy(ai = t.ai.add(it == winner)) }
        }
        return t
    }

    fun byWeek(data: AppData): Map<Int, Tally> =
        data.games.mapValues { (_, gs) -> tally(gs, data.picks, data.snapshots) }
            .filterValues { it.espn.total > 0 || it.me.total > 0 || it.fpi.total > 0 || it.ai.total > 0 }
            .toSortedMap()

    fun season(data: AppData): Tally = byWeek(data).values.fold(Tally()) { a, b -> a + b }
}
