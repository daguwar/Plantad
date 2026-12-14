package com.daguwar.plantad.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PhotoStore(private val context: Context) {

    private val photosDir = File(context.filesDir, "photos").apply { mkdirs() }

    fun tempCaptureFile(): File =
        File(context.cacheDir, "capture-${System.currentTimeMillis()}.jpg")

    fun captureUri(file: File): Uri =
        FileProvider.getUriForFile(context, "com.daguwar.plantad.fileprovider", file)

    suspend fun saveCapturedPhoto(plantId: Long, sourceUri: Uri, maxDimension: Int = 1080): String? =
        withContext(Dispatchers.IO) {
            val boundsStream = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(boundsStream, null, bounds)
            boundsStream.close()
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val decodeStream = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext null
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeStream(decodeStream, null, options)
            decodeStream.close()
            if (bitmap == null) return@withContext null

            val target = File(photosDir, "$plantId.jpg")
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            bitmap.recycle()
            target.name
        }

    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while (largest / (sample * 2) >= maxDimension) {
            sample *= 2
        }
        return sample
    }

    suspend fun loadBitmap(fileName: String): Bitmap? = withContext(Dispatchers.IO) {
        BitmapFactory.decodeFile(File(photosDir, fileName).absolutePath)
    }

    fun photoFile(fileName: String): File = File(photosDir, fileName)

    fun deletePhoto(fileName: String?) {
        if (fileName != null) {
            File(photosDir, fileName).delete()
        }
    }
}
