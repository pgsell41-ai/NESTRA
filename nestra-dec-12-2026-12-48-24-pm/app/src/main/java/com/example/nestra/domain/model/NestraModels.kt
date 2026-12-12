package com.example.nestra.domain.model

import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity

data class ItemWithDetails(
    val item: ItemEntity,
    val category: CategoryEntity?,
    val location: LocationEntity?,
    val breadcrumb: String,
    val additionalImages: List<String>
)

data class LocationNode(
    val location: LocationEntity,
    val breadcrumb: String,
    val depth: Int,
    val directItemCount: Int,
    val totalItemCount: Int,
    val childCount: Int
)

data class SearchHitItem(
    val details: ItemWithDetails,
    val score: Int,
    val matchedField: String
)

data class SearchHitDocument(
    val document: DocumentEntity,
    val score: Int,
    val matchedField: String
)

data class SearchHitLocation(
    val node: LocationNode,
    val score: Int
)

data class SearchResultBundle(
    val query: String,
    val normalizedTokens: List<String>,
    val items: List<SearchHitItem>,
    val documents: List<SearchHitDocument>,
    val locations: List<SearchHitLocation>
) {
    val isEmpty: Boolean
        get() = items.isEmpty() && documents.isEmpty() && locations.isEmpty()

    val totalHits: Int
        get() = items.size + documents.size + locations.size
}

data class StorageStats(
    val totalItems: Int,
    val totalSpaces: Int,
    val totalDocuments: Int,
    val totalReminders: Int,
    val databaseBytes: Long,
    val imagesBytes: Long,
    val documentsBytes: Long
) {
    val totalBytes: Long
        get() = databaseBytes + imagesBytes + documentsBytes
}

enum class LocationDeleteStrategy {
    MOVE_TO_PARENT,
    UNASSIGN_LOCATION,
    DELETE_ITEMS_TOO
}
