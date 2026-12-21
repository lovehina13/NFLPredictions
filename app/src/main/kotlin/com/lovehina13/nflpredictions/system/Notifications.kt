package com.lovehina13.nflpredictions.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.Notification
import com.lovehina13.nflpredictions.MainActivity
import com.lovehina13.nflpredictions.R
import com.lovehina13.nflpredictions.core.Game
import com.lovehina13.nflpredictions.core.AppData
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Notifications {
    private const val CHANNEL = "reminders"

    fun canPost(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun post(context: Context, id: Int, title: String, lines: List<String>) {
        if (!canPost(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Rappels de pronostics", NotificationManager.IMPORTANCE_HIGH),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull().orEmpty())
            .setStyle(Notification.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }

    /** Texte du rappel : une ligne par match avec les trois pourcentages disponibles. */
    fun reminderLines(games: List<Game>, data: AppData): List<String> = games.map { g ->
        val s = data.snapshots[g.id]
        fun part(label: String, p: com.lovehina13.nflpredictions.core.Pct?) =
            if (p == null) null else "$label ${p.away}-${p.home}"
        val parts = listOfNotNull(part("ESPN", s?.espn), part("FPI", s?.fpi), part("IA", s?.aiPct))
        "${g.away.abbr} @ ${g.home.abbr}" + if (parts.isEmpty()) "" else " : " + parts.joinToString(" · ")
    }

    fun timeText(kickoffMs: Long): String =
        DateTimeFormatter.ofPattern("EEEE HH:mm", Locale.FRENCH)
            .format(Instant.ofEpochMilli(kickoffMs).atZone(ZoneId.systemDefault()))
}
