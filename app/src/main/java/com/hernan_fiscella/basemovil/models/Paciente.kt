// Ubicación: com.hernan.fiscela.basemovil.models.Paciente.kt
package com.hernan.fiscela.basemovil.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Paciente(
    val id: String = "",
    val iniciales: String = "",
    val nombreCompleto: String = "",
    val numeroHistoriaClinica: String = "",
    val clasificacionFuncional: String = "I", // I, II, III, IV (WHO/NYHA)
    val estadoRiesgo: String = "bajo", // bajo, medio, alto
    val ultimaConsulta: Long = System.currentTimeMillis(),
    val medicoCreadoId: String = "",
    val fechaCreacion: Long = System.currentTimeMillis(),
    val archivado: Boolean = false
) : Parcelable