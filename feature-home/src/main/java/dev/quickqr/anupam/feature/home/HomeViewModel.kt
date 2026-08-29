package dev.quickqr.anupam.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.QrProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class HomeUiState(
    val recent: List<QrProject> = emptyList(),
    val favorites: List<QrProject> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<QrProject> = emptyList(),
    val totalCount: Int = 0
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        viewModelScope.launch {
            combine(repo.recent, repo.favorites, repo.count) { recent, favs, count ->
                _uiState.value.copy(recent = recent, favorites = favs, totalCount = count)
            }.collect { _uiState.value = it }
        }
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch {
            repo.search(query).collect { results ->
                _uiState.value = _uiState.value.copy(searchResults = results)
            }
        }
    }

    fun toggleFavorite(project: QrProject) {
        viewModelScope.launch { repo.toggleFavorite(project.id, project.isFavorite) }
    }

    fun deleteProject(project: QrProject) {
        viewModelScope.launch { repo.softDelete(project.id) }
    }
}
