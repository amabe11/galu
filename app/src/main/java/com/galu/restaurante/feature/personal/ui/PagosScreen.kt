package com.galu.restaurante.feature.personal.ui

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import java.time.DayOfWeek

/** Espacio al final de la lista para que el botón flotante no tape el último pago. */
private val ESPACIO_FAB = 88.dp

/** Finanzas › Gastos › Sueldos: pagos del mes por fecha de pago, con el total. */
@Composable
fun PagosScreen(
    onNuevoPago: () -> Unit,
    onEditarPago: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PagosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SelectorPeriodo(
                fecha = estado.mes,
                modo = ModoPeriodo.MES,
                onFechaChange = viewModel::cambiarMes,
                // En modo Mes no se usa el primer día de la semana.
                primerDiaSemana = DayOfWeek.MONDAY,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.pagos_total_mes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = Dinero.formatear(estado.totalCentavos),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                estado.filas.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(R.string.pagos_vacio),
                    icono = Icons.Filled.Payments,
                    textoBoton = stringResource(R.string.pagos_agregar),
                    onAccion = onNuevoPago,
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = ESPACIO_FAB)) {
                    items(estado.filas, key = { it.id }) { fila ->
                        FilaPagoItem(
                            fila = fila,
                            onEditar = { onEditarPago(fila.id) },
                            onBorrar = { viewModel.pedirBorrar(fila) },
                        )
                    }
                }
            }
        }
        if (!estado.cargando && estado.filas.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onNuevoPago,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.pago_boton)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    estado.porBorrar?.let { fila ->
        DialogoConfirmacion(
            titulo = stringResource(R.string.pago_borrar_titulo),
            mensaje = stringResource(R.string.pago_borrar_mensaje, Dinero.formatear(fila.montoCentavos), fila.empleadoNombre),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}

/** Fila de un pago: tocar edita; mantener presionado ofrece «Borrar». */
@Composable
private fun FilaPagoItem(fila: FilaPago, onEditar: () -> Unit, onBorrar: () -> Unit) {
    var menuAbierto by rememberSaveable { mutableStateOf(false) }
    Box {
        ListItem(
            headlineContent = { Text(fila.empleadoNombre) },
            supportingContent = { Text("${fila.fecha} · ${stringResource(fila.tipo.etiqueta)} · ${fila.periodo}") },
            trailingContent = {
                Text(
                    text = Dinero.formatear(fila.montoCentavos),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            modifier = Modifier.combinedClickable(onClick = onEditar, onLongClick = { menuAbierto = true }),
        )
        DropdownMenu(
            expanded = menuAbierto,
            onDismissRequest = { menuAbierto = false },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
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
