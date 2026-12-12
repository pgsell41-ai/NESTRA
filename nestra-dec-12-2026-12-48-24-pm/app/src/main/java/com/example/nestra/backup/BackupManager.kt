package com.example.nestra.backup

import android.content.Context
import android.net.Uri
import com.example.nestra.data.entities.CategoryEntity
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.entities.SearchHistoryEntity
import com.example.nestra.data.repository.NestraRepository
import com.example.nestra.data.repository.VaultSnapshot
import com.example.nestra.utils.FileStorageManager
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val formatVersion: Int,
    val exportedAt: Long,
    val itemCount: Int,
    val locationCount: Int,
    val documentCount: Int,
    val reminderCount: Int,
    val mediaFilesCount: Int
)

/**
 * Documented NESTRA Backup Format (.nestra.zip):
 * - manifest.json: JSON metadata + relational records (categories, locations, items, documents, reminders, searchHistory)
 * - files/<relative_entry_name>: Private images, thumbnails, and documents bundled inside the archive.
 */
class BackupManager(
    private val context: Context,
    private val repository: NestraRepository,
    private val fileStorage: FileStorageManager
) {

    companion object {
        const val FORMAT_VERSION = 1
        const val APP_SIGNATURE = "NESTRA_BACKUP_V1"
        private const val MANIFEST_ENTRY = "manifest.json"
    }

    suspend fun exportBackupToUri(targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = repository.getAllDataSnapshot()
            val mediaFilesToPack = mutableMapOf<String, File>()

            val serializedItems = JSONArray()
            snapshot.items.forEach { item ->
                val imgEntry = registerMediaFile(item.imagePath, "images", mediaFilesToPack)
                val thumbEntry = registerMediaFile(item.thumbnailPath, "thumbs", mediaFilesToPack)
                val extraEntries = NestraRepository.parseAdditionalPaths(item.additionalImagePaths)
                    .mapNotNull { registerMediaFile(it, "images", mediaFilesToPack) }

                serializedItems.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("description", item.description)
                        put("imageEntry", imgEntry ?: JSONObject.NULL)
                        put("thumbnailEntry", thumbEntry ?: JSONObject.NULL)
                        put("additionalEntries", JSONArray(extraEntries))
                        put("categoryId", item.categoryId ?: JSONObject.NULL)
                        put("locationId", item.locationId ?: JSONObject.NULL)
                        put("roomName", item.roomName)
                        put("storageLocationName", item.storageLocationName)
                        put("containerName", item.containerName)
                        put("tags", item.tags)
                        put("notes", item.notes)
                        put("purchaseDate", item.purchaseDate ?: JSONObject.NULL)
                        put("purchasePrice", item.purchasePrice ?: JSONObject.NULL)
                        put("warrantyExpiry", item.warrantyExpiry ?: JSONObject.NULL)
                        put("isFavorite", item.isFavorite)
                        put("accessCount", item.accessCount)
                        put("createdAt", item.createdAt)
                        put("updatedAt", item.updatedAt)
                        put("lastAccessedAt", item.lastAccessedAt)
                    }
                )
            }

            val serializedDocs = JSONArray()
            snapshot.documents.forEach { doc ->
                val docEntry = registerMediaFile(doc.filePath, "documents", mediaFilesToPack)
                serializedDocs.put(
                    JSONObject().apply {
                        put("id", doc.id)
                        put("title", doc.title)
                        put("description", doc.description)
                        put("fileEntry", docEntry ?: JSONObject.NULL)
                        put("mimeType", doc.mimeType)
                        put("category", doc.category)
                        put("extractedText", doc.extractedText)
                        put("isOcrVerified", doc.isOcrVerified)
                        put("notes", doc.notes)
                        put("linkedItemId", doc.linkedItemId ?: JSONObject.NULL)
                        put("createdAt", doc.createdAt)
                        put("updatedAt", doc.updatedAt)
                    }
                )
            }

            val exportedAt = System.currentTimeMillis()
            val manifest = JSONObject().apply {
                put("signature", APP_SIGNATURE)
                put("formatVersion", FORMAT_VERSION)
                put("exportedAt", exportedAt)
                put("categories", JSONArray().apply {
                    snapshot.categories.forEach { cat ->
                        put(JSONObject().apply {
                            put("id", cat.id)
                            put("name", cat.name)
                            put("icon", cat.icon)
                            put("isDefault", cat.isDefault)
                        })
                    }
                })
                put("locations", JSONArray().apply {
                    snapshot.locations.forEach { loc ->
                        put(JSONObject().apply {
                            put("id", loc.id)
                            put("name", loc.name)
                            put("parentLocationId", loc.parentLocationId ?: JSONObject.NULL)
                            put("locationType", loc.locationType)
                            put("qrCodeValue", loc.qrCodeValue)
                            put("notes", loc.notes)
                            put("createdAt", loc.createdAt)
                        })
                    }
                })
                put("items", serializedItems)
                put("documents", serializedDocs)
                put("reminders", JSONArray().apply {
                    snapshot.reminders.forEach { rem ->
                        put(JSONObject().apply {
                            put("id", rem.id)
                            put("itemId", rem.itemId ?: JSONObject.NULL)
                            put("title", rem.title)
                            put("description", rem.description)
                            put("reminderType", rem.reminderType)
                            put("reminderDate", rem.reminderDate)
                            put("isCompleted", rem.isCompleted)
                            put("createdAt", rem.createdAt)
                        })
                    }
                })
                put("searchHistory", JSONArray().apply {
                    snapshot.searchHistory.forEach { hist ->
                        put(JSONObject().apply {
                            put("id", hist.id)
                            put("query", hist.query)
                            put("searchedAt", hist.searchedAt)
                        })
                    }
                })
            }

            val outputStream = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Could not open backup destination for writing")

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                mediaFilesToPack.forEach { (entryPath, file) ->
                    if (file.exists() && file.isFile) {
                        zip.putNextEntry(ZipEntry(entryPath))
                        FileInputStream(file).use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }

            BackupSummary(
                formatVersion = FORMAT_VERSION,
                exportedAt = exportedAt,
                itemCount = snapshot.items.size,
                locationCount = snapshot.locations.size,
                documentCount = snapshot.documents.size,
                reminderCount = snapshot.reminders.size,
                mediaFilesCount = mediaFilesToPack.size
            )
        }
    }

    suspend fun inspectBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (manifest, fileCount) = readManifestFromZip(sourceUri)
            validateManifest(manifest)
            BackupSummary(
                formatVersion = manifest.getInt("formatVersion"),
                exportedAt = manifest.getLong("exportedAt"),
                itemCount = manifest.getJSONArray("items").length(),
                locationCount = manifest.getJSONArray("locations").length(),
                documentCount = manifest.getJSONArray("documents").length(),
                reminderCount = manifest.getJSONArray("reminders").length(),
                mediaFilesCount = fileCount
            )
        }
    }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            try {
                var manifestJson: JSONObject? = null
                var mediaCount = 0

                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Could not open backup file")

                ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            // Zip slip protection
                            val name = entry.name
                            if (name.contains("..")) {
                                throw SecurityException("Invalid backup archive entry: $name")
                            }
                            if (name == MANIFEST_ENTRY) {
                                val text = zip.readBytes().toString(Charsets.UTF_8)
                                manifestJson = JSONObject(text)
                            } else if (name.startsWith("files/")) {
                                val target = File(stagingDir, name)
                                target.parentFile?.mkdirs()
                                FileOutputStream(target).use { out -> zip.copyTo(out) }
                                mediaCount++
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }

                val manifest = manifestJson
                    ?: throw IllegalArgumentException("Invalid backup: missing manifest.json")
                validateManifest(manifest)

                // Clear current files only after validation succeeded
                fileStorage.deleteAllUserFiles()

                val restoredPaths = mutableMapOf<String, String>()
                val stagedFilesRoot = File(stagingDir, "files")
                if (stagedFilesRoot.exists()) {
                    stagedFilesRoot.walkTopDown().filter { it.isFile }.forEach { staged ->
                        val rel = staged.relativeTo(stagingDir).path.replace(File.separatorChar, '/')
                        val destDir = when {
                            rel.startsWith("files/images/") -> fileStorage.imagesDir
                            rel.startsWith("files/thumbs/") -> fileStorage.thumbsDir
                            rel.startsWith("files/documents/") -> fileStorage.documentsDir
                            else -> fileStorage.imagesDir
                        }
                        val destFile = File(destDir, staged.name)
                        staged.copyTo(destFile, overwrite = true)
                        restoredPaths[rel] = destFile.absolutePath
                    }
                }

                val snapshot = parseSnapshot(manifest, restoredPaths)
                repository.restoreSnapshot(snapshot)

                BackupSummary(
                    formatVersion = manifest.getInt("formatVersion"),
                    exportedAt = manifest.getLong("exportedAt"),
                    itemCount = snapshot.items.size,
                    locationCount = snapshot.locations.size,
                    documentCount = snapshot.documents.size,
                    reminderCount = snapshot.reminders.size,
                    mediaFilesCount = mediaCount
                )
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    private fun registerMediaFile(
        absolutePath: String?,
        folder: String,
        registry: MutableMap<String, File>
    ): String? {
        if (absolutePath.isNullOrBlank()) return null
        val file = File(absolutePath)
        if (!file.exists() || !file.isFile) return null
        val entryName = "files/$folder/${file.name}"
        registry[entryName] = file
        return entryName
    }

    private fun readManifestFromZip(sourceUri: Uri): Pair<JSONObject, Int> {
        val inputStream = context.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Unable to read selected file")
        var manifest: JSONObject? = null
        var filesCount = 0
        ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (entry.name == MANIFEST_ENTRY) {
                        manifest = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    } else if (entry.name.startsWith("files/")) {
                        filesCount++
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val parsed = manifest ?: throw IllegalArgumentException("Not a valid NESTRA backup file (manifest missing)")
        return parsed to filesCount
    }

    private fun validateManifest(manifest: JSONObject) {
        if (manifest.optString("signature") != APP_SIGNATURE) {
            throw IllegalArgumentException("Unsupported or corrupted backup signature")
        }
        val version = manifest.optInt("formatVersion", -1)
        if (version < 1 || version > FORMAT_VERSION) {
            throw IllegalArgumentException("Unsupported backup version: $version")
        }
        val requiredArrays = listOf("categories", "locations", "items", "documents", "reminders")
        requiredArrays.forEach { key ->
            if (!manifest.has(key)) {
                throw IllegalArgumentException("Corrupted backup: missing '$key'")
            }
        }
    }

    private fun parseSnapshot(
        manifest: JSONObject,
        restoredPaths: Map<String, String>
    ): VaultSnapshot {
        val categories = buildList {
            val arr = manifest.getJSONArray("categories")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CategoryEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        icon = o.optString("icon", "inventory"),
                        isDefault = o.optBoolean("isDefault", false)
                    )
                )
            }
        }

        val locations = buildList {
            val arr = manifest.getJSONArray("locations")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    LocationEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        parentLocationId = if (o.isNull("parentLocationId")) null else o.getLong("parentLocationId"),
                        locationType = o.optString("locationType", LocationEntity.TYPE_ROOM),
                        qrCodeValue = o.getString("qrCodeValue"),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val items = buildList {
            val arr = manifest.getJSONArray("items")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val imgEntry = if (o.isNull("imageEntry")) null else o.optString("imageEntry")
                val thumbEntry = if (o.isNull("thumbnailEntry")) null else o.optString("thumbnailEntry")
                val extrasArr = o.optJSONArray("additionalEntries")
                val extraRestored = buildList {
                    if (extrasArr != null) {
                        for (j in 0 until extrasArr.length()) {
                            restoredPaths[extrasArr.getString(j)]?.let { add(it) }
                        }
                    }
                }
                add(
                    ItemEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        description = o.optString("description", ""),
                        imagePath = imgEntry?.let { restoredPaths[it] },
                        thumbnailPath = thumbEntry?.let { restoredPaths[it] },
                        additionalImagePaths = NestraRepository.joinAdditionalPaths(extraRestored),
                        categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                        locationId = if (o.isNull("locationId")) null else o.getLong("locationId"),
                        roomName = o.optString("roomName", ""),
                        storageLocationName = o.optString("storageLocationName", ""),
                        containerName = o.optString("containerName", ""),
                        tags = o.optString("tags", ""),
                        notes = o.optString("notes", ""),
                        purchaseDate = if (o.isNull("purchaseDate")) null else o.getLong("purchaseDate"),
                        purchasePrice = if (o.isNull("purchasePrice")) null else o.getDouble("purchasePrice"),
                        warrantyExpiry = if (o.isNull("warrantyExpiry")) null else o.getLong("warrantyExpiry"),
                        isFavorite = o.optBoolean("isFavorite", false),
                        accessCount = o.optInt("accessCount", 0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        lastAccessedAt = o.optLong("lastAccessedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val documents = buildList {
            val arr = manifest.getJSONArray("documents")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val fileEntry = if (o.isNull("fileEntry")) null else o.optString("fileEntry")
                val resolvedPath = fileEntry?.let { restoredPaths[it] } ?: ""
                add(
                    DocumentEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        filePath = resolvedPath,
                        mimeType = o.optString("mimeType", "image/jpeg"),
                        category = o.optString("category", DocumentEntity.CATEGORY_OTHER),
                        extractedText = o.optString("extractedText", ""),
                        isOcrVerified = o.optBoolean("isOcrVerified", false),
                        notes = o.optString("notes", ""),
                        linkedItemId = if (o.isNull("linkedItemId")) null else o.getLong("linkedItemId"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val reminders = buildList {
            val arr = manifest.getJSONArray("reminders")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ReminderEntity(
                        id = o.getLong("id"),
                        itemId = if (o.isNull("itemId")) null else o.getLong("itemId"),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        reminderType = o.optString("reminderType", ReminderEntity.TYPE_CUSTOM),
                        reminderDate = o.getLong("reminderDate"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val history = buildList {
            val arr = manifest.optJSONArray("searchHistory")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SearchHistoryEntity(
                            id = o.getLong("id"),
                            query = o.getString("query"),
                            searchedAt = o.optLong("searchedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }

        return VaultSnapshot(
            categories = categories,
            locations = locations,
            items = items,
            documents = documents,
            reminders = reminders,
            searchHistory = history
        )
    }
}
