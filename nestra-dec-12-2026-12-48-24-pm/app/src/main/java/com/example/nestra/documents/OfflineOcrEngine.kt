package com.example.nestra.documents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class OcrExtractionResult(
    val text: String,
    val confidenceNote: String,
    val success: Boolean
)

class OfflineOcrEngine {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractTextFromFile(filePath: String, mimeType: String): OcrExtractionResult =
        withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists()) {
                return@withContext OcrExtractionResult(
                    text = "",
                    confidenceNote = "Document file could not be found on device.",
                    success = false
                )
            }

            if (mimeType == "application/pdf") {
                val renderedBitmap = renderPdfPage(filePath, pageIndex = 0)
                if (renderedBitmap == null) {
                    return@withContext OcrExtractionResult(
                        text = "",
                        confidenceNote = "PDF saved offline. Automatic OCR preview could not render this PDF; you can enter key details manually.",
                        success = false
                    )
                }
                val result = recognizeBitmap(renderedBitmap)
                renderedBitmap.recycle()
                return@withContext result
            }

            val bitmap = BitmapFactory.decodeFile(filePath)
            if (bitmap == null) {
                return@withContext OcrExtractionResult(
                    text = "",
                    confidenceNote = "Could not decode image for OCR.",
                    success = false
                )
            }
            val result = recognizeBitmap(bitmap)
            bitmap.recycle()
            result
        }

    suspend fun recognizeBitmap(bitmap: Bitmap): OcrExtractionResult =
        suspendCancellableCoroutine { cont ->
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val cleaned = visionText.text.trim()
                    val note = if (cleaned.isEmpty()) {
                        "No readable text detected automatically. You can type or correct details manually."
                    } else {
                        "Extracted offline on-device. Please review and edit any misread serial numbers or dates before verifying."
                    }
                    cont.resume(OcrExtractionResult(cleaned, note, success = true))
                }
                .addOnFailureListener { err ->
                    cont.resume(
                        OcrExtractionResult(
                            text = "",
                            confidenceNote = "Offline OCR could not process this image (${err.localizedMessage ?: "unknown error"}). You can still add notes manually.",
                            success = false
                        )
                    )
                }
        }

    suspend fun getPdfPageCount(filePath: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return@withContext 0
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    suspend fun renderPdfPage(filePath: String, pageIndex: Int = 0): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return@withContext null
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceIn(400, 1800)
                        val height = (page.height * scale).coerceIn(400, 2400)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }
}
