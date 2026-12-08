package com.arca.app.core.transfer

import android.content.Context
import android.net.Uri
import com.arca.app.core.db.TransferDao
import com.arca.app.core.db.TransferEntity
import com.arca.app.core.provider.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class TransferEngine(
    private val context: Context,
    private val manager: StorageManager,
    private val dao: TransferDao,
    private val onComplete: suspend () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun upload(uri: Uri, name: String, mime: String?, size: Long, providerId: ProviderId) {
        val id = UUID.randomUUID().toString()
        scope.launch {
            dao.upsert(row(id, providerId, name, "UPLOAD", "QUEUED", 0, size))
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@launch fail(id, providerId, name, "UPLOAD", "Cannot read selected file", size)
            manager.get(providerId).upload(name, bytes, ProviderPath.root(providerId), UploadMeta(name, mime, size))
                .collect { event ->
                    when (event) {
                        is TransferEvent.Progress -> dao.upsert(row(id, providerId, name, "UPLOAD", "RUNNING", event.bytesDone, event.bytesTotal))
                        is TransferEvent.Done -> { dao.upsert(row(id, providerId, name, "UPLOAD", "DONE", size, size)); onComplete() }
                        is TransferEvent.Failed -> fail(id, providerId, name, "UPLOAD", event.reason, size)
                    }
                }
        }
    }

    fun download(fileId: ProviderFileId, name: String, size: Long, output: File) {
        val id = UUID.randomUUID().toString()
        scope.launch {
            dao.upsert(row(id, fileId.provider, name, "DOWNLOAD", "QUEUED", 0, size))
            manager.get(fileId.provider).download(fileId, output).collect { event ->
                when (event) {
                    is TransferEvent.Progress -> dao.upsert(row(id, fileId.provider, name, "DOWNLOAD", "RUNNING", event.bytesDone, event.bytesTotal))
                    is TransferEvent.Done -> dao.upsert(row(id, fileId.provider, name, "DOWNLOAD", "DONE", size, size))
                    is TransferEvent.Failed -> fail(id, fileId.provider, name, "DOWNLOAD", event.reason, size)
                }
            }
        }
    }

    private suspend fun fail(id: String, provider: ProviderId, name: String, direction: String, error: String, size: Long) {
        dao.upsert(row(id, provider, name, direction, "FAILED", 0, size, error))
    }

    private fun row(id: String, provider: ProviderId, name: String, direction: String, state: String,
                    done: Long, total: Long, error: String? = null) = TransferEntity(
        id, provider.name, name, direction, state, done, total, error, System.currentTimeMillis()
    )
}
