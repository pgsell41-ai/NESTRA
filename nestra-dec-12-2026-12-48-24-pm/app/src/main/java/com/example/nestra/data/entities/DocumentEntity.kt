package com.example.nestra.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["title"]),
        Index(value = ["category"]),
        Index(value = ["createdAt"])
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val filePath: String,
    val mimeType: String = "image/jpeg",
    val category: String = CATEGORY_OTHER,
    val extractedText: String = "",
    val isOcrVerified: Boolean = false,
    val notes: String = "",
    val linkedItemId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val CATEGORY_RECEIPT = "Receipt"
        const val CATEGORY_BILL = "Bill"
        const val CATEGORY_WARRANTY = "Warranty"
        const val CATEGORY_MANUAL = "Manual"
        const val CATEGORY_LEGAL = "Important Paper"
        const val CATEGORY_PRODUCT = "Product Info"
        const val CATEGORY_OTHER = "Personal Reference"

        val ALL_CATEGORIES = listOf(
            CATEGORY_WARRANTY,
            CATEGORY_RECEIPT,
            CATEGORY_BILL,
            CATEGORY_MANUAL,
            CATEGORY_LEGAL,
            CATEGORY_PRODUCT,
            CATEGORY_OTHER
        )
    }
}
