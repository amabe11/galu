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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import java.time.LocalDate

/** Finanzas › Ingresos: el cierre de cada día de la semana; tocar un día abre su cierre. */
@Composable
fun IngresosScreen(
    onAbrirCierre: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IngresosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        SelectorPeriodo(
            fecha = estado.semana,
            modo = ModoPeriodo.SEMANA,
            onFechaChange = viewModel::cambiarSemana,
            primerDiaSemana = estado.primerDiaSemana,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.ingresos_semana),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = Dinero.formatear(estado.totalCentavos),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(
                    R.string.de_lo_cual_pedidos,
                    Dinero.formatear(estado.cobradoPedidosCentavos),
                    estado.pedidosCobrados,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.ingresos_ayuda),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
        if (estado.cargando) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(estado.filas, key = { it.fecha.toEpochDay() }) { fila ->
                    FilaIngresoItem(fila = fila, onClick = { onAbrirCierre(fila.fecha) })
                }
            }
        }
    }
}

@Composable
private fun FilaIngresoItem(fila: FilaIngreso, onClick: () -> Unit) {
    val monto = fila.montoCentavos
    ListItem(
        headlineContent = { Text(fila.dia, style = MaterialTheme.typography.titleMedium) },
        supportingContent = {
            when {
                monto == null -> Text(
                    text = stringResource(R.string.falta_cierre_aviso),
                    color = MaterialTheme.colorScheme.error,
                )
                fila.pedidosCobrados > 0 -> Text(
                    stringResource(R.string.ingresos_fila_pedidos, Dinero.formatear(fila.cobradoPedidosCentavos), fila.pedidosCobrados),
                )
            }
        },
        trailingContent = {
            if (monto == null) {
                FilledTonalButton(onClick = onClick) { Text(stringResource(R.string.ingresos_registrar)) }
            } else {
                Text(
                    text = Dinero.formatear(monto),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
