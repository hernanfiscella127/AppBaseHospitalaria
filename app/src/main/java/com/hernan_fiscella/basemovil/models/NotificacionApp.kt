package com.hernan.fiscela.basemovil.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class NotificacionApp(
    val id: String = "",
    val medicoId: String = "",
    val titulo: String = "",
    val mensaje: String = "",
    val tipo: String = "",
    val pacienteId: String = "",
    val leida: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable