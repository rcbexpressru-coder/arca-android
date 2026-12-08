package com.arca.app.data

import android.content.Context
import com.arca.app.core.db.*
import com.arca.app.core.provider.*
import kotlinx.coroutines.flow.Flow

class FileRepository(
    private val manager: StorageManager,
    private val fileDao: FileDao,
    private val transferDao: TransferDao
) {
    fun filesInRoot(): Flow<List<FileEntity>> = fileDao.inPath("/")
    fun recent(limit: Int = 12): Flow<List<FileEntity>> = fileDao.recent(limit)
    fun categoryTotals(): Flow<List<CategoryTotal>> = fileDao.categoryTotals()
    fun byCategory(cat: FileCategory): Flow<List<FileEntity>> = fileDao.byCategory(cat.name)
    fun search(text: String): Flow<List<FileEntity>> = fileDao.search(text)
    fun transfers(): Flow<List<TransferEntity>> = transferDao.all()
    suspend fun setStar(id: String, starred: Boolean) = fileDao.setStar(id, starred)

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
}

class AppContainer(context: Context) {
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
}
