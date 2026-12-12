package com.example.nestra.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.nestra.data.repository.AppLanguage
import com.example.nestra.data.repository.ThemeMode
import com.example.nestra.ui.components.NestraFormatters
import com.example.nestra.ui.components.NestraLogoMark
import com.example.nestra.ui.components.NestraSurfaceCard
import com.example.nestra.viewmodel.BackupUiState
import com.example.nestra.viewmodel.NestraMainUiState

@Composable
fun SettingsScreen(
    uiState: NestraMainUiState,
    biometricAvailable: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onOpenReminders: () -> Unit,
    onEnableAppLock: (String, Boolean) -> Unit,
    onDisableAppLock: () -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onInspectBackupForRestore: (Uri) -> Unit,
    onConfirmRestoreBackup: (String) -> Unit,
    onResetBackupState: () -> Unit,
    onRefreshStorageStats: () -> Unit,
    onOpenAbout: () -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        onRefreshStorageStats()
    }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteStep1 by remember { mutableStateOf(false) }
    var showDeleteStep2 by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectBackupForRestore(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "100% offline personal vault controls",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Appearance
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.preferences.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Search & Voice Language", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = uiState.preferences.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
            }
        }

        // Notifications & Reminders
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reminder Notifications", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Local WorkManager alerts for warranties and tasks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.preferences.notificationsEnabled,
                        onCheckedChange = onNotificationsToggle
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenReminders,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage All Reminders (${uiState.reminders.size})")
                }
            }
        }

        // App Lock
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("App Lock", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (uiState.preferences.appLockEnabled) "PIN protection active" else "Protect sensitive items & documents with a PIN",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.preferences.appLockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showPinSetupDialog = true else onDisableAppLock()
                        },
                        modifier = Modifier.testTag("app_lock_switch")
                    )
                }

                if (uiState.preferences.appLockEnabled) {
                    if (biometricAvailable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Unlock with Fingerprint / Biometrics", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = uiState.preferences.biometricEnabled,
                                onCheckedChange = onBiometricToggle
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showPinSetupDialog = true },
                            modifier = Modifier.weight(1f)
                        ) { Text("Change PIN") }
                        Button(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f)
                        ) { Text("Lock Vault Now") }
                    }
                }
            }
        }

        // Backup & Restore
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Local Backup & Restore", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Export a single .nestra.zip archive containing your items, spaces, photos, documents, OCR text, and reminders using Android Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (val bState = uiState.backupState) {
                    is BackupUiState.Processing -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    is BackupUiState.Completed -> {
                        Text(
                            text = bState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    is BackupUiState.Error -> {
                        Text(
                            text = bState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> Unit
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            exportLauncher.launch("nestra_backup_${System.currentTimeMillis()}.nestra.zip")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // Storage Usage
        item {
            val stats = uiState.storageStats
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("On-Device Storage Usage", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (stats != null) {
                    StorageRow("Items & Spaces", "${stats.totalItems} items \u2022 ${stats.totalSpaces} spaces")
                    StorageRow("Documents & Reminders", "${stats.totalDocuments} docs \u2022 ${stats.totalReminders} reminders")
                    StorageRow("Database Size", NestraFormatters.formatBytes(stats.databaseBytes))
                    StorageRow("Photos & QR Labels", NestraFormatters.formatBytes(stats.imagesBytes))
                    StorageRow("Stored Documents", NestraFormatters.formatBytes(stats.documentsBytes))
                    StorageRow("Total NESTRA Footprint", NestraFormatters.formatBytes(stats.totalBytes))
                } else {
                    Text("Calculating storage…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Privacy & About NESTRA
        item {
            NestraSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenAbout
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        NestraLogoMark(size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("NESTRA v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Your World. Never Forgotten.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Produced by YUGAI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "NESTRA operates completely offline with zero cloud servers, zero accounts, and zero internet permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_about_button")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("About NESTRA")
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Privacy")
                    }
                }
            }
        }

        // Danger Zone: Delete All Local Data
        item {
            Button(
                onClick = { showDeleteStep1 = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_all_data_button")
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete All Local Data")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Confirm Restore Dialog (after validation succeeds)
    val backupState = uiState.backupState
    if (backupState is BackupUiState.ReadyToRestore) {
        val summary = backupState.summary
        AlertDialog(
            onDismissRequest = onResetBackupState,
            title = { Text("Restore NESTRA Backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup verified (Format v${summary.formatVersion}):")
                    Text("\u2022 ${summary.itemCount} items")
                    Text("\u2022 ${summary.locationCount} spaces")
                    Text("\u2022 ${summary.documentCount} documents")
                    Text("\u2022 ${summary.reminderCount} reminders")
                    Text("\u2022 ${summary.mediaFilesCount} media files")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Restoring will replace your current local vault data with this backup.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onConfirmRestoreBackup(backupState.uriString) }) {
                    Text("Replace & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = onResetBackupState) { Text("Cancel") }
            }
        )
    }

    // PIN Setup Dialog
    if (showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var useBio by remember { mutableStateOf(biometricAvailable) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Set NESTRA App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pin = it },
                        label = { Text("Enter 4-6 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (biometricAvailable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Also allow Biometric unlock", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = useBio, onCheckedChange = { useBio = it })
                        }
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        pin.length < 4 -> error = "PIN must be at least 4 digits"
                        pin != confirmPin -> error = "PINs do not match"
                        else -> {
                            onEnableAppLock(pin, useBio)
                            showPinSetupDialog = false
                        }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy & Data Storage")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("\u2022 Zero Internet Permission: NESTRA does not request or use network access.")
                    Text("\u2022 Private App Sandbox: Photos, PDFs, and Room SQLite records are stored inside Android's private application directory.")
                    Text("\u2022 Offline OCR & QR: Text recognition and QR scanning run on-device via bundled models.")
                    Text("\u2022 Honest Security Note: App Lock gates UI access with salted SHA-256 PIN verification and BiometricPrompt; exported .nestra.zip backups are unencrypted ZIP archives you should store safely.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showDeleteStep1) {
        AlertDialog(
            onDismissRequest = { showDeleteStep1 = false },
            title = { Text("Delete All Local Data?") },
            text = { Text("This will erase all saved items, photographs, spaces, documents, reminders, and settings from this phone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStep1 = false
                        showDeleteStep2 = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStep1 = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteStep2) {
        AlertDialog(
            onDismissRequest = { showDeleteStep2 = false },
            title = { Text("Final Confirmation") },
            text = { Text("Are you completely sure? Export a backup first if you want to keep your records.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStep2 = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStep2 = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StorageRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
