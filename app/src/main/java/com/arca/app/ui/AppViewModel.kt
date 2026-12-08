package com.arca.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arca.app.core.db.CategoryTotal
import com.arca.app.core.db.FileEntity
import com.arca.app.core.db.TransferEntity
import com.arca.app.core.provider.StorageManager
import com.arca.app.data.FileRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(
    val repo: FileRepository,
    val manager: StorageManager
) : ViewModel() {

    private val query = MutableStateFlow("")
    fun setQuery(q: String) { query.value = q }

    val root: StateFlow<List<FileEntity>> = repo.filesInRoot().eager()
    val recent: StateFlow<List<FileEntity>> = repo.recent().eager()
    val totals: StateFlow<List<CategoryTotal>> = repo.categoryTotals().eager()
    val transfers: StateFlow<List<TransferEntity>> = repo.transfers().eager()
    val searchResults: StateFlow<List<FileEntity>> = query
        .flatMapLatest { repo.search(it) }
        .eager()

    init { viewModelScope.launch { repo.refreshIndex() } }

    fun star(id: String, v: Boolean) = viewModelScope.launch { repo.setStar(id, v) }
    fun refresh() = viewModelScope.launch { repo.refreshIndex() }

    private fun <T> Flow<List<T>>.eager(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    class Factory(
        private val repo: FileRepository,
        private val manager: StorageManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AppViewModel(repo, manager) as T
    }
}
