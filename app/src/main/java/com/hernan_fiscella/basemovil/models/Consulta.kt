package com.hernan.fiscela.basemovil.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Consulta(
    val id: String = "",
    val pacienteId: String = "",
    val fecha: Long = System.currentTimeMillis(),
    val notaClinica: String = "",
    val presionArterialMedia: Int = 0,
    val testCaminata6Min: Int = 0,
    val clasificacionFuncional: String = "",
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val fotoEstudioUrl: String = "",
    val medicoId: String = "",
    val etiquetas: List<String> = emptyList() // ✅ NUEVO CAMPO
) : Parcelable