package com.arca.app.data

import android.content.Context
import com.arca.app.core.crypto.VaultCipher
import com.arca.app.core.db.*
import com.arca.app.core.provider.*
import com.arca.app.core.security.SecureStore
import com.arca.app.core.transfer.TransferEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow

class FileRepository(
    private val manager: StorageManager,
    private val fileDao: FileDao,
    private val transferDao: TransferDao
) {
    fun filesInRoot(): Flow<List<FileEntity>> = fileDao.inPath("/")
    fun filesIn(path: String): Flow<List<FileEntity>> = fileDao.inPath(path)
    fun recent(limit: Int = 12): Flow<List<FileEntity>> = fileDao.recent(limit)
    fun categoryTotals(): Flow<List<CategoryTotal>> = fileDao.categoryTotals()
    fun byCategory(cat: FileCategory): Flow<List<FileEntity>> = fileDao.byCategory(cat.name)
    fun starred(): Flow<List<FileEntity>> = fileDao.starred()
    fun vaultFiles(): Flow<List<FileEntity>> = fileDao.vaultFiles()
    fun trashed(): Flow<List<FileEntity>> = fileDao.trashed()
    fun search(text: String): Flow<List<FileEntity>> = fileDao.search(text)
    fun transfers(): Flow<List<TransferEntity>> = transferDao.all()

    suspend fun setStar(id: String, starred: Boolean) = fileDao.setStar(id, starred)
    suspend fun trash(id: String) = fileDao.trash(id, System.currentTimeMillis())
    suspend fun restore(id: String) = fileDao.restore(id)
    suspend fun clearFinishedTransfers() = transferDao.clearFinished()

    /** Permanently removes trash older than 30 days, cloud side and locally. */
    suspend fun sweepTrash() {
        val cutoff = System.currentTimeMillis() - THIRTY_DAYS
        fileDao.expiredTrash(cutoff).forEach { row ->
            val providerId = runCatching { ProviderId.valueOf(row.providerId) }.getOrNull() ?: return@forEach
            runCatching {
                manager.get(providerId).delete(ProviderFileId(providerId, row.providerFileId), true)
            }
            fileDao.purge(row.id)
        }
    }

    suspend fun refreshIndex() {
        manager.connected.forEach { provider ->
            val page = runCatching {
                provider.listFolder(ProviderPath.root(provider.id), null)
            }.getOrNull() ?: return@forEach
            fileDao.clearProvider(provider.id.name)
            fileDao.upsert(page.items.map { it.toEntity() })
        }
    }

    private fun ProviderFile.toEntity() = FileEntity(
        id = "${id.provider.name}:${id.raw}",
        providerId = id.provider.name,
        providerFileId = id.raw,
        name = name,
        isFolder = isFolder,
        category = category.name,
        sizeBytes = sizeBytes,
        virtualPath = if (path.isRoot) "/" else path.display,
        modifiedAt = modifiedAt
    )

    private companion object { const val THIRTY_DAYS = 30L * 24 * 60 * 60 * 1000 }
}

class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val secureStore = SecureStore(context)
    val vaultCipher = VaultCipher(secureStore)

    val manager = StorageManager(
        listOf(
            LocalDemoProvider(),
            TelegramProvider(),
            DropboxProvider(),
            GoogleDriveProvider(),
            MegaProvider()
        )
    )

    private val db = ArcaDatabase.get(context)
    val repository = FileRepository(manager, db.fileDao(), db.transferDao())

    val transferEngine = TransferEngine(
        context = context,
        manager = manager,
        dao = db.transferDao(),
        onComplete = { repository.refreshIndex() }
    )
}