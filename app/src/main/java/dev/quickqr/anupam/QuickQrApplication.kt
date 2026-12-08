package dev.quickqr.anupam

import android.app.Application
import dev.quickqr.anupam.core.database.QuickQrDatabase
import dev.quickqr.anupam.core.database.repository.QrProjectRepository
import dev.quickqr.anupam.core.qr.QrImageLoader

class QuickQrApplication : Application() {

    val database by lazy { QuickQrDatabase.getInstance(this) }
    val repository by lazy { QrProjectRepository(database) }

    companion object {
        private lateinit var instance: QuickQrApplication
        fun get(): QuickQrApplication = instance
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        QrImageLoader.init(this)
    }
}
