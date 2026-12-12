package com.example.nestra.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.nestra.search.VoiceSearchState
import com.example.nestra.ui.components.ItemMemoryCard
import com.example.nestra.ui.components.ItemThumbnail
import com.example.nestra.ui.components.LocationBreadcrumbPill
import com.example.nestra.ui.components.NestraLogoMark
import com.example.nestra.ui.components.NestraSearchBar
import com.example.nestra.ui.components.NestraSurfaceCard
import com.example.nestra.viewmodel.NestraMainUiState

@Composable
fun HomeScreen(
    uiState: NestraMainUiState,
    voiceState: VoiceSearchState,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteHistoryQuery: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenAddItem: (Boolean) -> Unit,
    onOpenItem: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onOpenSpace: (Long) -> Unit,
    onOpenDocumentsTab: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoiceFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingVoiceLaunch by remember { mutableStateOf(false) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceSearch()
        } else {
            onVoiceFeedback("Microphone permission denied. Type your search query instead.")
        }
    }

    LaunchedEffect(voiceState) {
        if (voiceState is VoiceSearchState.Unavailable) {
            onVoiceFeedback(voiceState.message)
        }
    }

    val pendingRemindersCount = remember(uiState.reminders) {
        uiState.reminders.count { !it.isCompleted }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Futuristic Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_nestra_header_mesh),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.32f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NestraLogoMark(size = 42.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "NESTRA",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Your memory, always with you.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onOpenReminders,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_reminders_button")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Filled.Alarm,
                                        contentDescription = "Reminders",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (pendingRemindersCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondary)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Open Settings",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    NestraSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = onSearchSubmit,
                        onVoiceClick = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                onStartVoiceSearch()
                            } else {
                                pendingVoiceLaunch = true
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onQrScanClick = onOpenQrScanner,
                        isListening = voiceState is VoiceSearchState.Listening
                    )

                    // Recent Searches / Suggestions Strip
                    if (uiState.searchQuery.isBlank() && uiState.recentSearches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Recent searches",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            uiState.recentSearches.take(6).forEach { entry ->
                                AssistChip(
                                    onClick = { onSearchQueryChange(entry.query) },
                                    label = { Text(entry.query, maxLines = 1) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove ${entry.query}",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onDeleteHistoryQuery(entry.query) }
                                        )
                                    }
                                )
                            }
                            TextButton(onClick = onClearHistory) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else if (uiState.searchQuery.isNotBlank() && uiState.searchSuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.searchSuggestions.take(5).forEach { suggestion ->
                                AssistChip(
                                    onClick = { onSearchQueryChange(suggestion) },
                                    label = { Text(suggestion, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Search Results Mode
        val activeSearch = uiState.searchResults
        if (activeSearch != null) {
            if (activeSearch.isEmpty) {
                item {
                    NestraSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        highlighted = true
                    ) {
                        Text(
                            text = "No memories matched \"${activeSearch.query}\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try searching by room, container, tag, or save this as a new item in your NESTRA vault.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onOpenAddItem(false) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Item Now")
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "${activeSearch.totalHits} Result(s) for \"${activeSearch.query}\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                items(activeSearch.items, key = { "hit_item_${it.details.item.id}" }) { hit ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        ItemMemoryCard(
                            details = hit.details,
                            badgeText = hit.matchedField,
                            onClick = { onOpenItem(hit.details.item.id) },
                            onToggleFavorite = {
                                onToggleFavorite(hit.details.item.id, hit.details.item.isFavorite)
                            }
                        )
                    }
                }

                if (activeSearch.locations.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matching Spaces",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                    items(activeSearch.locations, key = { "hit_loc_${it.node.location.id}" }) { hit ->
                        NestraSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            onClick = { onOpenSpace(hit.node.location.id) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hit.node.location.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        hit.node.breadcrumb,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    "${hit.node.totalItemCount} items",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (activeSearch.documents.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matching Documents & OCR Text",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                    items(activeSearch.documents, key = { "hit_doc_${it.document.id}" }) { hit ->
                        NestraSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            onClick = onOpenDocumentsTab,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hit.document.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${hit.document.category} \u2022 Matched in ${hit.matchedField}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Add,
                    label = "Add Item",
                    highlighted = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_add_item_button"),
                    onClick = { onOpenAddItem(false) }
                )
                QuickActionTile(
                    icon = Icons.Filled.CameraAlt,
                    label = "Scan Item",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_scan_item_button"),
                    onClick = { onOpenAddItem(true) }
                )
                QuickActionTile(
                    icon = Icons.Filled.Description,
                    label = "Docs",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_docs_button"),
                    onClick = onOpenDocumentsTab
                )
                QuickActionTile(
                    icon = Icons.Filled.QrCodeScanner,
                    label = "Scan QR",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_qr_button"),
                    onClick = onOpenQrScanner
                )
            }
        }

        // Live Database Statistics
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    value = uiState.totalItems.toString(),
                    label = "Saved Items",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = uiState.totalSpaces.toString(),
                    label = "Spaces",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = uiState.recentWeekCount.toString(),
                    label = "Added 7d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Empty State Onboarding when database has 0 items
        if (uiState.totalItems == 0) {
            item {
                NestraSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("empty_vault_card"),
                    highlighted = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nestra_empty_vault),
                        contentDescription = "NESTRA offline memory vault illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Your Memory Vault Awaits",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Never lose track of your passport, keys, headphones, warranty cards, or storage boxes again. Everything stays 100% private and offline on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenAddItem(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("empty_add_first_item_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Item")
                        }
                        OutlinedButton(
                            onClick = { onOpenSpace(0L) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Place, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Space")
                        }
                    }
                }
            }
        } else {
            // Recently Added
            if (uiState.recentlyAdded.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recently Added")
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.recentlyAdded, key = { "recent_${it.item.id}" }) { details ->
                            NestraSurfaceCard(
                                modifier = Modifier.width(204.dp),
                                onClick = { onOpenItem(details.item.id) },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                ItemThumbnail(
                                    imagePath = details.item.imagePath,
                                    thumbnailPath = details.item.thumbnailPath,
                                    categoryIcon = details.category?.icon,
                                    contentDescription = details.item.name,
                                    size = 110.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = details.item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LocationBreadcrumbPill(breadcrumb = details.breadcrumb)
                            }
                        }
                    }
                }
            }

            // Frequently Accessed
            if (uiState.frequentlyAccessed.isNotEmpty()) {
                item {
                    SectionHeader(title = "Frequently Accessed")
                }
                items(uiState.frequentlyAccessed.take(4), key = { "freq_${it.item.id}" }) { details ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        ItemMemoryCard(
                            details = details,
                            badgeText = "${details.item.accessCount}x",
                            onClick = { onOpenItem(details.item.id) },
                            onToggleFavorite = { onToggleFavorite(details.item.id, details.item.isFavorite) }
                        )
                    }
                }
            }
        }

        // Your Spaces
        if (uiState.locationNodes.isNotEmpty()) {
            item {
                SectionHeader(title = "Your Spaces")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.locationNodes.take(10), key = { "space_${it.location.id}" }) { node ->
                        NestraSurfaceCard(
                            modifier = Modifier.width(172.dp),
                            onClick = { onOpenSpace(node.location.id) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = node.location.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = node.breadcrumb,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${node.totalItemCount} item(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    NestraSurfaceCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}
