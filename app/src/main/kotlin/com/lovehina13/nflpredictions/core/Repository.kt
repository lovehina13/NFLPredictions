package com.lovehina13.nflpredictions.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable

/** Stockage d'un unique texte (fichier JSON sur le téléphone, mémoire dans les tests). */
interface Storage {
    fun read(): String?
    fun write(text: String)
}

@Serializable
data class AppData(
    val seasonYear: Int = 0,
    val currentWeek: Int = 0,
    val picks: Map<String, Side> = emptyMap(),
    val games: Map<Int, List<Game>> = emptyMap(),
    val bye: Map<Int, List<String>> = emptyMap(),
    val snapshots: Map<String, Snapshot> = emptyMap(),
) {
    val allGames: List<Game> get() = games.values.flatten()
}

data class RefreshReport(val refreshed: Int, val errors: List<String>)

/**
 * Calendrier, cotes, prédictions IA et pronostics.
 * Règle des cotes figées : le relevé d'un match n'est mis à jour que tant qu'il est « à venir ».
 */
class Repository(
    private val espn: EspnClient,
    private val storage: Storage,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ai: () -> ClaudeClient? = { null },
    private val todayText: () -> String = { java.time.LocalDate.now().toString() },
) {
    private val state = MutableStateFlow(load())
    val data: StateFlow<AppData> = state.asStateFlow()

    private fun load(): AppData =
        runCatching { storage.read()?.let { AppJson.decodeFromString<AppData>(it) } }.getOrNull() ?: AppData()

    private fun update(block: (AppData) -> AppData) {
        state.update(block)
        runCatching { storage.write(AppJson.encodeToString(AppData.serializer(), state.value)) }
    }

    /** Pronostic avant le match ; [allowFinished] autorise la saisie rétroactive sur un match terminé. */
    fun setPick(game: Game, side: Side?, allowFinished: Boolean = false) {
        val open = game.status == GameStatus.SCHEDULED || (allowFinished && game.status == GameStatus.FINAL)
        if (!open) return
        update { d -> d.copy(picks = if (side == null) d.picks - game.id else d.picks + (game.id to side)) }
    }

    /**
     * Détermine la semaine en cours : celle d'ESPN, ou la suivante quand tous ses matchs sont terminés
     * (ESPN ne bascule qu'après le mardi).
     */
    suspend fun loadCurrentWeek(): Int {
        val sb = espn.scoreboard(null, 0)
        val espnWeek = sb.weekNumber
        store(sb, espnWeek)
        val finished = sb.games.isNotEmpty() && sb.games.all { it.status == GameStatus.FINAL } && espnWeek < Weeks.last
        val current = if (finished) espnWeek + 1 else espnWeek
        update { it.copy(currentWeek = current) }
        updateSnapshots(espnWeek, sb.games)
        if (finished) loadWeek(current)
        return current
    }

    /**
     * Scores seuls (ESPN, ni cotes ni IA) des semaines ayant un match commencé mais pas terminé.
     * Se base sur le statut réel : prolongations et reports sont revérifiés jusqu'à la fin du match.
     * Passe à la semaine suivante quand la semaine en cours est terminée.
     */
    suspend fun updateScores() {
        val now = clock()
        val pending = state.value.games.filterValues { gs ->
            gs.any { it.kickoffMs <= now && it.status != GameStatus.FINAL }
        }.keys
        for (week in pending) store(espn.scoreboard(Weeks.byNumber(week), state.value.seasonYear), week)
        val current = state.value.games[state.value.currentWeek].orEmpty()
        if (current.isNotEmpty() && current.all { it.status == GameStatus.FINAL } && state.value.currentWeek < Weeks.last) {
            loadCurrentWeek()
        }
    }

    /** Recharge calendrier et scores d'une semaine, puis ses cotes si nécessaire (sans IA). */
    suspend fun loadWeek(week: Int) {
        if (state.value.seasonYear == 0) loadCurrentWeek()
        val sb = espn.scoreboard(Weeks.byNumber(week), state.value.seasonYear)
        store(sb, week)
        updateSnapshots(week, sb.games)
    }

    /** Bouton « Rafraîchir » : cotes ESPN, FPI et IA pour tous les matchs à venir de la semaine. */
    suspend fun refreshWeek(week: Int): RefreshReport = refresh(week) { true }

    /** Rappel T-4 h : mêmes opérations, limitées aux matchs d'un créneau. */
    suspend fun refreshSlot(week: Int, gameIds: Set<String>): RefreshReport = refresh(week) { it.id in gameIds }

    private suspend fun refresh(week: Int, wanted: (Game) -> Boolean): RefreshReport {
        loadWeek(week)
        val games = state.value.games[week].orEmpty().filter { it.status == GameStatus.SCHEDULED && wanted(it) }
        return refreshGames(games, ai())
    }

    private fun store(sb: Scoreboard, week: Int) = update { d ->
        d.copy(
            seasonYear = if (sb.seasonYear != 0) sb.seasonYear else d.seasonYear,
            games = d.games + (week to sb.games),
            bye = d.bye + (week to sb.bye),
        )
    }

    /**
     * Cotes ESPN et FPI, sans IA :
     * - semaine suivante : actualisées à chaque chargement ;
     * - semaine en cours et passées : seulement les matchs jamais relevés (les passés servent au bilan) ;
     * - au-delà de la semaine suivante : rien.
     * Jamais pendant un match : les cotes « live » sont ignorées.
     */
    private suspend fun updateSnapshots(week: Int, games: List<Game>) {
        val next = state.value.currentWeek + 1
        if (week > next) return
        val wanted = games.filter { g ->
            g.status != GameStatus.LIVE &&
                (g.id !in state.value.snapshots || (week == next && g.status == GameStatus.SCHEDULED))
        }
        refreshGames(wanted, client = null)
    }

    private suspend fun refreshGames(games: List<Game>, client: ClaudeClient?): RefreshReport {
        val errors = mutableListOf<String>()
        val gate = Semaphore(4)
        var count = 0
        coroutineScope {
            games.map { g ->
                async {
                    gate.withPermit {
                        try {
                            val snap = buildSnapshot(g, client)
                            update { d -> d.copy(snapshots = d.snapshots + (g.id to snap)) }
                            synchronized(errors) { count++ }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            synchronized(errors) { errors += "${g.away.abbr}@${g.home.abbr} : ${e.message}" }
                        }
                    }
                }
            }.forEach { it.await() }
        }
        return RefreshReport(count, errors)
    }

    private suspend fun buildSnapshot(g: Game, client: ClaudeClient?): Snapshot = coroutineScope {
        val old = state.value.snapshots[g.id]
        val odds = async { runCatching { espn.odds(g.id) }.getOrNull() }
        val fpi = async { runCatching { espn.fpiAway(g.id) }.getOrNull() }
        val o = odds.await()
        val f = fpi.await()
        if (o == null && f == null && old == null) throw java.io.IOException("cotes indisponibles")
        var snap = Snapshot(
            takenAtMs = clock(),
            mlAway = o?.first ?: old?.mlAway,
            mlHome = o?.second ?: old?.mlHome,
            fpiAway = f ?: old?.fpiAway,
            ai = old?.ai,
            aiError = null,
        )
        if (client != null) {
            try {
                val injuries = runCatching { espn.injuries(g.id) }.getOrDefault("")
                val p = client.predict(PredictionInput(g, snap.espn, snap.fpi, injuries, todayText()))
                snap = snap.copy(ai = p)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snap = snap.copy(aiError = e.message ?: "erreur IA")
            }
        }
        snap
    }
}
