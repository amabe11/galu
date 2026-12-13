package com.galu.restaurante.feature.insumos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.core.ui.components.EstadoVacio

/** Historial de compras de un insumo con la variación de precio frente a la compra anterior. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsumoDetalleScreen(
    onVolver: () -> Unit,
    onEditarInsumo: () -> Unit,
    onEditarCompra: (Long) -> Unit,
    viewModel: InsumoDetalleViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(estado.nombre) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = {
                    IconButton(onClick = onEditarInsumo, enabled = !estado.cargando) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.editar))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (estado.cargando) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
                return@Box
            }
            Column {
                estado.categoria?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                if (!estado.activo) {
                    Text(
                        text = stringResource(R.string.insumo_inactivo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.insumo_historial),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                )
                HorizontalDivider()
                if (estado.filas.isEmpty()) {
                    EstadoVacio(stringResource(R.string.insumo_historial_vacio), icono = Icons.Filled.History)
                } else {
                    LazyColumn {
                        items(estado.filas, key = { it.compraId }) { fila ->
                            ListItem(
                                headlineContent = { Text(fila.resumen) },
                                supportingContent = { Text(fila.precio, fontWeight = FontWeight.Bold) },
                                trailingContent = fila.variacion?.let { { Variacion(it) } },
                                modifier = Modifier.clickable { onEditarCompra(fila.compraId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** «▲ +12 %» en rojo (subió), «▼ −5 %» en verde (bajó) o «= 0 %» en el color normal. */
@Composable
private fun Variacion(porcentaje: Int) {
    val color = when {
        porcentaje > 0 -> MaterialTheme.colorScheme.error
        porcentaje < 0 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = Unidades.textoVariacion(porcentaje),
        color = color,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.End,
    )
}
