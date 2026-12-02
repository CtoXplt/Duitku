package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.abs

object ReceiptOcrScanner {

    fun createTempReceiptUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(cacheDir, "receipt_${System.currentTimeMillis()}.jpg")
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        return uri to file
    }

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): Result<String> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val image = InputImage.fromFilePath(context, uri)
                recognizeText(image)
            }
        }
    }

    private suspend fun recognizeText(image: InputImage): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (continuation.isActive) {
                        val reconstructed = reconstructRowsByGeometry(visionText)
                        continuation.resume(reconstructed.ifBlank { visionText.text })
                    }
                }
                .addOnFailureListener { exception ->
                    recognizer.close()
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.failure(exception))
                    }
                }
        }
    }

    /**
     * Reconstructs horizontal receipt rows using boundingBox Y/X coordinates so two-column
     * thermal receipts (e.g. "TOTAL" on the left and "Rp 55,000" on the right) remain on one line.
     */
    private fun reconstructRowsByGeometry(visionText: Text): String {
        val linesWithBox = visionText.textBlocks
            .flatMap { it.lines }
            .filter { it.text.isNotBlank() }

        if (linesWithBox.isEmpty()) return visionText.text

        val sorted = linesWithBox.sortedWith(
            compareBy<Text.Line> { it.boundingBox?.centerY() ?: Int.MAX_VALUE }
                .thenBy { it.boundingBox?.left ?: Int.MAX_VALUE }
        )

        val rows = mutableListOf<MutableList<Text.Line>>()
        for (line in sorted) {
            val box = line.boundingBox
            if (box == null) {
                rows += mutableListOf(line)
                continue
            }
            val lineHeight = box.height().coerceAtLeast(16)
            val lineCenterY = box.centerY()

            val matchingRow = rows.lastOrNull()?.takeIf { lastRow ->
                val boxes = lastRow.mapNotNull { it.boundingBox }
                if (boxes.isEmpty()) false
                else {
                    val rowAvgY = boxes.map { it.centerY() }.average()
                    val rowAvgH = boxes.map { it.height().coerceAtLeast(16) }.average()
                    val threshold = maxOf(lineHeight.toDouble(), rowAvgH) * 0.6
                    abs(lineCenterY - rowAvgY) <= threshold
                }
            }

            if (matchingRow != null) {
                matchingRow += line
            } else {
                rows += mutableListOf(line)
            }
        }

        return rows.joinToString("\n") { row ->
            row.sortedBy { it.boundingBox?.left ?: 0 }
                .joinToString(" ") { it.text.trim() }
        }
    }
}
