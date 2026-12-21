package com.lovehina13.nflpredictions.core

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeEspn(var games: List<Game>) : EspnClient(OkHttpClient()) {
    var odds = -146 to 123
    var fpi = 57.0
    override suspend fun scoreboard(week: WeekRef?, seasonYear: Int) =
        Scoreboard(2026, 2, week?.espnWeek ?: 14, games, listOf("DAL"))
    override suspend fun odds(eventId: String) = odds
    override suspend fun fpiAway(eventId: String) = fpi
    override suspend fun injuries(eventId: String) = "RAS"
}

private class FakeAi(val pct: Int) : ClaudeClient("k", OkHttpClient()) {
    override suspend fun predict(input: PredictionInput) = AiPrediction(pct, "résumé")
}

class RepositoryTest {
    private val kc = Team("KC", "Chiefs", "")
    private val cin = Team("CIN", "Bengals", "")
    private fun g(status: GameStatus) = Game("1", 14, 1000, kc, cin, status)

    @Test fun rafraichirCreeLeReleve() = runBlocking {
        val espn = FakeEspn(listOf(g(GameStatus.SCHEDULED)))
        val repo = Repository(espn, MemoryStorage(), { 5 }, { FakeAi(61) })
        val report = repo.refreshWeek(14)
        assertEquals(1, report.refreshed)
        val s = repo.data.value.snapshots["1"]!!
        assertEquals(Pct(57, 43), s.espn)
        assertEquals(Pct(57, 43), s.fpi)
        assertEquals(Pct(61, 39), s.aiPct)
        assertEquals(5L, s.takenAtMs)
    }

    @Test fun coteFigeeApresLeCoupDEnvoi() = runBlocking {
        val espn = FakeEspn(listOf(g(GameStatus.SCHEDULED)))
        val repo = Repository(espn, MemoryStorage(), { 5 }, { FakeAi(61) })
        repo.refreshWeek(14)
        // Le match commence : les cotes « live » ne doivent jamais écraser le relevé.
        espn.games = listOf(g(GameStatus.LIVE))
        espn.odds = 900 to -1500
        repo.refreshWeek(14)
        assertEquals(-146, repo.data.value.snapshots["1"]!!.mlAway)
    }

    @Test fun sansCleIaOnGardeLesCotes() = runBlocking {
        val repo = Repository(FakeEspn(listOf(g(GameStatus.SCHEDULED))), MemoryStorage())
        repo.refreshWeek(14)
        val s = repo.data.value.snapshots["1"]!!
        assertNull(s.ai)
        assertNotNull(s.espn)
    }

    @Test fun matchTermineSansReleveRecupereLesCotes() = runBlocking {
        val repo = Repository(FakeEspn(listOf(g(GameStatus.FINAL))), MemoryStorage())
        repo.loadWeek(14)
        assertEquals(-146, repo.data.value.snapshots["1"]!!.mlAway)
    }

    @Test fun semaineEnCoursPasseALaSuivanteQuandToutEstTermine() = runBlocking {
        val espn = FakeEspn(listOf(g(GameStatus.FINAL)))
        val repo = Repository(espn, MemoryStorage())
        assertEquals(15, repo.loadCurrentWeek())
        assertEquals(15, repo.data.value.currentWeek)
        espn.games = listOf(g(GameStatus.SCHEDULED))
        assertEquals(14, repo.loadCurrentWeek())
    }

    @Test fun pronosticUniquementAvantLeMatch() = runBlocking {
        val repo = Repository(FakeEspn(emptyList()), MemoryStorage())
        repo.setPick(g(GameStatus.SCHEDULED), Side.HOME)
        assertEquals(Side.HOME, repo.data.value.picks["1"])
        repo.setPick(g(GameStatus.FINAL), Side.AWAY)
        assertEquals(Side.HOME, repo.data.value.picks["1"])
        repo.setPick(g(GameStatus.SCHEDULED), null)
        assertTrue(repo.data.value.picks.isEmpty())
    }

    @Test fun saisieRetroactiveSurMatchTermine() = runBlocking {
        val repo = Repository(FakeEspn(emptyList()), MemoryStorage())
        repo.setPick(g(GameStatus.FINAL), Side.AWAY, allowFinished = true)
        assertEquals(Side.AWAY, repo.data.value.picks["1"])
        repo.setPick(g(GameStatus.LIVE), Side.HOME, allowFinished = true)   // jamais pendant le match
        assertEquals(Side.AWAY, repo.data.value.picks["1"])
    }

    @Test fun scoresMisAJourSansToucherAuxCotes() = runBlocking {
        val espn = FakeEspn(listOf(g(GameStatus.SCHEDULED)))
        var now = 5L
        val repo = Repository(espn, MemoryStorage(), { now }, { FakeAi(61) })
        repo.refreshWeek(14)
        // Match largement commencé (prolongation) : toujours revérifié tant qu'il n'est pas terminé.
        now = 100_000_000L
        espn.odds = 900 to -1500
        espn.games = listOf(g(GameStatus.LIVE).copy(awayScore = 21, homeScore = 21))
        repo.updateScores()
        assertEquals(21, repo.data.value.games[14]!!.first().awayScore)
        espn.games = listOf(g(GameStatus.FINAL).copy(awayScore = 27, homeScore = 21))
        repo.updateScores()
        assertEquals(GameStatus.FINAL, repo.data.value.games[14]!!.first().status)
        assertEquals(-146, repo.data.value.snapshots["1"]!!.mlAway)
    }

    @Test fun cotesSeulementJusquaLaSemaineSuivante() = runBlocking {
        val espn = FakeEspn(listOf(g(GameStatus.SCHEDULED)))
        val repo = Repository(espn, MemoryStorage())
        repo.loadCurrentWeek()                       // semaine 14 en cours
        espn.odds = -200 to 170
        repo.loadWeek(14)                            // en cours : pas d'écrasement sans « Rafraîchir »
        assertEquals(-146, repo.data.value.snapshots["1"]!!.mlAway)
        repo.loadWeek(15)                            // suivante : actualisées
        assertEquals(-200, repo.data.value.snapshots["1"]!!.mlAway)
        espn.games = listOf(g(GameStatus.SCHEDULED).copy(id = "2"))
        repo.loadWeek(16)                            // au-delà : rien
        assertNull(repo.data.value.snapshots["2"])
    }

    @Test fun aucunReleveDeCotesPendantUnMatch() = runBlocking {
        val repo = Repository(FakeEspn(listOf(g(GameStatus.LIVE))), MemoryStorage())
        repo.loadWeek(14)
        assertNull(repo.data.value.snapshots["1"])
    }

    @Test fun persistance() = runBlocking {
        val store = MemoryStorage()
        val r1 = Repository(FakeEspn(listOf(g(GameStatus.SCHEDULED))), store, { 5 }, { FakeAi(61) })
        r1.refreshWeek(14)
        r1.setPick(g(GameStatus.SCHEDULED), Side.AWAY)
        val r2 = Repository(FakeEspn(emptyList()), store)
        assertEquals(r1.data.value, r2.data.value)
    }
}
