package com.hernan.fiscela.basemovil.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.hernan.fiscela.basemovil.models.NotificacionApp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotificationRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun obtenerNotificaciones(): Flow<List<NotificacionApp>> = callbackFlow {
        val userId = auth.currentUser?.uid ?: run {
            close()
            return@callbackFlow
        }

        val listener = db.collection("notificaciones")
            .whereEqualTo("medicoId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val notificaciones = snapshot?.toObjects(NotificacionApp::class.java) ?: emptyList()
                trySend(notificaciones)
            }

        awaitClose { listener.remove() }
    }

    suspend fun crearNotificacion(
        titulo: String,
        mensaje: String,
        tipo: String,
        pacienteId: String = ""
    ): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Usuario no autenticado")

            val notificacionRef = db.collection("notificaciones").document()
            val notificacion = NotificacionApp(
                id = notificacionRef.id,
                medicoId = userId,
                titulo = titulo,
                mensaje = mensaje,
                tipo = tipo,
                pacienteId = pacienteId,
                leida = false
            )

            notificacionRef.set(notificacion).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun marcarComoLeida(notificacionId: String): Result<Unit> {
        return try {
            db.collection("notificaciones")
                .document(notificacionId)
                .update("leida", true)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun marcarTodasComoLeidas(): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Usuario no autenticado")

            val notificaciones = db.collection("notificaciones")
                .whereEqualTo("medicoId", userId)
                .whereEqualTo("leida", false)
                .get()
                .await()

            notificaciones.documents.forEach { doc ->
                doc.reference.update("leida", true).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun eliminarNotificacion(notificacionId: String): Result<Unit> {
        return try {
            db.collection("notificaciones")
                .document(notificacionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun contarNoLeidas(): Int {
        return try {
            val userId = auth.currentUser?.uid ?: return 0

            val snapshot = db.collection("notificaciones")
                .whereEqualTo("medicoId", userId)
                .whereEqualTo("leida", false)
                .get()
                .await()

            snapshot.size()
        } catch (e: Exception) {
            0
        }
    }

    suspend fun crearNotificacionPrueba(tipo: String = "test"): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw Exception("Usuario no autenticado")

            val notificacionRef = db.collection("notificaciones").document()

            val (titulo, mensaje) = when (tipo) {
                "alerta" -> Pair(
                    "⚠️ Alerta de Riesgo",
                    "El paciente JP está en riesgo ALTO. Requiere atención inmediata."
                )
                "consulta" -> Pair(
                    "📋 Consulta Registrada",
                    "Nueva consulta para el paciente MG. Presión arterial estable."
                )
                "paciente" -> Pair(
                    "✅ Paciente Agregado",
                    "Paciente LR registrado correctamente en el sistema."
                )
                "recordatorio" -> Pair(
                    "🔔 Recordatorio",
                    "Tiene 3 pacientes pendientes de revisión esta semana."
                )
                else -> Pair(
                    "🧪 Notificación de Prueba",
                    "Esta es una notificación de prueba del sistema BaseMovil."
                )
            }

            val notificacion = NotificacionApp(
                id = notificacionRef.id,
                medicoId = userId,
                titulo = titulo,
                mensaje = mensaje,
                tipo = tipo,
                pacienteId = "",
                leida = false,
                timestamp = System.currentTimeMillis()
            )

            notificacionRef.set(notificacion).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}