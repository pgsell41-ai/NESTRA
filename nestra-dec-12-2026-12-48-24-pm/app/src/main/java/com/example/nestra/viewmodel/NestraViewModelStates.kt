package com.example.nestra.viewmodel

import com.example.nestra.backup.BackupSummary
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.entities.SearchHistoryEntity
import com.example.nestra.data.repository.UserPreferences
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.domain.model.SearchResultBundle
import com.example.nestra.domain.model.StorageStats
import java.io.File

enum class ExploreTab(val label: String) {
    ALL("All Items"),
    RECENT_ADDED("Recently Added"),
    RECENT_VIEWED("Recently Viewed"),
    FREQUENT("Frequently Accessed"),
    FAVORITES("Favorites"),
    CATEGORIES("Categories"),
    DOCUMENTS("Documents")
}

enum class ItemSortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    ALPHABETICAL("A to Z"),
    RECENTLY_ACCESSED("Recently Accessed")
}

data class ExploreFilterState(
    val activeTab: ExploreTab = ExploreTab.ALL,
    val sortOrder: ItemSortOrder = ItemSortOrder.NEWEST,
    val selectedCategoryId: Long? = null,
    val selectedLocationId: Long? = null
)

sealed class BackupUiState {
    data object Idle : BackupUiState()
    data object Processing : BackupUiState()
    data class ReadyToRestore(
        val uriString: String,
        val summary: BackupSummary
    ) : BackupUiState()
    data class Completed(val message: String) : BackupUiState()
    data class Error(val message: String) : BackupUiState()
}

data class QrLabelPreview(
    val location: LocationEntity,
    val breadcrumb: String,
    val savedFile: File? = null
)

data class NestraMainUiState(
    val isDatabaseReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val isLocked: Boolean = false,
    val totalItems: Int = 0,
    val totalSpaces: Int = 0,
    val recentWeekCount: Int = 0,
    val allItems: List<ItemWithDetails> = emptyList(),
    val recentlyAdded: List<ItemWithDetails> = emptyList(),
    val recentlyViewed: List<ItemWithDetails> = emptyList(),
    val frequentlyAccessed: List<ItemWithDetails> = emptyList(),
    val favoriteItems: List<ItemWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val locationNodes: List<LocationNode> = emptyList(),
    val documents: List<DocumentEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val recentSearches: List<SearchHistoryEntity> = emptyList(),
    val searchQuery: String = "",
    val searchResults: SearchResultBundle? = null,
    val searchSuggestions: List<String> = emptyList(),
    val exploreFilter: ExploreFilterState = ExploreFilterState(),
    val storageStats: StorageStats? = null,
    val backupState: BackupUiState = BackupUiState.Idle,
    val qrLabelPreview: QrLabelPreview? = null,
    val isOcrRunning: Boolean = false
)
