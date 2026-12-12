package com.example.nestra.data.repository

import androidx.room.withTransaction
import com.example.nestra.data.database.NestraDatabase
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.entities.SearchHistoryEntity
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationDeleteStrategy
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.domain.model.StorageStats
import com.example.nestra.utils.FileStorageManager
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class NestraRepository(
    private val database: NestraDatabase,
    private val fileStorage: FileStorageManager
) {
    private val itemDao = database.itemDao()
    private val locationDao = database.locationDao()
    private val categoryDao = database.categoryDao()
    private val documentDao = database.documentDao()
    private val reminderDao = database.reminderDao()
    private val searchHistoryDao = database.searchHistoryDao()

    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val allLocations: Flow<List<LocationEntity>> = locationDao.observeAllLocations()
    val allDocuments: Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()
    val allReminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val recentSearches: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecentSearches(12)

    val allItemsWithDetails: Flow<List<ItemWithDetails>> = combine(
        itemDao.observeAllItems(),
        categoryDao.observeAllCategories(),
        locationDao.observeAllLocations()
    ) { items, categories, locations ->
        val categoryMap = categories.associateBy { it.id }
        val locationMap = locations.associateBy { it.id }
        items.map { item -> buildItemDetails(item, categoryMap, locationMap) }
    }

    val locationNodes: Flow<List<LocationNode>> = combine(
        locationDao.observeAllLocations(),
        itemDao.observeAllItems()
    ) { locations, items ->
        buildLocationNodes(locations, items)
    }

    val totalItemCount: Flow<Int> = itemDao.observeTotalCount()
    val totalLocationCount: Flow<Int> = locationDao.observeLocationCount()

    fun observeRecentItemCount(days: Int = 7): Flow<Int> {
        val since = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
        return itemDao.observeRecentCount(since)
    }

    fun observeItemDetails(itemId: Long): Flow<ItemWithDetails?> = combine(
        itemDao.observeItemById(itemId),
        categoryDao.observeAllCategories(),
        locationDao.observeAllLocations()
    ) { item, categories, locations ->
        item ?: return@combine null
        buildItemDetails(item, categories.associateBy { it.id }, locations.associateBy { it.id })
    }

    fun observeRemindersForItem(itemId: Long): Flow<List<ReminderEntity>> =
        reminderDao.observeRemindersForItem(itemId)

    fun observeDocumentById(documentId: Long): Flow<DocumentEntity?> =
        documentDao.observeDocumentById(documentId)

    suspend fun ensureDefaultCategories() {
        val existing = categoryDao.getAllCategoriesOnce()
        if (existing.isEmpty()) {
            categoryDao.insertAll(NestraDatabase.DEFAULT_CATEGORIES)
        }
    }

    suspend fun addOrGetCategory(name: String, icon: String = "inventory"): CategoryEntity {
        val clean = name.trim()
        val existing = categoryDao.getByName(clean)
        if (existing != null) return existing
        val id = categoryDao.insert(CategoryEntity(name = clean, icon = icon, isDefault = false))
        return categoryDao.getCategoryById(id) ?: CategoryEntity(id = id, name = clean, icon = icon)
    }

    suspend fun saveItem(item: ItemEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = if (item.id == 0L) {
            item.copy(createdAt = now, updatedAt = now, lastAccessedAt = now)
        } else {
            item.copy(updatedAt = now)
        }
        return itemDao.insert(normalized)
    }

    suspend fun getItemById(id: Long): ItemEntity? = itemDao.getItemById(id)

    suspend fun recordItemAccess(itemId: Long) {
        itemDao.recordAccess(itemId, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(itemId: Long, isFavorite: Boolean) {
        itemDao.updateFavorite(itemId, isFavorite)
    }

    suspend fun moveItem(itemId: Long, targetLocationId: Long?) {
        val locations = locationDao.getAllLocationsOnce().associateBy { it.id }
        val hierarchy = resolveHierarchyFields(targetLocationId, locations)
        itemDao.moveItem(
            itemId = itemId,
            newLocationId = targetLocationId,
            roomName = hierarchy.first,
            storageName = hierarchy.second,
            containerName = hierarchy.third
        )
    }

    suspend fun deleteItem(itemId: Long) {
        val item = itemDao.getItemById(itemId) ?: return
        database.withTransaction {
            reminderDao.deleteByItemId(itemId)
            itemDao.deleteById(itemId)
        }
        fileStorage.deleteFileQuietly(item.imagePath)
        fileStorage.deleteFileQuietly(item.thumbnailPath)
        parseAdditionalPaths(item.additionalImagePaths).forEach { fileStorage.deleteFileQuietly(it) }
    }

    suspend fun createOrGetLocationPath(segments: List<Pair<String, String>>): LocationEntity? {
        var parentId: Long? = null
        var current: LocationEntity? = null
        for ((rawName, type) in segments) {
            val clean = rawName.trim()
            if (clean.isEmpty()) continue
            val existing = locationDao.findSiblingByName(clean, parentId)
            current = if (existing != null) {
                existing
            } else {
                val created = LocationEntity(
                    name = clean,
                    parentLocationId = parentId,
                    locationType = type,
                    qrCodeValue = "NESTRA:LOC:${UUID.randomUUID()}"
                )
                val id = locationDao.insert(created)
                created.copy(id = id)
            }
            parentId = current.id
        }
        return current
    }

    suspend fun createLocation(
        name: String,
        parentLocationId: Long?,
        locationType: String,
        notes: String = ""
    ): Result<LocationEntity> = runCatching {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Space name cannot be empty" }
        val dup = locationDao.findSiblingByName(clean, parentLocationId)
        if (dup != null) {
            throw IllegalStateException("A space named \"$clean\" already exists here")
        }
        val entity = LocationEntity(
            name = clean,
            parentLocationId = parentLocationId,
            locationType = locationType,
            qrCodeValue = "NESTRA:LOC:${UUID.randomUUID()}",
            notes = notes.trim()
        )
        val id = locationDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun renameLocation(locationId: Long, newName: String): Result<Unit> = runCatching {
        val clean = newName.trim()
        require(clean.isNotEmpty()) { "Space name cannot be empty" }
        val existing = locationDao.getLocationById(locationId)
            ?: throw IllegalArgumentException("Space not found")
        val dup = locationDao.findSiblingByName(clean, existing.parentLocationId)
        if (dup != null && dup.id != locationId) {
            throw IllegalStateException("Another space named \"$clean\" already exists here")
        }
        locationDao.rename(locationId, clean)
    }

    suspend fun getLocationByQr(qrValue: String): LocationEntity? =
        locationDao.getLocationByQr(qrValue.trim())

    suspend fun getLocationById(id: Long): LocationEntity? =
        locationDao.getLocationById(id)

    suspend fun deleteLocationSafely(
        locationId: Long,
        strategy: LocationDeleteStrategy,
        reassignTargetId: Long? = null
    ) {
        val allLocs = locationDao.getAllLocationsOnce()
        val locMap = allLocs.associateBy { it.id }
        val targetLoc = locMap[locationId] ?: return
        val descendantIds = collectDescendantLocationIds(locationId, allLocs)
        val allAffectedIds = listOf(locationId) + descendantIds
        val itemsSnapshot = itemDao.getAllItemsOnce().filter { it.locationId in allAffectedIds }

        database.withTransaction {
            when (strategy) {
                LocationDeleteStrategy.MOVE_TO_PARENT -> {
                    val destinationId = reassignTargetId ?: targetLoc.parentLocationId
                    val hierarchy = resolveHierarchyFields(destinationId, locMap)
                    itemsSnapshot.forEach { item ->
                        itemDao.moveItem(
                            itemId = item.id,
                            newLocationId = destinationId,
                            roomName = hierarchy.first,
                            storageName = hierarchy.second,
                            containerName = hierarchy.third
                        )
                    }
                    // Reparent direct children if moving only this node or delete subtree?
                    // To keep hierarchy clean when deleting a space, move direct items & delete subtree locations
                    allAffectedIds.reversed().forEach { id -> locationDao.deleteById(id) }
                }

                LocationDeleteStrategy.UNASSIGN_LOCATION -> {
                    allAffectedIds.forEach { id ->
                        itemDao.reassignLocation(id, null)
                    }
                    allAffectedIds.reversed().forEach { id -> locationDao.deleteById(id) }
                }

                LocationDeleteStrategy.DELETE_ITEMS_TOO -> {
                    itemsSnapshot.forEach { item ->
                        reminderDao.deleteByItemId(item.id)
                        itemDao.deleteById(item.id)
                    }
                    allAffectedIds.reversed().forEach { id -> locationDao.deleteById(id) }
                }
            }
        }

        if (strategy == LocationDeleteStrategy.DELETE_ITEMS_TOO) {
            itemsSnapshot.forEach { item ->
                fileStorage.deleteFileQuietly(item.imagePath)
                fileStorage.deleteFileQuietly(item.thumbnailPath)
                parseAdditionalPaths(item.additionalImagePaths).forEach { fileStorage.deleteFileQuietly(it) }
            }
        }
    }

    suspend fun saveDocument(document: DocumentEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = if (document.id == 0L) {
            document.copy(createdAt = now, updatedAt = now)
        } else {
            document.copy(updatedAt = now)
        }
        return documentDao.insert(normalized)
    }

    suspend fun deleteDocument(documentId: Long) {
        val doc = documentDao.getDocumentById(documentId) ?: return
        documentDao.deleteById(documentId)
        fileStorage.deleteFileQuietly(doc.filePath)
    }

    suspend fun saveReminder(reminder: ReminderEntity): Long = reminderDao.insert(reminder)

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    suspend fun setReminderCompleted(id: Long, completed: Boolean) =
        reminderDao.setCompleted(id, completed)

    suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)

    suspend fun getPendingReminders(): List<ReminderEntity> = reminderDao.getPendingReminders()

    suspend fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        searchHistoryDao.upsert(SearchHistoryEntity(query = clean, searchedAt = System.currentTimeMillis()))
    }

    suspend fun removeSearchQuery(query: String) {
        searchHistoryDao.deleteQuery(query)
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    suspend fun getAllDataSnapshot(): VaultSnapshot {
        return VaultSnapshot(
            categories = categoryDao.getAllCategoriesOnce(),
            locations = locationDao.getAllLocationsOnce(),
            items = itemDao.getAllItemsOnce(),
            documents = documentDao.getAllDocumentsOnce(),
            reminders = reminderDao.getAllRemindersOnce(),
            searchHistory = searchHistoryDao.getAllOnce()
        )
    }

    suspend fun restoreSnapshot(snapshot: VaultSnapshot) {
        database.withTransaction {
            searchHistoryDao.clearAll()
            reminderDao.deleteAll()
            documentDao.deleteAll()
            itemDao.deleteAll()
            locationDao.deleteAll()
            categoryDao.deleteAll()

            if (snapshot.categories.isNotEmpty()) {
                categoryDao.insertAll(snapshot.categories)
            } else {
                categoryDao.insertAll(NestraDatabase.DEFAULT_CATEGORIES)
            }
            if (snapshot.locations.isNotEmpty()) locationDao.insertAll(snapshot.locations)
            if (snapshot.items.isNotEmpty()) itemDao.insertAll(snapshot.items)
            if (snapshot.documents.isNotEmpty()) documentDao.insertAll(snapshot.documents)
            if (snapshot.reminders.isNotEmpty()) reminderDao.insertAll(snapshot.reminders)
            if (snapshot.searchHistory.isNotEmpty()) searchHistoryDao.insertAll(snapshot.searchHistory)
        }
    }

    suspend fun deleteAllLocalData() {
        database.withTransaction {
            searchHistoryDao.clearAll()
            reminderDao.deleteAll()
            documentDao.deleteAll()
            itemDao.deleteAll()
            locationDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAll(NestraDatabase.DEFAULT_CATEGORIES)
        }
        fileStorage.deleteAllUserFiles()
    }

    suspend fun computeStorageStats(): StorageStats {
        val items = itemDao.getAllItemsOnce()
        val locs = locationDao.getAllLocationsOnce()
        val docs = documentDao.getAllDocumentsOnce()
        val reminders = reminderDao.getAllRemindersOnce()
        return StorageStats(
            totalItems = items.size,
            totalSpaces = locs.size,
            totalDocuments = docs.size,
            totalReminders = reminders.size,
            databaseBytes = fileStorage.databaseSizeBytes(NestraDatabase.DATABASE_NAME),
            imagesBytes = fileStorage.directorySizeBytes(fileStorage.imagesDir) +
                fileStorage.directorySizeBytes(fileStorage.thumbsDir) +
                fileStorage.directorySizeBytes(fileStorage.qrLabelsDir),
            documentsBytes = fileStorage.directorySizeBytes(fileStorage.documentsDir)
        )
    }

    fun buildBreadcrumbForLocation(
        locationId: Long?,
        locationMap: Map<Long, LocationEntity>
    ): String {
        if (locationId == null) return ""
        val chain = mutableListOf<String>()
        val visited = mutableSetOf<Long>()
        var currId: Long? = locationId
        while (currId != null && visited.add(currId)) {
            val loc = locationMap[currId] ?: break
            chain.add(loc.name)
            currId = loc.parentLocationId
        }
        return chain.reversed().joinToString(" \u2192 ")
    }

    private fun buildItemDetails(
        item: ItemEntity,
        categoryMap: Map<Long, CategoryEntity>,
        locationMap: Map<Long, LocationEntity>
    ): ItemWithDetails {
        val loc = item.locationId?.let { locationMap[it] }
        val hierarchyBreadcrumb = buildBreadcrumbForLocation(item.locationId, locationMap)
        val fallbackParts = listOf(item.roomName, item.storageLocationName, item.containerName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val breadcrumb = hierarchyBreadcrumb.ifBlank { fallbackParts.joinToString(" \u2192 ") }
            .ifBlank { "Unassigned Space" }

        return ItemWithDetails(
            item = item,
            category = item.categoryId?.let { categoryMap[it] },
            location = loc,
            breadcrumb = breadcrumb,
            additionalImages = parseAdditionalPaths(item.additionalImagePaths)
        )
    }

    private fun buildLocationNodes(
        locations: List<LocationEntity>,
        items: List<ItemEntity>
    ): List<LocationNode> {
        val locMap = locations.associateBy { it.id }
        val childrenByParent = locations.groupBy { it.parentLocationId }
        val itemCountByLoc = items.groupingBy { it.locationId }.eachCount()

        fun depthOf(loc: LocationEntity): Int {
            var depth = 0
            var curr = loc.parentLocationId
            val seen = mutableSetOf(loc.id)
            while (curr != null && seen.add(curr)) {
                depth++
                curr = locMap[curr]?.parentLocationId
            }
            return depth
        }

        fun totalItemsInSubtree(locId: Long, seen: MutableSet<Long>): Int {
            if (!seen.add(locId)) return 0
            val direct = itemCountByLoc[locId] ?: 0
            val childrenSum = (childrenByParent[locId] ?: emptyList()).sumOf {
                totalItemsInSubtree(it.id, seen)
            }
            return direct + childrenSum
        }

        return locations.map { loc ->
            LocationNode(
                location = loc,
                breadcrumb = buildBreadcrumbForLocation(loc.id, locMap),
                depth = depthOf(loc),
                directItemCount = itemCountByLoc[loc.id] ?: 0,
                totalItemCount = totalItemsInSubtree(loc.id, mutableSetOf()),
                childCount = (childrenByParent[loc.id] ?: emptyList()).size
            )
        }.sortedBy { it.breadcrumb.lowercase() }
    }

    private fun resolveHierarchyFields(
        locationId: Long?,
        locationMap: Map<Long, LocationEntity>
    ): Triple<String, String, String> {
        if (locationId == null) return Triple("", "", "")
        val chain = mutableListOf<LocationEntity>()
        val visited = mutableSetOf<Long>()
        var currId: Long? = locationId
        while (currId != null && visited.add(currId)) {
            val loc = locationMap[currId] ?: break
            chain.add(loc)
            currId = loc.parentLocationId
        }
        val ordered = chain.reversed()
        val room = ordered.getOrNull(0)?.name ?: ""
        val storage = ordered.getOrNull(1)?.name ?: ""
        val container = if (ordered.size >= 3) ordered.drop(2).joinToString(" \u2192 ") { it.name } else ""
        return Triple(room, storage, container)
    }

    private fun collectDescendantLocationIds(
        parentId: Long,
        allLocs: List<LocationEntity>
    ): List<Long> {
        val result = mutableListOf<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(parentId)
        val seen = mutableSetOf(parentId)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            allLocs.filter { it.parentLocationId == curr }.forEach { child ->
                if (seen.add(child.id)) {
                    result.add(child.id)
                    queue.add(child.id)
                }
            }
        }
        return result
    }

    companion object {
        fun parseAdditionalPaths(raw: String): List<String> =
            raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }

        fun joinAdditionalPaths(paths: List<String>): String =
            paths.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("|")
    }
}

data class VaultSnapshot(
    val categories: List<CategoryEntity>,
    val locations: List<LocationEntity>,
    val items: List<ItemEntity>,
    val documents: List<DocumentEntity>,
    val reminders: List<ReminderEntity>,
    val searchHistory: List<SearchHistoryEntity>
)
