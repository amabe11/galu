package com.galu.restaurante.feature.hoy.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.EstadoPedido
import java.time.LocalDate

/** Pantalla de inicio: ingresos, gastos, pendientes, personal y semana, con accesos rápidos. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HoyScreen(
    onAbrirAjustes: () -> Unit,
    onAbrirRespaldo: () -> Unit,
    onAbrirCierre: (LocalDate) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onIrAPedidos: () -> Unit,
    onIrAPersonal: () -> Unit,
    onIrAFinanzas: () -> Unit,
    onNuevoPedido: (LocalDate) -> Unit,
    onNuevaCompra: () -> Unit,
    onNuevoGasto: () -> Unit,
    viewModel: HoyViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val letraGrande = LocalDensity.current.fontScale >= 1.5f
    val abrirPendientes = { pendiente: EstadoPedido ->
        viewModel.abrirPendientes(pendiente)
        onIrAPedidos()
    }
    val abrirAsistencia = {
        viewModel.abrirAsistencia()
        onIrAPersonal()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(estado.nombreRestaurante)
                        if (!letraGrande) Text(
                            text = estado.fechaTexto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onAbrirAjustes) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.abrir_ajustes))
                    }
                },
            )
        },
    ) { padding ->
        val dia = estado.dia
        val semana = estado.semana
        if (estado.cargando || dia == null || semana == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (letraGrande) Text(
                estado.fechaTexto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RecordatorioRespaldo(onAbrirRespaldo)
            // Ingresos de hoy (el cierre).
            Tarjeta(R.string.hoy_ingresos, onClick = { onAbrirCierre(estado.fecha) }) {
                val ingresos = dia.ingresosCentavos
                if (ingresos == null) {
                    Text(
                        text = stringResource(R.string.hoy_sin_cierre),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(onClick = { onAbrirCierre(estado.fecha) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.dia_detalle_registrar))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Dinero.formatear(ingresos),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = { onAbrirCierre(estado.fecha) }) { Text(stringResource(R.string.hoy_editar)) }
                    }
                }
                Text(
                    text = stringResource(R.string.de_lo_cual_pedidos, Dinero.formatear(dia.cobradoPedidosCentavos), dia.pedidosCobrados),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Gastos de hoy y ganancia aproximada.
            Tarjeta(R.string.hoy_gastos, onClick = { onAbrirDia(estado.fecha) }, monto = dia.gastosTotalCentavos) {
                Text(
                    text = stringResource(
                        R.string.hoy_gastos_detalle,
                        Dinero.formatearSinSimbolo(dia.gastosInsumosCentavos),
                        Dinero.formatearSinSimbolo(dia.gastosSueldosCentavos),
                        Dinero.formatearSinSimbolo(dia.gastosOtrosCentavos),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                LineaMonto(stringResource(R.string.ganancia_neta_aprox), dia.netoCentavos)
            }

            // Pedidos pendientes: cada cantidad abre Pedidos con su filtro.
            Tarjeta(R.string.hoy_pendientes) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { abrirPendientes(EstadoPedido.POR_ENTREGAR) },
                        label = { Text(stringResource(R.string.hoy_por_entregar, estado.pendientes.porEntregar)) },
                    )
                    AssistChip(
                        onClick = { abrirPendientes(EstadoPedido.VAJILLA_POR_RECOGER) },
                        label = { Text(stringResource(R.string.hoy_vajilla, estado.pendientes.vajillaPorRecoger)) },
                    )
                    AssistChip(
                        onClick = { abrirPendientes(EstadoPedido.POR_COBRAR) },
                        label = { Text(stringResource(R.string.hoy_por_cobrar, estado.pendientes.porCobrar)) },
                    )
                }
            }

            // Personal de hoy.
            Tarjeta(R.string.hoy_personal, onClick = abrirAsistencia) {
                if (estado.personal.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hoy_personal_vacio),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                estado.personal.forEach { persona ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(persona.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        persona.horas?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    }
                }
            }

            // Lo acumulado en la semana.
            Tarjeta(
                titulo = R.string.hoy_semana,
                argumento = estado.semanaTexto,
                onClick = {
                    viewModel.abrirResumenSemana()
                    onIrAFinanzas()
                },
            ) {
                Text(
                    text = stringResource(
                        R.string.hoy_semana_detalle,
                        Dinero.formatearSinSimbolo(semana.ingresosCentavos),
                        Dinero.formatearSinSimbolo(semana.gastosTotalCentavos),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.hoy_semana_neto, Dinero.formatearSinSimbolo(semana.netoCentavos)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorMonto(semana.netoCentavos),
                )
            }

            // Accesos rápidos.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Rapido(R.string.hoy_mas_pedido) { onNuevoPedido(estado.fecha) }
                Rapido(R.string.hoy_mas_compra, onClick = onNuevaCompra)
                Rapido(R.string.hoy_mas_gasto, onClick = onNuevoGasto)
                FilledTonalButton(onClick = abrirAsistencia) {
                    Icon(Icons.Filled.People, contentDescription = null)
                    Text(stringResource(R.string.hoy_asistencia), Modifier.padding(start = 8.dp))
                }
                Button(onClick = { onAbrirCierre(estado.fecha) }) {
                    Icon(Icons.Filled.EventAvailable, contentDescription = null)
                    Text(stringResource(R.string.hoy_cerrar_dia), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Tarjeta con título en mayúsculas pequeñas y, si se da [monto], el monto a la derecha del título. */
@Composable
private fun Tarjeta(
    @StringRes titulo: Int,
    argumento: String? = null,
    onClick: (() -> Unit)? = null,
    monto: Long? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val cuerpo: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (if (argumento == null) stringResource(titulo) else stringResource(titulo, argumento)).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                monto?.let {
                    Text(Dinero.formatear(it), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            contenido()
        }
    }
    if (onClick == null) {
        Card(Modifier.fillMaxWidth(), content = cuerpo)
    } else {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), content = cuerpo)
    }
}

@Composable
private fun LineaMonto(titulo: String, centavos: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo.uppercase(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Text(
            text = Dinero.formatear(centavos),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colorMonto(centavos),
        )
    }
}

@Composable
private fun Rapido(@StringRes texto: Int, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Text(stringResource(texto), Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun colorMonto(centavos: Long): Color =
    if (centavos < 0) MaterialTheme.colorScheme.error else Color.Unspecified
