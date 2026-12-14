package com.galu.restaurante.feature.finanzas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.backup.SolicitudCsv
import com.galu.restaurante.core.data.backup.TipoExportacion
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.GastoPorTipo
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.domain.ResumenPeriodo
import com.galu.restaurante.core.domain.TipoGasto
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import com.galu.restaurante.feature.ajustes.ui.DialogosRespaldo
import com.galu.restaurante.feature.ajustes.ui.RespaldoViewModel
import java.time.LocalDate

/** Modos del selector «Semana | Mes». */
private val MODOS = listOf(ModoPeriodo.SEMANA to R.string.resumen_semana, ModoPeriodo.MES to R.string.resumen_mes)

/** Texto de cada tipo de gasto en el desglose. */
private val NOMBRE_TIPO = mapOf(
    TipoGasto.INSUMOS to R.string.gastos_insumos,
    TipoGasto.SUELDOS to R.string.gastos_sueldos,
    TipoGasto.OTROS to R.string.gastos_otros,
)

/** Finanzas › Resumen: totales, gráfico, tabla por día y gastos por tipo. Tocar un día abre su detalle. */
@Composable
fun ResumenScreen(
    onAbrirDia: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResumenViewModel = hiltViewModel(),
    exportacion: RespaldoViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val resumen = estado.resumen
    val mostrarTabla = LocalDensity.current.fontScale < 1.5f
    var menu by rememberSaveable { mutableStateOf(false) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "modo") {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                    MODOS.forEachIndexed { indice, (modo, texto) ->
                        SegmentedButton(
                            selected = estado.modo == modo,
                            onClick = { viewModel.elegirModo(modo) },
                            shape = SegmentedButtonDefaults.itemShape(indice, MODOS.size),
                        ) { Text(stringResource(texto)) }
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }, enabled = resumen != null && !estado.cargando) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.csv_exportar))
                    }
                    DropdownMenu(expanded = menu && resumen != null, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.csv_exportar)) },
                            onClick = {
                                menu = false
                                resumen?.let {
                                    exportacion.prepararCsv(SolicitudCsv(TipoExportacion.RESUMEN, it.desde, it.hasta, it))
                                }
                            },
                        )
                    }
                }
            }
        }
        item(key = "selector") {
            SelectorPeriodo(
                fecha = estado.fecha,
                modo = estado.modo,
                onFechaChange = viewModel::cambiarFecha,
                primerDiaSemana = estado.primerDiaSemana,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        if (estado.cargando || resumen == null) {
            item(key = "cargando") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            return@LazyColumn
        }
        item(key = "totales") { Totales(resumen, Modifier.padding(horizontal = 16.dp)) }
        item(key = "grafico") {
            Card(Modifier.fillMaxWidth().padding(16.dp)) {
                GraficoBarras(
                    barras = estado.barras,
                    etiquetaIngresos = stringResource(R.string.resumen_ingresos),
                    etiquetaGastos = stringResource(R.string.resumen_gastos),
                    descripcion = stringResource(R.string.resumen_grafico),
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (mostrarTabla) {
            item(key = "encabezado") {
                FilaTabla(
                    dia = stringResource(R.string.resumen_col_dia),
                    ingresos = { Celda(stringResource(R.string.resumen_ingresos), estiloEncabezado()) },
                    gastos = stringResource(R.string.resumen_gastos),
                    neto = stringResource(R.string.resumen_col_neto),
                    estilo = estiloEncabezado(),
                )
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
        }
        items(estado.filas, key = { it.fecha.toEpochDay() }) { fila ->
            if (mostrarTabla) FilaDia(fila) { onAbrirDia(fila.fecha) }
            else DiaConLetraGrande(fila) { onAbrirDia(fila.fecha) }
        }
        if (mostrarTabla) item(key = "total") {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val estilo = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
            FilaTabla(
                dia = stringResource(R.string.resumen_total),
                ingresos = { Celda(Dinero.formatearSinSimbolo(resumen.ingresosCentavos), estilo) },
                gastos = Dinero.formatearSinSimbolo(resumen.gastosTotalCentavos),
                neto = Dinero.formatearSinSimbolo(resumen.netoCentavos),
                estilo = estilo,
                colorNeto = colorMonto(resumen.netoCentavos),
            )
        }
        item(key = "desglose") {
            Desglose(resumen, mostrarNotaSueldos = estado.modo == ModoPeriodo.SEMANA, modifier = Modifier.padding(16.dp))
        }
    }
    DialogosRespaldo(exportacion)
}

/** Ingresos, gastos y ganancia neta del periodo, con el aviso de días sin cierre. */
@Composable
private fun Totales(resumen: ResumenPeriodo, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LineaTotal(stringResource(R.string.resumen_ingresos), resumen.ingresosCentavos)
            LineaTotal(stringResource(R.string.resumen_gastos), resumen.gastosTotalCentavos)
            HorizontalDivider()
            LineaTotal(stringResource(R.string.resumen_neto), resumen.netoCentavos, destacado = true)
            if (resumen.diasSinCierre > 0) {
                Text(
                    text = pluralStringResource(R.plurals.resumen_dias_sin_cierre, resumen.diasSinCierre, resumen.diasSinCierre),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun LineaTotal(titulo: String, centavos: Long, destacado: Boolean = false) {
    val etiqueta: @Composable (Modifier) -> Unit = { modifier ->
        Text(
            text = titulo,
            style = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (destacado) FontWeight.Bold else null,
            modifier = modifier,
        )
    }
    val importe: @Composable () -> Unit = {
        Text(
            text = Dinero.formatear(centavos),
            style = if (destacado) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colorMonto(centavos),
        )
    }
    if (LocalDensity.current.fontScale >= 1.5f) {
        Column(Modifier.fillMaxWidth()) {
            etiqueta(Modifier)
            importe()
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            etiqueta(Modifier.weight(1f))
            importe()
        }
    }
}

@Composable
private fun DiaConLetraGrande(fila: FilaResumen, onClick: () -> Unit) {
    val abrir = if (fila.esFuturo) Modifier else Modifier.clickable(onClick = onClick)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).then(abrir).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(fila.dia, style = MaterialTheme.typography.titleMedium)
        if (!fila.esFuturo) {
            val ingresos = fila.ingresosCentavos
            if (ingresos != null) ImporteDia(R.string.resumen_ingresos, ingresos)
            if (fila.faltaCierre) Text(stringResource(R.string.falta_cierre_aviso), color = MaterialTheme.colorScheme.error)
            ImporteDia(R.string.resumen_gastos, fila.gastosCentavos)
            ImporteDia(R.string.resumen_col_neto, fila.netoCentavos, colorMonto(fila.netoCentavos))
        }
        HorizontalDivider()
    }
}

@Composable
private fun ImporteDia(@androidx.annotation.StringRes etiqueta: Int, monto: Long, color: Color = Color.Unspecified) {
    Text(stringResource(R.string.resumen_dato_dia, stringResource(etiqueta), Dinero.formatear(monto)), color = color)
}

/** Fila de un día. Los días futuros van en gris y no se pueden tocar. */
@Composable
private fun FilaDia(fila: FilaResumen, onClick: () -> Unit) {
    val estilo = MaterialTheme.typography.bodyLarge
    val gris = MaterialTheme.colorScheme.outline
    val ingresos = fila.ingresosCentavos
    FilaTabla(
        dia = fila.dia,
        ingresos = {
            when {
                ingresos != null -> Celda(Dinero.formatearSinSimbolo(ingresos), estilo)
                fila.faltaCierre -> Celda(
                    texto = stringResource(R.string.falta_cierre_aviso),
                    estilo = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                else -> Celda("—", estilo, color = gris)
            }
        },
        gastos = if (fila.esFuturo) "—" else Dinero.formatearSinSimbolo(fila.gastosCentavos),
        neto = if (fila.esFuturo) "—" else Dinero.formatearSinSimbolo(fila.netoCentavos),
        estilo = estilo,
        colorTexto = if (fila.esFuturo) gris else Color.Unspecified,
        colorNeto = if (fila.esFuturo) gris else colorMonto(fila.netoCentavos),
        modifier = if (fila.esFuturo) Modifier else Modifier.clickable(onClick = onClick),
    )
}

/** Día · Ingresos · Gastos · Neto. La celda de ingresos puede ser un aviso, por eso es un Composable. */
@Composable
private fun FilaTabla(
    dia: String,
    ingresos: @Composable RowScope.() -> Unit,
    gastos: String,
    neto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
    colorTexto: Color = Color.Unspecified,
    colorNeto: Color = Color.Unspecified,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
    ) {
        Text(dia, style = estilo, color = colorTexto, modifier = Modifier.weight(0.9f))
        ingresos()
        Celda(gastos, estilo, color = colorTexto)
        Celda(neto, estilo, color = colorNeto)
    }
}

@Composable
private fun RowScope.Celda(texto: String, estilo: TextStyle, color: Color = Color.Unspecified) {
    Text(
        text = texto,
        style = estilo,
        color = color,
        textAlign = TextAlign.End,
        modifier = Modifier.weight(1.2f),
    )
}

@Composable
private fun estiloEncabezado(): TextStyle =
    MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Insumos · Sueldos · Otros con su porcentaje, lo cobrado en pedidos y la nota de los sueldos. */
@Composable
private fun Desglose(resumen: ResumenPeriodo, mostrarNotaSueldos: Boolean, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.resumen_por_tipo),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            resumen.desglose.forEach { Text(textoTipo(it), style = MaterialTheme.typography.bodyLarge) }
            Text(
                text = stringResource(R.string.resumen_pedidos, Dinero.formatear(resumen.cobradoPedidosCentavos)),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (mostrarNotaSueldos) {
                Text(
                    text = stringResource(R.string.resumen_nota_sueldos),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun textoTipo(gasto: GastoPorTipo): String {
    val nombre = stringResource(NOMBRE_TIPO.getValue(gasto.tipo))
    val monto = Dinero.formatear(gasto.totalCentavos)
    val porcentaje = gasto.porcentaje
    return if (porcentaje == null) {
        stringResource(R.string.resumen_tipo_monto, nombre, monto)
    } else {
        stringResource(R.string.resumen_tipo_porcentaje, nombre, monto, porcentaje)
    }
}

/** Los montos negativos van en el color de error del tema (ESPECIFICACION §3.4). */
@Composable
private fun colorMonto(centavos: Long): Color =
    if (centavos < 0) MaterialTheme.colorScheme.error else Color.Unspecified
