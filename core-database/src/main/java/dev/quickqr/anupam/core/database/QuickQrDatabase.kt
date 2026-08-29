package dev.quickqr.anupam.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.quickqr.anupam.core.database.dao.FolderDao
import dev.quickqr.anupam.core.database.dao.QrProjectDao
import dev.quickqr.anupam.core.database.dao.ScanHistoryDao
import dev.quickqr.anupam.core.database.entity.FolderEntity
import dev.quickqr.anupam.core.database.entity.QrProjectEntity
import dev.quickqr.anupam.core.database.entity.ScanHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [QrProjectEntity::class, FolderEntity::class, ScanHistoryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class QuickQrDatabase : RoomDatabase() {
    abstract fun qrProjectDao(): QrProjectDao
    abstract fun folderDao(): FolderDao
    abstract fun scanHistoryDao(): ScanHistoryDao

    companion object {
        private const val DATABASE_NAME = "quickqr.db"

        @Volatile
        private var INSTANCE: QuickQrDatabase? = null

        fun getInstance(context: Context): QuickQrDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }
        }

        private fun build(context: Context): QuickQrDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                QuickQrDatabase::class.java,
                DATABASE_NAME
            ).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(Dispatchers.IO).launch {
                        val database = getInstance(context)
                        listOf(
                            FolderEntity(name = "Personal"),
                            FolderEntity(name = "Business"),
                            FolderEntity(name = "Payments"),
                            FolderEntity(name = "Social"),
                            FolderEntity(name = "Events")
                        ).forEach { database.folderDao().insert(it) }
                    }
                }
            }).build()
        }
    }
}
