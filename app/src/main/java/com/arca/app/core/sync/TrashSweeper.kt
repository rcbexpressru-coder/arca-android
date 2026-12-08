package com.arca.app.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.arca.app.ArcaApp

/** Permanently deletes anything that has been in the trash for more than 30 days. */
class TrashSweeper(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        (applicationContext as ArcaApp).container.repository.sweepTrash()
        Result.success()
    }.getOrElse { Result.failure() }
}