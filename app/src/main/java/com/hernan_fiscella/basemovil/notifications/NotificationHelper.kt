package com.hernan.fiscela.basemovil.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.hernan.fiscela.basemovil.MainActivity
import com.hernan.fiscela.basemovil.R
import com.hernan.fiscela.basemovil.data.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NotificationHelper {

    private const val CHANNEL_ID = "basemovil_channel"
    private const val CHANNEL_NAME = "Recordatorios y Alertas"
    private const val CHANNEL_DESCRIPTION = "Notificaciones sobre pacientes y consultas"

    private const val DOWNLOAD_CHANNEL_ID = "basemovil_downloads"
    private const val DOWNLOAD_CHANNEL_NAME = "Descargas"
    private const val DOWNLOAD_CHANNEL_DESCRIPTION = "Notificaciones de imágenes descargadas"

    private val repository = NotificationRepository()

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val mainChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
            }
            notificationManager.createNotificationChannel(mainChannel)

            val downloadChannel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                DOWNLOAD_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = DOWNLOAD_CHANNEL_DESCRIPTION
            }
            notificationManager.createNotificationChannel(downloadChannel)
        }
    }

    fun mostrarNotificacionRecordatorio(
        context: Context,
        titulo: String,
        mensaje: String,
        notificationId: Int = System.currentTimeMillis().toInt(),
        tipo: String = "recordatorio",
        pacienteId: String = ""
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            repository.crearNotificacion(
                titulo = titulo,
                mensaje = mensaje,
                tipo = tipo,
                pacienteId = pacienteId
            )
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(notificationId, notification)
            } catch (e: SecurityException) {
                // Permiso denegado
            }
        }
    }

    fun mostrarAlertaRiesgo(
        context: Context,
        inicialesPaciente: String,
        riesgo: String,
        pacienteId: String = ""
    ) {
        val mensaje = when (riesgo) {
            "alto" -> "El paciente $inicialesPaciente está en riesgo ALTO. Requiere atención."
            "medio" -> "El paciente $inicialesPaciente está en riesgo MEDIO. Revisar evolución."
            else -> "El paciente $inicialesPaciente requiere seguimiento."
        }

        mostrarNotificacionRecordatorio(
            context = context,
            titulo = "⚠️ Alerta de Riesgo",
            mensaje = mensaje,
            tipo = "alerta",
            pacienteId = pacienteId
        )
    }

    fun mostrarNotificacionDescargaImagen(
        context: Context,
        imageUri: Uri,
        nombreArchivo: String,
        inicialesPaciente: String = ""
    ) {
        val titulo = "✅ Imagen Descargada"
        val mensaje = if (inicialesPaciente.isNotBlank()) {
            "Imagen del paciente $inicialesPaciente guardada en Galería"
        } else {
            "Imagen guardada en Galería"
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(imageUri, "image/*")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_menu_view,
                "Ver Imagen",
                pendingIntent
            )
            .build()

        CoroutineScope(Dispatchers.IO).launch {
            repository.crearNotificacion(
                titulo = titulo,
                mensaje = mensaje,
                tipo = "descarga",
                pacienteId = ""
            )
        }

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(System.currentTimeMillis().toInt(), notification)
            } catch (e: SecurityException) {
                // Permiso denegado
            }
        }
    }

    fun mostrarNotificacionErrorDescarga(
        context: Context,
        mensajeError: String
    ) {
        val titulo = "❌ Error al Descargar"
        val mensaje = "No se pudo guardar la imagen: $mensajeError"

        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(System.currentTimeMillis().toInt(), notification)
            } catch (e: SecurityException) {
                // Permiso denegado
            }
        }
    }
}