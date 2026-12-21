package com.lovehina13.nflpredictions.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lovehina13.nflpredictions.NflApp
import com.lovehina13.nflpredictions.core.Reminders
import com.lovehina13.nflpredictions.core.Weeks

/** T-4 h : relève les cotes et l'IA des matchs du créneau, puis notifie. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as NflApp
        val week = inputData.getInt(ReminderReceiver.EXTRA_WEEK, 0)
        val ids = inputData.getString(ReminderReceiver.EXTRA_IDS).orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        val kickoff = inputData.getLong(ReminderReceiver.EXTRA_TRIGGER, 0L) + Reminders.LEAD_MS
        var failure: String? = null
        try {
            val report = app.repository.refreshSlot(week, ids)
            if (report.errors.isNotEmpty()) failure = "Relevé incomplet"
        } catch (e: Exception) {
            failure = "Relevé impossible (réseau ?) : dernières cotes connues"
        }
        val data = app.repository.data.value
        val games = data.games[week].orEmpty().filter { it.id in ids }
        if (games.isNotEmpty()) {
            val n = games.size
            val title = "Pronostics : $n match${if (n > 1) "s" else ""} ${Notifications.timeText(kickoff)}"
            val lines = Notifications.reminderLines(games, data) + listOfNotNull(failure)
            Notifications.post(applicationContext, kickoff.toInt(), title, lines)
        }
        app.scheduler.reschedule(data.allGames)
        return Result.success()
    }
}

/** Mise à jour périodique du calendrier : prend en compte les matchs décalés et reprogramme les alarmes. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as NflApp
        return try {
            val week = app.repository.loadCurrentWeek()
            if (week < Weeks.last) app.repository.loadWeek(week + 1)
            app.scheduler.reschedule(app.repository.data.value.allGames)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
