package com.example.nestra.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["itemId"]),
        Index(value = ["reminderDate"]),
        Index(value = ["isCompleted"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long? = null,
    val title: String,
    val description: String = "",
    val reminderType: String = TYPE_WARRANTY,
    val reminderDate: Long,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_WARRANTY = "WARRANTY"
        const val TYPE_MAINTENANCE = "MAINTENANCE"
        const val TYPE_REPLACEMENT = "REPLACEMENT"
        const val TYPE_CUSTOM = "CUSTOM"

        val ALL_TYPES = listOf(
            TYPE_WARRANTY,
            TYPE_MAINTENANCE,
            TYPE_REPLACEMENT,
            TYPE_CUSTOM
        )
    }
}
