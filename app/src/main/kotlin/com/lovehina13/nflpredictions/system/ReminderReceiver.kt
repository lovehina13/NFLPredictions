package com.lovehina13.nflpredictions.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.lovehina13.nflpredictions.NflApp

/** Reçoit l'alarme T-4 h et délègue le travail réseau à un Worker. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val trigger = intent.getLongExtra(EXTRA_TRIGGER, 0L)
        val data = Data.Builder()
            .putLong(EXTRA_TRIGGER, trigger)
            .putInt(EXTRA_WEEK, intent.getIntExtra(EXTRA_WEEK, 0))
            .putString(EXTRA_IDS, intent.getStringExtra(EXTRA_IDS).orEmpty())
            .build()
        val work = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(data)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("reminder-$trigger", ExistingWorkPolicy.REPLACE, work)
    }

    companion object {
        const val EXTRA_TRIGGER = "trigger"
        const val EXTRA_WEEK = "week"
        const val EXTRA_IDS = "ids"
    }
}

/** Reprogramme les alarmes après un redémarrage du téléphone. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as NflApp
        app.scheduler.reschedule(app.repository.data.value.allGames)
    }
}
