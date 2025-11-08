package com.hernan.fiscela.basemovil.ui.home

import android.net.Uri
import android.os.Build
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.firebase.auth.FirebaseAuth
import com.hernan.fiscela.basemovil.R
import com.hernan.fiscela.basemovil.models.Paciente
import com.hernan.fiscela.basemovil.ui.notifications.NotificationViewModel
import androidx.compose.ui.layout.ContentScale
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    homeViewModel: HomeViewModel = viewModel()
) {
    val pacientesState by homeViewModel.pacientesState.collectAsState()
    val searchQuery by homeViewModel.searchQuery.collectAsState()

    var showNuevoPacienteDialog by rememberSaveable { mutableStateOf(false) }
    var showConsultaDialog by rememberSaveable { mutableStateOf(false) }
    var pacienteSeleccionadoId by rememberSaveable { mutableStateOf<String?>(null) }
    var pacienteParaArchivar by remember { mutableStateOf<Paciente?>(null) }

    val auth = FirebaseAuth.getInstance()

    var filtroClasificacion by remember { mutableStateOf<String?>(null) }
    var filtroRiesgo by remember { mutableStateOf<String?>(null) }
    var mostrarFiltros by remember { mutableStateOf(false) }

    val notificationViewModel: NotificationViewModel = viewModel()
    val cantidadNoLeidas by notificationViewModel.cantidadNoLeidas.collectAsState()

    val notificationPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(permission = android.Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionState?.launchPermissionRequest()
        }
    }

    LaunchedEffect(navController.currentBackStackEntry) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute == "home" && pacienteSeleccionadoId != null && !showConsultaDialog) {
            showConsultaDialog = true
        }
    }

    val pacientesFiltrados = remember(pacientesState, filtroClasificacion, filtroRiesgo) {
        when (val state = pacientesState) {
            is PacientesState.Success -> {
                var lista = state.pacientes

                if (filtroClasificacion != null) {
                    lista = lista.filter { it.clasificacionFuncional == filtroClasificacion }
                }

                if (filtroRiesgo != null) {
                    lista = lista.filter { it.estadoRiesgo == filtroRiesgo }
                }

                PacientesState.Success(lista)
            }
            else -> state
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_patients_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    Box {
                        IconButton(
                            onClick = { navController.navigate("notifications") },
                            enabled = true
                        ) {
                            Icon(Icons.Filled.Notifications, stringResource(R.string.notifications))
                        }
                        if (cantidadNoLeidas > 0) {
                            Badge(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                            ) {
                                Text(
                                    text = if (cantidadNoLeidas > 99) "99+" else cantidadNoLeidas.toString(),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                    }

                    IconButton(onClick = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(navController.graph.startDestinationId) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }) {
                        Icon(Icons.Filled.Logout, stringResource(R.string.logout))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNuevoPacienteDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_patient))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { homeViewModel.actualizarBusqueda(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search_placeholder))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { homeViewModel.actualizarBusqueda("") }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel_button))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Gray
                    )
                )

                IconButton(
                    onClick = { mostrarFiltros = !mostrarFiltros },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (filtroClasificacion != null || filtroRiesgo != null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = stringResource(R.string.filters_title),
                        tint = if (filtroClasificacion != null || filtroRiesgo != null)
                            Color.White
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (mostrarFiltros) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.filters_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            if (filtroClasificacion != null || filtroRiesgo != null) {
                                TextButton(
                                    onClick = {
                                        filtroClasificacion = null
                                        filtroRiesgo = null
                                    }
                                ) {
                                    Text(stringResource(R.string.clear_filters))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            stringResource(R.string.functional_classification),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(listOf("I", "II", "III", "IV")) { clase ->
                                FilterChip(
                                    selected = filtroClasificacion == clase,
                                    onClick = {
                                        filtroClasificacion = if (filtroClasificacion == clase) null else clase
                                    },
                                    label = { Text(stringResource(R.string.class_label, clase)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            stringResource(R.string.risk_status),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(listOf("bajo", "medio", "alto")) { riesgo ->
                                FilterChip(
                                    selected = filtroRiesgo == riesgo,
                                    onClick = {
                                        filtroRiesgo = if (filtroRiesgo == riesgo) null else riesgo
                                    },
                                    label = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when (riesgo) {
                                                            "bajo" -> Color(0xFF4CAF50)
                                                            "medio" -> Color(0xFFFFC107)
                                                            "alto" -> Color(0xFFF44336)
                                                            else -> Color.Gray
                                                        }
                                                    )
                                            )
                                            Text(when (riesgo) {
                                                "bajo" -> stringResource(R.string.risk_low)
                                                "medio" -> stringResource(R.string.risk_medium)
                                                "alto" -> stringResource(R.string.risk_high)
                                                else -> riesgo
                                            })
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (filtroClasificacion != null || filtroRiesgo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filtroClasificacion?.let { clase ->
                        AssistChip(
                            onClick = { filtroClasificacion = null },
                            label = { Text(stringResource(R.string.class_label, clase)) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cancel_button),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    filtroRiesgo?.let { riesgo ->
                        AssistChip(
                            onClick = { filtroRiesgo = null },
                            label = { Text(when (riesgo) {
                                "bajo" -> stringResource(R.string.risk_capitalized_low)
                                "medio" -> stringResource(R.string.risk_capitalized_medium)
                                "alto" -> stringResource(R.string.risk_capitalized_high)
                                else -> riesgo
                            }) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cancel_button),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (val state = pacientesFiltrados) {
                    is PacientesState.Loading -> CircularProgressIndicator()
                    is PacientesState.Error -> Text(
                        text = stringResource(R.string.error_loading_patients, state.message),
                        modifier = Modifier.padding(16.dp)
                    )
                    is PacientesState.Success -> {
                        if (state.pacientes.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    if (searchQuery.isEmpty() && filtroClasificacion == null && filtroRiesgo == null)
                                        stringResource(R.string.no_patients)
                                    else
                                        stringResource(R.string.no_results_filters),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 32.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(8.dp)
                            ) {
                                item {
                                    Text(
                                        if (state.pacientes.size == 1)
                                            stringResource(R.string.patient_count_singular, state.pacientes.size)
                                        else
                                            stringResource(R.string.patient_count_plural, state.pacientes.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                items(state.pacientes) { paciente ->
                                    PacienteItemConOpciones(
                                        paciente = paciente,
                                        onVerDetalles = {
                                            navController.navigate("detail/${paciente.id}")
                                        },
                                        onNuevaConsulta = {
                                            pacienteSeleccionadoId = paciente.id
                                            showConsultaDialog = true
                                        },
                                        onArchivar = {
                                            pacienteParaArchivar = paciente
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showNuevoPacienteDialog) {
            NuevoPacienteDialog(
                onDismiss = { showNuevoPacienteDialog = false },
                onConfirm = { iniciales, nombre, historia, clasificacion ->
                    homeViewModel.agregarPaciente(iniciales, nombre, historia, clasificacion)
                    showNuevoPacienteDialog = false
                }
            )
        }

        if (showConsultaDialog && pacienteSeleccionadoId != null) {
            val pacienteSeleccionado = (pacientesState as? PacientesState.Success)
                ?.pacientes
                ?.find { it.id == pacienteSeleccionadoId }

            pacienteSeleccionado?.let { paciente ->
                NuevaConsultaDialog(
                    paciente = paciente,
                    navController = navController,
                    onDismiss = {
                        showConsultaDialog = false
                        pacienteSeleccionadoId = null
                    },
                    onConfirm = { nota, pam, sixMWT, clasificacion, fotoUri ->
                        homeViewModel.agregarConsulta(paciente, nota, pam, sixMWT, clasificacion, fotoUri)
                        showConsultaDialog = false
                        pacienteSeleccionadoId = null
                    }
                )
            }
        }

        pacienteParaArchivar?.let { paciente ->
            AlertDialog(
                onDismissRequest = { pacienteParaArchivar = null },
                title = { Text(stringResource(R.string.archive_dialog_title)) },
                text = { Text(stringResource(R.string.archive_dialog_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            homeViewModel.archivarPaciente(paciente.id)
                            pacienteParaArchivar = null
                        }
                    ) {
                        Text(stringResource(R.string.archive_action), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pacienteParaArchivar = null }) {
                        Text(stringResource(R.string.cancel_button))
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PacienteItemConOpciones(
    paciente: Paciente,
    onVerDetalles: () -> Unit,
    onNuevaConsulta: () -> Unit,
    onArchivar: () -> Unit
) {
    var mostrarMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            .combinedClickable(
                onClick = onVerDetalles,
                onLongClick = { mostrarMenu = true }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                RiskIndicator(riesgo = paciente.estadoRiesgo)
                Avatar(iniciales = paciente.iniciales)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.medical_record, paciente.numeroHistoriaClinica),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = stringResource(R.string.functional_class, paciente.clasificacionFuncional),
                    style = MaterialTheme.typography.bodyMedium
                )
                val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .format(Date(paciente.ultimaConsulta))
                Text(
                    text = stringResource(R.string.last_visit, fecha),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Box {
                IconButton(onClick = { mostrarMenu = true }) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.options))
                }
                DropdownMenu(
                    expanded = mostrarMenu,
                    onDismissRequest = { mostrarMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.view_details)) },
                        onClick = {
                            mostrarMenu = false
                            onVerDetalles()
                        },
                        leadingIcon = { Icon(Icons.Default.Info, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_consultation)) },
                        onClick = {
                            mostrarMenu = false
                            onNuevaConsulta()
                        },
                        leadingIcon = { Icon(Icons.Default.Add, null) }
                    )
                    Divider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.archive)) },
                        onClick = {
                            mostrarMenu = false
                            onArchivar()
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
    }
}

@Composable
fun Avatar(iniciales: String) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(text = iniciales, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RiskIndicator(riesgo: String) {
    val color = when (riesgo) {
        "bajo" -> Color(0xFF4CAF50)
        "medio" -> Color(0xFFFFC107)
        "alto" -> Color(0xFFF44336)
        else -> Color.Gray
    }
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun NuevoPacienteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var iniciales by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var historia by remember { mutableStateOf("") }
    val clasificaciones = listOf("I", "II", "III", "IV")
    var clasificacionSeleccionada by remember { mutableStateOf(clasificaciones[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_patient_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = iniciales,
                    onValueChange = { iniciales = it },
                    label = { Text(stringResource(R.string.initials_label)) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text(stringResource(R.string.full_name_optional)) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = historia,
                    onValueChange = { historia = it },
                    label = { Text(stringResource(R.string.medical_record_number)) }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.functional_classification_who))
                Row {
                    clasificaciones.forEach { clase ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = (clase == clasificacionSeleccionada),
                                onClick = { clasificacionSeleccionada = clase }
                            )
                            Text(text = clase, modifier = Modifier.padding(start = 2.dp, end = 8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (iniciales.isNotBlank() && historia.isNotBlank()) {
                        onConfirm(iniciales, nombre, historia, clasificacionSeleccionada)
                    }
                }
            ) { Text(stringResource(R.string.save_button)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevaConsultaDialog(
    paciente: Paciente,
    navController: NavController,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, String, Uri?) -> Unit
) {
    var nota by rememberSaveable { mutableStateOf("") }
    var pam by rememberSaveable { mutableStateOf("") }
    var sixMWT by rememberSaveable { mutableStateOf("") }
    val clasificaciones = listOf("I", "II", "III", "IV")
    var clasificacionSeleccionada by rememberSaveable { mutableStateOf(paciente.clasificacionFuncional) }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }
    var mostrarImagenCompleta by remember { mutableStateOf(false) }

    val navBackStackEntry = navController.currentBackStackEntry
    val imageUriResultState = navBackStackEntry?.savedStateHandle?.getLiveData<Uri>("photo_uri")?.observeAsState()

    LaunchedEffect(imageUriResultState?.value) {
        imageUriResultState?.value?.let { uri ->
            fotoUri = uri
            navBackStackEntry?.savedStateHandle?.remove<Uri>("photo_uri")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(R.string.new_consultation_title, paciente.iniciales))
                Text(
                    stringResource(R.string.medical_record, paciente.numeroHistoriaClinica),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = nota,
                    onValueChange = { if (it.length <= 500) nota = it },
                    label = { Text(stringResource(R.string.clinical_note_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            stringResource(R.string.character_count, nota.length),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    isError = nota.isBlank()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = pam,
                    onValueChange = { pam = it.filter { char -> char.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.pam_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("85") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = sixMWT,
                    onValueChange = { sixMWT = it.filter { char -> char.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.six_mwt_label_meters)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("450") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.functional_classification_who),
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
                            selected = clasificacionSeleccionada == clase,
                            onClick = { clasificacionSeleccionada = clase },
                            label = { Text(stringResource(R.string.class_label, clase)) },
                            leadingIcon = if (clasificacionSeleccionada == clase) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.photo_study_optional),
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
                        if (fotoUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(fotoUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(R.string.photo_study), // ✅ CAMBIADO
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
                                    onClick = { fotoUri = null },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.remove_photo), // ✅ CAMBIADO
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    stringResource(R.string.no_photo), // ✅ CAMBIADO
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { navController.navigate("camera") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (fotoUri == null)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        if (fotoUri == null) Icons.Default.CameraAlt else Icons.Default.ChangeCircle,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (fotoUri == null)
                        stringResource(R.string.take_photo)
                    else
                        stringResource(R.string.change_photo))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nota.isNotBlank()) {
                        onConfirm(
                            nota.trim(),
                            pam.toIntOrNull() ?: 0,
                            sixMWT.toIntOrNull() ?: 0,
                            clasificacionSeleccionada,
                            fotoUri
                        )
                    }
                },
                enabled = nota.isNotBlank()
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.save_button)) // ✅ CAMBIADO
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button)) // ✅ CAMBIADO
            }
        }
    )

    if (mostrarImagenCompleta && fotoUri != null) {
        Dialog(onDismissRequest = { mostrarImagenCompleta = false }) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(fotoUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.view_full_image), // ✅ CAMBIADO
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
                            contentDescription = stringResource(R.string.close), // ✅ CAMBIADO
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}