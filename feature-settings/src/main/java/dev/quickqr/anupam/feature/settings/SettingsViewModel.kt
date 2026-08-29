package dev.quickqr.anupam.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SettingsUiState(
    val themeMode: String = "SYSTEM",
    val defaultExportFormat: String = "PNG",
    val highErrorCorrectionDefault: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = SettingsPreferences(application)

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            themeMode = preferences.themeMode,
            defaultExportFormat = preferences.defaultExportFormat,
            highErrorCorrectionDefault = preferences.highErrorCorrectionDefault
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState

    fun setThemeMode(mode: String) {
        preferences.themeMode = mode
        _uiState.value = _uiState.value.copy(themeMode = mode)
    }

    fun setDefaultExportFormat(format: String) {
        preferences.defaultExportFormat = format
        _uiState.value = _uiState.value.copy(defaultExportFormat = format)
    }

    fun setHighErrorCorrectionDefault(enabled: Boolean) {
        preferences.highErrorCorrectionDefault = enabled
        _uiState.value = _uiState.value.copy(highErrorCorrectionDefault = enabled)
    }
}
