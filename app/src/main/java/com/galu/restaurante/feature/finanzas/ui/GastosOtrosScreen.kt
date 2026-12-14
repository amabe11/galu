package com.galu.restaurante.feature.finanzas.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.SelectorPeriodo

/** Espacio al final de la lista para que el botón flotante no tape el último gasto. */
private val ESPACIO_FAB = 88.dp

/** Finanzas › Gastos › Otros: gas, servicios, alquiler, etc. de la semana, agrupados por día. */
@Composable
fun GastosOtrosScreen(
    onNuevoGasto: () -> Unit,
    onEditarGasto: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GastosOtrosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SelectorPeriodo(
                fecha = estado.semana,
                modo = ModoPeriodo.SEMANA,
                onFechaChange = viewModel::cambiarSemana,
                primerDiaSemana = estado.primerDiaSemana,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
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
                    mensaje = stringResource(R.string.gastos_otros_vacio),
                    icono = Icons.AutoMirrored.Filled.ReceiptLong,
                    textoBoton = stringResource(R.string.gastos_otros_agregar),
                    onAccion = onNuevoGasto,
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
                            ListItem(
                                headlineContent = { Text(fila.descripcion) },
                                supportingContent = {
                                    Text(listOfNotNull(stringResource(fila.categoria), fila.nota).joinToString(" · "))
                                },
                                trailingContent = {
                                    Text(
                                        text = Dinero.formatear(fila.montoCentavos),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                modifier = Modifier.clickable { onEditarGasto(fila.id) },
                            )
                        }
                    }
                }
            }
        }
        if (!estado.cargando && estado.dias.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = onNuevoGasto,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.gasto_boton)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}
