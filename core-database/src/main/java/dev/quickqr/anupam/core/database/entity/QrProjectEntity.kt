package dev.quickqr.anupam.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "qr_projects")
data class QrProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val qrType: String,
    val encodedData: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val folderId: Long? = null,
    val templateId: String? = null,
    val thumbnailPath: String? = null,
    val canvasJson: String = "{}",
    val schemaVersion: Int = 1
)
