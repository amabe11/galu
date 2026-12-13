package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.ALFA_INACTIVO
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.FilaInterruptor

/** Espacio al final de la lista para que el botón flotante no tape al último cliente. */
private val ESPACIO_FAB = 88.dp

/** Clientes de los pedidos, con búsqueda, «Mostrar inactivos» y «Debe Bs X». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(
    onVolver: () -> Unit,
    onNuevoCliente: () -> Unit,
    onAbrirCliente: (Long) -> Unit,
    viewModel: ClientesViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pedidos_clientes)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
            )
        },
        floatingActionButton = {
            if (estado.hayClientes) {
                FloatingActionButton(onClick = onNuevoCliente) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cliente_nuevo))
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (estado.hayClientes || estado.mostrarInactivos) {
                OutlinedTextField(
                    value = estado.busqueda,
                    onValueChange = viewModel::buscar,
                    placeholder = { Text(stringResource(R.string.clientes_buscar)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
            FilaInterruptor(
                texto = stringResource(R.string.mostrar_inactivos),
                activo = estado.mostrarInactivos,
                onCambio = viewModel::cambiarMostrarInactivos,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            HorizontalDivider()
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                !estado.hayClientes -> EstadoVacio(
                    mensaje = stringResource(R.string.clientes_vacio),
                    icono = Icons.Filled.People,
                    textoBoton = stringResource(R.string.clientes_agregar),
                    onAccion = onNuevoCliente,
                )
                estado.filas.isEmpty() -> EstadoVacio(mensaje = stringResource(R.string.clientes_sin_resultados))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = ESPACIO_FAB)) {
                    items(estado.filas, key = { it.id }) { fila ->
                        ListItem(
                            headlineContent = { Text(fila.nombre) },
                            supportingContent = fila.detalle?.let { { Text(it) } },
                            trailingContent = if (fila.deudaCentavos > 0) {
                                {
                                    Text(
                                        text = stringResource(R.string.cliente_debe, Dinero.formatear(fila.deudaCentavos)),
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .clickable { onAbrirCliente(fila.id) }
                                .alpha(if (fila.activo) 1f else ALFA_INACTIVO),
                        )
                    }
                }
            }
        }
    }
}
