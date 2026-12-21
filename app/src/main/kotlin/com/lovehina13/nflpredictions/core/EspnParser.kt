package com.lovehina13.nflpredictions.core

import java.time.OffsetDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
}

data class Scoreboard(
    val seasonYear: Int,
    val seasonType: Int,
    val espnWeek: Int,
    val games: List<Game>,
    val bye: List<String>,
) {
    val weekNumber: Int get() = Weeks.fromEspn(seasonType, espnWeek)
}

internal fun JsonElement?.obj() = this as? JsonObject
internal fun JsonElement?.arr() = this as? JsonArray
internal fun JsonElement?.str() = (this as? JsonPrimitive)?.contentOrNull
internal fun JsonElement?.dbl() = (this as? JsonPrimitive)?.doubleOrNull

/** Lecture des réponses de l'API ESPN (non documentée : tout champ peut manquer). */
object EspnParser {
    fun parseScoreboard(text: String, weekOverride: Int? = null): Scoreboard {
        val root = AppJson.parseToJsonElement(text).obj() ?: error("Réponse ESPN inattendue")
        val season = root["season"].obj()
        val week = root["week"].obj()
        val type = season?.get("type").dbl()?.toInt() ?: 2
        val espnWeek = week?.get("number").dbl()?.toInt() ?: 1
        val number = weekOverride ?: Weeks.fromEspn(type, espnWeek)
        val bye = week?.get("teamsOnBye").arr()?.mapNotNull { it.obj()?.get("abbreviation").str() }.orEmpty()
        val games = root["events"].arr().orEmpty().mapNotNull { parseEvent(it.obj(), number) }
        return Scoreboard(season?.get("year").dbl()?.toInt() ?: 0, type, espnWeek, games.sortedBy { it.kickoffMs }, bye)
    }

    private fun parseEvent(e: JsonObject?, week: Int): Game? {
        e ?: return null
        val id = e["id"].str() ?: return null
        val comp = e["competitions"].arr()?.firstOrNull().obj() ?: return null
        val kickoff = runCatching { OffsetDateTime.parse(e["date"].str()!!).toInstant().toEpochMilli() }.getOrNull() ?: return null
        val competitors = comp["competitors"].arr().orEmpty().mapNotNull { it.obj() }
        val away = competitors.firstOrNull { it["homeAway"].str() == "away" } ?: return null
        val home = competitors.firstOrNull { it["homeAway"].str() == "home" } ?: return null
        val type = e["status"].obj()?.get("type").obj()
        val status = when (type?.get("state").str()) {
            "pre" -> GameStatus.SCHEDULED
            "in" -> GameStatus.LIVE
            // « post » sans « completed » : match suspendu ou reporté, pas encore de résultat.
            "post" -> if (type?.get("completed").str() == "false") GameStatus.LIVE else GameStatus.FINAL
            else -> GameStatus.SCHEDULED
        }
        return Game(
            id = id, week = week, kickoffMs = kickoff,
            away = team(away) ?: return null, home = team(home) ?: return null,
            status = status,
            awayScore = away["score"].str()?.toIntOrNull() ?: 0,
            homeScore = home["score"].str()?.toIntOrNull() ?: 0,
            tv = comp["broadcast"].str().orEmpty(),
        )
    }

    private fun team(c: JsonObject): Team? {
        val t = c["team"].obj() ?: return null
        val abbr = t["abbreviation"].str() ?: return null
        return Team(abbr, t["displayName"].str() ?: abbr, t["logo"].str().orEmpty())
    }

    /** Moneylines (extérieur, domicile) du premier bookmaker qui en donne une (ignore « Live Odds »). */
    fun parseOdds(text: String): Pair<Int, Int>? {
        val items = AppJson.parseToJsonElement(text).obj()?.get("items").arr().orEmpty()
        for (i in items) {
            val o = i.obj() ?: continue
            val a = o["awayTeamOdds"].obj()?.get("moneyLine").dbl()?.toInt()
            val h = o["homeTeamOdds"].obj()?.get("moneyLine").dbl()?.toInt()
            if (a != null && h != null) return a to h
        }
        return null
    }

    /** FPI : probabilité de victoire de l'équipe extérieure, en %. */
    fun parseFpiAway(text: String): Double? {
        val away = AppJson.parseToJsonElement(text).obj()?.get("awayTeam").obj() ?: return null
        return away["statistics"].arr().orEmpty()
            .firstOrNull { it.obj()?.get("name").str() == "gameProjection" }
            ?.obj()?.get("value").dbl()
    }

    /** Blessures des deux équipes en texte brut (contexte donné à l'IA). */
    fun parseInjuries(text: String): String {
        val blocks = AppJson.parseToJsonElement(text).obj()?.get("injuries").arr().orEmpty()
        return blocks.mapNotNull { b ->
            val team = b.obj()?.get("team").obj()?.get("displayName").str() ?: return@mapNotNull null
            val lines = b.obj()?.get("injuries").arr().orEmpty().mapNotNull { i ->
                val o = i.obj() ?: return@mapNotNull null
                val athlete = o["athlete"].obj()
                val name = athlete?.get("displayName").str() ?: return@mapNotNull null
                val pos = athlete?.get("position").obj()?.get("abbreviation").str()
                val status = o["status"].str() ?: "?"
                "- $name${pos?.let { " ($it)" }.orEmpty()} : $status"
            }
            if (lines.isEmpty()) "$team : aucune blessure déclarée" else "$team :\n" + lines.take(15).joinToString("\n")
        }.joinToString("\n")
    }
}
