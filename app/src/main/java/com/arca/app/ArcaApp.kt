package com.arca.app

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.arca.app.core.sync.SyncWorker
import com.arca.app.core.sync.TrashSweeper
import com.arca.app.data.AppContainer
import java.util.concurrent.TimeUnit

class ArcaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        scheduleBackgroundWork()
    }

    private fun scheduleBackgroundWork() {
        val manager = WorkManager.getInstance(this)

        manager.enqueueUniquePeriodicWork(
            "arca_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
        )

        manager.enqueueUniquePeriodicWork(
            "arca_trash",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<TrashSweeper>(1, TimeUnit.DAYS).build()
        )
    }
}