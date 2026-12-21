package com.lovehina13.nflpredictions

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lovehina13.nflpredictions.core.ClaudeClient
import com.lovehina13.nflpredictions.core.EspnClient
import com.lovehina13.nflpredictions.core.Repository
import com.lovehina13.nflpredictions.system.ApiKeyStore
import com.lovehina13.nflpredictions.system.FileStorage
import com.lovehina13.nflpredictions.system.ReminderScheduler
import com.lovehina13.nflpredictions.system.SyncWorker
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

class NflApp : Application() {
    val http: OkHttpClient by lazy { OkHttpClient() }
    val keys: ApiKeyStore by lazy { ApiKeyStore(this) }
    val scheduler: ReminderScheduler by lazy { ReminderScheduler(this) }

    val repository: Repository by lazy {
        Repository(
            espn = EspnClient(http),
            storage = FileStorage(File(filesDir, "data.json")),
            ai = { keys.load()?.let { ClaudeClient(it, http) } },
            todayText = {
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH))
            },
        )
    }

    override fun onCreate() {
        super.onCreate()
        // Mise à jour du calendrier (et des alarmes de rappel) deux fois par jour.
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "sync", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS).build(),
        )
    }
}
