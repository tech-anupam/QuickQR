package dev.quickqr.anupam.feature.myqr

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.Folder
import dev.quickqr.anupam.core.model.QrProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class SortOrder { UPDATED, CREATED, NAME }
enum class ViewMode { GRID, LIST }

data class MyQrUiState(
    val projects: List<QrProject> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<QrProject> = emptyList(),
    val selectedFolderId: Long? = null,
    val sortOrder: SortOrder = SortOrder.UPDATED,
    val viewMode: ViewMode = ViewMode.GRID,
    val totalCount: Int = 0
)

class MyQrViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(MyQrUiState())
    val uiState: StateFlow<MyQrUiState> = _uiState

    init {
        viewModelScope.launch {
            combine(repo.allActive, repo.folders, repo.count) { projects, folders, count ->
                _uiState.value.copy(projects = projects, folders = folders, totalCount = count)
            }.collect { _uiState.value = it }
        }
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) { _uiState.value = _uiState.value.copy(searchResults = emptyList()); return }
        viewModelScope.launch {
            repo.search(query).collect { _uiState.value = _uiState.value.copy(searchResults = it) }
        }
    }

    fun selectFolder(folderId: Long?) {
        _uiState.value = _uiState.value.copy(selectedFolderId = folderId)
        if (folderId == null) return
        viewModelScope.launch {
            repo.getByFolder(folderId).collect { projects ->
                _uiState.value = _uiState.value.copy(projects = projects)
            }
        }
    }

    fun setSortOrder(order: SortOrder) {
        _uiState.value = _uiState.value.copy(sortOrder = order)
    }

    fun setViewMode(mode: ViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    fun toggleFavorite(project: QrProject) {
        viewModelScope.launch { repo.toggleFavorite(project.id, project.isFavorite) }
    }

    fun deleteProject(project: QrProject) {
        viewModelScope.launch { repo.softDelete(project.id) }
    }

    fun duplicateProject(project: QrProject) {
        viewModelScope.launch { repo.duplicate(project) }
    }

    fun createFolder(name: String) {
        viewModelScope.launch { repo.createFolder(name) }
    }

    fun displayedProjects(): List<QrProject> {
        val base = if (_uiState.value.searchQuery.isNotBlank()) _uiState.value.searchResults else _uiState.value.projects
        return when (_uiState.value.sortOrder) {
            SortOrder.UPDATED -> base.sortedByDescending { it.updatedAt }
            SortOrder.CREATED -> base.sortedByDescending { it.createdAt }
            SortOrder.NAME -> base.sortedBy { it.name }
        }
    }
}
