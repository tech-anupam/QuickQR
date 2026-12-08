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
    val allProjects: List<QrProject> = emptyList(),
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
                Triple(projects, folders, count)
            }.collect { (projects, folders, count) ->
                val selectedFolder = _uiState.value.selectedFolderId
                val filtered = if (selectedFolder == null) {
                    projects
                } else {
                    projects.filter { it.folderId == selectedFolder }
                }
                _uiState.value = _uiState.value.copy(
                    allProjects = projects,
                    projects = filtered,
                    folders = folders,
                    totalCount = count
                )
            }
        }
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch {
            repo.search(query).collect { _uiState.value = _uiState.value.copy(searchResults = it) }
        }
    }

    fun selectFolder(folderId: Long?) {
        val filtered = if (folderId == null) {
            _uiState.value.allProjects
        } else {
            _uiState.value.allProjects.filter { it.folderId == folderId }
        }
        _uiState.value = _uiState.value.copy(selectedFolderId = folderId, projects = filtered)
    }

    fun moveToFolder(project: QrProject, folderId: Long?) {
        viewModelScope.launch {
            repo.update(project.copy(folderId = folderId))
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

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            if (_uiState.value.selectedFolderId == folder.id) {
                selectFolder(null)
            }
            repo.deleteFolder(folder)
        }
    }

    fun folderCount(folderId: Long): Int {
        return _uiState.value.allProjects.count { it.folderId == folderId }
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
