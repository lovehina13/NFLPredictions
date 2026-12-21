package com.lovehina13.nflpredictions.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lovehina13.nflpredictions.NflApp
import com.lovehina13.nflpredictions.core.Game
import com.lovehina13.nflpredictions.core.Side
import com.lovehina13.nflpredictions.core.Weeks
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val week: Int = 0,
    val currentWeek: Int = 0,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val message: String? = null,
    val showSettings: Boolean = false,
    /** Saisie rétroactive : permet de pronostiquer les matchs déjà joués. */
    val editPast: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val nfl = app as NflApp
    private val repo = nfl.repository

    val data = repo.data
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch { start() }
    }

    private suspend fun start() {
        val cached = repo.data.value.currentWeek
        if (cached > 0) _ui.update { it.copy(week = cached, currentWeek = cached) }
        try {
            val w = repo.loadCurrentWeek()
            _ui.update { it.copy(week = if (it.week == 0 || it.week == cached) w else it.week, currentWeek = w, loading = false) }
        } catch (e: Exception) {
            val w = if (cached > 0) cached else Weeks.first
            _ui.update { it.copy(week = if (it.week == 0) w else it.week, currentWeek = w, loading = false, message = "ESPN injoignable : ${e.message}") }
        }
        reschedule()
    }

    private fun reschedule() = nfl.scheduler.reschedule(repo.data.value.allGames)

    /** Au retour sur l'application puis toutes les 5 minutes : scores seulement (aucun appel à l'IA). */
    suspend fun updateScores() {
        try {
            repo.updateScores()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return // pas de réseau : nouvelle tentative au prochain passage
        }
        _ui.update { it.copy(currentWeek = repo.data.value.currentWeek) }
        reschedule()
    }

    fun goTo(week: Int) {
        val w = week.coerceIn(Weeks.first, Weeks.last)
        if (w == _ui.value.week) return
        _ui.update { it.copy(week = w, loading = true, message = null, editPast = false) }
        viewModelScope.launch {
            try {
                repo.loadWeek(w)
            } catch (e: Exception) {
                _ui.update { it.copy(message = "ESPN injoignable : ${e.message}") }
            }
            _ui.update { it.copy(loading = false) }
            reschedule()
        }
    }

    fun refresh() {
        if (_ui.value.refreshing) return
        val week = _ui.value.week
        _ui.update { it.copy(refreshing = true, message = null) }
        viewModelScope.launch {
            val msg = try {
                val r = repo.refreshWeek(week)
                when {
                    r.errors.isNotEmpty() -> r.errors.joinToString("\n")
                    nfl.keys.load() == null -> "Cotes mises à jour. Pas de clé API : l'analyse IA n'est pas calculée (Paramètres)."
                    else -> null
                }
            } catch (e: Exception) {
                "Rafraîchissement impossible : ${e.message}"
            }
            _ui.update { it.copy(refreshing = false, message = msg) }
            reschedule()
        }
    }

    fun pick(game: Game, side: Side) {
        val current = repo.data.value.picks[game.id]
        repo.setPick(game, if (current == side) null else side, allowFinished = _ui.value.editPast)
    }

    fun toggleEditPast() = _ui.update { it.copy(editPast = !it.editPast) }
    fun dismissMessage() = _ui.update { it.copy(message = null) }
    fun openSettings(open: Boolean) = _ui.update { it.copy(showSettings = open) }
}
