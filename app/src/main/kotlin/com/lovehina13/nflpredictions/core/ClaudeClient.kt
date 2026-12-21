package com.lovehina13.nflpredictions.core

import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class AiException(message: String) : Exception(message)

data class PredictionInput(
    val game: Game,
    val espn: Pct?,
    val fpi: Pct?,
    val injuries: String,
    val todayText: String,
)

/** Appel à l'API Anthropic (clé personnelle). */
open class ClaudeClient(
    private val apiKey: String,
    http: OkHttpClient,
    private val model: String = "claude-sonnet-5-5",
) {
    private val http = http.newBuilder().readTimeout(120, TimeUnit.SECONDS).callTimeout(150, TimeUnit.SECONDS).build()

    open suspend fun predict(input: PredictionInput): AiPrediction {
        val prompt = buildPrompt(input)
        val text = try {
            send(prompt, webSearch = true)
        } catch (e: AiException) {
            // La recherche web peut être indisponible : on réessaie sans elle.
            if (e.message?.startsWith("400") == true) send(prompt, webSearch = false) else throw e
        }
        return parseReply(text)
    }

    private suspend fun send(prompt: String, webSearch: Boolean): String = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", 2000)
            putJsonArray("messages") {
                add(buildJsonObject { put("role", "user"); put("content", prompt) })
            }
            if (webSearch) {
                putJsonArray("tools") {
                    add(buildJsonObject {
                        put("type", "web_search_20250305")
                        put("name", "web_search")
                        put("max_uses", 3)
                    })
                }
            }
        }
        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val raw = try {
            http.newCall(req).execute().use { r -> r.code to (r.body?.string().orEmpty()) }
        } catch (e: IOException) {
            throw AiException("Réseau : ${e.message}")
        }
        if (raw.first !in 200..299) throw AiException("${raw.first} ${errorMessage(raw.second)}")
        textOf(raw.second)
    }

    companion object {
        fun buildPrompt(i: PredictionInput): String {
            val g = i.game
            fun pct(p: Pct?) = p?.let { "${g.away.name} ${it.away} % - ${g.home.name} ${it.home} %" } ?: "indisponible"
            return """
Tu es un analyste NFL. Estime la probabilité de victoire de chaque équipe pour ce match, en t'appuyant sur l'actualité récente (utilise la recherche web si elle est disponible), les absences et blessures, la dynamique des équipes et leurs objectifs (qualification, classement, enjeux).

Match : ${g.away.name} (extérieur) à ${g.home.name} (domicile)
Date du jour : ${i.todayText}
Probabilité du marché (moneyline sans marge) : ${pct(i.espn)}
Probabilité FPI d'ESPN : ${pct(i.fpi)}
Blessures déclarées (rapport ESPN) :
${i.injuries.ifBlank { "non disponible" }}

Les probabilités du marché et du FPI sont ton point de départ, pas ta réponse : réévalue-les avec ce que tu sais de plus récent ou de mal pris en compte (blessures et absences de dernière minute, météo, dynamique, enjeux). Écarte-toi d'elles, y compris jusqu'à changer de favori, quand des éléments concrets le justifient ; sinon reste proche, sans t'en écarter pour le seul plaisir de te distinguer.

Réponds uniquement par un objet JSON, sans texte autour, de la forme :
{"away_pct": <entier 1-99, probabilité de victoire de ${g.away.name}>, "summary": "<2 à 4 phrases en français : contexte, absences clés, dynamique, enjeux, et pourquoi tu t'écartes ou non du marché>"}
""".trimIndent()
        }

        fun parseReply(text: String): AiPrediction {
            val s = text.indexOf('{')
            val e = text.lastIndexOf('}')
            if (s < 0 || e <= s) throw AiException("Réponse IA sans JSON")
            val o = AppJson.parseToJsonElement(text.substring(s, e + 1)).obj()
                ?: throw AiException("Réponse IA illisible")
            val pct = o["away_pct"].dbl()?.roundToInt() ?: throw AiException("Pourcentage IA manquant")
            val summary = o["summary"].str()?.trim().orEmpty()
            return AiPrediction(pct.coerceIn(1, 99), summary)
        }

        /** Concatène les blocs de texte d'une réponse Messages. */
        fun textOf(response: String): String {
            val blocks = AppJson.parseToJsonElement(response).obj()?.get("content").arr() ?: JsonArray(emptyList())
            return blocks.mapNotNull { b ->
                b.obj()?.takeIf { it["type"].str() == "text" }?.get("text").str()
            }.joinToString("\n")
        }

        fun errorMessage(response: String): String =
            runCatching { AppJson.parseToJsonElement(response).obj()?.get("error").obj()?.get("message").str() }
                .getOrNull() ?: response.take(200)
    }
}
