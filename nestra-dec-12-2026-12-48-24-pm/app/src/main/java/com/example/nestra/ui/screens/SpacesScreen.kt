package com.example.nestra.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationDeleteStrategy
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.ui.components.ItemMemoryCard
import com.example.nestra.ui.components.NestraSurfaceCard
import com.example.nestra.viewmodel.NestraMainUiState

@Composable
fun SpacesScreen(
    uiState: NestraMainUiState,
    selectedParentId: Long?,
    onSelectParentId: (Long?) -> Unit,
    onCreateLocation: (String, Long?, String, String) -> Unit,
    onRenameLocation: (Long, String) -> Unit,
    onDeleteLocation: (Long, LocationDeleteStrategy, Long?) -> Unit,
    onOpenQrLabel: (LocationNode) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenItem: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onAddItemInSpace: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var spaceSearch by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LocationNode?>(null) }
    var deleteTarget by remember { mutableStateOf<LocationNode?>(null) }

    val nodeById = remember(uiState.locationNodes) {
        uiState.locationNodes.associateBy { it.location.id }
    }
    val currentNode = selectedParentId?.let { nodeById[it] }

    if (selectedParentId != null) {
        BackHandler {
            onSelectParentId(currentNode?.location?.parentLocationId)
        }
    }

    // Build clickable ancestor chain
    val breadcrumbs = remember(selectedParentId, nodeById) {
        val chain = mutableListOf<LocationNode>()
        var curr = currentNode
        val seen = mutableSetOf<Long>()
        while (curr != null && seen.add(curr.location.id)) {
            chain.add(curr)
            curr = curr.location.parentLocationId?.let { nodeById[it] }
        }
        chain.reversed()
    }

    val childSpaces = remember(uiState.locationNodes, selectedParentId, spaceSearch) {
        val base = if (spaceSearch.isNotBlank()) {
            val q = spaceSearch.trim().lowercase()
            uiState.locationNodes.filter {
                it.location.name.lowercase().contains(q) || it.breadcrumb.lowercase().contains(q)
            }
        } else {
            uiState.locationNodes.filter { it.location.parentLocationId == selectedParentId }
        }
        base
    }

    val itemsInCurrentSpace = remember(uiState.allItems, selectedParentId, spaceSearch) {
        if (selectedParentId == null && spaceSearch.isBlank()) {
            emptyList()
        } else if (spaceSearch.isNotBlank()) {
            val q = spaceSearch.trim().lowercase()
            uiState.allItems.filter {
                it.item.name.lowercase().contains(q) || it.breadcrumb.lowercase().contains(q)
            }
        } else {
            uiState.allItems.filter { it.item.locationId == selectedParentId }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("spaces_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedParentId != null) {
                    IconButton(onClick = { onSelectParentId(currentNode?.location?.parentLocationId) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go up one space")
                    }
                }
                Column {
                    Text(
                        text = currentNode?.location?.name ?: "Spaces & Containers",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = currentNode?.breadcrumb ?: "HOME \u2022 ${uiState.totalSpaces} spaces",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenQrScanner,
                    modifier = Modifier.testTag("spaces_scan_qr_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan space QR", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_space_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Space")
                }
            }
        }

        // Breadcrumb Trail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AssistChip(
                onClick = { onSelectParentId(null) },
                leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("HOME") }
            )
            breadcrumbs.forEach { node ->
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                AssistChip(
                    onClick = { onSelectParentId(node.location.id) },
                    label = { Text(node.location.name) }
                )
            }
        }

        // Search inside spaces
        OutlinedTextField(
            value = spaceSearch,
            onValueChange = { spaceSearch = it },
            label = { Text("Search spaces or items inside…") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentNode != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenQrLabel(currentNode) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("QR Box Label")
                        }
                        Button(
                            onClick = { onAddItemInSpace(currentNode.location.id) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Item Here")
                        }
                    }
                }
            }

            if (childSpaces.isEmpty() && itemsInCurrentSpace.isEmpty()) {
                item {
                    NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (selectedParentId == null) "No Spaces Created Yet" else "Nothing Inside This Space Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Build your physical hierarchy like Bedroom \u2192 Wardrobe \u2192 Top Drawer \u2192 Blue Folder, or generate printable QR labels for storage boxes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedParentId == null) "Create First Room" else "Add Nested Space")
                        }
                    }
                }
            }

            if (childSpaces.isNotEmpty()) {
                item {
                    Text(
                        text = if (spaceSearch.isNotBlank()) "Matching Spaces" else "Sub-Spaces (${childSpaces.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(childSpaces, key = { "loc_${it.location.id}" }) { node ->
                    NestraSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("space_card_${node.location.id}"),
                        onClick = { onSelectParentId(node.location.id) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(node.location.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${node.location.locationType} \u2022 ${node.totalItemCount} item(s) \u2022 ${node.childCount} sub-space(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onOpenQrLabel(node) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = "QR Label", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(
                                onClick = { renameTarget = node },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename space")
                            }
                            IconButton(
                                onClick = { deleteTarget = node },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete space", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (itemsInCurrentSpace.isNotEmpty()) {
                item {
                    Text(
                        text = "Items Stored Here (${itemsInCurrentSpace.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(itemsInCurrentSpace, key = { "space_item_${it.item.id}" }) { details ->
                    ItemMemoryCard(
                        details = details,
                        onClick = { onOpenItem(details.item.id) },
                        onToggleFavorite = { onToggleFavorite(details.item.id, details.item.isFavorite) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var newName by remember { mutableStateOf("") }
        var newType by remember {
            mutableStateOf(if (selectedParentId == null) LocationEntity.TYPE_ROOM else LocationEntity.TYPE_DRAWER)
        }
        var newNotes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (currentNode == null) "Create Space" else "Add Inside ${currentNode.location.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Space Name (e.g., Bedroom, Top Drawer, Blue Folder)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_space_name_input")
                    )
                    Text("Type", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LocationEntity.ALL_TYPES.forEach { t ->
                            FilterChip(
                                selected = newType == t,
                                onClick = { newType = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newNotes,
                        onValueChange = { newNotes = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateLocation(newName, selectedParentId, newType, newNotes)
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_space_button")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { node ->
        var updatedName by remember(node.location.id) { mutableStateOf(node.location.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Space") },
            text = {
                OutlinedTextField(
                    value = updatedName,
                    onValueChange = { updatedName = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (updatedName.isNotBlank()) {
                            onRenameLocation(node.location.id, updatedName)
                            renameTarget = null
                        }
                    }
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { node ->
        var strategy by remember { mutableStateOf(LocationDeleteStrategy.MOVE_TO_PARENT) }
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${node.location.name}\"?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (node.totalItemCount > 0 || node.childCount > 0) {
                            "This space contains ${node.totalItemCount} item(s) and ${node.childCount} sub-space(s). Choose what should happen to stored items:"
                        } else {
                            "This space is currently empty. Confirm deletion?"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (node.totalItemCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = strategy == LocationDeleteStrategy.MOVE_TO_PARENT,
                                onClick = { strategy = LocationDeleteStrategy.MOVE_TO_PARENT }
                            )
                            Text("Move items to parent space (Safe)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = strategy == LocationDeleteStrategy.UNASSIGN_LOCATION,
                                onClick = { strategy = LocationDeleteStrategy.UNASSIGN_LOCATION }
                            )
                            Text("Keep items, clear location", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = strategy == LocationDeleteStrategy.DELETE_ITEMS_TOO,
                                onClick = { strategy = LocationDeleteStrategy.DELETE_ITEMS_TOO }
                            )
                            Text("Delete space and all items inside", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLocation(node.location.id, strategy, node.location.parentLocationId)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Space") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}
