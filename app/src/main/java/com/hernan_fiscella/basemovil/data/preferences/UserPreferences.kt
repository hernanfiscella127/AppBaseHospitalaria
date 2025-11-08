package com.hernan.fiscela.basemovil.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(private val context: Context) {

    companion object {
        val IDIOMA_KEY = stringPreferencesKey("idioma")
        val UNIDAD_DISTANCIA_KEY = stringPreferencesKey("unidad_distancia")
        val NOTIFICACIONES_HABILITADAS_KEY = booleanPreferencesKey("notificaciones_habilitadas")
        val TEMA_OSCURO_KEY = booleanPreferencesKey("tema_oscuro")
    }

    val idiomaFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[IDIOMA_KEY] ?: "es" // Default: Español
    }

    val unidadDistanciaFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[UNIDAD_DISTANCIA_KEY] ?: "metros" // Default: metros
    }

    val notificacionesHabilitadasFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[NOTIFICACIONES_HABILITADAS_KEY] ?: true // Default: habilitadas
    }

    val temaOscuroFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[TEMA_OSCURO_KEY] ?: false // Default: tema claro
    }

    suspend fun guardarIdioma(idioma: String) {
        context.dataStore.edit { preferences ->
            preferences[IDIOMA_KEY] = idioma
        }
    }

    suspend fun guardarUnidadDistancia(unidad: String) {
        context.dataStore.edit { preferences ->
            preferences[UNIDAD_DISTANCIA_KEY] = unidad
        }
    }

    suspend fun guardarNotificacionesHabilitadas(habilitadas: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICACIONES_HABILITADAS_KEY] = habilitadas
        }
    }

    suspend fun guardarTemaOscuro(oscuro: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TEMA_OSCURO_KEY] = oscuro
        }
    }
}