package com.hernan.fiscela.basemovil.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hernan.fiscela.basemovil.data.NotificationRepository
import com.hernan.fiscela.basemovil.models.NotificacionApp
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NotificationViewModel : ViewModel() {

    private val repository = NotificationRepository()

    val notificaciones: StateFlow<List<NotificacionApp>> = repository.obtenerNotificaciones()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val cantidadNoLeidas: StateFlow<Int> = notificaciones
        .map { lista -> lista.count { !it.leida } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    private val _filtroTipo = MutableStateFlow<String?>(null)
    val filtroTipo: StateFlow<String?> = _filtroTipo.asStateFlow()

    val notificacionesFiltradas: StateFlow<List<NotificacionApp>> = combine(
        notificaciones,
        _filtroTipo
    ) { lista, filtro ->
        if (filtro == null) {
            lista
        } else {
            lista.filter { it.tipo == filtro }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun marcarComoLeida(notificacionId: String) {
        viewModelScope.launch {
            repository.marcarComoLeida(notificacionId)
        }
    }

    fun marcarTodasComoLeidas() {
        viewModelScope.launch {
            repository.marcarTodasComoLeidas()
        }
    }

    fun eliminarNotificacion(notificacionId: String) {
        viewModelScope.launch {
            repository.eliminarNotificacion(notificacionId)
        }
    }

    fun cambiarFiltro(tipo: String?) {
        _filtroTipo.value = tipo
    }
}