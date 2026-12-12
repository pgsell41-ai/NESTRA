package com.example.nestra.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.nestra.data.database.NestraDatabase
import com.example.nestra.data.repository.PreferencesRepository

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getLong(KEY_REMINDER_ID, -1L)
        if (reminderId <= 0L) return Result.failure()

        val prefs = PreferencesRepository(applicationContext).getSnapshot()
        if (!prefs.notificationsEnabled) return Result.success()

        val db = NestraDatabase.getInstance(applicationContext)
        val reminder = db.reminderDao().getReminderById(reminderId) ?: return Result.success()
        if (reminder.isCompleted) return Result.success()

        val item = reminder.itemId?.let { db.itemDao().getItemById(it) }
        val body = buildString {
            if (reminder.description.isNotBlank()) append(reminder.description)
            if (item != null) {
                if (isNotEmpty()) append(" \u2022 ")
                append("Item: ${item.name}")
            }
        }

        NotificationHelper.showReminderNotification(
            context = applicationContext,
            reminderId = reminder.id,
            title = reminder.title,
            body = body,
            reminderType = reminder.reminderType
        )
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
    }
}
