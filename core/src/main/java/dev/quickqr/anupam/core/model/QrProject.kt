package dev.quickqr.anupam.core.model

data class QrProject(
    val id: Long = 0,
    val name: String,
    val qrType: QrType,
    val encodedData: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val folderId: Long? = null,
    val folderName: String? = null,
    val templateId: String? = null,
    val thumbnailPath: String? = null,
    val qrSettings: QrSettings = QrSettings(),
    val canvasSettings: CanvasSettings = CanvasSettings(),
    val elements: List<CanvasElement> = listOf(CanvasElement.QrElement()),
    val schemaVersion: Int = 2
)
