package com.arca.app.core.provider

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import java.io.File

enum class FileCategory { DOCUMENT, IMAGE, VIDEO, AUDIO, ARCHIVE, APK, OTHER }

data class Capabilities(
    val realFolders: Boolean,
    val renameInPlace: Boolean,
    val serverSearch: Boolean,
    val maxFileBytes: Long,
    val nativeEncryption: Boolean
)

data class AccountInfo(
    val displayName: String,
    val email: String?,
    val usedBytes: Long,
    val quotaBytes: Long // -1 = effectively unlimited
)

data class Quota(val usedBytes: Long, val totalBytes: Long)

data class ProviderPath(val provider: ProviderId, val segments: List<String>) {
    val isRoot: Boolean get() = segments.isEmpty()
    fun child(name: String): ProviderPath = copy(segments = segments + name)
    val display: String get() = "/" + segments.joinToString("/")

    companion object {
        fun root(p: ProviderId): ProviderPath = ProviderPath(p, emptyList())
    }
}

data class ProviderFileId(val provider: ProviderId, val raw: String)

data class ProviderFile(
    val id: ProviderFileId,
    val name: String,
    val isFolder: Boolean,
    val sizeBytes: Long,
    val mime: String?,
    val category: FileCategory,
    val modifiedAt: Long,
    val path: ProviderPath
)

data class FolderPage(val items: List<ProviderFile>, val nextPageToken: String? = null)

data class UploadMeta(val name: String, val mime: String?, val sizeBytes: Long)

sealed interface AuthResult {
    data object Success : AuthResult
    data class NeedsUserStep(val kind: String) : AuthResult
    data class Failed(val reason: String) : AuthResult
}

sealed interface TransferEvent {
    data class Progress(val bytesDone: Long, val bytesTotal: Long) : TransferEvent
    data class Done(val fileId: ProviderFileId) : TransferEvent
    data class Failed(val reason: String, val retryable: Boolean) : TransferEvent
}

fun categoryFor(name: String): FileCategory {
    return when (name.substringAfterLast('.', "").lowercase()) {
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf", "odt" -> FileCategory.DOCUMENT
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg" -> FileCategory.IMAGE
        "mp4", "mkv", "mov", "avi", "webm", "m4v", "3gp" -> FileCategory.VIDEO
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus" -> FileCategory.AUDIO
        "zip", "rar", "7z", "tar", "gz", "bz2" -> FileCategory.ARCHIVE
        "apk", "apks", "xapk" -> FileCategory.APK
        else -> FileCategory.OTHER
    }
}

/**
 * Every cloud backend implements exactly this. The UI never talks to a provider directly.
 * Adding a new cloud = one new class.
 */
interface StorageProvider {
    val id: ProviderId
    val displayName: String
    val capabilities: Capabilities

    fun isConnected(): Boolean
    fun account(): AccountInfo?

    suspend fun authenticate(activity: Activity): AuthResult
    suspend fun disconnect()

    suspend fun listFolder(path: ProviderPath, pageToken: String?): FolderPage
    suspend fun createFolder(path: ProviderPath, name: String): ProviderFile
    suspend fun rename(fileId: ProviderFileId, newName: String): ProviderFile
    suspend fun move(fileId: ProviderFileId, toPath: ProviderPath): ProviderFile
    suspend fun delete(fileId: ProviderFileId, permanent: Boolean)

    fun upload(localName: String, bytes: ByteArray, toPath: ProviderPath, meta: UploadMeta): Flow<TransferEvent>
    fun download(fileId: ProviderFileId, toLocal: File): Flow<TransferEvent>

    suspend fun getQuota(): Quota
}

/** Registry of every provider plus helpers that fan out across them. */
class StorageManager(providers: List<StorageProvider>) {
    private val byId: Map<ProviderId, StorageProvider> = providers.associateBy { it.id }

    val all: List<StorageProvider> get() = byId.values.toList()
    val connected: List<StorageProvider> get() = all.filter { it.isConnected() }

    fun get(id: ProviderId): StorageProvider =
        byId[id] ?: error("No provider registered for $id")
}
