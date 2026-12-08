package dev.quickqr.anupam.core.database.mapper

import dev.quickqr.anupam.core.database.entity.QrProjectEntity
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.CanvasSettings
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.model.QrType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

@Serializable
private data class ProjectJson(
    val qrSettings: QrSettings = QrSettings(),
    val canvasSettings: CanvasSettings = CanvasSettings(),
    val elements: List<CanvasElement> = listOf(CanvasElement.QrElement())
)

fun QrProjectEntity.toModel(folderName: String? = null): QrProject {
    val parsed = runCatching { json.decodeFromString<ProjectJson>(canvasJson) }.getOrElse { ProjectJson() }
    return QrProject(
        id = id,
        name = name,
        qrType = runCatching { QrType.valueOf(qrType) }.getOrElse { QrType.CUSTOM },
        encodedData = encodedData,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isFavorite = isFavorite,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        folderId = folderId,
        folderName = folderName,
        templateId = templateId,
        thumbnailPath = thumbnailPath,
        qrSettings = parsed.qrSettings,
        canvasSettings = parsed.canvasSettings,
        elements = parsed.elements,
        schemaVersion = schemaVersion
    )
}

fun QrProject.toEntity(): QrProjectEntity {
    val projectJson = ProjectJson(
        qrSettings = qrSettings,
        canvasSettings = canvasSettings,
        elements = elements
    )
    return QrProjectEntity(
        id = id,
        name = name,
        qrType = qrType.name,
        encodedData = encodedData,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isFavorite = isFavorite,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        folderId = folderId,
        templateId = templateId,
        thumbnailPath = thumbnailPath,
        canvasJson = json.encodeToString(projectJson),
        schemaVersion = schemaVersion
    )
}
