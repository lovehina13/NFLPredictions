package com.lovehina13.nflpredictions.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private val a = Team("KC", "Kansas City Chiefs", "")
    private val b = Team("CIN", "Cincinnati Bengals", "")
    private fun game(id: String, kickoff: Long, status: GameStatus = GameStatus.SCHEDULED, sa: Int = 0, sh: Int = 0) =
        Game(id, 14, kickoff, a, b, status, sa, sh)

    @Test fun moneylineExempleEspn() {
        // Page ESPN : Chiefs -146 / Bengals +123, FPI 57 %
        assertEquals(Pct(57, 43), Moneyline.percent(-146, 123))
    }

    @Test fun moneylineSommeCent() {
        for ((x, y) in listOf(-680 to 487, -110 to -110, 250 to -300, 105 to -125)) {
            val p = Moneyline.percent(x, y)
            assertEquals(100, p.away + p.home)
        }
        assertEquals(Pct(50, 50), Moneyline.percent(-110, -110))
    }

    @Test fun fpiEnPourcentage() {
        assertEquals(Pct(86, 14), Moneyline.fromAway(85.952))
        assertEquals(Pct(57, 43), Snapshot(0, fpiAway = 56.6).fpi)
    }

    @Test fun gagnant() {
        assertEquals(Side.AWAY, game("1", 0, GameStatus.FINAL, 10, 9).winner)
        assertEquals(Side.HOME, game("1", 0, GameStatus.FINAL, 9, 10).winner)
        assertNull(game("1", 0, GameStatus.FINAL, 10, 10).winner)
        assertNull(game("1", 0, GameStatus.SCHEDULED, 0, 0).winner)
    }

    @Test fun bilan() {
        val g1 = game("1", 0, GameStatus.FINAL, 10, 9)   // gagne : extérieur
        val g2 = game("2", 0, GameStatus.FINAL, 3, 20)   // gagne : domicile
        val picks = mapOf("1" to Side.AWAY, "2" to Side.AWAY)
        val snaps = mapOf(
            "1" to Snapshot(0, mlAway = -146, mlHome = 123, fpiAway = 57.0, ai = AiPrediction(30, "")),
            "2" to Snapshot(0, mlAway = -200, mlHome = 170, fpiAway = 40.0),
        )
        val t = Scoring.tally(listOf(g1, g2), picks, snaps)
        assertEquals(Score(1, 2), t.me)
        assertEquals(Score(1, 2), t.espn)   // favori ESPN extérieur : bon sur g1, raté sur g2
        assertEquals(Score(2, 2), t.fpi)    // favori FPI extérieur puis domicile : les deux bons
        assertEquals(Score(0, 1), t.ai)     // IA : un seul match analysé (favori domicile, raté)
    }

    @Test fun bilanIgnoreMatchsNonTermines() {
        val g = game("1", 0, GameStatus.SCHEDULED)
        val t = Scoring.tally(listOf(g), mapOf("1" to Side.HOME), emptyMap())
        assertEquals(Tally(), t)
    }

    @Test fun rappelsUnParCreneau() {
        val h = 3_600_000L
        val now = 100 * h
        val games = listOf(
            game("a", 110 * h), game("b", 110 * h), game("c", 120 * h),
            game("d", 102 * h),                                   // rappel déjà passé (T-4 h = 98 h)
            game("e", 130 * h, GameStatus.FINAL, 1, 0),           // terminé
        )
        val slots = Reminders.slots(games, now)
        assertEquals(listOf(106 * h, 116 * h), slots.map { it.triggerMs })
        assertEquals(listOf("a", "b"), slots[0].gameIds)
    }

    @Test fun semaines() {
        assertEquals(14, Weeks.fromEspn(2, 14))
        assertEquals(19, Weeks.fromEspn(3, 1))
        assertEquals(22, Weeks.fromEspn(3, 5))
        assertEquals(22, Weeks.all.last().number)
    }
}
