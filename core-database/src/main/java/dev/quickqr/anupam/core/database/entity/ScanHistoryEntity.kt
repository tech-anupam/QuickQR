package dev.quickqr.anupam.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawValue: String,
    val qrType: String,
    val scannedAt: Long = System.currentTimeMillis(),
    val savedAsProject: Boolean = false
)
