package dev.quickqr.anupam.feature.trash

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.QrProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class TrashUiState(
    val deletedProjects: List<QrProject> = emptyList(),
    val isClearing: Boolean = false
)

class TrashViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(TrashUiState())
    val uiState: StateFlow<TrashUiState> = _uiState

    init {
        viewModelScope.launch {
            repo.deleted.collect { deleted ->
                _uiState.value = _uiState.value.copy(deletedProjects = deleted)
            }
        }
    }

    fun restore(project: QrProject) {
        viewModelScope.launch {
            repo.restore(project.id)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearing = true)
            repo.emptyTrash()
            _uiState.value = _uiState.value.copy(isClearing = false)
        }
    }
}
