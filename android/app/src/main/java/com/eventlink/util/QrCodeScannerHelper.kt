package com.eventlink.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object QrCodeScannerHelper {

    /**
     * Scans an image Uri for LinkedIn QR codes or profile URL text using ML Kit Barcode + OCR.
     */
    suspend fun scanLinkedInUrlFromUri(context: Context, imageUri: Uri): String? = suspendCancellableCoroutine { continuation ->
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val barcodeScanner = BarcodeScanning.getClient()

            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    var foundUrl: String? = null
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue ?: continue
                        if (rawValue.contains("linkedin.com", ignoreCase = true) || rawValue.contains("in/", ignoreCase = true)) {
                            foundUrl = rawValue
                            break
                        } else if (barcode.valueType == Barcode.TYPE_URL) {
                            foundUrl = rawValue
                            break
                        }
                    }

                    if (!foundUrl.isNullOrEmpty()) {
                        val formattedUrl = if (!foundUrl.startsWith("http://") && !foundUrl.startsWith("https://")) "https://$foundUrl" else foundUrl
                        continuation.resume(formattedUrl)
                    } else {
                        // Fallback to OCR Text Recognition if standard barcode wasn't detected
                        val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        textRecognizer.process(image)
                            .addOnSuccessListener { visionText ->
                                val text = visionText.text
                                val regex = Regex("(https?://)?(www\\.)?linkedin\\.com/(in|comm/in|mwlite/in)/[a-zA-Z0-9_-]+", RegexOption.IGNORE_CASE)
                                val match = regex.find(text)
                                if (match != null) {
                                    val url = match.value
                                    val fullUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
                                    continuation.resume(fullUrl)
                                } else {
                                    // Fallback search for any URL containing linkedin in text
                                    val urlRegex = Regex("(https?://)?[a-zA-Z0-9.-]*linkedin\\.com/[^\\s]+", RegexOption.IGNORE_CASE)
                                    val urlMatch = urlRegex.find(text)
                                    if (urlMatch != null) {
                                        val url = urlMatch.value
                                        val fullUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
                                        continuation.resume(fullUrl)
                                    } else {
                                        continuation.resume(null)
                                    }
                                }
                            }
                            .addOnFailureListener {
                                continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        } catch (e: Exception) {
            e.printStackTrace()
            continuation.resume(null)
        }
    }
}
