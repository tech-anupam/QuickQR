package dev.quickqr.anupam.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.quickqr.anupam.core.database.entity.QrProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QrProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: QrProjectEntity): Long

    @Update
    suspend fun update(project: QrProjectEntity)

    @Delete
    suspend fun delete(project: QrProjectEntity)

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun getAllActive(): Flow<List<QrProjectEntity>>

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 0 AND isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavorites(): Flow<List<QrProjectEntity>>

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeleted(): Flow<List<QrProjectEntity>>

    @Query("SELECT * FROM qr_projects WHERE id = :id")
    suspend fun getById(id: Long): QrProjectEntity?

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 0 AND (name LIKE '%' || :q || '%' OR qrType LIKE '%' || :q || '%' OR encodedData LIKE '%' || :q || '%') ORDER BY updatedAt DESC")
    fun search(q: String): Flow<List<QrProjectEntity>>

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 0 AND folderId = :folderId ORDER BY updatedAt DESC")
    fun getByFolder(folderId: Long): Flow<List<QrProjectEntity>>

    @Query("UPDATE qr_projects SET isFavorite = :fav, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE qr_projects SET isDeleted = 1, deletedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE qr_projects SET isDeleted = 0, deletedAt = null WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM qr_projects WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Query("SELECT COUNT(*) FROM qr_projects WHERE isDeleted = 0")
    fun countActive(): Flow<Int>

    @Query("SELECT * FROM qr_projects WHERE isDeleted = 0 ORDER BY updatedAt DESC LIMIT 10")
    fun getRecent(): Flow<List<QrProjectEntity>>
}
