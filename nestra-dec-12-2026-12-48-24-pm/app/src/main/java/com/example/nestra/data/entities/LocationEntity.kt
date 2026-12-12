package com.example.nestra.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "locations",
    indices = [
        Index(value = ["parentLocationId"]),
        Index(value = ["qrCodeValue"], unique = true),
        Index(value = ["name"])
    ]
)
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val parentLocationId: Long? = null,
    val locationType: String = TYPE_ROOM,
    val qrCodeValue: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_ROOM = "ROOM"
        const val TYPE_FURNITURE = "FURNITURE"
        const val TYPE_DRAWER = "DRAWER"
        const val TYPE_BOX = "BOX"
        const val TYPE_FOLDER = "FOLDER"
        const val TYPE_SHELF = "SHELF"
        const val TYPE_OTHER = "OTHER"

        val ALL_TYPES = listOf(
            TYPE_ROOM,
            TYPE_FURNITURE,
            TYPE_DRAWER,
            TYPE_BOX,
            TYPE_FOLDER,
            TYPE_SHELF,
            TYPE_OTHER
        )
    }
}
