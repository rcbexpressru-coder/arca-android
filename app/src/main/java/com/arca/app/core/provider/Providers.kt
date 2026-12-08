package com.arca.app.core.provider

import android.app.Activity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Fully working in-memory provider. Seeds sample files so every screen has real
 * content before any cloud is connected, and proves the StorageProvider contract.
 */
class LocalDemoProvider : StorageProvider {
    override val id = ProviderId.LOCAL
    override val displayName = "Demo library"
    override val capabilities = Capabilities(
        realFolders = true, renameInPlace = true, serverSearch = true,
        maxFileBytes = Long.MAX_VALUE, nativeEncryption = false
    )

    private val files = linkedMapOf<String, ProviderFile>()
    private var connected = true

    init {
        val samples = listOf(
            Triple("Invoices", true, 0L),
            Triple("Photos", true, 0L),
            Triple("Annual report 2026.pdf", false, 4_200_000L),
            Triple("Beach sunset.jpg", false, 3_100_000L),
            Triple("Product demo.mp4", false, 88_400_000L),
            Triple("Podcast episode 12.mp3", false, 42_000_000L),
            Triple("Design assets.zip", false, 210_000_000L),
            Triple("Arca build.apk", false, 31_500_000L),
            Triple("Meeting notes.md", false, 12_000L),
            Triple("Passport scan.png", false, 1_800_000L)
        )
        samples.forEachIndexed { i, (name, folder, size) ->
            val raw = "local-$i"
            files[raw] = ProviderFile(
                id = ProviderFileId(id, raw),
                name = name,
                isFolder = folder,
                sizeBytes = size,
                mime = null,
                category = if (folder) FileCategory.OTHER else categoryFor(name),
                modifiedAt = System.currentTimeMillis() - i * 3_600_000L,
                path = ProviderPath.root(id)
            )
        }
    }

    override fun isConnected() = connected
    override fun account() = AccountInfo("Demo library", null, files.values.sumOf { it.sizeBytes }, -1)

    override suspend fun authenticate(activity: Activity): AuthResult = AuthResult.Success
    override suspend fun disconnect() { connected = false }

    override suspend fun listFolder(path: ProviderPath, pageToken: String?) =
        FolderPage(files.values.filter { it.path.segments == path.segments })

    override suspend fun createFolder(path: ProviderPath, name: String): ProviderFile {
        val raw = "local-${System.nanoTime()}"
        val f = ProviderFile(ProviderFileId(id, raw), name, true, 0, null,
            FileCategory.OTHER, System.currentTimeMillis(), path)
        files[raw] = f
        return f
    }

    override suspend fun rename(fileId: ProviderFileId, newName: String): ProviderFile {
        val cur = files.getValue(fileId.raw)
        val upd = cur.copy(name = newName, category = if (cur.isFolder) cur.category else categoryFor(newName))
        files[fileId.raw] = upd
        return upd
    }

    override suspend fun move(fileId: ProviderFileId, toPath: ProviderPath): ProviderFile {
        val upd = files.getValue(fileId.raw).copy(path = toPath)
        files[fileId.raw] = upd
        return upd
    }

    override suspend fun delete(fileId: ProviderFileId, permanent: Boolean) {
        files.remove(fileId.raw)
    }

    override fun upload(localName: String, bytes: ByteArray, toPath: ProviderPath, meta: UploadMeta)
        : Flow<TransferEvent> = flow {
        val total = meta.sizeBytes.coerceAtLeast(1)
        var done = 0L
        while (done < total) {
            delay(120)
            done = (done + total / 8 + 1).coerceAtMost(total)
            emit(TransferEvent.Progress(done, total))
        }
        val raw = "local-${System.nanoTime()}"
        files[raw] = ProviderFile(ProviderFileId(id, raw), meta.name, false, meta.sizeBytes,
            meta.mime, categoryFor(meta.name), System.currentTimeMillis(), toPath)
        emit(TransferEvent.Done(ProviderFileId(id, raw)))
    }

    override fun download(fileId: ProviderFileId, toLocal: File): Flow<TransferEvent> = flow {
        val total = files[fileId.raw]?.sizeBytes ?: 0L
        emit(TransferEvent.Progress(total, total))
        emit(TransferEvent.Done(fileId))
    }

    override suspend fun getQuota() = Quota(files.values.sumOf { it.sizeBytes }, Long.MAX_VALUE)
}

/**
 * Shared base for clouds that are registered but not wired yet.
 * They show as "Not connected" on the Accounts screen and never crash the app.
 */
abstract class PendingCloudProvider(
    final override val id: ProviderId,
    final override val capabilities: Capabilities,
    private val authKind: String,
    private val freeQuotaBytes: Long
) : StorageProvider {
    override val displayName: String get() = id.label
    override fun isConnected() = false
    override fun account(): AccountInfo? = null
    override suspend fun authenticate(activity: Activity): AuthResult = AuthResult.NeedsUserStep(authKind)
    override suspend fun disconnect() {}
    override suspend fun listFolder(path: ProviderPath, pageToken: String?) = FolderPage(emptyList())
    override suspend fun createFolder(path: ProviderPath, name: String): ProviderFile = notReady()
    override suspend fun rename(fileId: ProviderFileId, newName: String): ProviderFile = notReady()
    override suspend fun move(fileId: ProviderFileId, toPath: ProviderPath): ProviderFile = notReady()
    override suspend fun delete(fileId: ProviderFileId, permanent: Boolean) {}
    override fun upload(localName: String, bytes: ByteArray, toPath: ProviderPath, meta: UploadMeta)
        : Flow<TransferEvent> = flow { emit(TransferEvent.Failed("${id.label} is not connected yet", false)) }
    override fun download(fileId: ProviderFileId, toLocal: File): Flow<TransferEvent> =
        flow { emit(TransferEvent.Failed("${id.label} is not connected yet", false)) }
    override suspend fun getQuota() = Quota(0, freeQuotaBytes)

    private fun notReady(): Nothing = error("${id.label} provider is not implemented yet")
}

class TelegramProvider : PendingCloudProvider(
    ProviderId.TELEGRAM,
    Capabilities(false, true, false, 2_000_000_000L, false),
    "phone", -1
)

class DropboxProvider : PendingCloudProvider(
    ProviderId.DROPBOX,
    Capabilities(true, true, true, 350_000_000_000L, false),
    "oauth", 2_147_483_648L
)

class GoogleDriveProvider : PendingCloudProvider(
    ProviderId.GDRIVE,
    Capabilities(true, true, true, 5_000_000_000_000L, false),
    "oauth", 16_106_127_360L
)

class MegaProvider : PendingCloudProvider(
    ProviderId.MEGA,
    Capabilities(true, true, true, Long.MAX_VALUE, true),
    "login", 21_474_836_480L
)
