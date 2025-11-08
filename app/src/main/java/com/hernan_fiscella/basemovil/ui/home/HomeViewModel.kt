// Ubicación: com.hernan.fiscela.basemovil.ui.home.HomeViewModel.kt
package com.hernan.fiscela.basemovil.ui.home

import android.annotation.SuppressLint
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.hernan.fiscela.basemovil.models.Consulta
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import com.hernan.fiscela.basemovil.utils.TagExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.*

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _pacientesOriginales = MutableStateFlow<List<Paciente>>(emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isLoading = MutableStateFlow(false)

    val pacientesState: StateFlow<PacientesState> = combine(
        _pacientesOriginales,
        _searchQuery
    ) { pacientes, query ->
        val pacientesFiltrados = pacientes
            .filter { !it.archivado } // Excluir archivados
            .filter { paciente ->
                if (query.isBlank()) {
                    true
                } else {
                    paciente.iniciales.contains(query, ignoreCase = true) ||
                            paciente.nombreCompleto.contains(query, ignoreCase = true) ||
                            paciente.numeroHistoriaClinica.contains(query, ignoreCase = true)
                }
            }

        if (pacientesFiltrados.isEmpty() && query.isNotBlank()) {
            PacientesState.Success(emptyList())
        } else {
            PacientesState.Success(pacientesFiltrados)
        }
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = PacientesState.Loading
    )

    init {
        cargarPacientes()
    }

    private fun cargarPacientes() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("pacientes")
                    .whereEqualTo("medicoCreadoId", userId)
                    .orderBy("ultimaConsulta", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            _pacientesOriginales.value = emptyList()
                            return@addSnapshotListener
                        }
                        val pacientes = snapshot?.toObjects(Paciente::class.java) ?: emptyList()
                        _pacientesOriginales.value = pacientes
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                _isLoading.value = false
            }
        }
    }

    // Actualizar búsqueda
    fun actualizarBusqueda(query: String) {
        _searchQuery.value = query
    }

    fun agregarPaciente(iniciales: String, nombre: String, historia: String, clasificacion: String) {
        viewModelScope.launch {
            try {
                val userId = auth.currentUser?.uid ?: throw Exception("Usuario no autenticado")
                val pacienteRef = db.collection("pacientes").document()
                val paciente = Paciente(
                    id = pacienteRef.id,
                    iniciales = iniciales.uppercase(),
                    nombreCompleto = nombre,
                    numeroHistoriaClinica = historia,
                    clasificacionFuncional = clasificacion,
                    estadoRiesgo = "bajo",
                    medicoCreadoId = userId,
                    archivado = false
                )
                pacienteRef.set(paciente).await()

                // Notificación de éxito con tipo y pacienteId
                val context = getApplication<Application>().applicationContext
                NotificationHelper.mostrarNotificacionRecordatorio(
                    context = context,
                    titulo = "✅ Paciente Agregado",
                    mensaje = "Paciente ${iniciales.uppercase()} registrado correctamente",
                    tipo = "paciente",
                    pacienteId = paciente.id
                )

            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "Error al agregar paciente: ${e.message}")
            }
        }
    }

    // Archivar paciente
    fun archivarPaciente(pacienteId: String) {
        viewModelScope.launch {
            try {
                db.collection("pacientes")
                    .document(pacienteId)
                    .update("archivado", true)
                    .await()
            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "Error al archivar paciente: ${e.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun agregarConsulta(
        paciente: Paciente,
        nota: String,
        pam: Int,
        sixMWT: Int,
        clasificacion: String,
        fotoUriTemporal: Uri?
    ) {
        viewModelScope.launch {
            try {
                val location = fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                ).await()

                val userId = auth.currentUser?.uid ?: throw Exception("Usuario no autenticado")
                var fotoUrlLocal = ""

                // ✅ CORRECCIÓN: Mejorar copia de imagen
                if (fotoUriTemporal != null) {
                    android.util.Log.d("HomeViewModel", "📸 URI recibida: $fotoUriTemporal")
                    android.util.Log.d("HomeViewModel", "📸 Scheme: ${fotoUriTemporal.scheme}")
                    android.util.Log.d("HomeViewModel", "📸 Path: ${fotoUriTemporal.path}")

                    try {
                        val uriPermanente = copiarUriAAlmacenamientoInterno(fotoUriTemporal)
                        fotoUrlLocal = uriPermanente.toString()

                        android.util.Log.d("HomeViewModel", "✅ URI guardada: $fotoUrlLocal")

                        // Verificar que el archivo existe
                        val file = File(uriPermanente.path!!)
                        android.util.Log.d("HomeViewModel", "✅ Archivo existe: ${file.exists()}")
                        android.util.Log.d("HomeViewModel", "✅ Tamaño: ${file.length()} bytes")
                    } catch (e: Exception) {
                        android.util.Log.e("HomeViewModel", "❌ Error al copiar imagen: ${e.message}")
                        e.printStackTrace()
                        // Continuar sin foto si falla
                        fotoUrlLocal = ""
                    }
                }

                // Extraer etiquetas
                val etiquetas = TagExtractor.extractTags(nota)

                val consultaRef = db.collection("consultas").document()
                val consulta = Consulta(
                    id = consultaRef.id,
                    pacienteId = paciente.id,
                    notaClinica = nota,
                    presionArterialMedia = pam,
                    testCaminata6Min = sixMWT,
                    clasificacionFuncional = clasificacion,
                    latitud = location?.latitude ?: 0.0,
                    longitud = location?.longitude ?: 0.0,
                    fotoEstudioUrl = fotoUrlLocal,
                    medicoId = userId,
                    etiquetas = etiquetas
                )

                consultaRef.set(consulta).await()

                android.util.Log.d("HomeViewModel", "✅ Consulta guardada correctamente")
                android.util.Log.d("HomeViewModel", "   - ID: ${consulta.id}")
                android.util.Log.d("HomeViewModel", "   - Foto URL: ${consulta.fotoEstudioUrl}")
                android.util.Log.d("HomeViewModel", "   - Etiquetas: ${consulta.etiquetas}")

                val nuevoRiesgo = when {
                    sixMWT >= 400 -> "bajo"
                    sixMWT >= 300 -> "medio"
                    else -> "alto"
                }

                db.collection("pacientes").document(paciente.id).update(
                    mapOf(
                        "clasificacionFuncional" to clasificacion,
                        "estadoRiesgo" to nuevoRiesgo,
                        "ultimaConsulta" to System.currentTimeMillis()
                    )
                ).await()

                // Notificación de consulta registrada con tipo y pacienteId
                val context = getApplication<Application>().applicationContext
                NotificationHelper.mostrarNotificacionRecordatorio(
                    context = context,
                    titulo = "📋 Consulta Registrada",
                    mensaje = "Nueva consulta para ${paciente.iniciales}",
                    tipo = "consulta",
                    pacienteId = paciente.id
                )

                // Alerta si el paciente está en alto riesgo con pacienteId
                if (nuevoRiesgo == "alto") {
                    NotificationHelper.mostrarAlertaRiesgo(
                        context = context,
                        inicialesPaciente = paciente.iniciales,
                        riesgo = "alto",
                        pacienteId = paciente.id
                    )
                }

            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "❌ Error al guardar consulta: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private fun copiarUriAAlmacenamientoInterno(uriTemporal: Uri): Uri {
        val context = getApplication<Application>().applicationContext
        val directorioDestino = File(context.filesDir, "imagenes_consultas")

        if (!directorioDestino.exists()) {
            directorioDestino.mkdirs()
            android.util.Log.d("HomeViewModel", "📁 Directorio creado: ${directorioDestino.absolutePath}")
        }

        val archivoDestino = File(directorioDestino, "${UUID.randomUUID()}.jpg")
        android.util.Log.d("HomeViewModel", "📁 Archivo destino: ${archivoDestino.absolutePath}")

        try {
            // ✅ SOLUCIÓN: Manejar diferentes tipos de URI
            when (uriTemporal.scheme) {
                "file" -> {
                    // URI tipo file://
                    val archivoOrigen = File(uriTemporal.path!!)
                    android.util.Log.d("HomeViewModel", "📄 Copiando desde file://")
                    android.util.Log.d("HomeViewModel", "📄 Origen existe: ${archivoOrigen.exists()}")
                    android.util.Log.d("HomeViewModel", "📄 Tamaño origen: ${archivoOrigen.length()} bytes")

                    if (archivoOrigen.exists() && archivoOrigen.length() > 0) {
                        archivoOrigen.inputStream().use { input ->
                            archivoDestino.outputStream().use { output ->
                                val bytesCopied = input.copyTo(output)
                                android.util.Log.d("HomeViewModel", "✅ Bytes copiados: $bytesCopied")
                            }
                        }

                        // Verificar que se copió correctamente
                        if (archivoDestino.exists() && archivoDestino.length() > 0) {
                            android.util.Log.d("HomeViewModel", "✅ Copia exitosa")
                            // Borrar solo después de verificar
                            archivoOrigen.delete()
                            android.util.Log.d("HomeViewModel", "🗑️ Archivo temporal eliminado")
                        } else {
                            throw Exception("El archivo de destino está vacío o no existe")
                        }
                    } else {
                        throw Exception("El archivo de origen no existe o está vacío")
                    }
                }
                "content" -> {
                    // URI tipo content://
                    android.util.Log.d("HomeViewModel", "📄 Copiando desde content://")

                    context.contentResolver.openInputStream(uriTemporal)?.use { input ->
                        archivoDestino.outputStream().use { output ->
                            val bytesCopied = input.copyTo(output)
                            android.util.Log.d("HomeViewModel", "✅ Bytes copiados: $bytesCopied")
                        }
                    } ?: throw Exception("No se pudo abrir el InputStream desde content://")

                    // Verificar
                    if (!archivoDestino.exists() || archivoDestino.length() == 0L) {
                        throw Exception("El archivo de destino está vacío o no existe")
                    }
                }
                else -> {
                    throw Exception("Esquema de URI no soportado: ${uriTemporal.scheme}")
                }
            }

            android.util.Log.d("HomeViewModel", "✅ Tamaño final: ${archivoDestino.length()} bytes")

        } catch (e: Exception) {
            android.util.Log.e("HomeViewModel", "❌ Error al copiar archivo: ${e.message}")
            e.printStackTrace()
            throw e
        }

        return Uri.fromFile(archivoDestino)
    }
}

sealed class PacientesState {
    object Loading : PacientesState()
    data class Success(val pacientes: List<Paciente>) : PacientesState()
    data class Error(val message: String) : PacientesState()
}