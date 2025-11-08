package com.hernan.fiscela.basemovil.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

object ImageDownloader {

    /**
     * Guarda una imagen en la galería del dispositivo
     * @param context Contexto de la aplicación
     * @param imageUri URI de la imagen a guardar (puede ser file:// o content://)
     * @param fileName Nombre del archivo (opcional)
     * @return URI de la imagen guardada o null si falla
     */
    suspend fun saveImageToGallery(
        context: Context,
        imageUri: String,
        fileName: String? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            // Cargar bitmap desde URI
            val bitmap = loadBitmapFromUri(context, imageUri)
                ?: return@withContext Result.failure(Exception("No se pudo cargar la imagen"))

            // Generar nombre de archivo si no se proporciona
            val finalFileName = fileName ?: generateFileName()

            // Guardar según la versión de Android
            val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, bitmap, finalFileName)
            } else {
                saveImageLegacy(context, bitmap, finalFileName)
            }

            Result.success(savedUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Carga un Bitmap desde una URI (file:// o content://)
     */
    private fun loadBitmapFromUri(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)

            // Si es file:// usar ruta directa
            if (uriString.startsWith("file://")) {
                val file = File(uri.path ?: return null)
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                // Si es content:// o cualquier otro esquema
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Guarda imagen en Android 10+ usando MediaStore
     */
    private fun saveImageAndroid10Plus(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Uri {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BaseMovil")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw Exception("No se pudo crear la entrada en MediaStore")

        resolver.openOutputStream(imageUri)?.use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
        } ?: throw Exception("No se pudo abrir el stream de salida")

        // Marcar como completado
        contentValues.clear()
        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(imageUri, contentValues, null, null)

        return imageUri
    }

    /**
     * Guarda imagen en versiones anteriores a Android 10
     */
    @Suppress("DEPRECATION")
    private fun saveImageLegacy(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Uri {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val baseMovilDir = File(picturesDir, "BaseMovil")

        if (!baseMovilDir.exists()) {
            baseMovilDir.mkdirs()
        }

        val imageFile = File(baseMovilDir, fileName)
        FileOutputStream(imageFile).use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
        }

        // Notificar al sistema que se agregó una nueva imagen
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DATA, imageFile.absolutePath)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }

        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: Uri.fromFile(imageFile)

        return uri
    }

    /**
     * Genera un nombre de archivo único
     */
    private fun generateFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "BaseMovil_$timestamp.jpg"
    }

    /**
     * Genera un nombre de archivo con información del paciente
     */
    fun generateFileNameWithPatient(
        inicialesPaciente: String,
        fechaConsulta: Long
    ): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(fechaConsulta))
        val iniciales = inicialesPaciente.replace(" ", "_")
        return "BaseMovil_${iniciales}_$timestamp.jpg"
    }
}