package com.hernan.fiscela.basemovil.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.hernan.fiscela.basemovil.models.NotificacionApp
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    navController: NavController,
    notificationViewModel: NotificationViewModel = viewModel()
) {
    val notificacionesFiltradas by notificationViewModel.notificacionesFiltradas.collectAsState()
    val filtroActual by notificationViewModel.filtroTipo.collectAsState()
    val cantidadNoLeidas by notificationViewModel.cantidadNoLeidas.collectAsState()

    var mostrarMenuFiltro by remember { mutableStateOf(false) }
    var notificacionAEliminar by remember { mutableStateOf<NotificacionApp?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    // Botón de filtro
                    IconButton(onClick = { mostrarMenuFiltro = true }) {
                        Icon(
                            if (filtroActual != null) Icons.Default.FilterAlt else Icons.Default.FilterAltOff,
                            contentDescription = "Filtrar"
                        )
                    }

                    DropdownMenu(
                        expanded = mostrarMenuFiltro,
                        onDismissRequest = { mostrarMenuFiltro = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todas") },
                            onClick = {
                                notificationViewModel.cambiarFiltro(null)
                                mostrarMenuFiltro = false
                            },
                            leadingIcon = { Icon(Icons.Default.AllInclusive, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Alertas") },
                            onClick = {
                                notificationViewModel.cambiarFiltro("alerta")
                                mostrarMenuFiltro = false
                            },
                            leadingIcon = { Icon(Icons.Default.Warning, null, tint = Color(0xFFF44336)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Consultas") },
                            onClick = {
                                notificationViewModel.cambiarFiltro("consulta")
                                mostrarMenuFiltro = false
                            },
                            leadingIcon = { Icon(Icons.Default.AssignmentTurnedIn, null, tint = Color(0xFF4CAF50)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Pacientes") },
                            onClick = {
                                notificationViewModel.cambiarFiltro("paciente")
                                mostrarMenuFiltro = false
                            },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFF2196F3)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Recordatorios") },
                            onClick = {
                                notificationViewModel.cambiarFiltro("recordatorio")
                                mostrarMenuFiltro = false
                            },
                            leadingIcon = { Icon(Icons.Default.Schedule, null, tint = Color(0xFFFF9800)) }
                        )
                    }

                    if (cantidadNoLeidas > 0) {
                        IconButton(onClick = { notificationViewModel.marcarTodasComoLeidas() }) {
                            Icon(Icons.Default.DoneAll, contentDescription = "Marcar todas como leídas")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (filtroActual != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Filtrando: ${filtroActual?.capitalize()}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { notificationViewModel.cambiarFiltro(null) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Quitar filtro",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (notificacionesFiltradas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.NotificationsNone,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (filtroActual != null) "No hay notificaciones de este tipo" else "No hay notificaciones",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(notificacionesFiltradas) { notificacion ->
                        NotificacionItem(
                            notificacion = notificacion,
                            onClick = {
                                if (!notificacion.leida) {
                                    notificationViewModel.marcarComoLeida(notificacion.id)
                                }
                                if (notificacion.pacienteId.isNotBlank()) {
                                    navController.navigate("detail/${notificacion.pacienteId}")
                                }
                            },
                            onEliminar = {
                                notificacionAEliminar = notificacion
                            }
                        )
                    }
                }
            }
        }
    }

    notificacionAEliminar?.let { notificacion ->
        AlertDialog(
            onDismissRequest = { notificacionAEliminar = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Eliminar Notificación") },
            text = { Text("¿Está seguro de eliminar esta notificación?") },
            confirmButton = {
                Button(
                    onClick = {
                        notificationViewModel.eliminarNotificacion(notificacion.id)
                        notificacionAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { notificacionAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionItem(
    notificacion: NotificacionApp,
    onClick: () -> Unit,
    onEliminar: () -> Unit
) {
    val (icono, colorIcono) = when (notificacion.tipo) {
        "alerta" -> Icons.Default.Warning to Color(0xFFF44336)
        "consulta" -> Icons.Default.AssignmentTurnedIn to Color(0xFF4CAF50)
        "paciente" -> Icons.Default.Person to Color(0xFF2196F3)
        "recordatorio" -> Icons.Default.Schedule to Color(0xFFFF9800)
        else -> Icons.Default.Notifications to MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (notificacion.leida)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (notificacion.leida) 1.dp else 3.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ícono de tipo
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorIcono.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorIcono,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notificacion.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (notificacion.leida) FontWeight.Normal else FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notificacion.mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatearTiempo(notificacion.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!notificacion.leida) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            IconButton(
                onClick = onEliminar,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Eliminar",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatearTiempo(timestamp: Long): String {
    val ahora = System.currentTimeMillis()
    val diferencia = ahora - timestamp

    return when {
        diferencia < 60_000 -> "Hace un momento"
        diferencia < 3_600_000 -> "Hace ${diferencia / 60_000} min"
        diferencia < 86_400_000 -> "Hace ${diferencia / 3_600_000} h"
        diferencia < 604_800_000 -> "Hace ${diferencia / 86_400_000} días"
        else -> SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}