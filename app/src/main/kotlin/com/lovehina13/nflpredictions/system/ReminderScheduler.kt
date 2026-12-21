package com.lovehina13.nflpredictions.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.lovehina13.nflpredictions.core.Game
import com.lovehina13.nflpredictions.core.Reminders

/** Programme une alarme par créneau de coup d'envoi, 4 h avant. */
class ReminderScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun canScheduleExact(): Boolean = alarms.canScheduleExactAlarms()

    fun reschedule(games: List<Game>, nowMs: Long = System.currentTimeMillis()) {
        val slots = Reminders.slots(games, nowMs)
        val wanted = slots.map { it.triggerMs.toString() }.toSet()
        // Annule les alarmes d'anciens créneaux (match décalé ou terminé).
        for (old in prefs.getStringSet(KEY, emptySet()).orEmpty() - wanted) {
            alarms.cancel(pending(old.toLong(), 0, emptyList()))
        }
        val weekOf = games.associate { it.id to it.week }
        for (s in slots) {
            val pi = pending(s.triggerMs, weekOf[s.gameIds.first()] ?: 0, s.gameIds)
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s.triggerMs, pi)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s.triggerMs, pi)
            }
        }
        prefs.edit().putStringSet(KEY, wanted).apply()
    }

    private fun pending(triggerMs: Long, week: Int, ids: List<String>): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_TRIGGER, triggerMs)
            .putExtra(ReminderReceiver.EXTRA_WEEK, week)
            .putExtra(ReminderReceiver.EXTRA_IDS, ids.joinToString(","))
        return PendingIntent.getBroadcast(
            context, (triggerMs / 60_000L).toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object { const val KEY = "triggers" }
}
