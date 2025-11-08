package com.hernan.fiscela.basemovil.ui.detail

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.hernan.fiscela.basemovil.R
import com.hernan.fiscela.basemovil.models.Consulta
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.utils.TagExtractor
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun PatientDetailScreen(
    navController: NavController,
    patientDetailViewModel: PatientDetailViewModel = viewModel()
) {
    val patient by patientDetailViewModel.patientState.collectAsState()
    val consultas by patientDetailViewModel.consultasFiltradas.collectAsState()
    val todasLasConsultas by patientDetailViewModel.consultasState.collectAsState()
    val isLoading by patientDetailViewModel.isLoading.collectAsState()
    val mensaje by patientDetailViewModel.mensaje.collectAsState()
    val pdfGenerado by patientDetailViewModel.pdfGenerado.collectAsState()
    val filtroEtiqueta by patientDetailViewModel.filtroEtiqueta.collectAsState()
    val todasLasEtiquetas = remember(todasLasConsultas) {
        patientDetailViewModel.obtenerTodasLasEtiquetas()
    }

    var showArchivarDialog by remember { mutableStateOf(false) }
    var consultaAEliminar by remember { mutableStateOf<Consulta?>(null) }
    var consultaAEditar by remember { mutableStateOf<Consulta?>(null) }
    var showEditarPacienteDialog by remember { mutableStateOf(false) }
    var mostrarFiltroEtiquetas by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Permisos de ubicación
    val locationPermissionsState = rememberMultiplePermissionsState(
        listOf(
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
        )
    )

    // Permisos de almacenamiento
    val storagePermissionsState = rememberMultiplePermissionsState(
        permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(android.Manifest.permission.READ_MEDIA_IMAGES)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            emptyList()
        } else {
            listOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    )

    LaunchedEffect(Unit) {
        if (!locationPermissionsState.allPermissionsGranted) {
            locationPermissionsState.launchMultiplePermissionRequest()
        }

        if (storagePermissionsState.permissions.isNotEmpty() &&
            !storagePermissionsState.allPermissionsGranted) {
            storagePermissionsState.launchMultiplePermissionRequest()
        }
    }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            patientDetailViewModel.limpiarMensaje()

            if (it.contains("archivado", ignoreCase = true)) {
                navController.popBackStack()
            }
        }
    }

    LaunchedEffect(pdfGenerado) {
        pdfGenerado?.let {
            patientDetailViewModel.compartirPdf()
            patientDetailViewModel.limpiarPdfGenerado()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(patient?.iniciales ?: stringResource(R.string.patient_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { showEditarPacienteDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_patient))
                    }

                    IconButton(
                        onClick = { patientDetailViewModel.generarPdf() },
                        enabled = !isLoading
                    ) {
                        Icon(Icons.Default.Share, contentDescription = stringResource(R.string.export_pdf))
                    }

                    IconButton(onClick = { showArchivarDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.archive_patient))
                    }
                }
            )
        }
    ) { paddingValues ->
        patient?.let { p ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { PatientHeader(p, todasLasConsultas.size) }

                if (todasLasConsultas.size > 1) {
                    item { EvolutionChart(todasLasConsultas) }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.consultation_history),
                            style = MaterialTheme.typography.titleLarge
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (todasLasEtiquetas.isNotEmpty()) {
                                FilterChip(
                                    selected = filtroEtiqueta != null,
                                    onClick = { mostrarFiltroEtiquetas = true },
                                    label = {
                                        Text(
                                            if (filtroEtiqueta != null) "#$filtroEtiqueta"
                                            else stringResource(R.string.filters_title)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (filtroEtiqueta != null) Icons.Default.FilterAlt
                                            else Icons.Default.Tag,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (filtroEtiqueta != null) {
                                        {
                                            IconButton(
                                                onClick = { patientDetailViewModel.filtrarPorEtiqueta(null) },
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = stringResource(R.string.clear_filters),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    } else null
                                )
                            }

                            Text(
                                stringResource(R.string.consultation_count, consultas.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    }
                }

                if (consultas.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        if (filtroEtiqueta != null) Icons.Default.FilterAltOff else Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        if (filtroEtiqueta != null)
                                            stringResource(R.string.no_consultations_with_tag, filtroEtiqueta!!)
                                        else
                                            stringResource(R.string.no_consultations),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(consultas) { consulta ->
                        ConsultaCard(
                            consulta = consulta,
                            onEliminar = { consultaAEliminar = consulta },
                            onEditar = { consultaAEditar = consulta },
                            onVerMapa = {
                                val uri = Uri.parse(
                                    "https://www.openstreetmap.org/?mlat=${consulta.latitud}&mlon=${consulta.longitud}#map=15/${consulta.latitud}/${consulta.longitud}"
                                )
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                context.startActivity(intent)
                            },
                            onFiltrarPorEtiqueta = { etiqueta ->
                                patientDetailViewModel.filtrarPorEtiqueta(etiqueta)
                            },
                            onDescargarImagen = { consultaADescargar ->
                                patient?.let { paciente ->
                                    patientDetailViewModel.descargarImagen(
                                        imageUrl = consultaADescargar.fotoEstudioUrl,
                                        inicialesPaciente = paciente.iniciales,
                                        fechaConsulta = consultaADescargar.fecha
                                    )
                                }
                            }
                        )
                    }
                }
            }
        } ?: Box(
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(100.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }

    // Diálogo de filtro de etiquetas
    if (mostrarFiltroEtiquetas) {
        AlertDialog(
            onDismissRequest = { mostrarFiltroEtiquetas = false },
            icon = { Icon(Icons.Default.Tag, contentDescription = null) },
            title = { Text(stringResource(R.string.filter_by_tag)) },
            text = {
                Column {
                    Surface(
                        onClick = {
                            patientDetailViewModel.filtrarPorEtiqueta(null)
                            mostrarFiltroEtiquetas = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = filtroEtiqueta == null,
                                onClick = {
                                    patientDetailViewModel.filtrarPorEtiqueta(null)
                                    mostrarFiltroEtiquetas = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.all_consultations),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    Divider()

                    todasLasEtiquetas.forEach { tag ->
                        Surface(
                            onClick = {
                                patientDetailViewModel.filtrarPorEtiqueta(tag)
                                mostrarFiltroEtiquetas = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = filtroEtiqueta == tag,
                                    onClick = {
                                        patientDetailViewModel.filtrarPorEtiqueta(tag)
                                        mostrarFiltroEtiquetas = false
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Tag,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarFiltroEtiquetas = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    patient?.let { p ->
        if (showEditarPacienteDialog) {
            EditarPacienteDialog(
                paciente = p,
                onDismiss = { showEditarPacienteDialog = false },
                onConfirm = { iniciales, nombre, historia, clasificacion ->
                    patientDetailViewModel.actualizarPaciente(
                        iniciales, nombre, historia, clasificacion
                    )
                    showEditarPacienteDialog = false
                }
            )
        }
    }

    // Diálogo archivar paciente
    if (showArchivarDialog) {
        AlertDialog(
            onDismissRequest = { showArchivarDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null) },
            title = { Text(stringResource(R.string.archive_dialog_title)) },
            text = {
                Text(stringResource(R.string.archive_dialog_message))
            },
            confirmButton = {
                Button(
                    onClick = {
                        patientDetailViewModel.archivarPaciente()
                        showArchivarDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.archive_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchivarDialog = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }

    // Diálogo eliminar consulta
    consultaAEliminar?.let { consulta ->
        AlertDialog(
            onDismissRequest = { consultaAEliminar = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.delete_consultation_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.delete_consultation_message))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(
                            R.string.date_label,
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(consulta.fecha))
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    if (consulta.notaClinica.isNotBlank()) {
                        Text(
                            stringResource(R.string.note_preview, consulta.notaClinica.take(50)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        patientDetailViewModel.eliminarConsulta(consulta.id)
                        consultaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { consultaAEliminar = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }

    // Diálogo editar consulta
    consultaAEditar?.let { consulta ->
        EditarConsultaDialog(
            consulta = consulta,
            navController = navController,
            onDismiss = { consultaAEditar = null },
            onConfirm = { nota, pam, sixMWT, clasificacion, fotoUrl ->
                patientDetailViewModel.actualizarConsultaCompleta(
                    consulta.id, nota, pam, sixMWT, clasificacion, fotoUrl
                )
                consultaAEditar = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarPacienteDialog(
    paciente: Paciente,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var iniciales by remember { mutableStateOf(paciente.iniciales) }
    var nombreCompleto by remember { mutableStateOf(paciente.nombreCompleto) }
    var numeroHistoriaClinica by remember { mutableStateOf(paciente.numeroHistoriaClinica) }
    var clasificacionFuncional by remember { mutableStateOf(paciente.clasificacionFuncional) }

    val clasificaciones = listOf("I", "II", "III", "IV")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Edit, contentDescription = null) },
        title = { Text(stringResource(R.string.edit_patient_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = iniciales,
                    onValueChange = { iniciales = it },
                    label = { Text(stringResource(R.string.initials)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = nombreCompleto,
                    onValueChange = { nombreCompleto = it },
                    label = { Text(stringResource(R.string.full_name_optional)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = numeroHistoriaClinica,
                    onValueChange = { numeroHistoriaClinica = it },
                    label = { Text(stringResource(R.string.medical_record_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.functional_classification),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    clasificaciones.forEach { clase ->
                        FilterChip(
                            selected = clasificacionFuncional == clase,
                            onClick = { clasificacionFuncional = clase },
                            label = { Text(clase) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (iniciales.isNotBlank() && numeroHistoriaClinica.isNotBlank()) {
                        onConfirm(
                            iniciales.trim(),
                            nombreCompleto.trim(),
                            numeroHistoriaClinica.trim(),
                            clasificacionFuncional
                        )
                    }
                },
                enabled = iniciales.isNotBlank() && numeroHistoriaClinica.isNotBlank()
            ) {
                Text(stringResource(R.string.save_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarConsultaDialog(
    consulta: Consulta,
    navController: NavController,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, String, String) -> Unit
) {
    var notaClinica by remember { mutableStateOf(consulta.notaClinica) }
    var pam by remember { mutableStateOf(consulta.presionArterialMedia.toString()) }
    var sixMWT by remember { mutableStateOf(consulta.testCaminata6Min.toString()) }
    var clasificacionFuncional by remember { mutableStateOf(consulta.clasificacionFuncional) }
    var fotoUrl by remember { mutableStateOf(consulta.fotoEstudioUrl) }
    var mostrarImagenCompleta by remember { mutableStateOf(false) }

    val clasificaciones = listOf("I", "II", "III", "IV")

    val navBackStackEntry = navController.currentBackStackEntry
    val imageUriResultState = navBackStackEntry?.savedStateHandle?.getLiveData<Uri>("photo_uri")?.observeAsState()

    LaunchedEffect(imageUriResultState?.value) {
        imageUriResultState?.value?.let { uri ->
            fotoUrl = uri.toString()
            navBackStackEntry?.savedStateHandle?.remove<Uri>("photo_uri")
        }
    }

    val etiquetasDetectadas = remember(notaClinica) {
        TagExtractor.extractTags(notaClinica)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Edit, contentDescription = null) },
        title = { Text(stringResource(R.string.edit_consultation_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    stringResource(
                        R.string.date_label,
                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(consulta.fecha))
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = notaClinica,
                    onValueChange = { if (it.length <= 500) notaClinica = it },
                    label = { Text(stringResource(R.string.clinical_note)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Column {
                            Text(stringResource(R.string.character_count, notaClinica.length))
                            if (etiquetasDetectadas.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.tags_detected, etiquetasDetectadas.joinToString(", ") { "#$it" }),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.tags_tip),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = pam,
                    onValueChange = { pam = it.filter { char -> char.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.pam_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("85") }
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = sixMWT,
                    onValueChange = { sixMWT = it.filter { char -> char.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.six_mwt_label_meters)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("450") }
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.functional_classification),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    clasificaciones.forEach { clase ->
                        FilterChip(
                            selected = clasificacionFuncional == clase,
                            onClick = { clasificacionFuncional = clase },
                            label = { Text(clase) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.photo_study),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (fotoUrl.isNotEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(fotoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(R.string.photo_study),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { mostrarImagenCompleta = true },
                                contentScale = ContentScale.Crop
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                IconButton(
                                    onClick = { fotoUrl = "" },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.remove_photo),
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.HideImage,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(stringResource(R.string.no_photo), color = Color.Gray)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { navController.navigate("camera") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (fotoUrl.isEmpty()) Icons.Default.CameraAlt else Icons.Default.ChangeCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (fotoUrl.isEmpty()) stringResource(R.string.add_photo) else stringResource(R.string.change))
                    }

                    if (fotoUrl.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { fotoUrl = "" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.remove))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        notaClinica,
                        pam.toIntOrNull() ?: 0,
                        sixMWT.toIntOrNull() ?: 0,
                        clasificacionFuncional,
                        fotoUrl
                    )
                },
                enabled = notaClinica.isNotBlank()
            ) {
                Text(stringResource(R.string.save_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        }
    )

    if (mostrarImagenCompleta && fotoUrl.isNotEmpty()) {
        Dialog(onDismissRequest = { mostrarImagenCompleta = false }) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(fotoUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.photo_study),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )

                    IconButton(
                        onClick = { mostrarImagenCompleta = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsultaCard(
    consulta: Consulta,
    onEliminar: () -> Unit,
    onEditar: () -> Unit,
    onVerMapa: () -> Unit,
    onFiltrarPorEtiqueta: (String) -> Unit = {},
    onDescargarImagen: (Consulta) -> Unit = {}
) {
    var mostrarMenu by remember { mutableStateOf(false) }
    var mostrarImagenCompleta by remember { mutableStateOf(false) }
    var mostrarMapa by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .combinedClickable(
                onClick = { },
                onLongClick = { mostrarMenu = true }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        .format(Date(consulta.fecha)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Box {
                    IconButton(onClick = { mostrarMenu = true }) {
                        Icon(Icons.Default.MoreVert, stringResource(R.string.options))
                    }
                    DropdownMenu(
                        expanded = mostrarMenu,
                        onDismissRequest = { mostrarMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_consultation)) },
                            onClick = {
                                mostrarMenu = false
                                onEditar()
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, null) }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete)) },
                            onClick = {
                                mostrarMenu = false
                                onEliminar()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    InfoRow(
                        icon = Icons.Default.Favorite,
                        label = stringResource(R.string.functional_classification_label),
                        value = consulta.clasificacionFuncional
                    )

                    if (consulta.presionArterialMedia > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow(
                            icon = Icons.Default.Favorite,
                            label = stringResource(R.string.pam_label),
                            value = stringResource(R.string.pam_value, consulta.presionArterialMedia)
                        )
                    }

                    if (consulta.testCaminata6Min > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow(
                            icon = Icons.Default.DirectionsWalk,
                            label = stringResource(R.string.six_mwt_label_meters),
                            value = stringResource(R.string.six_mwt_value_meters, consulta.testCaminata6Min)
                        )
                    }
                }
            }

            if (consulta.notaClinica.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.clinical_note),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = consulta.notaClinica,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (consulta.etiquetas.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                consulta.etiquetas.take(5).forEach { tag ->
                                    AssistChip(
                                        onClick = { onFiltrarPorEtiqueta(tag) },
                                        label = {
                                            Text(
                                                "#$tag",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Tag,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }

                                if (consulta.etiquetas.size > 5) {
                                    AssistChip(
                                        onClick = { },
                                        label = {
                                            Text(
                                                "+${consulta.etiquetas.size - 5}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (consulta.latitud != 0.0 && consulta.longitud != 0.0) {
                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.location),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = { mostrarMapa = !mostrarMapa },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (mostrarMapa) Icons.Default.List else Icons.Default.Map,
                                    contentDescription = if (mostrarMapa) stringResource(R.string.view_coordinates) else stringResource(R.string.view_map),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (mostrarMapa) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onVerMapa() }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(
                                            "https://static-maps.yandex.ru/1.x/?lang=es_ES&ll=${consulta.longitud},${consulta.latitud}&z=15&l=map&size=600,300&pt=${consulta.longitud},${consulta.latitud},pm2rdm"
                                        )
                                        .crossfade(true)
                                        .build(),
                                    placeholder = painterResource(id = android.R.drawable.ic_menu_mapmode),
                                    error = painterResource(id = android.R.drawable.ic_menu_mapmode),
                                    contentDescription = stringResource(R.string.view_map),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Place,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = Color.Red
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    ElevatedButton(
                                        onClick = onVerMapa,
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.open_map), fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.location_coords, consulta.latitud, consulta.longitud),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (consulta.fotoEstudioUrl.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    stringResource(R.string.photo_study),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .combinedClickable(
                            onClick = { mostrarImagenCompleta = true },
                            onLongClick = {
                                onDescargarImagen(consulta)
                            }
                        ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(consulta.fotoEstudioUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.long_press_to_download),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = android.R.drawable.ic_menu_gallery),
                            error = painterResource(id = android.R.drawable.ic_menu_report_image)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.3f)
                                        )
                                    )
                                )
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shadowElevation = 4.dp,
                                    onClick = { onDescargarImagen(consulta) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Download,
                                            contentDescription = stringResource(R.string.download_image),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            stringResource(R.string.save_image),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shadowElevation = 4.dp,
                                    onClick = { mostrarImagenCompleta = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ZoomIn,
                                            contentDescription = stringResource(R.string.view_full_image),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            stringResource(R.string.view),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarImagenCompleta) {
        Dialog(onDismissRequest = { mostrarImagenCompleta = false }) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(consulta.fotoEstudioUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.photo_study),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )

                    IconButton(
                        onClick = { mostrarImagenCompleta = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun PatientHeader(patient: Paciente, totalConsultas: Int) {
    Card(elevation = CardDefaults.cardElevation(4.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(patient.iniciales, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            if (patient.nombreCompleto.isNotBlank()) {
                Text(
                    patient.nombreCompleto,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray
                )
            }
            Text(
                stringResource(R.string.medical_record, patient.numeroHistoriaClinica),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                InfoColumn(
                    stringResource(R.string.functional_classification_label),
                    patient.clasificacionFuncional
                )
                InfoColumn(
                    stringResource(R.string.risk),
                    patient.estadoRiesgo.replaceFirstChar { it.uppercase() }
                )
                InfoColumn(
                    stringResource(R.string.consultations_count),
                    totalConsultas.toString()
                )
            }
        }
    }
}

@Composable
fun InfoColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
    }
}

@Composable
fun EvolutionChart(consultas: List<Consulta>) {
    val chartLabel = stringResource(R.string.six_mwt_unit_meters)

    Card(elevation = CardDefaults.cardElevation(4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.evolution_chart_title),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            AndroidView(
                factory = { context -> LineChart(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                update = { chart ->
                    val entries = consultas.reversed().mapIndexed { index, consulta ->
                        Entry(index.toFloat(), consulta.testCaminata6Min.toFloat())
                    }
                    // ✅ AHORA USAMOS LA VARIABLE EN LUGAR DE stringResource()
                    val dataSet = LineDataSet(entries, chartLabel).apply {
                        color = AndroidColor.BLUE
                        valueTextColor = AndroidColor.BLACK
                        setCircleColor(AndroidColor.BLUE)
                        mode = LineDataSet.Mode.CUBIC_BEZIER
                        lineWidth = 2f
                        circleRadius = 4f
                        setDrawValues(true)
                    }
                    chart.data = LineData(dataSet)
                    chart.xAxis.position = XAxis.XAxisPosition.BOTTOM
                    chart.axisRight.isEnabled = false
                    chart.description.isEnabled = false
                    chart.legend.isEnabled = true
                    chart.invalidate()
                }
            )
        }
    }
}