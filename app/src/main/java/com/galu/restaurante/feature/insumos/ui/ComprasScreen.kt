package com.galu.restaurante.feature.insumos.ui

import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.SelectorPeriodo

/** Espacio al final de la lista para que el botón flotante no tape la última compra. */
private val ESPACIO_FAB = 88.dp

/** Finanzas › Gastos › Insumos: compras de la semana agrupadas por día. */
@Composable
fun ComprasScreen(
    onNuevaCompra: () -> Unit,
    onEditarCompra: (Long) -> Unit,
    onRepetirCompra: (Long) -> Unit,
    onAbrirInsumos: () -> Unit,
    onAbrirUnidades: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ComprasViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                SelectorPeriodo(
                    fecha = estado.semana,
                    modo = ModoPeriodo.SEMANA,
                    onFechaChange = viewModel::cambiarSemana,
                    primerDiaSemana = estado.primerDiaSemana,
                    modifier = Modifier.weight(1f),
                )
                MenuCompras(onAbrirInsumos = onAbrirInsumos, onAbrirUnidades = onAbrirUnidades)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.compras_total_semana),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = Dinero.formatear(estado.totalSemanaCentavos),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                estado.dias.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(R.string.compras_vacio),
                    icono = Icons.Filled.ShoppingBasket,
                    textoBoton = stringResource(R.string.compras_agregar),
                    onAccion = onNuevaCompra,
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = ESPACIO_FAB)) {
                    estado.dias.forEach { dia ->
                        item(key = "dia_${dia.fecha}") {
                            Text(
                                text = dia.encabezado,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(dia.filas, key = { it.id }) { fila ->
                            FilaCompraItem(
                                fila = fila,
                                onEditar = { onEditarCompra(fila.id) },
                                onRepetir = { onRepetirCompra(fila.id) },
                                onBorrar = { viewModel.pedirBorrar(fila) },
                            )
                        }
                    }
                }
            }
        }
        if (!estado.cargando && estado.dias.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onNuevaCompra,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.compra_boton)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    estado.porBorrar?.let { fila ->
        DialogoConfirmacion(
            titulo = stringResource(R.string.compra_borrar_titulo),
            mensaje = stringResource(R.string.compra_borrar_mensaje, fila.insumoNombre),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}

/** Fila de una compra: tocar edita; mantener presionado o ⋮ abre «Repetir compra» y «Borrar». */
@Composable
private fun FilaCompraItem(
    fila: FilaCompra,
    onEditar: () -> Unit,
    onRepetir: () -> Unit,
    onBorrar: () -> Unit,
) {
    var menuAbierto by rememberSaveable { mutableStateOf(false) }
    Box {
        ListItem(
            headlineContent = { Text(fila.titulo) },
            supportingContent = { Text(fila.detalle) },
            trailingContent = {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
                }
            },
            modifier = Modifier.combinedClickable(onClick = onEditar, onLongClick = { menuAbierto = true }),
        )
        DropdownMenu(
            expanded = menuAbierto,
            onDismissRequest = { menuAbierto = false },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.compra_repetir)) },
                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                onClick = {
                    menuAbierto = false
                    onRepetir()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.borrar)) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    menuAbierto = false
                    onBorrar()
                },
            )
        }
    }
}

@Composable
private fun MenuCompras(onAbrirInsumos: () -> Unit, onAbrirUnidades: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.compras_catalogo_insumos)) },
                leadingIcon = { Icon(Icons.Filled.ShoppingBasket, contentDescription = null) },
                onClick = {
                    abierto = false
                    onAbrirInsumos()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.compras_unidades)) },
                leadingIcon = { Icon(Icons.Filled.Straighten, contentDescription = null) },
                onClick = {
                    abierto = false
                    onAbrirUnidades()
                },
            )
        }
    }
}
