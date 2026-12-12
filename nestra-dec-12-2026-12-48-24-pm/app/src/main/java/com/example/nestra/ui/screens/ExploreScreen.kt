package com.example.nestra.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.ui.components.CameraCaptureDialog
import com.example.nestra.ui.components.ItemMemoryCard
import com.example.nestra.ui.components.NestraFormatters
import com.example.nestra.ui.components.NestraSurfaceCard
import com.example.nestra.viewmodel.ExploreTab
import com.example.nestra.viewmodel.ItemSortOrder
import com.example.nestra.viewmodel.NestraMainUiState

@Composable
fun ExploreScreen(
    uiState: NestraMainUiState,
    onSelectTab: (ExploreTab) -> Unit,
    onSelectSort: (ItemSortOrder) -> Unit,
    onSelectCategoryFilter: (Long?) -> Unit,
    onSelectLocationFilter: (Long?) -> Unit,
    onOpenItem: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onImportDocumentUri: (Uri, String, String, String, Long?, (Long) -> Unit) -> Unit,
    onSaveCapturedDocBitmap: (Bitmap, String, String, String, Long?, (Long) -> Unit) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = uiState.exploreFilter
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showAddDocDialog by remember { mutableStateOf(false) }
    var docSearchQuery by remember { mutableStateOf("") }

    val baseItems = when (filter.activeTab) {
        ExploreTab.ALL -> uiState.allItems
        ExploreTab.RECENT_ADDED -> uiState.recentlyAdded
        ExploreTab.RECENT_VIEWED -> uiState.recentlyViewed
        ExploreTab.FREQUENT -> uiState.frequentlyAccessed
        ExploreTab.FAVORITES -> uiState.favoriteItems
        ExploreTab.CATEGORIES, ExploreTab.DOCUMENTS -> uiState.allItems
    }

    val filteredItems = remember(baseItems, filter) {
        val step1 = baseItems.filter { item ->
            val catOk = filter.selectedCategoryId == null || item.item.categoryId == filter.selectedCategoryId
            val locOk = filter.selectedLocationId == null || item.item.locationId == filter.selectedLocationId
            catOk && locOk
        }
        when (filter.sortOrder) {
            ItemSortOrder.NEWEST -> step1.sortedByDescending { it.item.createdAt }
            ItemSortOrder.OLDEST -> step1.sortedBy { it.item.createdAt }
            ItemSortOrder.ALPHABETICAL -> step1.sortedBy { it.item.name.lowercase() }
            ItemSortOrder.RECENTLY_ACCESSED -> step1.sortedByDescending { it.item.lastAccessedAt }
        }
    }

    val filteredDocs = remember(uiState.documents, docSearchQuery) {
        if (docSearchQuery.isBlank()) uiState.documents
        else {
            val q = docSearchQuery.trim().lowercase()
            uiState.documents.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.extractedText.lowercase().contains(q) ||
                    it.notes.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen")
    ) {
        // Header + Sort/Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Explore Vault", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "${uiState.totalItems} items \u2022 ${uiState.documents.size} documents",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(filter.sortOrder.label, maxLines = 1)
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        ItemSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.label) },
                                onClick = {
                                    onSelectSort(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(onClick = { showFilterDialog = true }) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Filter", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Section Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExploreTab.entries.forEach { tab ->
                FilterChip(
                    selected = filter.activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("explore_tab_${tab.name.lowercase()}")
                )
            }
        }

        if (uiState.isOcrRunning) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (filter.activeTab) {
            ExploreTab.CATEGORIES -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.categories, key = { it.id }) { cat ->
                        val count = uiState.allItems.count { it.item.categoryId == cat.id }
                        NestraSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onSelectCategoryFilter(cat.id)
                                onSelectTab(ExploreTab.ALL)
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = NestraFormatters.categoryIcon(cat.icon),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "$count item(s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            ExploreTab.DOCUMENTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = docSearchQuery,
                                onValueChange = { docSearchQuery = it },
                                label = { Text("Search docs & OCR text") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showAddDocDialog = true },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_document_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Doc")
                            }
                        }
                    }

                    if (filteredDocs.isEmpty()) {
                        item {
                            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No Documents Stored Yet", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Save receipts, warranty cards, bills, manuals, or ID copies. NESTRA runs offline OCR on-device so you can search extracted serials and text anytime.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredDocs, key = { it.id }) { doc ->
                            NestraSurfaceCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("document_card_${doc.id}"),
                                onClick = { onOpenDocument(doc.id) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (doc.mimeType == "application/pdf") Icons.Filled.PictureAsPdf else Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = doc.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (doc.isOcrVerified) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = "OCR verified",
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${doc.category} \u2022 ${NestraFormatters.formatDate(doc.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (doc.extractedText.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = doc.extractedText.replace("\n", " "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filter.selectedCategoryId != null || filter.selectedLocationId != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Active filters applied",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(onClick = {
                                    onSelectCategoryFilter(null)
                                    onSelectLocationFilter(null)
                                }) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No matching items", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Try clearing your active filter or add a new item using the Add tab.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.item.id }) { details ->
                            ItemMemoryCard(
                                details = details,
                                onClick = { onOpenItem(details.item.id) },
                                onToggleFavorite = { onToggleFavorite(details.item.id, details.item.isFavorite) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Explore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Category", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = filter.selectedCategoryId == null,
                            onClick = { onSelectCategoryFilter(null) },
                            label = { Text("All") }
                        )
                        uiState.categories.forEach { cat ->
                            FilterChip(
                                selected = filter.selectedCategoryId == cat.id,
                                onClick = { onSelectCategoryFilter(cat.id) },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Space", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = filter.selectedLocationId == null,
                            onClick = { onSelectLocationFilter(null) },
                            label = { Text("All Spaces") }
                        )
                        uiState.locationNodes.forEach { node ->
                            FilterChip(
                                selected = filter.selectedLocationId == node.location.id,
                                onClick = { onSelectLocationFilter(node.location.id) },
                                label = { Text(node.location.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Done") }
            }
        )
    }

    if (showAddDocDialog) {
        AddDocumentDialog(
            items = uiState.allItems,
            onDismiss = { showAddDocDialog = false },
            onImportUri = { uri, title, cat, notes, itemId ->
                showAddDocDialog = false
                onImportDocumentUri(uri, title, cat, notes, itemId) { newDocId ->
                    onOpenDocument(newDocId)
                }
            },
            onSaveCapturedBitmap = { bmp, title, cat, notes, itemId ->
                showAddDocDialog = false
                onSaveCapturedDocBitmap(bmp, title, cat, notes, itemId) { newDocId ->
                    onOpenDocument(newDocId)
                }
            },
            onError = onError
        )
    }
}

@Composable
private fun AddDocumentDialog(
    items: List<com.example.nestra.domain.model.ItemWithDetails>,
    onDismiss: () -> Unit,
    onImportUri: (Uri, String, String, String, Long?) -> Unit,
    onSaveCapturedBitmap: (Bitmap, String, String, String, Long?) -> Unit,
    onError: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DocumentEntity.CATEGORY_WARRANTY) }
    var notes by remember { mutableStateOf("") }
    var linkedItemId by remember { mutableStateOf<Long?>(null) }
    var showCamera by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportUri(uri, title, category, notes, linkedItemId)
        }
    }

    val pdfOrDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUri(uri, title, category, notes, linkedItemId)
        }
    }

    if (showCamera) {
        CameraCaptureDialog(
            title = "Scan Document for Offline OCR",
            onPhotoCaptured = { bmp ->
                showCamera = false
                onSaveCapturedBitmap(bmp, title, category, notes, linkedItemId)
            },
            onDismiss = { showCamera = false },
            onError = onError
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Offline Document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title (e.g., Washing Machine Warranty)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DocumentEntity.ALL_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                if (items.isNotEmpty()) {
                    Text("Link to Item (optional)", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = linkedItemId == null,
                            onClick = { linkedItemId = null },
                            label = { Text("None") }
                        )
                        items.take(8).forEach { itw ->
                            FilterChip(
                                selected = linkedItemId == itw.item.id,
                                onClick = { linkedItemId = itw.item.id },
                                label = { Text(itw.item.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { showCamera = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Photograph Document (Auto OCR)")
                }
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import Image from Gallery")
                }
                OutlinedButton(
                    onClick = {
                        pdfOrDocPicker.launch(arrayOf("application/pdf", "image/*"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import PDF or Document File")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
