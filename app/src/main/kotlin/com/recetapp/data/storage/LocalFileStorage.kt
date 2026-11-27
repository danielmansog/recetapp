package com.recetapp.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class LocalFileStorage(
    private val context: Context,
) {
    private val photosDir: File
        get() = File(context.filesDir, "recipe_photos").apply { mkdirs() }

    private val svgsDir: File
        get() = File(context.filesDir, "ingredient_svgs").apply { mkdirs() }

    private val cameraTempDir: File
        get() = File(context.cacheDir, "camera_temp").apply { mkdirs() }

    fun createTempCameraUri(): Pair<Uri, File> {
        val file = File(cameraTempDir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return uri to file
    }

    fun saveRecipePhoto(sourceUri: Uri): String {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw IllegalArgumentException("No se pudo abrir la imagen seleccionada.")

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            throw IllegalArgumentException("El archivo seleccionado no es una imagen válida.")
        }

        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxDimension = MAX_PHOTO_DIMENSION,
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalArgumentException("No se pudo decodificar la imagen.")

        val orientation = readExifOrientation(sourceUri)
        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val scaled = scaleDownIfNeeded(oriented, MAX_PHOTO_DIMENSION)
        if (scaled !== oriented) {
            oriented.recycle()
        }

        val targetFile = File(photosDir, "${UUID.randomUUID()}.jpg")
        FileOutputStream(targetFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        scaled.recycle()

        return targetFile.absolutePath
    }

    fun saveIngredientSvg(sourceUri: Uri): String {
        val bytes = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            val data = stream.readBytes()
            if (data.size > MAX_SVG_BYTES) {
                throw IllegalArgumentException("El archivo SVG supera el límite de 2 MB.")
            }
            data
        } ?: throw IllegalArgumentException("No se pudo leer el archivo SVG.")

        val content = bytes.toString(Charsets.UTF_8)
        if (!content.contains("<svg", ignoreCase = true)) {
            throw IllegalArgumentException("El archivo seleccionado no parece un SVG válido.")
        }

        val targetFile = File(svgsDir, "${UUID.randomUUID()}.svg")
        FileOutputStream(targetFile).use { out ->
            out.write(bytes)
        }
        return targetFile.absolutePath
    }

    fun deleteFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        val canonicalFilesDir = context.filesDir.canonicalPath
        val canonicalCacheDir = context.cacheDir.canonicalPath
        val canonicalTarget = runCatching { file.canonicalPath }.getOrNull() ?: return
        if (canonicalTarget.startsWith(canonicalFilesDir) || canonicalTarget.startsWith(canonicalCacheDir)) {
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun readExifOrientation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height)
        if (currentMax <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / currentMax.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDimension) {
            inSampleSize *= 2
            longest /= 2
        }
        return inSampleSize
    }

    companion object {
        private const val MAX_PHOTO_DIMENSION = 1080
        private const val JPEG_QUALITY = 80
        private const val MAX_SVG_BYTES = 2 * 1024 * 1024
    }
}
