package com.example.nestra.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nestra.NestraApplication
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.repository.AppLanguage
import com.example.nestra.data.repository.NestraRepository
import com.example.nestra.data.repository.ThemeMode
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationDeleteStrategy
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.search.VoiceCapability
import com.example.nestra.search.VoiceSearchState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NestraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NestraApplication
    val repository = app.repository
    val preferencesRepo = app.preferencesRepository
    val fileStorage = app.fileStorage
    val searchEngine = app.searchEngine
    val voiceSearchManager = app.voiceSearchManager
    val ocrEngine = app.ocrEngine
    val qrCodeManager = app.qrCodeManager
    val reminderScheduler = app.reminderScheduler
    val backupManager = app.backupManager
    val appLockManager = app.appLockManager

    private val _searchQuery = MutableStateFlow("")
    private val _exploreFilter = MutableStateFlow(ExploreFilterState())
    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    private val _qrLabelPreview = MutableStateFlow<QrLabelPreview?>(null)
    private val _isOcrRunning = MutableStateFlow(false)
    private val _isUnlockedThisSession = MutableStateFlow(false)
    private val _storageStats = MutableStateFlow<com.example.nestra.domain.model.StorageStats?>(null)
    private val _isDbReady = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val voiceState: StateFlow<VoiceSearchState> = voiceSearchManager.state

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
            _isDbReady.value = true
            refreshStorageStats()
        }

        viewModelScope.launch {
            voiceSearchManager.state.collect { state ->
                if (state is VoiceSearchState.Result) {
                    updateSearchQuery(state.transcript, saveToHistory = true)
                    voiceSearchManager.resetState()
                }
            }
        }
    }

    private val coreCollectionsFlow = combine(
        repository.allItemsWithDetails,
        repository.allCategories,
        repository.locationNodes,
        repository.allDocuments,
        repository.allReminders
    ) { items, categories, nodes, docs, reminders ->
        CoreCollections(items, categories, nodes, docs, reminders)
    }

    private val auxiliaryFlow = combine(
        repository.recentSearches,
        repository.totalItemCount,
        repository.totalLocationCount,
        repository.observeRecentItemCount(7),
        preferencesRepo.preferences
    ) { history, totalItems, totalSpaces, recentWeek, prefs ->
        AuxState(history, totalItems, totalSpaces, recentWeek, prefs)
    }

    private val uiControlsFlow = combine(
        _searchQuery,
        _exploreFilter,
        _backupState,
        _qrLabelPreview,
        _isOcrRunning
    ) { query, filter, backup, qr, ocr ->
        UiControls(query, filter, backup, qr, ocr)
    }

    val uiState: StateFlow<NestraMainUiState> = combine(
        coreCollectionsFlow,
        auxiliaryFlow,
        uiControlsFlow,
        _isUnlockedThisSession,
        _storageStats,
        _isDbReady
    ) { values ->
        val core = values[0] as CoreCollections
        val aux = values[1] as AuxState
        val ctrl = values[2] as UiControls
        val unlocked = values[3] as Boolean
        val stats = values[4] as com.example.nestra.domain.model.StorageStats?
        val ready = values[5] as Boolean

        val sortedRecentlyAdded = core.items.sortedByDescending { it.item.createdAt }.take(12)
        val sortedRecentlyViewed = core.items.sortedByDescending { it.item.lastAccessedAt }.take(12)
        val sortedFrequent = core.items
            .filter { it.item.accessCount > 0 }
            .sortedWith(compareByDescending<ItemWithDetails> { it.item.accessCount }.thenByDescending { it.item.lastAccessedAt })
            .take(12)
        val favs = core.items.filter { it.item.isFavorite }

        val searchBundle = if (ctrl.query.isNotBlank()) {
            searchEngine.search(ctrl.query, core.items, core.docs, core.nodes)
        } else {
            null
        }
        val suggestions = searchEngine.buildSuggestions(
            prefix = ctrl.query,
            items = core.items,
            locations = core.nodes,
            recentQueries = aux.history.map { it.query }
        )

        val locked = aux.prefs.appLockEnabled && aux.prefs.pinHash.isNotBlank() && !unlocked

        NestraMainUiState(
            isDatabaseReady = ready,
            preferences = aux.prefs,
            isLocked = locked,
            totalItems = aux.totalItems,
            totalSpaces = aux.totalSpaces,
            recentWeekCount = aux.recentWeek,
            allItems = core.items,
            recentlyAdded = sortedRecentlyAdded,
            recentlyViewed = sortedRecentlyViewed,
            frequentlyAccessed = sortedFrequent,
            favoriteItems = favs,
            categories = core.categories,
            locationNodes = core.nodes,
            documents = core.docs,
            reminders = core.reminders,
            recentSearches = aux.history,
            searchQuery = ctrl.query,
            searchResults = searchBundle,
            searchSuggestions = suggestions,
            exploreFilter = ctrl.filter,
            storageStats = stats,
            backupState = ctrl.backup,
            qrLabelPreview = ctrl.qr,
            isOcrRunning = ctrl.ocr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NestraMainUiState()
    )

    fun observeItem(itemId: Long): Flow<ItemWithDetails?> = repository.observeItemDetails(itemId)
    fun observeRemindersForItem(itemId: Long): Flow<List<ReminderEntity>> = repository.observeRemindersForItem(itemId)
    fun observeDocument(documentId: Long): Flow<DocumentEntity?> = repository.observeDocumentById(documentId)

    fun updateSearchQuery(query: String, saveToHistory: Boolean = false) {
        _searchQuery.value = query
        if (saveToHistory && query.trim().length >= 2) {
            viewModelScope.launch { repository.recordSearchQuery(query) }
        }
    }

    fun submitSearch() {
        val q = _searchQuery.value.trim()
        if (q.length >= 2) {
            viewModelScope.launch { repository.recordSearchQuery(q) }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.removeSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun startVoiceSearch() {
        val lang = if (uiState.value.preferences.language == AppLanguage.HINGLISH) "en-IN" else "en-US"
        voiceSearchManager.startListening(lang)
    }

    fun checkVoiceCapabilities(): VoiceCapability = voiceSearchManager.checkCapabilities()

    fun setExploreTab(tab: ExploreTab) {
        _exploreFilter.value = _exploreFilter.value.copy(activeTab = tab)
    }

    fun setExploreSort(order: ItemSortOrder) {
        _exploreFilter.value = _exploreFilter.value.copy(sortOrder = order)
    }

    fun setExploreCategoryFilter(categoryId: Long?) {
        _exploreFilter.value = _exploreFilter.value.copy(selectedCategoryId = categoryId)
    }

    fun setExploreLocationFilter(locationId: Long?) {
        _exploreFilter.value = _exploreFilter.value.copy(selectedLocationId = locationId)
    }

    fun recordItemViewed(itemId: Long) {
        viewModelScope.launch { repository.recordItemAccess(itemId) }
    }

    fun toggleFavorite(itemId: Long, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(itemId, !currentlyFavorite)
            _messages.emit(if (!currentlyFavorite) "Added to Favorites" else "Removed from Favorites")
        }
    }

    fun saveItemWithHierarchy(
        existingId: Long?,
        name: String,
        description: String,
        imagePath: String?,
        thumbnailPath: String?,
        additionalPaths: List<String>,
        categoryId: Long?,
        selectedLocationId: Long?,
        inlineRoom: String,
        inlineStorage: String,
        inlineContainer: String,
        tags: String,
        notes: String,
        purchaseDate: Long?,
        purchasePrice: Double?,
        warrantyExpiry: Long?,
        isFavorite: Boolean,
        createWarrantyReminder: Boolean,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) {
                _messages.emit("Please enter an item name")
                return@launch
            }

            var resolvedLocId = selectedLocationId
            if (resolvedLocId == null && (inlineRoom.isNotBlank() || inlineStorage.isNotBlank() || inlineContainer.isNotBlank())) {
                val segments = buildList {
                    if (inlineRoom.isNotBlank()) add(inlineRoom.trim() to LocationEntity.TYPE_ROOM)
                    if (inlineStorage.isNotBlank()) add(inlineStorage.trim() to LocationEntity.TYPE_FURNITURE)
                    if (inlineContainer.isNotBlank()) add(inlineContainer.trim() to LocationEntity.TYPE_BOX)
                }
                resolvedLocId = repository.createOrGetLocationPath(segments)?.id
            }

            val locMap = repository.allLocations.first().associateBy { it.id }
            val chain = mutableListOf<LocationEntity>()
            var curr = resolvedLocId
            val seen = mutableSetOf<Long>()
            while (curr != null && seen.add(curr)) {
                val l = locMap[curr] ?: break
                chain.add(l)
                curr = l.parentLocationId
            }
            val ordered = chain.reversed()

            val existing = existingId?.let { repository.getItemById(it) }
            val entity = ItemEntity(
                id = existing?.id ?: 0L,
                name = cleanName,
                description = description.trim(),
                imagePath = imagePath,
                thumbnailPath = thumbnailPath,
                additionalImagePaths = NestraRepository.joinAdditionalPaths(additionalPaths),
                categoryId = categoryId,
                locationId = resolvedLocId,
                roomName = ordered.getOrNull(0)?.name ?: inlineRoom.trim(),
                storageLocationName = ordered.getOrNull(1)?.name ?: inlineStorage.trim(),
                containerName = if (ordered.size >= 3) ordered.drop(2).joinToString(" \u2192 ") { it.name } else inlineContainer.trim(),
                tags = tags.trim(),
                notes = notes.trim(),
                purchaseDate = purchaseDate,
                purchasePrice = purchasePrice,
                warrantyExpiry = warrantyExpiry,
                isFavorite = existing?.isFavorite ?: isFavorite,
                accessCount = existing?.accessCount ?: 0,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                lastAccessedAt = existing?.lastAccessedAt ?: System.currentTimeMillis()
            )

            val savedId = repository.saveItem(entity)
            if (createWarrantyReminder && warrantyExpiry != null && warrantyExpiry > System.currentTimeMillis()) {
                val remId = repository.saveReminder(
                    ReminderEntity(
                        itemId = savedId,
                        title = "$cleanName Warranty Expiry",
                        description = "Warranty expires soon for $cleanName",
                        reminderType = ReminderEntity.TYPE_WARRANTY,
                        reminderDate = warrantyExpiry
                    )
                )
                repository.getReminderById(remId)?.let { reminderScheduler.scheduleReminder(it) }
            }
            refreshStorageStats()
            _messages.emit(if (existing == null) "Saved \"$cleanName\" to NESTRA" else "Updated \"$cleanName\"")
            onSaved(savedId)
        }
    }

    fun moveItem(itemId: Long, targetLocationId: Long?) {
        viewModelScope.launch {
            repository.moveItem(itemId, targetLocationId)
            _messages.emit("Item location updated")
        }
    }

    fun deleteItem(itemId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val reminders = repository.observeRemindersForItem(itemId).first()
            reminders.forEach { reminderScheduler.cancelReminder(it.id) }
            repository.deleteItem(itemId)
            refreshStorageStats()
            _messages.emit("Item deleted")
            onDeleted()
        }
    }

    fun addCustomCategory(name: String, onCreated: (CategoryEntity) -> Unit = {}) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            val cat = repository.addOrGetCategory(name)
            onCreated(cat)
            _messages.emit("Category \"${cat.name}\" ready")
        }
    }

    fun createLocation(
        name: String,
        parentLocationId: Long?,
        locationType: String,
        notes: String = "",
        onCreated: (LocationEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createLocation(name, parentLocationId, locationType, notes)
                .onSuccess { loc ->
                    refreshStorageStats()
                    _messages.emit("Created space \"${loc.name}\"")
                    onCreated(loc)
                }
                .onFailure { err ->
                    _messages.emit(err.message ?: "Could not create space")
                }
        }
    }

    fun renameLocation(locationId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameLocation(locationId, newName)
                .onSuccess { _messages.emit("Space renamed") }
                .onFailure { _messages.emit(it.message ?: "Could not rename space") }
        }
    }

    fun deleteLocation(
        locationId: Long,
        strategy: LocationDeleteStrategy,
        reassignTargetId: Long? = null
    ) {
        viewModelScope.launch {
            repository.deleteLocationSafely(locationId, strategy, reassignTargetId)
            refreshStorageStats()
            _messages.emit("Space removed safely")
        }
    }

    fun openQrLabelPreview(node: LocationNode) {
        viewModelScope.launch {
            val file = qrCodeManager.savePrintableLabelPng(
                qrContent = node.location.qrCodeValue,
                spaceName = node.location.name,
                breadcrumb = node.breadcrumb,
                targetDir = fileStorage.qrLabelsDir
            )
            _qrLabelPreview.value = QrLabelPreview(
                location = node.location,
                breadcrumb = node.breadcrumb,
                savedFile = file
            )
        }
    }

    fun dismissQrLabelPreview() {
        _qrLabelPreview.value = null
    }

    suspend fun findLocationByQr(qrValue: String): LocationEntity? =
        repository.getLocationByQr(qrValue)

    fun importDocumentFromUri(
        uri: Uri,
        title: String,
        category: String,
        notes: String,
        linkedItemId: Long?,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isOcrRunning.value = true
            fileStorage.saveDocumentFromUri(uri)
                .onSuccess { saved ->
                    val ocrResult = ocrEngine.extractTextFromFile(saved.filePath, saved.mimeType)
                    val docId = repository.saveDocument(
                        DocumentEntity(
                            title = title.trim().ifEmpty { saved.displayName },
                            description = ocrResult.confidenceNote,
                            filePath = saved.filePath,
                            mimeType = saved.mimeType,
                            category = category,
                            extractedText = ocrResult.text,
                            isOcrVerified = false,
                            notes = notes.trim(),
                            linkedItemId = linkedItemId
                        )
                    )
                    refreshStorageStats()
                    _isOcrRunning.value = false
                    _messages.emit("Document saved offline with local OCR")
                    onSaved(docId)
                }
                .onFailure { err ->
                    _isOcrRunning.value = false
                    _messages.emit(err.message ?: "Failed to import document")
                }
        }
    }

    fun saveCapturedDocumentBitmap(
        bitmap: Bitmap,
        title: String,
        category: String,
        notes: String,
        linkedItemId: Long?,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isOcrRunning.value = true
            val saved = fileStorage.saveDocumentBitmap(bitmap, title.ifBlank { "Scanned_Document" })
            val ocrResult = ocrEngine.extractTextFromFile(saved.filePath, saved.mimeType)
            val docId = repository.saveDocument(
                DocumentEntity(
                    title = title.trim().ifEmpty { saved.displayName },
                    description = ocrResult.confidenceNote,
                    filePath = saved.filePath,
                    mimeType = saved.mimeType,
                    category = category,
                    extractedText = ocrResult.text,
                    isOcrVerified = false,
                    notes = notes.trim(),
                    linkedItemId = linkedItemId
                )
            )
            refreshStorageStats()
            _isOcrRunning.value = false
            _messages.emit("Scanned document saved offline")
            onSaved(docId)
        }
    }

    fun updateDocumentOcrAndNotes(
        doc: DocumentEntity,
        newTitle: String,
        newCategory: String,
        newExtractedText: String,
        newNotes: String,
        verified: Boolean
    ) {
        viewModelScope.launch {
            repository.saveDocument(
                doc.copy(
                    title = newTitle.trim().ifEmpty { doc.title },
                    category = newCategory,
                    extractedText = newExtractedText,
                    notes = newNotes,
                    isOcrVerified = verified,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _messages.emit(if (verified) "Document text saved & verified" else "Document updated")
        }
    }

    fun rerunDocumentOcr(doc: DocumentEntity) {
        viewModelScope.launch {
            _isOcrRunning.value = true
            val result = ocrEngine.extractTextFromFile(doc.filePath, doc.mimeType)
            repository.saveDocument(
                doc.copy(
                    extractedText = result.text,
                    description = result.confidenceNote,
                    isOcrVerified = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _isOcrRunning.value = false
            _messages.emit(if (result.success) "OCR re-scan complete" else result.confidenceNote)
        }
    }

    fun deleteDocument(docId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
            refreshStorageStats()
            _messages.emit("Document removed")
            onDeleted()
        }
    }

    fun saveReminder(
        existingId: Long? = null,
        itemId: Long?,
        title: String,
        description: String,
        reminderType: String,
        reminderDate: Long
    ) {
        viewModelScope.launch {
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty()) {
                _messages.emit("Reminder title cannot be empty")
                return@launch
            }
            val id = repository.saveReminder(
                ReminderEntity(
                    id = existingId ?: 0L,
                    itemId = itemId,
                    title = cleanTitle,
                    description = description.trim(),
                    reminderType = reminderType,
                    reminderDate = reminderDate,
                    isCompleted = false
                )
            )
            repository.getReminderById(id)?.let { reminderScheduler.scheduleReminder(it) }
            refreshStorageStats()
            _messages.emit("Reminder scheduled locally")
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            val next = !reminder.isCompleted
            repository.setReminderCompleted(reminder.id, next)
            if (next) {
                reminderScheduler.cancelReminder(reminder.id)
                _messages.emit("Reminder completed")
            } else {
                reminderScheduler.scheduleReminder(reminder.copy(isCompleted = false))
                _messages.emit("Reminder reopened")
            }
        }
    }

    fun deleteReminder(reminderId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(reminderId)
            repository.deleteReminder(reminderId)
            refreshStorageStats()
            _messages.emit("Reminder deleted")
        }
    }

    fun exportBackup(targetUri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Processing
            backupManager.exportBackupToUri(targetUri)
                .onSuccess { summary ->
                    _backupState.value = BackupUiState.Completed(
                        "Exported ${summary.itemCount} items, ${summary.locationCount} spaces, ${summary.documentCount} documents (${summary.mediaFilesCount} files)."
                    )
                }
                .onFailure { err ->
                    _backupState.value = BackupUiState.Error(err.message ?: "Backup export failed")
                }
        }
    }

    fun inspectBackupForRestore(sourceUri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Processing
            backupManager.inspectBackup(sourceUri)
                .onSuccess { summary ->
                    _backupState.value = BackupUiState.ReadyToRestore(sourceUri.toString(), summary)
                }
                .onFailure { err ->
                    _backupState.value = BackupUiState.Error(err.message ?: "Invalid backup file")
                }
        }
    }

    fun confirmRestoreBackup(uriString: String) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Processing
            backupManager.restoreBackupFromUri(Uri.parse(uriString))
                .onSuccess { summary ->
                    reminderScheduler.cancelAll()
                    repository.getPendingReminders().forEach { rem ->
                        if (rem.reminderDate > System.currentTimeMillis() - 60_000L) {
                            reminderScheduler.scheduleReminder(rem)
                        }
                    }
                    refreshStorageStats()
                    _backupState.value = BackupUiState.Completed(
                        "Restored ${summary.itemCount} items, ${summary.locationCount} spaces, ${summary.documentCount} documents, and ${summary.reminderCount} reminders."
                    )
                }
                .onFailure { err ->
                    _backupState.value = BackupUiState.Error(err.message ?: "Restore failed")
                }
        }
    }

    fun resetBackupState() {
        _backupState.value = BackupUiState.Idle
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepo.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepo.setLanguage(language) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setNotificationsEnabled(enabled) }
    }

    fun enableAppLockWithPin(pin: String, enableBiometric: Boolean) {
        viewModelScope.launch {
            val (hash, salt) = appLockManager.createSaltedPinHash(pin)
            preferencesRepo.setAppLock(enabled = true, pinHash = hash, pinSalt = salt, biometric = enableBiometric)
            _isUnlockedThisSession.value = true
            _messages.emit("NESTRA App Lock enabled")
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            preferencesRepo.setAppLock(enabled = false, pinHash = "", pinSalt = "", biometric = false)
            _isUnlockedThisSession.value = true
            _messages.emit("App Lock disabled")
        }
    }

    fun toggleBiometricLock(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setBiometricEnabled(enabled) }
    }

    fun verifyAndUnlockWithPin(pin: String): Boolean {
        val prefs = uiState.value.preferences
        val ok = appLockManager.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
        if (ok) _isUnlockedThisSession.value = true
        return ok
    }

    fun unlockWithBiometric() {
        _isUnlockedThisSession.value = true
    }

    fun lockVaultNow() {
        _isUnlockedThisSession.value = false
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            reminderScheduler.cancelAll()
            repository.deleteAllLocalData()
            preferencesRepo.resetAllPreferences()
            _searchQuery.value = ""
            refreshStorageStats()
            _messages.emit("All local NESTRA data deleted")
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageStats.value = repository.computeStorageStats()
        }
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch { _messages.emit(msg) }
    }

    private data class CoreCollections(
        val items: List<ItemWithDetails>,
        val categories: List<CategoryEntity>,
        val nodes: List<LocationNode>,
        val docs: List<DocumentEntity>,
        val reminders: List<ReminderEntity>
    )

    private data class AuxState(
        val history: List<com.example.nestra.data.entities.SearchHistoryEntity>,
        val totalItems: Int,
        val totalSpaces: Int,
        val recentWeek: Int,
        val prefs: com.example.nestra.data.repository.UserPreferences
    )

    private data class UiControls(
        val query: String,
        val filter: ExploreFilterState,
        val backup: BackupUiState,
        val qr: QrLabelPreview?,
        val ocr: Boolean
    )
}
