package com.eventlink.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoStorageHelper {

    /**
     * Creates a temporary image file in the app's cache directory and returns a Uri via FileProvider.
     */
    fun createImageUri(context: Context): Uri {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "JPEG_${timeStamp}_"
        val storageDir = File(context.cacheDir, "camera_photos").apply { if (!exists()) mkdirs() }
        val file = File.createTempFile(imageFileName, ".jpg", storageDir)
        
        val packageName = context.applicationContext.packageName
        return FileProvider.getUriForFile(
            context.applicationContext,
            "$packageName.fileprovider",
            file
        )
    }

    /**
     * Copies a selected photo Uri to the app's persistent internal storage.
     */
    fun saveImageToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(sourceUri)
            val photosDir = File(context.filesDir, "person_photos").apply { if (!exists()) mkdirs() }
            val destFile = File(photosDir, "IMG_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(destFile)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
