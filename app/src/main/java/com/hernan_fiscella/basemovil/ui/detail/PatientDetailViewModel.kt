package com.hernan.fiscela.basemovil.ui.detail

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.hernan.fiscela.basemovil.models.Consulta
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.notifications.NotificationHelper
import com.hernan.fiscela.basemovil.utils.ImageDownloader
import com.hernan.fiscela.basemovil.utils.PdfGenerator
import com.hernan.fiscela.basemovil.utils.TagExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

class PatientDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val db = FirebaseFirestore.getInstance()
    private val patientId: String = savedStateHandle.get("patientId")!!
    private val context: Context = application.applicationContext

    private val _patientState = MutableStateFlow<Paciente?>(null)
    val patientState: StateFlow<Paciente?> = _patientState.asStateFlow()

    private val _consultasState = MutableStateFlow<List<Consulta>>(emptyList())
    val consultasState: StateFlow<List<Consulta>> = _consultasState.asStateFlow()

    private val _filtroEtiqueta = MutableStateFlow<String?>(null)
    val filtroEtiqueta: StateFlow<String?> = _filtroEtiqueta.asStateFlow()

    val consultasFiltradas: StateFlow<List<Consulta>> = combine(
        _consultasState,
        _filtroEtiqueta
    ) { consultas, etiqueta ->
        if (etiqueta == null) {
            consultas
        } else {
            consultas.filter { it.etiquetas.contains(etiqueta.lowercase()) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _pdfGenerado = MutableStateFlow<File?>(null)
    val pdfGenerado: StateFlow<File?> = _pdfGenerado.asStateFlow()

    init {
        fetchPatientDetails()
        fetchConsultas()
    }

    private fun fetchPatientDetails() {
        db.collection("pacientes").document(patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("PatientDetailVM", "❌ Error al cargar paciente: ${error.message}")
                    _mensaje.value = "Error al cargar paciente: ${error.message}"
                    return@addSnapshotListener
                }
                _patientState.value = snapshot?.toObject(Paciente::class.java)
                android.util.Log.d("PatientDetailVM", "✅ Paciente cargado: ${_patientState.value?.iniciales}")
            }
    }

    private fun fetchConsultas() {
        db.collection("consultas")
            .whereEqualTo("pacienteId", patientId)
            .orderBy("fecha", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("PatientDetailVM", "❌ Error al cargar consultas: ${error.message}")
                    _mensaje.value = "Error al cargar consultas: ${error.message}"
                    return@addSnapshotListener
                }

                val consultas = snapshot?.toObjects(Consulta::class.java) ?: emptyList()
                _consultasState.value = consultas

                android.util.Log.d("PatientDetailVM", "✅ Cargadas ${consultas.size} consultas")
                consultas.forEach { consulta ->
                    android.util.Log.d("PatientDetailVM", "   - Consulta ${consulta.id}: foto=${consulta.fotoEstudioUrl.take(50)}")
                }
            }
    }

    fun filtrarPorEtiqueta(etiqueta: String?) {
        _filtroEtiqueta.value = etiqueta
        android.util.Log.d("PatientDetailVM", "🔍 Filtro aplicado: $etiqueta")
    }

    fun obtenerTodasLasEtiquetas(): List<String> {
        val etiquetas = _consultasState.value
            .flatMap { it.etiquetas }
            .distinct()
            .sorted()
        android.util.Log.d("PatientDetailVM", "🏷️ Etiquetas disponibles: $etiquetas")
        return etiquetas
    }

    fun actualizarPaciente(
        iniciales: String,
        nombreCompleto: String,
        numeroHistoriaClinica: String,
        clasificacionFuncional: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "📝 Actualizando paciente: $iniciales")

                db.collection("pacientes")
                    .document(patientId)
                    .update(
                        mapOf(
                            "iniciales" to iniciales.uppercase(),
                            "nombreCompleto" to nombreCompleto,
                            "numeroHistoriaClinica" to numeroHistoriaClinica,
                            "clasificacionFuncional" to clasificacionFuncional
                        )
                    )
                    .await()

                android.util.Log.d("PatientDetailVM", "✅ Paciente actualizado correctamente")
                _mensaje.value = "Paciente actualizado correctamente"
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al actualizar paciente: ${e.message}")
                _mensaje.value = "Error al actualizar paciente: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun actualizarConsultaCompleta(
        consultaId: String,
        notaClinica: String,
        presionArterialMedia: Int,
        testCaminata6Min: Int,
        clasificacionFuncional: String,
        fotoUrl: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "📝 Actualizando consulta: $consultaId")
                android.util.Log.d("PatientDetailVM", "   - Foto URL: ${fotoUrl.take(50)}")

                // Extraer etiquetas
                val etiquetas = TagExtractor.extractTags(notaClinica)
                android.util.Log.d("PatientDetailVM", "   - Etiquetas extraídas: $etiquetas")

                db.collection("consultas")
                    .document(consultaId)
                    .update(
                        mapOf(
                            "notaClinica" to notaClinica,
                            "presionArterialMedia" to presionArterialMedia,
                            "testCaminata6Min" to testCaminata6Min,
                            "clasificacionFuncional" to clasificacionFuncional,
                            "fotoEstudioUrl" to fotoUrl,
                            "etiquetas" to etiquetas
                        )
                    )
                    .await()

                // Recalcular riesgo del paciente
                val nuevoRiesgo = when {
                    testCaminata6Min >= 400 -> "bajo"
                    testCaminata6Min >= 300 -> "medio"
                    else -> "alto"
                }

                android.util.Log.d("PatientDetailVM", "   - Nuevo riesgo calculado: $nuevoRiesgo")

                db.collection("pacientes")
                    .document(patientId)
                    .update(
                        mapOf(
                            "clasificacionFuncional" to clasificacionFuncional,
                            "estadoRiesgo" to nuevoRiesgo
                        )
                    )
                    .await()

                android.util.Log.d("PatientDetailVM", "✅ Consulta actualizada correctamente")
                _mensaje.value = "Consulta actualizada correctamente"
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al actualizar consulta: ${e.message}")
                e.printStackTrace()
                _mensaje.value = "Error al actualizar consulta: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun eliminarConsulta(consultaId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "🗑️ Eliminando consulta: $consultaId")

                db.collection("consultas")
                    .document(consultaId)
                    .delete()
                    .await()

                android.util.Log.d("PatientDetailVM", "✅ Consulta eliminada correctamente")
                _mensaje.value = "Consulta eliminada correctamente"
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al eliminar: ${e.message}")
                _mensaje.value = "Error al eliminar: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun archivarPaciente() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "📦 Archivando paciente: $patientId")

                db.collection("pacientes")
                    .document(patientId)
                    .update("archivado", true)
                    .await()

                android.util.Log.d("PatientDetailVM", "✅ Paciente archivado correctamente")
                _mensaje.value = "Paciente archivado"
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al archivar: ${e.message}")
                _mensaje.value = "Error al archivar: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun generarPdf() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "📄 Generando PDF...")

                val paciente = _patientState.value
                val consultas = _consultasState.value

                if (paciente == null) {
                    android.util.Log.e("PatientDetailVM", "❌ No hay información del paciente")
                    _mensaje.value = "Error: No hay información del paciente"
                    return@launch
                }

                android.util.Log.d("PatientDetailVM", "📄 Paciente: ${paciente.iniciales}, Consultas: ${consultas.size}")

                val pdfFile = withContext(Dispatchers.IO) {
                    PdfGenerator.generarReportePaciente(context, paciente, consultas)
                }

                android.util.Log.d("PatientDetailVM", "✅ PDF generado: ${pdfFile.absolutePath}")
                android.util.Log.d("PatientDetailVM", "✅ Tamaño: ${pdfFile.length()} bytes")

                _pdfGenerado.value = pdfFile
                _mensaje.value = "PDF generado correctamente"
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al generar PDF: ${e.message}")
                e.printStackTrace()
                _mensaje.value = "Error al generar PDF: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun compartirPdf() {
        viewModelScope.launch {
            val pdfFile = _pdfGenerado.value
            if (pdfFile == null) {
                android.util.Log.w("PatientDetailVM", "⚠️ No hay PDF para compartir")
                _mensaje.value = "Primero debe generar el PDF"
                return@launch
            }

            try {
                android.util.Log.d("PatientDetailVM", "📤 Compartiendo PDF: ${pdfFile.name}")

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    pdfFile
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Reporte Médico - ${_patientState.value?.iniciales}")
                    putExtra(Intent.EXTRA_TEXT, "Reporte médico del paciente")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                context.startActivity(Intent.createChooser(shareIntent, "Compartir PDF").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })

                android.util.Log.d("PatientDetailVM", "✅ Intent de compartir lanzado")

            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ Error al compartir: ${e.message}")
                e.printStackTrace()
                _mensaje.value = "Error al compartir: ${e.message}"
            }
        }
    }

    fun descargarImagen(
        imageUrl: String,
        inicialesPaciente: String,
        fechaConsulta: Long
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("PatientDetailVM", "📥 ═══════════════════════════════════")
                android.util.Log.d("PatientDetailVM", "📥 INICIANDO DESCARGA DE IMAGEN")
                android.util.Log.d("PatientDetailVM", "📥 ═══════════════════════════════════")
                android.util.Log.d("PatientDetailVM", "📥 Paciente: $inicialesPaciente")
                android.util.Log.d("PatientDetailVM", "📥 URL completa: $imageUrl")
                android.util.Log.d("PatientDetailVM", "📥 Fecha consulta: $fechaConsulta")

                val fileName = ImageDownloader.generateFileNameWithPatient(
                    inicialesPaciente,
                    fechaConsulta
                )

                android.util.Log.d("PatientDetailVM", "📥 Nombre archivo: $fileName")

                val result = ImageDownloader.saveImageToGallery(
                    context = context,
                    imageUri = imageUrl,
                    fileName = fileName
                )

                result.fold(
                    onSuccess = { uri ->
                        android.util.Log.d("PatientDetailVM", "✅ ═══════════════════════════════════")
                        android.util.Log.d("PatientDetailVM", "✅ IMAGEN GUARDADA EXITOSAMENTE")
                        android.util.Log.d("PatientDetailVM", "✅ ═══════════════════════════════════")
                        android.util.Log.d("PatientDetailVM", "✅ URI de galería: $uri")
                        android.util.Log.d("PatientDetailVM", "✅ Nombre archivo: $fileName")

                        _mensaje.value = "Imagen guardada en Galería"

                        // Mostrar notificación
                        NotificationHelper.mostrarNotificacionDescargaImagen(
                            context = context,
                            imageUri = uri,
                            nombreArchivo = fileName,
                            inicialesPaciente = inicialesPaciente
                        )

                        android.util.Log.d("PatientDetailVM", "✅ Notificación de descarga enviada")
                    },
                    onFailure = { error ->
                        android.util.Log.e("PatientDetailVM", "❌ ═══════════════════════════════════")
                        android.util.Log.e("PatientDetailVM", "❌ ERROR AL GUARDAR IMAGEN")
                        android.util.Log.e("PatientDetailVM", "❌ ═══════════════════════════════════")
                        android.util.Log.e("PatientDetailVM", "❌ Tipo error: ${error.javaClass.simpleName}")
                        android.util.Log.e("PatientDetailVM", "❌ Mensaje: ${error.message}")
                        android.util.Log.e("PatientDetailVM", "❌ Stack trace:")
                        error.printStackTrace()

                        _mensaje.value = "Error al guardar imagen: ${error.message}"

                        // Mostrar notificación de error
                        NotificationHelper.mostrarNotificacionErrorDescarga(
                            context = context,
                            mensajeError = error.message ?: "Error desconocido"
                        )
                    }
                )
            } catch (e: Exception) {
                android.util.Log.e("PatientDetailVM", "❌ ═══════════════════════════════════")
                android.util.Log.e("PatientDetailVM", "❌ EXCEPCIÓN NO CAPTURADA")
                android.util.Log.e("PatientDetailVM", "❌ ═══════════════════════════════════")
                android.util.Log.e("PatientDetailVM", "❌ Tipo: ${e.javaClass.simpleName}")
                android.util.Log.e("PatientDetailVM", "❌ Mensaje: ${e.message}")
                android.util.Log.e("PatientDetailVM", "❌ Stack trace completo:")
                e.printStackTrace()

                _mensaje.value = "Error al guardar imagen: ${e.message}"

                NotificationHelper.mostrarNotificacionErrorDescarga(
                    context = context,
                    mensajeError = e.message ?: "Error desconocido"
                )
            } finally {
                _isLoading.value = false
                android.util.Log.d("PatientDetailVM", "📥 Proceso de descarga finalizado")
            }
        }
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    fun limpiarPdfGenerado() {
        _pdfGenerado.value = null
    }
}