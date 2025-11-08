// Ubicación: com.hernan.fiscela.basemovil.workers.ReminderWorker.kt
package com.hernan.fiscela.basemovil.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.hernan.fiscela.basemovil.data.preferences.UserPreferencesRepository
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val preferencesRepository = UserPreferencesRepository(context)

    override suspend fun doWork(): Result {
        return try {
            // Verificar si las notificaciones están habilitadas
            val notificacionesHabilitadas = preferencesRepository.notificacionesHabilitadasFlow.first()

            if (!notificacionesHabilitadas) {
                return Result.success()
            }

            val userId = auth.currentUser?.uid ?: return Result.failure()

            // Obtener pacientes del médico
            val pacientes = db.collection("pacientes")
                .whereEqualTo("medicoCreadoId", userId)
                .whereEqualTo("archivado", false)
                .get()
                .await()
                .toObjects(Paciente::class.java)

            // Verificar pacientes de alto riesgo
            pacientes.forEach { paciente ->
                if (paciente.estadoRiesgo == "alto") {
                    NotificationHelper.mostrarAlertaRiesgo(
                        context = applicationContext,
                        inicialesPaciente = paciente.iniciales,
                        riesgo = paciente.estadoRiesgo
                    )
                }

                // Verificar si hace más de 30 días que no tiene consulta
                val diasSinConsulta = TimeUnit.MILLISECONDS.toDays(
                    System.currentTimeMillis() - paciente.ultimaConsulta
                )

                if (diasSinConsulta >= 30) {
                    NotificationHelper.mostrarNotificacionRecordatorio(
                        context = applicationContext,
                        titulo = "Recordatorio de Seguimiento",
                        mensaje = "El paciente ${paciente.iniciales} no tiene consultas hace $diasSinConsulta días."
                    )
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}