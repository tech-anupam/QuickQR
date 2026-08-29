package dev.quickqr.anupam.core.database.repository

import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.mapper.toEntity
import dev.quickqr.anupam.core.database.mapper.toModel
import dev.quickqr.anupam.core.model.Folder
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.ScanResult
import dev.quickqr.anupam.core.database.entity.FolderEntity
import dev.quickqr.anupam.core.database.entity.ScanHistoryEntity
import dev.quickqr.anupam.core.model.QrType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QrProjectRepository(private val db: QuickQrDatabase) {

    val allActive: Flow<List<QrProject>> =
        db.qrProjectDao().getAllActive().map { it.map { e -> e.toModel() } }

    val favorites: Flow<List<QrProject>> =
        db.qrProjectDao().getFavorites().map { it.map { e -> e.toModel() } }

    val deleted: Flow<List<QrProject>> =
        db.qrProjectDao().getDeleted().map { it.map { e -> e.toModel() } }

    val recent: Flow<List<QrProject>> =
        db.qrProjectDao().getRecent().map { it.map { e -> e.toModel() } }

    val count: Flow<Int> = db.qrProjectDao().countActive()

    val folders: Flow<List<Folder>> =
        db.folderDao().getAll().map { it.map { f -> Folder(f.id, f.name, f.createdAt) } }

    val scanHistory: Flow<List<ScanResult>> =
        db.scanHistoryDao().getAll().map {
            it.map { s ->
                ScanResult(
                    id = s.id,
                    rawValue = s.rawValue,
                    qrType = runCatching { QrType.valueOf(s.qrType) }.getOrElse { QrType.CUSTOM },
                    scannedAt = s.scannedAt,
                    savedAsProject = s.savedAsProject
                )
            }
        }

    suspend fun save(project: QrProject): Long = db.qrProjectDao().insert(project.toEntity())

    suspend fun update(project: QrProject) =
        db.qrProjectDao().update(project.copy(updatedAt = System.currentTimeMillis()).toEntity())

    suspend fun getById(id: Long): QrProject? = db.qrProjectDao().getById(id)?.toModel()

    fun search(query: String): Flow<List<QrProject>> =
        db.qrProjectDao().search(query).map { it.map { e -> e.toModel() } }

    fun getByFolder(folderId: Long): Flow<List<QrProject>> =
        db.qrProjectDao().getByFolder(folderId).map { it.map { e -> e.toModel() } }

    suspend fun toggleFavorite(id: Long, current: Boolean) =
        db.qrProjectDao().setFavorite(id, !current)

    suspend fun softDelete(id: Long) = db.qrProjectDao().softDelete(id)

    suspend fun restore(id: Long) = db.qrProjectDao().restore(id)

    suspend fun emptyTrash() = db.qrProjectDao().emptyTrash()

    suspend fun createFolder(name: String): Long =
        db.folderDao().insert(FolderEntity(name = name))

    suspend fun deleteFolder(folder: Folder) =
        db.folderDao().delete(FolderEntity(folder.id, folder.name, folder.createdAt))

    suspend fun saveScan(rawValue: String, qrType: QrType) =
        db.scanHistoryDao().insert(ScanHistoryEntity(rawValue = rawValue, qrType = qrType.name))

    suspend fun clearScanHistory() = db.scanHistoryDao().clearAll()

    suspend fun duplicate(project: QrProject): Long {
        val copy = project.copy(
            id = 0,
            name = "${project.name} Copy",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            thumbnailPath = null
        )
        return save(copy)
    }
}
