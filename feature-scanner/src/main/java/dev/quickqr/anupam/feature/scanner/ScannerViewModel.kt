package dev.quickqr.anupam.feature.scanner

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ScannerUiState(
    val lastScannedValue: String? = null,
    val detectedType: QrType? = null,
    val isTorchOn: Boolean = false,
    val scanHistory: List<ScanResult> = emptyList(),
    val showResultSheet: Boolean = false
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = QuickQrDatabase.getInstance(application)
    private val repo = QrProjectRepository(database)

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState

    init {
        viewModelScope.launch {
            repo.scanHistory.collect { history ->
                _uiState.value = _uiState.value.copy(scanHistory = history)
            }
        }
    }

    fun onBarcodeDetected(rawValue: String) {
        if (_uiState.value.lastScannedValue == rawValue && _uiState.value.showResultSheet) return

        val type = detectQrType(rawValue)
        _uiState.value = _uiState.value.copy(
            lastScannedValue = rawValue,
            detectedType = type,
            showResultSheet = true
        )

        viewModelScope.launch {
            repo.saveScan(rawValue, type)
        }
    }

    fun toggleTorch() {
        _uiState.value = _uiState.value.copy(isTorchOn = !_uiState.value.isTorchOn)
    }

    fun dismissResult() {
        _uiState.value = _uiState.value.copy(showResultSheet = false)
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearScanHistory()
        }
    }

    private fun detectQrType(value: String): QrType {
        val trimmed = value.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> {
                when {
                    trimmed.contains("instagram.com", ignoreCase = true) -> QrType.INSTAGRAM
                    trimmed.contains("youtube.com", ignoreCase = true) || trimmed.contains("youtu.be", ignoreCase = true) -> QrType.YOUTUBE
                    trimmed.contains("t.me", ignoreCase = true) -> QrType.TELEGRAM
                    trimmed.contains("wa.me", ignoreCase = true) -> QrType.WHATSAPP
                    else -> QrType.URL
                }
            }
            trimmed.startsWith("WIFI:", ignoreCase = true) -> QrType.WIFI
            trimmed.startsWith("upi://", ignoreCase = true) -> QrType.UPI
            trimmed.startsWith("tel:", ignoreCase = true) -> QrType.PHONE
            trimmed.startsWith("smsto:", ignoreCase = true) -> QrType.SMS
            trimmed.startsWith("mailto:", ignoreCase = true) -> QrType.EMAIL
            trimmed.startsWith("geo:", ignoreCase = true) -> QrType.LOCATION
            trimmed.startsWith("BEGIN:VCARD", ignoreCase = true) -> QrType.VCARD
            trimmed.startsWith("BEGIN:VEVENT", ignoreCase = true) -> QrType.CALENDAR
            trimmed.startsWith("bitcoin:", ignoreCase = true) -> QrType.BITCOIN
            trimmed.all { it.isDigit() } -> QrType.PLAIN_NUMBER
            else -> QrType.TEXT
        }
    }
}
