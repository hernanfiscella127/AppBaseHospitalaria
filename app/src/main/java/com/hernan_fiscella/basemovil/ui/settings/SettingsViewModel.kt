// Ubicación: com.hernan.fiscela.basemovil.ui.settings.SettingsViewModel.kt
package com.hernan.fiscela.basemovil.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hernan.fiscela.basemovil.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = UserPreferencesRepository(application)

    val idioma: StateFlow<String> = preferencesRepository.idiomaFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "es"
        )

    val unidadDistancia: StateFlow<String> = preferencesRepository.unidadDistanciaFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "metros"
        )

    val notificacionesHabilitadas: StateFlow<Boolean> = preferencesRepository.notificacionesHabilitadasFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val temaOscuro: StateFlow<Boolean> = preferencesRepository.temaOscuroFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    fun cambiarIdioma(nuevoIdioma: String) {
        android.util.Log.d("SettingsViewModel", "🌍 Guardando idioma: $nuevoIdioma")
        viewModelScope.launch {
            preferencesRepository.guardarIdioma(nuevoIdioma)
            android.util.Log.d("SettingsViewModel", "✅ Idioma guardado en DataStore")
        }
    }

    fun cambiarUnidadDistancia(nuevaUnidad: String) {
        viewModelScope.launch {
            preferencesRepository.guardarUnidadDistancia(nuevaUnidad)
        }
    }

    fun cambiarNotificacionesHabilitadas(habilitadas: Boolean) {
        viewModelScope.launch {
            preferencesRepository.guardarNotificacionesHabilitadas(habilitadas)
        }
    }

    fun cambiarTemaOscuro(oscuro: Boolean) {
        viewModelScope.launch {
            preferencesRepository.guardarTemaOscuro(oscuro)
        }
    }
}