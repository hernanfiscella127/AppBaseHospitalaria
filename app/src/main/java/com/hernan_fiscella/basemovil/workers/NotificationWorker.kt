package com.hernan.fiscela.basemovil.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.hernan.fiscela.basemovil.data.preferences.UserPreferencesRepository
import com.hernan.fiscela.basemovil.models.Consulta
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class NotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val preferencesRepository = UserPreferencesRepository(context)

    override suspend fun doWork(): Result {
        return try {
            // 1️⃣ Verificar si las notificaciones están habilitadas
            val notificacionesHabilitadas = preferencesRepository.notificacionesHabilitadasFlow.first()

            if (!notificacionesHabilitadas) {
                return Result.success()
            }

            val userId = auth.currentUser?.uid ?: return Result.success()

            // 2️⃣ Obtener pacientes del médico
            val pacientes = db.collection("pacientes")
                .whereEqualTo("medicoCreadoId", userId)
                .whereEqualTo("archivado", false)
                .get()
                .await()
                .toObjects(Paciente::class.java)

            // 3️⃣ Verificar pacientes de alto riesgo
            verificarPacientesAltoRiesgo(pacientes)

            // 4️⃣ Verificar pacientes sin consulta reciente
            verificarPacientesSinConsultaReciente(pacientes)

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun verificarPacientesAltoRiesgo(pacientes: List<Paciente>) {
        val pacientesAltoRiesgo = pacientes.filter { it.estadoRiesgo == "alto" }

        if (pacientesAltoRiesgo.isNotEmpty()) {
            val mensaje = if (pacientesAltoRiesgo.size == 1) {
                "El paciente ${pacientesAltoRiesgo[0].iniciales} está en riesgo ALTO"
            } else {
                "Tiene ${pacientesAltoRiesgo.size} pacientes en riesgo ALTO"
            }

            NotificationHelper.mostrarNotificacionRecordatorio(
                context = applicationContext,
                titulo = "⚠️ Alerta de Pacientes de Alto Riesgo",
                mensaje = mensaje,
                notificationId = 1000
            )
        }
    }

    private suspend fun verificarPacientesSinConsultaReciente(pacientes: List<Paciente>) {
        val treintaDiasAtras = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        val pacientesSinConsulta = mutableListOf<Paciente>()

        for (paciente in pacientes) {
            val ultimaConsulta = db.collection("consultas")
                .whereEqualTo("pacienteId", paciente.id)
                .orderBy("fecha", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
                .toObjects(Consulta::class.java)
                .firstOrNull()

            if (ultimaConsulta == null || ultimaConsulta.fecha < treintaDiasAtras) {
                pacientesSinConsulta.add(paciente)
            }
        }

        if (pacientesSinConsulta.isNotEmpty()) {
            val mensaje = if (pacientesSinConsulta.size == 1) {
                "${pacientesSinConsulta[0].iniciales} no tiene consulta hace más de 30 días"
            } else {
                "${pacientesSinConsulta.size} pacientes sin consulta hace más de 30 días"
            }

            NotificationHelper.mostrarNotificacionRecordatorio(
                context = applicationContext,
                titulo = "📅 Recordatorio de Consultas",
                mensaje = mensaje,
                notificationId = 2000
            )
        }
    }
}