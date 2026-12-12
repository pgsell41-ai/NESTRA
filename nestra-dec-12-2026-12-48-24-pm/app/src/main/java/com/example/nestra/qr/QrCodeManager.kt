package com.example.nestra.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class QrCodeManager(private val context: Context) {

    private val scanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    fun generateQrBitmap(content: String, sizePx: Int = 600): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1
        )
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#060A14") else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    suspend fun savePrintableLabelPng(
        qrContent: String,
        spaceName: String,
        breadcrumb: String,
        targetDir: File
    ): File = withContext(Dispatchers.IO) {
        targetDir.mkdirs()
        val width = 900
        val height = 1120
        val cardBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(cardBitmap)

        // Deep Navy Header + White Printable Card Body
        canvas.drawColor(Color.WHITE)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#060A14")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 170f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("NESTRA", 56f, 88f, brandPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 26f
        }
        canvas.drawText("OFFLINE SPACE LABEL", 56f, 132f, subtitlePaint)

        val qrBitmap = generateQrBitmap(qrContent, 620)
        val qrLeft = (width - qrBitmap.width) / 2f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(
            RectF(qrLeft - 24f, 210f, qrLeft + qrBitmap.width + 24f, 210f + qrBitmap.height + 48f),
            28f,
            28f,
            borderPaint
        )
        canvas.drawBitmap(qrBitmap, qrLeft, 234f, null)
        qrBitmap.recycle()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(spaceName.take(28), width / 2f, 955f, titlePaint)

        val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(breadcrumb.take(48), width / 2f, 1015f, pathPaint)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 20f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(qrContent, width / 2f, 1068f, codePaint)

        val safeName = spaceName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
        val outFile = File(targetDir, "nestra_label_${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
            cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        cardBitmap.recycle()
        outFile
    }

    suspend fun decodeQrFromImageUri(uri: Uri): String? = suspendCancellableCoroutine { cont ->
        val inputImage = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
        if (inputImage == null) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                cont.resume(raw)
            }
            .addOnFailureListener {
                cont.resume(null)
            }
    }
}
