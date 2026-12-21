package com.lovehina13.nflpredictions.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsingTest {
    private val scoreboard = """
    {"season":{"type":2,"year":2026},
     "week":{"number":14,"teamsOnBye":[{"abbreviation":"DAL"},{"abbreviation":"ARI"}]},
     "events":[
      {"id":"401873109","date":"2026-12-11T01:15Z","status":{"type":{"state":"post","name":"STATUS_FINAL"}},
       "competitions":[{"broadcast":"Prime Video","competitors":[
         {"homeAway":"home","score":"9","team":{"abbreviation":"NE","displayName":"New England Patriots","logo":"https://x/ne.png"}},
         {"homeAway":"away","score":"10","team":{"abbreviation":"MIN","displayName":"Minnesota Vikings","logo":"https://x/min.png"}}]}]},
      {"id":"2","date":"2026-12-08T18:00Z","status":{"type":{"state":"pre"}},
       "competitions":[{"competitors":[
         {"homeAway":"home","score":"0","team":{"abbreviation":"KC","displayName":"Kansas City Chiefs"}},
         {"homeAway":"away","score":"0","team":{"abbreviation":"CIN","displayName":"Cincinnati Bengals"}}]}]}
     ]}"""

    @Test fun scoreboard() {
        val sb = EspnParser.parseScoreboard(scoreboard)
        assertEquals(2026, sb.seasonYear)
        assertEquals(14, sb.weekNumber)
        assertEquals(listOf("DAL", "ARI"), sb.bye)
        assertEquals(2, sb.games.size)
        val g = sb.games.first { it.id == "401873109" }
        assertEquals(GameStatus.FINAL, g.status)
        assertEquals("MIN", g.away.abbr)
        assertEquals(10, g.awayScore)
        assertEquals(Side.AWAY, g.winner)
        assertEquals("Prime Video", g.tv)
        assertTrue(sb.games[0].kickoffMs < sb.games[1].kickoffMs || sb.games[0].id == "2")
        assertEquals(GameStatus.SCHEDULED, sb.games.first { it.id == "2" }.status)
    }

    @Test fun cotesIgnorentLeLive() {
        val json = """{"items":[
          {"awayTeamOdds":{"moneyLine":-232},"homeTeamOdds":{"moneyLine":193}},
          {"awayTeamOdds":{},"homeTeamOdds":{}}]}"""
        assertEquals(-232 to 193, EspnParser.parseOdds(json))
        assertNull(EspnParser.parseOdds("""{"items":[{"awayTeamOdds":{},"homeTeamOdds":{}}]}"""))
        // La liste « live » vient parfois en premier : on prend la première vraie moneyline.
        val live = """{"items":[{"awayTeamOdds":{},"homeTeamOdds":{}},{"awayTeamOdds":{"moneyLine":-680.0},"homeTeamOdds":{"moneyLine":487.0}}]}"""
        assertEquals(-680 to 487, EspnParser.parseOdds(live))
    }

    @Test fun fpi() {
        val json = """{"homeTeam":{"statistics":[{"name":"gameProjection","value":13.936}]},
                       "awayTeam":{"statistics":[{"name":"matchupQuality","value":60.0},{"name":"gameProjection","value":85.952}]}}"""
        assertEquals(85.952, EspnParser.parseFpiAway(json)!!, 0.0001)
        assertNull(EspnParser.parseFpiAway("""{"awayTeam":{"statistics":[]}}"""))
    }

    @Test fun blessures() {
        val json = """{"injuries":[{"team":{"displayName":"Kansas City Chiefs"},"injuries":[
            {"status":"Out","athlete":{"displayName":"Jean Dupont","position":{"abbreviation":"QB"}}}]},
            {"team":{"displayName":"Cincinnati Bengals"},"injuries":[]}]}"""
        val t = EspnParser.parseInjuries(json)
        assertTrue(t, t.contains("- Jean Dupont (QB) : Out"))
        assertTrue(t, t.contains("Cincinnati Bengals : aucune blessure déclarée"))
    }

    @Test fun reponseIa() {
        val r = ClaudeClient.parseReply("Voici : {\"away_pct\": 62.4, \"summary\": \"Bon match.\"} fin")
        assertEquals(AiPrediction(62, "Bon match."), r)
        assertEquals(99, ClaudeClient.parseReply("{\"away_pct\":150,\"summary\":\"x\"}").awayPct)
        val api = """{"content":[{"type":"server_tool_use"},{"type":"text","text":"{\"away_pct\":40,"},{"type":"text","text":"\"summary\":\"ok\"}"}]}"""
        assertEquals("{\"away_pct\":40,\n\"summary\":\"ok\"}", ClaudeClient.textOf(api))
    }
}
