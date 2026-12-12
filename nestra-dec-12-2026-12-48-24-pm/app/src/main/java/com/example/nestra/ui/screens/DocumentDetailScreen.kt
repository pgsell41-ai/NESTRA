package com.example.nestra.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.documents.OfflineOcrEngine
import com.example.nestra.ui.components.NestraFormatters
import com.example.nestra.ui.components.NestraSurfaceCard
import java.io.File

@Composable
fun DocumentDetailScreen(
    document: DocumentEntity?,
    ocrEngine: OfflineOcrEngine,
    isOcrRunning: Boolean,
    onBack: () -> Unit,
    onSaveChanges: (DocumentEntity, String, String, String, String, Boolean) -> Unit,
    onRerunOcr: (DocumentEntity) -> Unit,
    onDeleteDocument: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (document == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Document not found", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back") }
            }
        }
        return
    }

    var title by remember(document.id, document.title) { mutableStateOf(document.title) }
    var category by remember(document.id, document.category) { mutableStateOf(document.category) }
    var extractedText by remember(document.id, document.extractedText) { mutableStateOf(document.extractedText) }
    var notes by remember(document.id, document.notes) { mutableStateOf(document.notes) }
    var verified by remember(document.id, document.isOcrVerified) { mutableStateOf(document.isOcrVerified) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var pdfPageCount by remember(document.id) { mutableIntStateOf(0) }
    var currentPdfPage by remember(document.id) { mutableIntStateOf(0) }
    var pdfBitmap by remember(document.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(document.filePath, document.mimeType, currentPdfPage) {
        if (document.mimeType == "application/pdf") {
            if (pdfPageCount == 0) {
                pdfPageCount = ocrEngine.getPdfPageCount(document.filePath)
            }
            pdfBitmap = ocrEngine.renderPdfPage(document.filePath, currentPdfPage)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("document_detail_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Document Memory", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${document.category} \u2022 ${NestraFormatters.formatDate(document.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete document", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (isOcrRunning) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // Document Visual Preview (Image or Offline PdfRenderer)
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                val file = File(document.filePath)
                if (!file.exists()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Document file missing from local storage", color = MaterialTheme.colorScheme.error)
                    }
                } else if (document.mimeType == "application/pdf") {
                    val bmp = pdfBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = document.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    } else {
                        Text("Rendering PDF page offline…", modifier = Modifier.padding(16.dp))
                    }
                    if (pdfPageCount > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (currentPdfPage > 0) currentPdfPage-- },
                                enabled = currentPdfPage > 0
                            ) { Text("Prev Page") }
                            Text("Page ${currentPdfPage + 1} / $pdfPageCount", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(
                                onClick = { if (currentPdfPage < pdfPageCount - 1) currentPdfPage++ },
                                enabled = currentPdfPage < pdfPageCount - 1
                            ) { Text("Next Page") }
                        }
                    }
                } else {
                    AsyncImage(
                        model = file,
                        contentDescription = document.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }

        // Metadata & Editable OCR Text
        item {
            NestraSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Extracted Text (Local OCR)", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { onRerunOcr(document) }, enabled = !isOcrRunning) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Re-run OCR")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Offline OCR may misread handwritten or blurry numbers. Review and correct before verifying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = extractedText,
                    onValueChange = { extractedText = it },
                    label = { Text("Searchable OCR Text") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("document_ocr_text_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = null,
                            tint = if (verified) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("OCR Details Verified", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = verified, onCheckedChange = { verified = it })
                }
            }
        }

        item {
            Button(
                onClick = { onSaveChanges(document, title, category, extractedText, notes, verified) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Document Changes")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${document.title}\"?") },
            text = { Text("This removes the stored document file and extracted OCR text permanently.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteDocument(document.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
