package com.example.recordatorios

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recordatorios.data.preferences.SortOrder

// --------------------------------------------------------
// PANTALLA 1: LISTADO DE RECORDATORIOS
// --------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListado(
    viewModel: ReminderViewModel,
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (String) -> Unit,
    onIrAConfiguracion: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(syncMessage) {
        syncMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSyncMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mis Recordatorios") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                actions = {
                    IconButton(
                        onClick = { viewModel.syncWithRemote() },
                        enabled = !isSyncing
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Sincronizar")
                    }
                    IconButton(onClick = onIrAConfiguracion) {
                        Icon(Icons.Filled.Settings, contentDescription = "Configuración")
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState is ReminderUiState.Success) {
                FloatingActionButton(onClick = onCrearRecordatorio) {
                    Icon(Icons.Filled.Add, contentDescription = "Crear Recordatorio")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is ReminderUiState.Loading -> LoadingView()
                    is ReminderUiState.Empty -> EmptyView(onCrearClick = onCrearRecordatorio)
                    is ReminderUiState.Error -> ErrorView(
                        message = state.message,
                        onRetryClick = { viewModel.syncWithRemote() }
                    )
                    is ReminderUiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.reminders, key = { it.id }) { reminder ->
                                ReminderCard(
                                    reminder = reminder,
                                    onClick = { onRecordatorioClick(reminder.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------
// PANTALLA 2: CREACIÓN (FORMULARIO VALIDADO)
// --------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCreacion(
    viewModel: ReminderViewModel,
    onVolver: () -> Unit,
    onGuardarExitoso: () -> Unit
) {
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Recordatorio") },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.resetForm()
                        onVolver()
                    }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = formState.title,
                onValueChange = { viewModel.onTitleChanged(it) },
                label = { Text("Título (Mín. 4 caracteres)") },
                isError = formState.titleError != null,
                supportingText = {
                    if (formState.titleError != null) Text(formState.titleError!!)
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = formState.description,
                onValueChange = { viewModel.onDescriptionChanged(it) },
                label = { Text("Descripción (Máx. 200 caracteres)") },
                isError = formState.descError != null,
                supportingText = {
                    if (formState.descError != null) Text(formState.descError!!)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Categoría:", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoriaRecordatorio.entries.forEach { cat ->
                    FilterChip(
                        selected = formState.categoria == cat,
                        onClick = { viewModel.onCategoriaChanged(cat) },
                        label = { Text(cat.descripcion) }
                    )
                }
            }

            Text("Prioridad:", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrioridadRecordatorio.entries.forEach { prio ->
                    FilterChip(
                        selected = formState.prioridad == prio,
                        onClick = { viewModel.onPrioridadChanged(prio) },
                        label = { Text(prio.descripcion) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (formState.generalError != null) {
                Text(text = formState.generalError!!, color = MaterialTheme.colorScheme.error)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.resetForm()
                        onVolver()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Spacer(modifier = Modifier.width(16.dp))
                Button(
                    onClick = {
                        viewModel.saveReminder(
                            onSuccessNav = {
                                viewModel.resetForm()
                                onGuardarExitoso()
                            }
                        )
                    },
                    enabled = formState.isValid && !formState.isSubmitting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (formState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------
// PANTALLA 3: DETALLE
// --------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(
    recordatorioId: String,
    viewModel: ReminderViewModel,
    onVolver: () -> Unit
) {
    val recordatorio by viewModel.getReminderById(recordatorioId)
        .collectAsStateWithLifecycle(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del Recordatorio") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            val item = recordatorio
            if (item != null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(text = item.title, style = MaterialTheme.typography.headlineLarge)
                    HorizontalDivider()
                    Text(
                        text = "Categoría: ${item.categoria.descripcion}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Prioridad: ${item.prioridad.descripcion}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Estado: ${if (item.isCompleted) "Completado" else "Pendiente"}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Sincronización: ${item.syncStatus}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = item.description, style = MaterialTheme.typography.bodyLarge)

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleCompleted(item) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (item.isCompleted) "Marcar Pendiente" else "Completar")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteReminder(item)
                                onVolver()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            } else {
                Text("Recordatorio no encontrado.")
            }
        }
    }
}

// --------------------------------------------------------
// PANTALLA 4: CONFIGURACIÓN (PREFERENCES DATASTORE + CUENTA)
// --------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaConfiguracion(
    viewModel: ReminderViewModel,
    onVolver: () -> Unit
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Modo oscuro", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Aplica el tema oscuro de forma persistente",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = prefs.isDarkMode,
                    onCheckedChange = { viewModel.updateDarkMode(it) }
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mostrar completados", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Incluye recordatorios ya finalizados en el listado",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = prefs.showCompleted,
                    onCheckedChange = { viewModel.updateShowCompleted(it) }
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ordenar listado por:", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.sortOrder == SortOrder.DATE_DESC,
                        onClick = { viewModel.updateSortOrder(SortOrder.DATE_DESC) },
                        label = { Text("Fecha") }
                    )
                    FilterChip(
                        selected = prefs.sortOrder == SortOrder.PRIORITY_DESC,
                        onClick = { viewModel.updateSortOrder(SortOrder.PRIORITY_DESC) },
                        label = { Text("Prioridad") }
                    )
                    FilterChip(
                        selected = prefs.sortOrder == SortOrder.TITLE_ASC,
                        onClick = { viewModel.updateSortOrder(SortOrder.TITLE_ASC) },
                        label = { Text("Título") }
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cuenta Firebase", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = authState.user?.email ?: "Sin sesión activa",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { viewModel.signOut() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}