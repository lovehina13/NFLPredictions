package com.lovehina13.nflpredictions.core

data class ReminderSlot(val kickoffMs: Long, val triggerMs: Long, val gameIds: List<String>)

object Reminders {
    const val LEAD_MS = 4 * 60 * 60 * 1000L

    /** Un créneau par heure de coup d'envoi (plusieurs matchs simultanés = une seule notification). */
    fun slots(games: List<Game>, nowMs: Long): List<ReminderSlot> =
        games.filter { it.status == GameStatus.SCHEDULED }
            .groupBy { it.kickoffMs }
            .map { (kickoff, gs) -> ReminderSlot(kickoff, kickoff - LEAD_MS, gs.map { it.id }.sorted()) }
            .filter { it.triggerMs > nowMs }
            .sortedBy { it.triggerMs }
}
