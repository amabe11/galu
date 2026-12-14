package com.galu.restaurante.feature.ajustes.ui

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.backup.InfoRespaldo
import com.galu.restaurante.core.data.backup.SolicitudCsv
import com.galu.restaurante.core.data.backup.TipoExportacion
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.ui.LocalClock
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import com.galu.restaurante.feature.pedidos.ui.DIAS_FUTUROS_PEDIDOS
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
internal fun RespaldoControles(viewModel: RespaldoViewModel, modifier: Modifier = Modifier, habilitado: Boolean = true) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val ultimo by viewModel.ultimoRespaldo.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val fecha = if (ultimo == 0L) stringResource(R.string.respaldo_nunca)
        else fechaHora(LocalDateTime.ofInstant(Instant.ofEpochMilli(ultimo), clock.zone))
    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) {
        it?.let(viewModel::guardarRespaldo)
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::elegirOriginal)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.respaldo_ultimo, fecha))
        val disponible = habilitado && estado.progreso == null
        OutlinedButton(onClick = { guardar.launch(viewModel.nombreRespaldo()) }, enabled = disponible) {
            Text(stringResource(R.string.respaldo_guardar))
        }
        OutlinedButton(onClick = viewModel::compartirRespaldo, enabled = disponible) {
            Text(stringResource(R.string.respaldo_compartir))
        }
        OutlinedButton(onClick = { abrir.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }, enabled = disponible) {
            Text(stringResource(R.string.respaldo_restaurar))
        }
        OutlinedButton(onClick = viewModel::elegirCsv, enabled = disponible) {
            Text(stringResource(R.string.csv_exportar))
        }
    }
}

@Composable
internal fun DialogosRespaldo(viewModel: RespaldoViewModel) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val guardarCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), viewModel::guardarCsv)
    LaunchedEffect(viewModel, context) {
        viewModel.compartir.collect { archivo ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = archivo.mime
                putExtra(Intent.EXTRA_STREAM, archivo.uri)
                clipData = ClipData.newUri(context.contentResolver, "Galu", archivo.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(intent, null))
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, R.string.respaldo_error_compartir, Toast.LENGTH_LONG).show()
            }
        }
    }
    val progreso = estado.progreso
    when {
        progreso != null -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(progreso)) },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = {},
        )
        estado.confirmarRestauracion != null -> DialogoRestaurar(
            info = checkNotNull(estado.confirmarRestauracion).info,
            onConfirmar = viewModel::confirmarRestauracion,
            onCancelar = viewModel::cancelarRestauracion,
        )
        estado.elegirCsv -> {
            val primerDia by viewModel.primerDiaSemana.collectAsStateWithLifecycle()
            ElegirExportacion(primerDia, viewModel::prepararCsv, viewModel::prepararResumen, viewModel::cerrarElegirCsv)
        }
        estado.csv != null -> AlertDialog(
            onDismissRequest = viewModel::cerrarCsv,
            title = { Text(stringResource(R.string.csv_exportar)) },
            text = { Text(checkNotNull(estado.csv).nombreArchivo) },
            confirmButton = {
                TextButton(onClick = { estado.csv?.let { guardarCsv.launch(it.nombreArchivo) } }) {
                    Text(stringResource(R.string.archivo_guardar))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::compartirCsv) { Text(stringResource(R.string.archivo_compartir)) }
            },
        )
    }
}

@Composable
private fun DialogoRestaurar(info: InfoRespaldo, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.respaldo_restaurar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.respaldo_confirmar, fechaHora(LocalDateTime.parse(info.creado))))
                val nombres = mapOf(
                    "platos" to R.string.respaldo_conteo_platos,
                    "pedidos" to R.string.csv_pedidos,
                    "clientes" to R.string.respaldo_conteo_clientes,
                    "empleados" to R.string.respaldo_conteo_empleados,
                    "asistencias" to R.string.csv_asistencias,
                    "pagos" to R.string.csv_pagos,
                    "compras" to R.string.csv_compras,
                    "cierres" to R.string.csv_cierres,
                    "otrosGastos" to R.string.csv_gastos,
                    "insumos" to R.string.respaldo_conteo_insumos,
                )
                for ((clave, etiqueta) in nombres) {
                    val cantidad = info.conteos[clave] ?: continue
                    Text(stringResource(R.string.respaldo_conteo, stringResource(etiqueta), cantidad))
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(stringResource(R.string.respaldo_confirmar_accion)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
private fun ElegirExportacion(
    primerDia: DayOfWeek,
    onElegir: (SolicitudCsv) -> Unit,
    onResumen: (LocalDate, ModoPeriodo, DayOfWeek) -> Unit,
    onCancelar: () -> Unit,
) {
    val hoy = LocalDate.now(LocalClock.current)
    var tipo by rememberSaveable { mutableStateOf(TipoExportacion.RESUMEN) }
    var desde by rememberSaveable { mutableStateOf(hoy.withDayOfMonth(1)) }
    var hasta by rememberSaveable { mutableStateOf(hoy) }
    var fechaResumen by rememberSaveable { mutableStateOf(hoy) }
    var modoResumen by rememberSaveable { mutableStateOf(ModoPeriodo.SEMANA) }
    var desplegado by rememberSaveable { mutableStateOf(false) }
    val esResumen = tipo == TipoExportacion.RESUMEN
    val diasFuturos = if (tipo == TipoExportacion.PEDIDOS) DIAS_FUTUROS_PEDIDOS else 0
    val errorRango = when {
        desde.isAfter(hasta) -> R.string.csv_rango_error
        hasta.isAfter(hoy.plusDays(diasFuturos.toLong())) -> R.string.csv_rango_futuro
        else -> null
    }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.csv_exportar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { desplegado = true }) { Text(stringResource(tipo.etiqueta)) }
                DropdownMenu(expanded = desplegado, onDismissRequest = { desplegado = false }) {
                    TipoExportacion.entries.forEach { opcion ->
                        DropdownMenuItem(
                            text = { Text(stringResource(opcion.etiqueta)) },
                            onClick = { tipo = opcion; desplegado = false },
                        )
                    }
                }
                if (esResumen) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(ModoPeriodo.SEMANA to R.string.resumen_semana, ModoPeriodo.MES to R.string.resumen_mes)
                            .forEachIndexed { indice, (modo, etiqueta) ->
                                SegmentedButton(
                                    selected = modo == modoResumen,
                                    onClick = { modoResumen = modo },
                                    shape = SegmentedButtonDefaults.itemShape(indice, 2),
                                ) { Text(stringResource(etiqueta)) }
                            }
                    }
                    SelectorPeriodo(fechaResumen, modoResumen, { fechaResumen = it }, primerDia)
                } else {
                    CampoFecha(desde, { desde = it }, stringResource(R.string.csv_desde), maxDiasFuturos = diasFuturos)
                    CampoFecha(
                        hasta, { hasta = it }, stringResource(R.string.csv_hasta), maxDiasFuturos = diasFuturos,
                        error = errorRango?.let { stringResource(it) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (esResumen) {
                    onResumen(fechaResumen, modoResumen, primerDia)
                } else {
                    onElegir(SolicitudCsv(tipo, desde, hasta))
                }
            }, enabled = esResumen || errorRango == null) {
                Text(stringResource(R.string.csv_continuar))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

private fun fechaHora(fecha: LocalDateTime): String =
    "${Fechas.formatoCorto(fecha.toLocalDate())} ${Horas.formatearHora(fecha.toLocalTime())}"
