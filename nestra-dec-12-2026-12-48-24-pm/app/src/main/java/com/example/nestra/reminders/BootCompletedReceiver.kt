package com.example.nestra.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.nestra.data.database.NestraDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = NestraDatabase.getInstance(context)
                val scheduler = ReminderScheduler(context)
                val pending = db.reminderDao().getPendingReminders()
                pending.forEach { reminder ->
                    if (reminder.reminderDate > System.currentTimeMillis() - 60_000L) {
                        scheduler.scheduleReminder(reminder)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
