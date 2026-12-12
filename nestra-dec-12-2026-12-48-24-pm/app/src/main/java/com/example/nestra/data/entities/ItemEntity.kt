package com.example.nestra.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["name"]),
        Index(value = ["categoryId"]),
        Index(value = ["locationId"]),
        Index(value = ["isFavorite"]),
        Index(value = ["updatedAt"]),
        Index(value = ["lastAccessedAt"])
    ]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val imagePath: String? = null,
    val thumbnailPath: String? = null,
    val additionalImagePaths: String = "",
    val categoryId: Long? = null,
    val locationId: Long? = null,
    val roomName: String = "",
    val storageLocationName: String = "",
    val containerName: String = "",
    val tags: String = "",
    val notes: String = "",
    val purchaseDate: Long? = null,
    val purchasePrice: Double? = null,
    val warrantyExpiry: Long? = null,
    val isFavorite: Boolean = false,
    val accessCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastAccessedAt: Long = System.currentTimeMillis()
)
