package com.example.nestra.reminders

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.nestra.data.entities.ReminderEntity
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val workManager by lazy { WorkManager.getInstance(context) }

    fun scheduleReminder(reminder: ReminderEntity) {
        if (reminder.isCompleted) {
            cancelReminder(reminder.id)
            return
        }

        val delayMillis = (reminder.reminderDate - System.currentTimeMillis()).coerceAtLeast(0L)
        val input = Data.Builder()
            .putLong(ReminderWorker.KEY_REMINDER_ID, reminder.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(TAG_PREFIX + reminder.id)
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(reminder.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelReminder(reminderId: Long) {
        workManager.cancelUniqueWork(uniqueWorkName(reminderId))
    }

    fun cancelAll() {
        workManager.cancelAllWork()
    }

    private fun uniqueWorkName(reminderId: Long) = "nestra_reminder_$reminderId"

    companion object {
        private const val TAG_PREFIX = "reminder_"
    }
}
