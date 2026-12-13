package com.italiatv.app.playlist

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.italiatv.app.database.ChannelRepository
import com.italiatv.app.epg.EpgRepository
import java.io.IOException
import java.util.concurrent.TimeUnit

class PlaylistUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        ChannelRepository(applicationContext).refresh()
        val epg = EpgRepository(applicationContext)
        if (epg.isStale()) epg.refresh()
        Result.success()
    } catch (e: IOException) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }

    companion object {
        /** Programma l'aggiornamento ogni [hours] ore; con 0 lo disattiva. */
        fun schedule(context: Context, hours: Int) {
            if (hours == 0) {
                WorkManager.getInstance(context).cancelUniqueWork("playlist")
                return
            }
            val request = PeriodicWorkRequestBuilder<PlaylistUpdateWorker>(hours.toLong(), TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("playlist", ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
