package com.lovehina13.nflpredictions.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Accès à l'API publique d'ESPN (sans clé). */
open class EspnClient(private val http: OkHttpClient) {
    private val site = "https://site.api.espn.com/apis/site/v2/sports/football/nfl"
    private val core = "https://sports.core.api.espn.com/v2/sports/football/leagues/nfl"

    /** [week] null = semaine en cours côté ESPN. */
    open suspend fun scoreboard(week: WeekRef?, seasonYear: Int): Scoreboard {
        val url = if (week == null) "$site/scoreboard"
        else "$site/scoreboard?dates=$seasonYear&seasontype=${week.seasonType}&week=${week.espnWeek}"
        return EspnParser.parseScoreboard(get(url), week?.number)
    }

    open suspend fun odds(eventId: String): Pair<Int, Int>? =
        EspnParser.parseOdds(get("$core/events/$eventId/competitions/$eventId/odds"))

    open suspend fun fpiAway(eventId: String): Double? =
        EspnParser.parseFpiAway(get("$core/events/$eventId/competitions/$eventId/predictor"))

    open suspend fun injuries(eventId: String): String =
        EspnParser.parseInjuries(get("$site/summary?event=$eventId"))

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).header("User-Agent", "NFLPredictions").build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("ESPN a répondu ${r.code}")
            r.body?.string() ?: throw java.io.IOException("Réponse ESPN vide")
        }
    }
}
