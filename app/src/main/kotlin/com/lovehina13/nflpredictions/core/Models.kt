package com.lovehina13.nflpredictions.core

import kotlinx.serialization.Serializable

@Serializable
enum class Side { AWAY, HOME }

@Serializable
enum class GameStatus { SCHEDULED, LIVE, FINAL }

@Serializable
data class Team(val abbr: String, val name: String, val logo: String)

@Serializable
data class Game(
    val id: String,
    val week: Int,
    val kickoffMs: Long,
    val away: Team,
    val home: Team,
    val status: GameStatus,
    val awayScore: Int = 0,
    val homeScore: Int = 0,
    val tv: String = "",
) {
    /** Équipe gagnante d'un match terminé (null si match nul ou pas fini). */
    val winner: Side?
        get() = when {
            status != GameStatus.FINAL || awayScore == homeScore -> null
            awayScore > homeScore -> Side.AWAY
            else -> Side.HOME
        }
}

/** Pourcentages de victoire (somme = 100). */
data class Pct(val away: Int, val home: Int) {
    val favorite: Side? get() = when {
        away > home -> Side.AWAY
        home > away -> Side.HOME
        else -> null
    }
}

@Serializable
data class AiPrediction(val awayPct: Int, val summary: String)

/**
 * Relevé des cotes d'un match. Pour un match à venir, il est écrasé à chaque rafraîchissement ;
 * dès le coup d'envoi il est figé (voir [Repository]).
 */
@Serializable
data class Snapshot(
    val takenAtMs: Long,
    val mlAway: Int? = null,
    val mlHome: Int? = null,
    val fpiAway: Double? = null,
    val ai: AiPrediction? = null,
    val aiError: String? = null,
) {
    val espn: Pct? get() = if (mlAway != null && mlHome != null) Moneyline.percent(mlAway, mlHome) else null
    val fpi: Pct? get() = fpiAway?.let { Moneyline.fromAway(it) }
    val aiPct: Pct? get() = ai?.let { Pct(it.awayPct, 100 - it.awayPct) }
}
