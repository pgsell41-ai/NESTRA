package com.example.nestra.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.repository.NestraRepository
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.ui.components.CameraCaptureDialog
import com.example.nestra.ui.components.NestraDatePickerDialog
import com.example.nestra.ui.components.NestraFormatters
import com.example.nestra.ui.components.NestraSurfaceCard
import com.example.nestra.utils.FileStorageManager
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun AddEditItemScreen(
    existingItem: ItemWithDetails?,
    categories: List<CategoryEntity>,
    locationNodes: List<LocationNode>,
    fileStorage: FileStorageManager,
    preselectedLocationId: Long? = null,
    openCameraOnLaunch: Boolean = false,
    showBackButton: Boolean = false,
    onBack: () -> Unit,
    onAddCategory: (String, (CategoryEntity) -> Unit) -> Unit,
    onSaveItem: (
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
        createWarrantyReminder: Boolean
    ) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val scope = rememberCoroutineScope()

    var name by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.name.orEmpty()) }
    var description by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.description.orEmpty()) }
    var imagePath by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.imagePath) }
    var thumbnailPath by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.thumbnailPath) }
    val additionalPaths = remember(existingItem?.item?.id) {
        mutableStateListOf<String>().apply {
            existingItem?.additionalImages?.let { addAll(it) }
        }
    }
    var selectedCategoryId by remember(existingItem?.item?.id, categories) {
        mutableStateOf(existingItem?.item?.categoryId ?: categories.firstOrNull()?.id)
    }
    var selectedLocationId by remember(existingItem?.item?.id, preselectedLocationId) {
        mutableStateOf(existingItem?.item?.locationId ?: preselectedLocationId)
    }
    var useCustomHierarchy by remember(existingItem?.item?.id) {
        mutableStateOf(existingItem?.item?.locationId == null && preselectedLocationId == null)
    }
    var inlineRoom by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.roomName.orEmpty()) }
    var inlineStorage by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.storageLocationName.orEmpty()) }
    var inlineContainer by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.containerName.orEmpty()) }
    var tags by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.tags.orEmpty()) }
    var notes by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.notes.orEmpty()) }
    var purchaseDate by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.purchaseDate) }
    var purchasePriceText by remember(existingItem?.item?.id) {
        mutableStateOf(existingItem?.item?.purchasePrice?.toString().orEmpty())
    }
    var warrantyExpiry by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.warrantyExpiry) }
    var isFavorite by remember(existingItem?.item?.id) { mutableStateOf(existingItem?.item?.isFavorite ?: false) }
    var createWarrantyReminder by remember { mutableStateOf(true) }

    var showCameraForMain by remember { mutableStateOf(false) }
    var showCameraForExtra by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var pickingPurchaseDate by remember { mutableStateOf(false) }
    var pickingWarrantyDate by remember { mutableStateOf(false) }

    LaunchedEffect(openCameraOnLaunch) {
        if (openCameraOnLaunch && existingItem == null) {
            showCameraForMain = true
        }
    }

    val mainGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fileStorage.saveImageFromUri(uri)
                    .onSuccess { res ->
                        imagePath = res.imagePath
                        thumbnailPath = res.thumbnailPath
                    }
                    .onFailure { onError(it.message ?: "Unable to import photo") }
            }
        }
    }

    val extraGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fileStorage.saveImageFromUri(uri)
                    .onSuccess { res -> additionalPaths.add(res.imagePath) }
                    .onFailure { onError(it.message ?: "Unable to import photo") }
            }
        }
    }

    if (showCameraForMain) {
        CameraCaptureDialog(
            title = "Photograph Item",
            onPhotoCaptured = { bmp ->
                showCameraForMain = false
                scope.launch {
                    val saved = fileStorage.saveBitmapAsItemPhoto(bmp)
                    imagePath = saved.imagePath
                    thumbnailPath = saved.thumbnailPath
                }
            },
            onDismiss = { showCameraForMain = false },
            onError = onError
        )
    }

    if (showCameraForExtra) {
        CameraCaptureDialog(
            title = "Add Extra Photo",
            onPhotoCaptured = { bmp ->
                showCameraForExtra = false
                scope.launch {
                    val saved = fileStorage.saveBitmapAsItemPhoto(bmp)
                    additionalPaths.add(saved.imagePath)
                }
            },
            onDismiss = { showCameraForExtra = false },
            onError = onError
        )
    }

    if (pickingPurchaseDate) {
        NestraDatePickerDialog(
            initialMillis = purchaseDate,
            onDateSelected = { purchaseDate = it },
            onDismiss = { pickingPurchaseDate = false }
        )
    }

    if (pickingWarrantyDate) {
        NestraDatePickerDialog(
            initialMillis = warrantyExpiry,
            onDateSelected = { warrantyExpiry = it },
            onDismiss = { pickingWarrantyDate = false }
        )
    }

    if (showNewCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("New Category") },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName) { created ->
                                selectedCategoryId = created.id
                            }
                            showNewCategoryDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("add_edit_item_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingItem == null) "Save New Memory" else "Edit Item",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Stored privately on-device. Works 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Photo Capture / Gallery Section
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Photographs", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                val mainFile = imagePath?.let { File(it) }?.takeIf { it.exists() }
                if (mainFile != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = mainFile,
                            contentDescription = "Main item photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                imagePath = null
                                thumbnailPath = null
                            },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Remove main photo",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showCameraForMain = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("take_photo_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (mainFile == null) "Take Photo" else "Retake")
                    }
                    OutlinedButton(
                        onClick = {
                            mainGalleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_gallery_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Additional Photos (${additionalPaths.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { showCameraForExtra = true }) { Text("+ Camera") }
                        TextButton(onClick = {
                            extraGalleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) { Text("+ Gallery") }
                    }
                }

                if (additionalPaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(additionalPaths, key = { it }) { path ->
                            Box(modifier = Modifier.size(80.dp)) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Additional photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                IconButton(
                                    onClick = { additionalPaths.remove(path) },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.TopEnd)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove additional photo",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Core Item Details
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Item Details", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name * (e.g., Passport, Headphones)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (color, brand, model)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_description_input"),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { showNewCategoryDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated, e.g., Travel, Audio)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_tags_input")
                )
            }
        }

        // Location Hierarchy Picker
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Where Is It Kept?", style = MaterialTheme.typography.titleMedium)
                    }
                    if (locationNodes.isNotEmpty()) {
                        TextButton(onClick = {
                            useCustomHierarchy = !useCustomHierarchy
                            if (useCustomHierarchy) selectedLocationId = null
                        }) {
                            Text(if (useCustomHierarchy) "Pick Existing" else "Type New Path")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (!useCustomHierarchy && locationNodes.isNotEmpty()) {
                    Text(
                        text = "Select a space or container from your hierarchy:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        locationNodes.take(16).forEach { node ->
                            val isSelected = selectedLocationId == node.location.id
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                onClick = { selectedLocationId = node.location.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = node.breadcrumb,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Enter the nested path (automatically creates Spaces if new):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inlineRoom,
                        onValueChange = { inlineRoom = it },
                        label = { Text("Room (e.g., Bedroom)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_room_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inlineStorage,
                        onValueChange = { inlineStorage = it },
                        label = { Text("Furniture / Storage (e.g., Top Drawer)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_storage_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inlineContainer,
                        onValueChange = { inlineContainer = it },
                        label = { Text("Container / Box (e.g., Blue Folder)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_container_input")
                    )
                }
            }
        }

        // Purchase, Warranty & Notes
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Purchase, Warranty & Notes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingPurchaseDate = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = purchaseDate?.let { NestraFormatters.formatDate(it) } ?: "Purchase Date",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { pickingWarrantyDate = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = warrantyExpiry?.let { NestraFormatters.formatDate(it) } ?: "Warranty Expiry",
                            maxLines = 1
                        )
                    }
                }

                if (warrantyExpiry != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Schedule local warranty expiry reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = createWarrantyReminder,
                            onCheckedChange = { createWarrantyReminder = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { purchasePriceText = it },
                    label = { Text("Purchase Price (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (serial number, reminders, details)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark as Favorite", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }
            }
        }

        // Save CTA
        item {
            Button(
                onClick = {
                    val price = purchasePriceText.trim().toDoubleOrNull()
                    onSaveItem(
                        existingItem?.item?.id,
                        name,
                        description,
                        imagePath,
                        thumbnailPath,
                        additionalPaths.toList(),
                        selectedCategoryId,
                        if (useCustomHierarchy) null else selectedLocationId,
                        inlineRoom,
                        inlineStorage,
                        inlineContainer,
                        tags,
                        notes,
                        purchaseDate,
                        price,
                        warrantyExpiry,
                        isFavorite,
                        createWarrantyReminder
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_item_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existingItem == null) "Save Item to NESTRA" else "Save Changes")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
