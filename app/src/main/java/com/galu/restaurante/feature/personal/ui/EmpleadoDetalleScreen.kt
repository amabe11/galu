package com.galu.restaurante.feature.personal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.domain.ResumenEmpleado
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Resumen del mes de un empleado, con sus días trabajados y sus pagos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmpleadoDetalleScreen(
    onVolver: () -> Unit,
    onEditarEmpleado: () -> Unit,
    onRegistrarPago: (periodo: YearMonth, montoCentavos: Long?) -> Unit,
    onEditarPago: (Long) -> Unit,
    onAbrirPedidos: (fecha: LocalDate) -> Unit,
    viewModel: EmpleadoDetalleViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(estado.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = {
                    IconButton(onClick = onEditarEmpleado) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.empleado_editar))
                    }
                },
            )
        },
    ) { padding ->
        val resumen = estado.resumen
        if (estado.cargando || resumen == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val subtitulo = listOfNotNull(estado.cargo, stringResource(R.string.inactivo).takeIf { !estado.activo })
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.padding(padding),
        ) {
            item(key = "selector") {
                SelectorPeriodo(
                    fecha = estado.mes,
                    modo = ModoPeriodo.MES,
                    onFechaChange = viewModel::cambiarMes,
                    // En modo Mes no se usa el primer día de la semana.
                    primerDiaSemana = DayOfWeek.MONDAY,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (subtitulo.isNotEmpty()) {
                item(key = "cargo") {
                    Text(
                        text = subtitulo.joinToString(" · "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item(key = "tarjetas") {
                Tarjetas(
                    resumen = resumen,
                    horasTexto = estado.horasTexto,
                    modifier = Modifier.padding(16.dp),
                )
            }
            item(key = "registrar") {
                Button(
                    onClick = { onRegistrarPago(YearMonth.from(estado.mes), estado.montoSugeridoCentavos) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.pagos_agregar))
                }
            }

            item(key = "titulo_dias") {
                Titulo(stringResource(R.string.empleado_detalle_dias), stringResource(R.string.empleado_detalle_horas_nota))
            }
            if (estado.dias.isEmpty()) {
                item(key = "sin_dias") { TextoVacio(stringResource(R.string.empleado_detalle_sin_dias)) }
            }
            items(estado.dias, key = { "dia_${it.fecha}" }) { fila ->
                ListItem(
                    headlineContent = { Text("${fila.dia} · ${fila.horas}") },
                    trailingContent = { TextoDuracion(fila) },
                )
            }

            item(key = "titulo_cobros") {
                Titulo(stringResource(R.string.empleado_detalle_cobrado_lista), stringResource(R.string.empleado_detalle_cobrado_nota))
            }
            if (estado.cobros.isEmpty()) {
                item(key = "sin_cobros") { TextoVacio(stringResource(R.string.empleado_detalle_sin_cobros)) }
            }
            items(estado.cobros, key = { "cobro_${it.fecha}" }) { fila ->
                ListItem(
                    headlineContent = { Text(fila.dia) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.empleado_detalle_cobrado_dia, Dinero.formatear(fila.totalCentavos), fila.cantidad),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    },
                    modifier = Modifier.clickable { onAbrirPedidos(fila.fecha) },
                )
            }

            item(key = "titulo_pagos") { Titulo(stringResource(R.string.empleado_detalle_pagos)) }
            if (estado.pagos.isEmpty()) {
                item(key = "sin_pagos") { TextoVacio(stringResource(R.string.empleado_detalle_sin_pagos)) }
            }
            items(estado.pagos, key = { "pago_${it.id}" }) { fila ->
                ListItem(
                    headlineContent = { Text("${fila.fecha} · ${stringResource(fila.tipo.etiqueta)}") },
                    trailingContent = {
                        Text(
                            text = Dinero.formatear(fila.montoCentavos),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.clickable { onEditarPago(fila.id) },
                )
            }
        }
    }
}

/** Días, horas, pagos del mes, sueldo de referencia, lo cobrado en pedidos y el saldo (o «Pagado completo»). */
@Composable
private fun Tarjetas(resumen: ResumenEmpleado, horasTexto: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FilaTarjetas(
            { TarjetaDato(stringResource(R.string.empleado_detalle_dias), resumen.diasTrabajados.toString(), it) },
            { TarjetaDato(stringResource(R.string.empleado_detalle_horas), horasTexto, it) },
        )
        FilaTarjetas(
            { TarjetaDato(stringResource(R.string.empleado_detalle_pagos), Dinero.formatear(resumen.pagosCentavos), it) },
            {
                TarjetaDato(
                    titulo = stringResource(R.string.empleado_detalle_sueldo),
                    valor = resumen.sueldoCentavos?.let(Dinero::formatear)
                        ?: stringResource(R.string.empleado_detalle_sin_sueldo),
                    modifier = it,
                    valorPequeno = resumen.sueldoCentavos == null,
                )
            },
        )
        TarjetaDato(stringResource(R.string.empleado_detalle_cobrado), Dinero.formatear(resumen.cobradoEnPedidosCentavos))
        val saldo = resumen.saldoCentavos
        if (saldo != null) {
            // Si se pagó de más, el saldo se muestra como Bs 0,00 («Pagado completo»).
            TarjetaDato(
                titulo = stringResource(R.string.empleado_detalle_saldo),
                valor = Dinero.formatear(saldo.coerceAtLeast(0)),
                color = if (resumen.pagadoCompleto) Color.Unspecified else MaterialTheme.colorScheme.error,
                nota = stringResource(R.string.empleado_detalle_pagado_completo).takeIf { resumen.pagadoCompleto },
            )
        }
    }
}

/** Dos tarjetas lado a lado, de la misma altura. */
@Composable
private fun FilaTarjetas(izquierda: @Composable (Modifier) -> Unit, derecha: @Composable (Modifier) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        izquierda(Modifier.weight(1f).fillMaxHeight())
        derecha(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun TarjetaDato(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    valorPequeno: Boolean = false,
    nota: String? = null,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valor,
                style = if (valorPequeno) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                color = color,
            )
            if (nota != null) {
                Text(
                    text = nota,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun Titulo(texto: String, ayuda: String? = null) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp)) {
        Text(texto, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        if (ayuda != null) {
            Text(ayuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TextoVacio(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun TextoDuracion(fila: FilaDiaTrabajado) {
    when {
        fila.duracion != null -> Text(fila.duracion, style = MaterialTheme.typography.titleMedium)
        fila.aviso == AvisoHoras.TRABAJANDO -> Text(
            stringResource(R.string.asistencia_trabajando),
            color = MaterialTheme.colorScheme.primary,
        )
        fila.aviso == AvisoHoras.FALTA_HORA -> Text(
            "—",
            color = MaterialTheme.colorScheme.error,
        )
    }
}
