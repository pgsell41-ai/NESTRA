package com.example.nestra.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.reminders.NotificationHelper
import com.example.nestra.ui.components.NestraDatePickerDialog
import com.example.nestra.ui.components.NestraFormatters
import com.example.nestra.ui.components.NestraSurfaceCard

private enum class ReminderTab(val label: String) {
    UPCOMING("Upcoming"),
    EXPIRED("Expired / Due"),
    COMPLETED("Completed")
}

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    items: List<ItemWithDetails>,
    preselectedItemId: Long? = null,
    preselectedItemName: String? = null,
    onBack: () -> Unit,
    onSaveReminder: (Long?, Long?, String, String, String, Long) -> Unit,
    onToggleCompleted: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onNotificationPermissionResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var selectedTab by remember { mutableStateOf(ReminderTab.UPCOMING) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var showCreateDialog by remember(preselectedItemId) { mutableStateOf(preselectedItemId != null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        onNotificationPermissionResult(
            if (granted) "Reminder notifications enabled"
            else "Notification permission denied. Reminders still appear inside NESTRA."
        )
    }

    val now = System.currentTimeMillis()
    val filtered = remember(reminders, selectedTab, now) {
        when (selectedTab) {
            ReminderTab.UPCOMING -> reminders.filter { !it.isCompleted && it.reminderDate >= now }
            ReminderTab.EXPIRED -> reminders.filter { !it.isCompleted && it.reminderDate < now }
            ReminderTab.COMPLETED -> reminders.filter { it.isCompleted }
        }
    }

    val itemMap = remember(items) { items.associateBy { it.item.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("reminders_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Warranties & Reminders", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${reminders.count { !it.isCompleted }} active offline alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Button(
                onClick = {
                    editingReminder = null
                    showCreateDialog = true
                },
                modifier = Modifier.testTag("add_reminder_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New")
            }
        }

        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            NestraSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                highlighted = true
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Allow notifications so NESTRA can alert you offline before warranties expire.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Allow")
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReminderTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No ${selectedTab.label.lowercase()} reminders", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Create warranty expiry, maintenance, replacement, or custom reminders scheduled locally via WorkManager.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { rem ->
                    val linkedItem = rem.itemId?.let { itemMap[it] }
                    NestraSurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rem.isCompleted,
                                onCheckedChange = { onToggleCompleted(rem) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${rem.reminderType} \u2022 ${NestraFormatters.formatDate(rem.reminderDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (!rem.isCompleted && rem.reminderDate < now) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                if (linkedItem != null) {
                                    Text(
                                        text = "Item: ${linkedItem.item.name} (${linkedItem.breadcrumb})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (rem.description.isNotBlank()) {
                                    Text(rem.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = {
                                editingReminder = rem
                                showCreateDialog = true
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit reminder")
                            }
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val base = editingReminder
        var title by remember(base) {
            mutableStateOf(
                base?.title ?: preselectedItemName?.let { "$it Reminder" }.orEmpty()
            )
        }
        var desc by remember(base) { mutableStateOf(base?.description.orEmpty()) }
        var type by remember(base) { mutableStateOf(base?.reminderType ?: ReminderEntity.TYPE_WARRANTY) }
        var itemId by remember(base) { mutableStateOf(base?.itemId ?: preselectedItemId) }
        var dateMillis by remember(base) {
            mutableStateOf(base?.reminderDate ?: (System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
        }
        var showDatePicker by remember { mutableStateOf(false) }

        if (showDatePicker) {
            NestraDatePickerDialog(
                initialMillis = dateMillis,
                onDateSelected = { dateMillis = it },
                onDismiss = { showDatePicker = false }
            )
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (base == null) "Schedule Reminder" else "Edit Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reminder Title *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_title_input")
                    )
                    Text("Type", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReminderEntity.ALL_TYPES.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Date: ${NestraFormatters.formatDate(dateMillis)}")
                    }
                    if (items.isNotEmpty()) {
                        Text("Linked Item (optional)", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = itemId == null,
                                onClick = { itemId = null },
                                label = { Text("None") }
                            )
                            items.take(10).forEach { itw ->
                                FilterChip(
                                    selected = itemId == itw.item.id,
                                    onClick = { itemId = itw.item.id },
                                    label = { Text(itw.item.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Notes / Details") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onSaveReminder(base?.id, itemId, title, desc, type, dateMillis)
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_reminder_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
