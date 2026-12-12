package com.example.nestra.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SavedPhotoResult(
    val imagePath: String,
    val thumbnailPath: String
)

data class SavedDocumentResult(
    val filePath: String,
    val mimeType: String,
    val displayName: String
)

class FileStorageManager(private val context: Context) {

    val imagesDir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    val thumbsDir: File
        get() = File(context.filesDir, "thumbs").apply { mkdirs() }

    val documentsDir: File
        get() = File(context.filesDir, "documents").apply { mkdirs() }

    val qrLabelsDir: File
        get() = File(context.filesDir, "qr_labels").apply { mkdirs() }

    fun createTempCameraUri(): Pair<Uri, File> {
        val cacheImage = File(context.cacheDir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheImage
        )
        return uri to cacheImage
    }

    fun getShareUriForFile(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun saveImageFromUri(uri: Uri): Result<SavedPhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmapFromUri(uri, maxDimension = 1600)
                ?: throw IllegalArgumentException("Could not decode selected image")
            saveBitmapAsItemPhoto(bitmap)
        }
    }

    suspend fun saveImageFromFile(sourceFile: File): Result<SavedPhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmapFromFile(sourceFile, maxDimension = 1600)
                ?: throw IllegalArgumentException("Could not decode captured photo")
            saveBitmapAsItemPhoto(bitmap)
        }
    }

    suspend fun saveBitmapAsItemPhoto(bitmap: Bitmap): SavedPhotoResult = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val fullFile = File(imagesDir, "item_$id.jpg")
        val thumbFile = File(thumbsDir, "thumb_$id.jpg")

        val resizedFull = scaleBitmapIfNeeded(bitmap, 1600)
        FileOutputStream(fullFile).use { out ->
            resizedFull.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }

        val thumb = scaleBitmapIfNeeded(resizedFull, 360)
        FileOutputStream(thumbFile).use { out ->
            thumb.compress(Bitmap.CompressFormat.JPEG, 80, out)
        }

        if (resizedFull !== bitmap) resizedFull.recycle()
        if (thumb !== resizedFull && thumb !== bitmap) thumb.recycle()

        SavedPhotoResult(
            imagePath = fullFile.absolutePath,
            thumbnailPath = thumbFile.absolutePath
        )
    }

    suspend fun saveDocumentFromUri(uri: Uri): Result<SavedDocumentResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val detectedMime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(uri) ?: "Document_${System.currentTimeMillis()}"
            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(detectedMime)
                ?: displayName.substringAfterLast('.', "bin")

            if (detectedMime.startsWith("image/")) {
                val bitmap = decodeScaledBitmapFromUri(uri, maxDimension = 2000)
                    ?: throw IllegalArgumentException("Unable to read selected document image")
                val outFile = File(documentsDir, "doc_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                SavedDocumentResult(
                    filePath = outFile.absolutePath,
                    mimeType = "image/jpeg",
                    displayName = displayName.substringBeforeLast('.')
                )
            } else {
                val safeExt = if (extension.lowercase() == "pdf") "pdf" else extension
                val outFile = File(documentsDir, "doc_${UUID.randomUUID()}.$safeExt")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Unable to open selected document stream")

                val normalizedMime = if (safeExt == "pdf") "application/pdf" else detectedMime
                SavedDocumentResult(
                    filePath = outFile.absolutePath,
                    mimeType = normalizedMime,
                    displayName = displayName.substringBeforeLast('.')
                )
            }
        }
    }

    suspend fun saveDocumentBitmap(bitmap: Bitmap, suggestedName: String = "Scanned_Document"): SavedDocumentResult =
        withContext(Dispatchers.IO) {
            val outFile = File(documentsDir, "doc_${UUID.randomUUID()}.jpg")
            val scaled = scaleBitmapIfNeeded(bitmap, 2000)
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (scaled !== bitmap) scaled.recycle()
            SavedDocumentResult(
                filePath = outFile.absolutePath,
                mimeType = "image/jpeg",
                displayName = suggestedName
            )
        }

    fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun deleteAllUserFiles() {
        imagesDir.deleteRecursively()
        thumbsDir.deleteRecursively()
        documentsDir.deleteRecursively()
        qrLabelsDir.deleteRecursively()
        imagesDir.mkdirs()
        thumbsDir.mkdirs()
        documentsDir.mkdirs()
        qrLabelsDir.mkdirs()
    }

    fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun databaseSizeBytes(dbName: String): Long {
        val dbFile = context.getDatabasePath(dbName)
        val walFile = File("${dbFile.absolutePath}-wal")
        val shmFile = File("${dbFile.absolutePath}-shm")
        return (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (walFile.exists()) walFile.length() else 0L) +
            (if (shmFile.exists()) shmFile.length() else 0L)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun decodeScaledBitmapFromFile(file: File, maxDimension: Int): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim * 2 || height / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    companion object {
        fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    }
}
