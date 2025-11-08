package com.hernan.fiscela.basehoxpital.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Usuario(
    val uid: String = "",
    val nombre: String = "",
    val matricula: String = "",
    val email: String = "",
    val fechaRegistro: Long = System.currentTimeMillis()
) : Parcelable