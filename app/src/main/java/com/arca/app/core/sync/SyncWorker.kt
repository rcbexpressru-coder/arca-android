package com.arca.app.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.arca.app.ArcaApp

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        (applicationContext as ArcaApp).container.repository.refreshIndex()
        Result.success()
    }.getOrElse { if (runAttemptCount < 3) Result.retry() else Result.failure() }
}