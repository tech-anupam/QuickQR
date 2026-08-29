package dev.quickqr.anupam.core.model

data class ScanResult(
    val id: Long = 0,
    val rawValue: String,
    val qrType: QrType,
    val scannedAt: Long = System.currentTimeMillis(),
    val savedAsProject: Boolean = false
)
