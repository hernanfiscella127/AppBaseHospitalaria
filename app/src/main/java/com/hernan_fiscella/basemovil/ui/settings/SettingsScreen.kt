// Ubicación: com.hernan.fiscela.basemovil.ui.settings.SettingsScreen.kt
package com.hernan.fiscela.basemovil.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.hernan.fiscela.basemovil.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val idioma by settingsViewModel.idioma.collectAsState()
    val unidadDistancia by settingsViewModel.unidadDistancia.collectAsState()
    val notificacionesHabilitadas by settingsViewModel.notificacionesHabilitadas.collectAsState()
    val temaOscuro by settingsViewModel.temaOscuro.collectAsState()

    val context = LocalContext.current

    var mostrarDialogoIdioma by remember { mutableStateOf(false) }
    var mostrarDialogoUnidades by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSectionHeader(stringResource(R.string.appearance))

            SettingsItemSwitch(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.dark_theme),
                subtitle = if (temaOscuro) stringResource(R.string.dark_theme_enabled) else stringResource(R.string.dark_theme_disabled),
                checked = temaOscuro,
                onCheckedChange = {
                    android.util.Log.d("SettingsScreen", "🌙 Cambiando tema oscuro: $it")
                    settingsViewModel.cambiarTemaOscuro(it)
                }
            )

            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            SettingsSectionHeader(stringResource(R.string.language_region))

            SettingsItemClickable(
                icon = Icons.Default.Language,
                title = stringResource(R.string.language),
                subtitle = when (idioma) {
                    "es" -> stringResource(R.string.language_spanish)
                    "en" -> stringResource(R.string.language_english)
                    "pt" -> stringResource(R.string.language_portuguese)
                    else -> stringResource(R.string.language_spanish)
                },
                onClick = {
                    android.util.Log.d("SettingsScreen", "🌍 Abriendo diálogo de idioma. Actual: $idioma")
                    mostrarDialogoIdioma = true
                }
            )

            SettingsItemClickable(
                icon = Icons.Default.Straighten,
                title = stringResource(R.string.distance_unit),
                subtitle = when (unidadDistancia) {
                    "metros" -> stringResource(R.string.unit_meters)
                    "pies" -> stringResource(R.string.unit_feet)
                    else -> stringResource(R.string.unit_meters)
                },
                onClick = {
                    android.util.Log.d("SettingsScreen", "📏 Abriendo diálogo de unidades")
                    mostrarDialogoUnidades = true
                }
            )

            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            SettingsSectionHeader(stringResource(R.string.notifications_settings))

            SettingsItemSwitch(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.notifications_enabled),
                subtitle = stringResource(R.string.notifications_subtitle),
                checked = notificacionesHabilitadas,
                onCheckedChange = {
                    android.util.Log.d("SettingsScreen", "🔔 Notificaciones: $it")
                    settingsViewModel.cambiarNotificacionesHabilitadas(it)
                }
            )

            Divider(modifier = Modifier.padding(horizontal = 16.dp))

            SettingsSectionHeader(stringResource(R.string.about))

            SettingsItemClickable(
                icon = Icons.Default.Info,
                title = stringResource(R.string.version),
                subtitle = stringResource(R.string.version_number),
                onClick = {
                    android.util.Log.d("SettingsScreen", "ℹ️ Versión clickeada")
                }
            )

            SettingsItemClickable(
                icon = Icons.Default.Description,
                title = stringResource(R.string.licenses),
                subtitle = stringResource(R.string.open_source_licenses),
                onClick = {
                    android.util.Log.d("SettingsScreen", "📄 Licencias clickeada")
                }
            )
        }
    }

    if (mostrarDialogoIdioma) {
        AlertDialog(
            onDismissRequest = {
                android.util.Log.d("SettingsScreen", "🌍 Diálogo de idioma cerrado sin cambios")
                mostrarDialogoIdioma = false
            },
            icon = { Icon(Icons.Default.Language, contentDescription = null) },
            title = { Text(stringResource(R.string.select_language)) },
            text = {
                Column {
                    RadioButtonOption(
                        text = "🇪🇸 " + stringResource(R.string.language_spanish),
                        selected = idioma == "es",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "🌍 Usuario seleccionó: Español")
                            settingsViewModel.cambiarIdioma("es")
                            mostrarDialogoIdioma = false
                        }
                    )
                    RadioButtonOption(
                        text = "🇺🇸 " + stringResource(R.string.language_english),
                        selected = idioma == "en",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "🌍 Usuario seleccionó: English")
                            settingsViewModel.cambiarIdioma("en")
                            mostrarDialogoIdioma = false
                        }
                    )
                    RadioButtonOption(
                        text = "🇧🇷 " + stringResource(R.string.language_portuguese),
                        selected = idioma == "pt",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "🌍 Usuario seleccionó: Português")
                            settingsViewModel.cambiarIdioma("pt")
                            mostrarDialogoIdioma = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    android.util.Log.d("SettingsScreen", "🌍 Diálogo cancelado")
                    mostrarDialogoIdioma = false
                }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }

    if (mostrarDialogoUnidades) {
        AlertDialog(
            onDismissRequest = {
                android.util.Log.d("SettingsScreen", "📏 Diálogo de unidades cerrado sin cambios")
                mostrarDialogoUnidades = false
            },
            icon = { Icon(Icons.Default.Straighten, contentDescription = null) },
            title = { Text(stringResource(R.string.select_distance_unit)) },
            text = {
                Column {
                    RadioButtonOption(
                        text = stringResource(R.string.unit_meters),
                        selected = unidadDistancia == "metros",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "📏 Usuario seleccionó: Metros")
                            settingsViewModel.cambiarUnidadDistancia("metros")
                            mostrarDialogoUnidades = false
                        }
                    )
                    RadioButtonOption(
                        text = stringResource(R.string.unit_feet),
                        selected = unidadDistancia == "pies",
                        onClick = {
                            android.util.Log.d("SettingsScreen", "📏 Usuario seleccionó: Pies")
                            settingsViewModel.cambiarUnidadDistancia("pies")
                            mostrarDialogoUnidades = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    android.util.Log.d("SettingsScreen", "📏 Diálogo cancelado")
                    mostrarDialogoUnidades = false
                }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsItemClickable(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsItemSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun RadioButtonOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}