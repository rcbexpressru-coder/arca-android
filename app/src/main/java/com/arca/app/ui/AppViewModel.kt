package com.arca.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arca.app.core.crypto.VaultCipher
import com.arca.app.core.db.CategoryTotal
import com.arca.app.core.db.FileEntity
import com.arca.app.core.db.TransferEntity
import com.arca.app.core.provider.ProviderId
import com.arca.app.core.provider.StorageManager
import com.arca.app.core.transfer.TransferEngine
import com.arca.app.data.FileRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(
    val repo: FileRepository,
    val manager: StorageManager,
    val transfersEngine: TransferEngine,
    val vaultCipher: VaultCipher
) : ViewModel() {

    private val query = MutableStateFlow("")
    fun setQuery(value: String) { query.value = value }

    val root: StateFlow<List<FileEntity>> = repo.filesInRoot().eager()
    val recent: StateFlow<List<FileEntity>> = repo.recent().eager()
    val totals: StateFlow<List<CategoryTotal>> = repo.categoryTotals().eager()
    val transfers: StateFlow<List<TransferEntity>> = repo.transfers().eager()
    val starred: StateFlow<List<FileEntity>> = repo.starred().eager()
    val trash: StateFlow<List<FileEntity>> = repo.trashed().eager()
    val vaultFiles: StateFlow<List<FileEntity>> = repo.vaultFiles().eager()
    val searchResults: StateFlow<List<FileEntity>> = query
        .debounce(180)
        .flatMapLatest(repo::search)
        .eager()

    init { refresh() }

    fun star(id: String, value: Boolean) = viewModelScope.launch { repo.setStar(id, value) }
    fun trash(id: String) = viewModelScope.launch { repo.trash(id) }
    fun restore(id: String) = viewModelScope.launch { repo.restore(id) }
    fun clearFinishedTransfers() = viewModelScope.launch { repo.clearFinishedTransfers() }
    fun refresh() = viewModelScope.launch { repo.refreshIndex() }

    fun upload(file: PickedFile, provider: ProviderId) {
        transfersEngine.upload(file.uri, file.name, file.mime, file.size, provider)
    }

    fun connectedUploadTargets(): List<ProviderId> = manager.connected.map { it.id }

    private fun <T> Flow<List<T>>.eager(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    class Factory(
        private val repo: FileRepository,
        private val manager: StorageManager,
        private val transferEngine: TransferEngine,
        private val vaultCipher: VaultCipher
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AppViewModel(repo, manager, transferEngine, vaultCipher) as T
    }
}