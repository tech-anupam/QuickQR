package dev.quickqr.anupam.feature.create

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.qr.QrTypeEncoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class CreateUiState(
    val step: Int = 0,
    val selectedType: QrType? = null,
    val fields: Map<String, String> = emptyMap(),
    val error: String? = null,
    val isLoading: Boolean = false
)

class CreateViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState

    fun selectType(type: QrType) {
        _uiState.value = _uiState.value.copy(selectedType = type, step = 1, fields = emptyMap(), error = null)
    }

    fun updateField(key: String, value: String) {
        _uiState.value = _uiState.value.copy(
            fields = _uiState.value.fields + (key to value),
            error = null
        )
    }

    fun back() {
        if (_uiState.value.step > 0) {
            _uiState.value = _uiState.value.copy(step = _uiState.value.step - 1)
        }
    }

    fun createProject(onCreated: (Long) -> Unit) {
        val type = _uiState.value.selectedType ?: return
        val fields = _uiState.value.fields
        val encodedData = QrTypeEncoder.encode(type, fields)

        if (encodedData.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Please fill in the required fields.")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val project = QrProject(
                name = QrTypeEncoder.defaultProjectName(type),
                qrType = type,
                encodedData = encodedData
            )
            val id = repo.save(project)
            _uiState.value = _uiState.value.copy(isLoading = false)
            onCreated(id)
        }
    }
}
