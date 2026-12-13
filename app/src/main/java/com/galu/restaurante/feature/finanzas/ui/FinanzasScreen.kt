package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.feature.insumos.ui.ComprasScreen
import com.galu.restaurante.feature.personal.ui.PagosScreen

/** Pestañas de arriba de Finanzas. */
private enum class TabFinanzas(@param:StringRes val titulo: Int) {
    RESUMEN(R.string.finanzas_resumen),
    INGRESOS(R.string.finanzas_ingresos),
    GASTOS(R.string.finanzas_gastos),
}

/** Fase en que se completan Resumen e Ingresos. */
private const val FASE_RESUMEN_INGRESOS = 6

/** Opciones del selector dentro de Gastos. */
private enum class TipoGastoVista(@param:StringRes val titulo: Int, val fase: Int) {
    INSUMOS(R.string.gastos_insumos, 3),
    SUELDOS(R.string.gastos_sueldos, 4),
    OTROS(R.string.gastos_otros, 6),
}

/** Finanzas: Resumen · Ingresos · Gastos (Insumos · Sueldos · Otros). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanzasScreen(
    onNuevaCompra: () -> Unit,
    onEditarCompra: (Long) -> Unit,
    onRepetirCompra: (Long) -> Unit,
    onAbrirInsumos: () -> Unit,
    onAbrirUnidades: () -> Unit,
    onNuevoPago: () -> Unit,
    onEditarPago: (Long) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var tipoGasto by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_finanzas)) }) }) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                TabFinanzas.entries.forEachIndexed { indice, opcion ->
                    Tab(
                        selected = tab == indice,
                        onClick = { tab = indice },
                        text = { Text(stringResource(opcion.titulo)) },
                    )
                }
            }
            val actual = TabFinanzas.entries[tab]
            if (actual == TabFinanzas.GASTOS) {
                SingleChoiceSegmentedButtonRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    TipoGastoVista.entries.forEachIndexed { indice, opcion ->
                        SegmentedButton(
                            selected = tipoGasto == indice,
                            onClick = { tipoGasto = indice },
                            shape = SegmentedButtonDefaults.itemShape(indice, TipoGastoVista.entries.size),
                        ) { Text(stringResource(opcion.titulo)) }
                    }
                }
                when (val vista = TipoGastoVista.entries[tipoGasto]) {
                    TipoGastoVista.INSUMOS -> ComprasScreen(
                        onNuevaCompra = onNuevaCompra,
                        onEditarCompra = onEditarCompra,
                        onRepetirCompra = onRepetirCompra,
                        onAbrirInsumos = onAbrirInsumos,
                        onAbrirUnidades = onAbrirUnidades,
                    )
                    TipoGastoVista.SUELDOS -> PagosScreen(onNuevoPago = onNuevoPago, onEditarPago = onEditarPago)
                    else -> EstadoVacio(stringResource(R.string.disponible_en_fase, vista.fase))
                }
            } else {
                EstadoVacio(stringResource(R.string.disponible_en_fase, FASE_RESUMEN_INGRESOS))
            }
        }
    }
}
