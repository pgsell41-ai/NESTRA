package com.example.nestra

import android.app.Application
import com.example.nestra.backup.BackupManager
import com.example.nestra.data.database.NestraDatabase
import com.example.nestra.data.repository.NestraRepository
import com.example.nestra.data.repository.PreferencesRepository
import com.example.nestra.documents.OfflineOcrEngine
import com.example.nestra.qr.QrCodeManager
import com.example.nestra.reminders.NotificationHelper
import com.example.nestra.reminders.ReminderScheduler
import com.example.nestra.search.SmartSearchEngine
import com.example.nestra.search.VoiceSearchManager
import com.example.nestra.security.AppLockManager
import com.example.nestra.utils.FileStorageManager

class NestraApplication : Application() {

    val database by lazy { NestraDatabase.getInstance(this) }
    val fileStorage by lazy { FileStorageManager(this) }
    val repository by lazy { NestraRepository(database, fileStorage) }
    val preferencesRepository by lazy { PreferencesRepository(this) }
    val searchEngine by lazy { SmartSearchEngine() }
    val voiceSearchManager by lazy { VoiceSearchManager(this) }
    val ocrEngine by lazy { OfflineOcrEngine() }
    val qrCodeManager by lazy { QrCodeManager(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }
    val backupManager by lazy { BackupManager(this, repository, fileStorage) }
    val appLockManager by lazy { AppLockManager(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
