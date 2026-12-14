package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.ResumenDia
import java.time.LocalDate

/** Detalle de un día (desde la tabla del Resumen). Cada registro abre su formulario. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaDetalleScreen(
    onVolver: () -> Unit,
    onAbrirCierre: (LocalDate) -> Unit,
    onEditarPedido: (Long) -> Unit,
    onEditarCompra: (Long) -> Unit,
    onEditarPago: (Long) -> Unit,
    onEditarGasto: (Long) -> Unit,
    onIrAPersonal: () -> Unit,
    viewModel: DiaDetalleViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(estado.titulo) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
            )
        },
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "cierre") {
                Cierre(
                    montoCentavos = estado.cierre?.montoTotalCentavos,
                    nota = estado.cierre?.nota,
                    onAbrir = { onAbrirCierre(estado.fecha) },
                )
            }
            seccion("pedidos", R.string.dia_detalle_pedidos, estado.pedidos, onEditarPedido)
            seccion("compras", R.string.dia_detalle_compras, estado.compras, onEditarCompra)
            seccion("pagos", R.string.dia_detalle_pagos, estado.pagos, onEditarPago)
            seccion("otros", R.string.dia_detalle_otros, estado.otros, onEditarGasto)
            seccion("asistencia", R.string.dia_detalle_asistencia, estado.asistencias) {
                viewModel.abrirAsistencia()
                onIrAPersonal()
            }
            estado.totales?.let { totales -> item(key = "totales") { Totales(totales) } }
        }
    }
}

@Composable
private fun Cierre(montoCentavos: Long?, nota: String?, onAbrir: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        if (montoCentavos == null) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dia_detalle_sin_cierre),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                Button(onClick = onAbrir, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.dia_detalle_registrar))
                }
            }
        } else {
            Column(
                Modifier
                    .clickable(onClick = onAbrir)
                    .padding(16.dp),
            ) {
                Text(stringResource(R.string.cierre_titulo), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = Dinero.formatear(montoCentavos),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (!nota.isNullOrBlank()) {
                    Text(nota, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Una sección con su título y sus registros, o «Nada registrado». */
private fun LazyListScope.seccion(clave: String, @StringRes titulo: Int, registros: List<RegistroDia>, onClick: (Long) -> Unit) {
    item(key = "titulo_$clave") {
        Text(
            text = stringResource(titulo),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    }
    if (registros.isEmpty()) {
        item(key = "vacio_$clave") {
            Text(
                text = stringResource(R.string.dia_detalle_nada),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    } else {
        items(registros, key = { "${clave}_${it.id}" }) { registro ->
            val detalle = listOfNotNull(registro.etiqueta?.let { stringResource(it) }, registro.detalle)
            ListItem(
                headlineContent = { Text(registro.titulo) },
                supportingContent = if (detalle.isEmpty()) null else ({ Text(detalle.joinToString(" · ")) }),
                trailingContent = registro.montoCentavos?.let { monto ->
                    { Text(Dinero.formatear(monto), style = MaterialTheme.typography.titleMedium) }
                },
                modifier = Modifier.clickable { onClick(registro.id) },
            )
        }
    }
}

@Composable
private fun Totales(totales: ResumenDia) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.dia_detalle_totales),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Linea(stringResource(R.string.resumen_ingresos), totales.ingresosCentavos ?: 0)
            Linea(stringResource(R.string.gastos_insumos), totales.gastosInsumosCentavos)
            Linea(stringResource(R.string.gastos_sueldos), totales.gastosSueldosCentavos)
            Linea(stringResource(R.string.gastos_otros), totales.gastosOtrosCentavos)
            HorizontalDivider()
            Linea(stringResource(R.string.ganancia_neta_aprox), totales.netoCentavos, destacado = true)
        }
    }
}

@Composable
private fun Linea(titulo: String, centavos: Long, destacado: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = titulo,
            style = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = Dinero.formatear(centavos),
            style = if (destacado) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            fontWeight = if (destacado) FontWeight.Bold else null,
            color = if (centavos < 0) MaterialTheme.colorScheme.error else Color.Unspecified,
        )
    }
}
