package dev.quickqr.anupam.core.database

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quickqr.anupam.core.database.mapper.toEntity
import dev.quickqr.anupam.core.database.mapper.toModel
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.model.QrType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DatabaseMigrationAndSerializationTest {

    @Test
    fun legacyV1JsonDeserializesWithDefaultsAndV2RoundTrips() {
        val legacyJson = """
            {
              "qrSettings": {
                "errorCorrection": "Q",
                "moduleStyle": "ROUNDED",
                "fgColor": 4279900198,
                "bgColor": 4294967295,
                "margin": 4
              },
              "canvasSettings": {
                "width": 1024,
                "height": 1024,
                "backgroundColor": 4294967295
              },
              "elements": [
                {"type":"qr","id":"qr-main","x":0.05,"y":0.05,"width":0.9,"height":0.9},
                {"type":"text","id":"t-1","x":0.1,"y":0.85,"text":"Legacy"}
              ]
            }
        """.trimIndent()

        val legacyEntity = dev.quickqr.anupam.core.database.entity.QrProjectEntity(
            id = 42L,
            name = "Legacy Project",
            qrType = "URL",
            encodedData = "https://example.com",
            canvasJson = legacyJson,
            schemaVersion = 1
        )
        val model = legacyEntity.toModel()
        assertEquals(ModuleStyle.ROUNDED, model.qrSettings.moduleStyle)
        assertEquals(0.45f, model.qrSettings.liquidCornerRadius, 0.001f)
        assertEquals(false, model.qrSettings.allowUnsafeQuietZone)
        assertEquals(2, model.elements.size)
        assertTrue(model.elements[1] is CanvasElement.TextElement)

        val liquidProject = QrProject(
            id = 7L,
            name = "Liquid Test",
            qrType = QrType.URL,
            encodedData = "https://quickqr.dev",
            qrSettings = QrSettings(
                moduleStyle = ModuleStyle.LIQUID,
                liquidCornerRadius = 0.38f,
                allowUnsafeQuietZone = true
            )
        )
        val roundTripped = liquidProject.toEntity().toModel()
        assertEquals(ModuleStyle.LIQUID, roundTripped.qrSettings.moduleStyle)
        assertEquals(0.38f, roundTripped.qrSettings.liquidCornerRadius, 0.001f)
        assertTrue(roundTripped.qrSettings.allowUnsafeQuietZone)
    }

    @Test
    fun migrateV1ToV2PreservesSavedProjects() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val dbName = "migration_test_${System.nanoTime()}.db"

        val v1Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `qr_projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `qrType` TEXT NOT NULL, `encodedData` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `deletedAt` INTEGER, `folderId` INTEGER, `templateId` TEXT, `thumbnailPath` TEXT, `canvasJson` TEXT NOT NULL, `schemaVersion` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `scan_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `rawValue` TEXT NOT NULL, `qrType` TEXT NOT NULL, `scannedAt` INTEGER NOT NULL, `savedAsProject` INTEGER NOT NULL)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(v1Config)
        val legacyCanvasJson = """{"qrSettings":{"moduleStyle":"DOTS","margin":4},"elements":[{"type":"qr","id":"qr-main","x":0.05,"y":0.05}]}"""
        helper.writableDatabase.use { db ->
            val values = ContentValues().apply {
                put("name", "Saved Shop QR")
                put("qrType", "UPI")
                put("encodedData", "upi://pay?pa=shop@upi")
                put("createdAt", 1000L)
                put("updatedAt", 2000L)
                put("isFavorite", 1)
                put("isDeleted", 0)
                put("canvasJson", legacyCanvasJson)
                put("schemaVersion", 1)
            }
            db.insert("qr_projects", SQLiteDatabase.CONFLICT_ABORT, values)
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(context, QuickQrDatabase::class.java, dbName)
            .addMigrations(QuickQrDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        val loaded = migratedDb.qrProjectDao().getById(1L)
        assertNotNull(loaded)
        val project = loaded!!.toModel()
        assertEquals("Saved Shop QR", project.name)
        assertEquals(QrType.UPI, project.qrType)
        assertEquals("upi://pay?pa=shop@upi", project.encodedData)
        assertEquals(ModuleStyle.DOTS, project.qrSettings.moduleStyle)
        assertEquals(2, project.schemaVersion)
        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
