package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.marcarTelefono

/** Datos del cliente, botón de llamar, lo que debe y sus pedidos (al tocar uno se edita). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteDetalleScreen(
    onVolver: () -> Unit,
    onEditarCliente: () -> Unit,
    onEditarPedido: (Long) -> Unit,
    viewModel: ClienteDetalleViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(estado.cliente?.nombre.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = {
                    IconButton(onClick = onEditarCliente) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.cliente_editar))
                    }
                },
            )
        },
    ) { padding ->
        val cliente = estado.cliente
        if (estado.cargando || cliente == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val sinPedidos = stringResource(R.string.cliente_detalle_sin_pedidos)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item(key = "datos") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!cliente.activo) {
                        Text(stringResource(R.string.inactivo), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    direccionDe(cliente.direccion, cliente.referencia)?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge)
                    }
                    cliente.nota?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    cliente.telefono?.let { telefono ->
                        FilledTonalButton(onClick = { marcarTelefono(context, telefono) }) {
                            Icon(Icons.Filled.Call, contentDescription = null)
                            Text(
                                text = stringResource(R.string.cliente_llamar, telefono),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
            item(key = "deuda") {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.cliente_detalle_debe),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (estado.deudaCentavos > 0) {
                            Text(
                                text = Dinero.formatear(estado.deudaCentavos),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.cliente_detalle_no_debe),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
            item(key = "titulo") {
                Text(
                    text = stringResource(R.string.cliente_detalle_pedidos),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (estado.pedidos.isEmpty()) {
                item(key = "vacio") { Text(sinPedidos) }
            }
            items(estado.pedidos, key = { it.id }) { tarjeta ->
                TarjetaPedidoItem(tarjeta = tarjeta, onClick = { onEditarPedido(tarjeta.id) })
            }
        }
    }
}
