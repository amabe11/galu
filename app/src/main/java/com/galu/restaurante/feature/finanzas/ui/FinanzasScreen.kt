package com.galu.restaurante.feature.finanzas.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.feature.insumos.ui.ComprasScreen
import com.galu.restaurante.feature.personal.ui.PagosScreen
import java.time.LocalDate

/** Finanzas: Resumen · Ingresos · Gastos (Insumos · Sueldos · Otros). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanzasScreen(
    onAbrirDia: (LocalDate) -> Unit,
    onAbrirCierre: (LocalDate) -> Unit,
    onNuevaCompra: () -> Unit,
    onEditarCompra: (Long) -> Unit,
    onRepetirCompra: (Long) -> Unit,
    onAbrirInsumos: () -> Unit,
    onAbrirUnidades: () -> Unit,
    onNuevoPago: () -> Unit,
    onEditarPago: (Long) -> Unit,
    onNuevoGasto: () -> Unit,
    onEditarGasto: (Long) -> Unit,
    viewModel: FinanzasViewModel = hiltViewModel(),
) {
    val pestana by viewModel.pestana.collectAsStateWithLifecycle()
    val vistaGastos by viewModel.vistaGastos.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_finanzas)) }) }) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = pestana.ordinal) {
                PestanaFinanzas.entries.forEach { opcion ->
                    Tab(
                        selected = pestana == opcion,
                        onClick = { viewModel.elegir(opcion) },
                        text = { Text(stringResource(opcion.titulo)) },
                    )
                }
            }
            when (pestana) {
                PestanaFinanzas.RESUMEN -> ResumenScreen(onAbrirDia = onAbrirDia)
                PestanaFinanzas.INGRESOS -> IngresosScreen(onAbrirCierre = onAbrirCierre)
                PestanaFinanzas.GASTOS -> {
                    SingleChoiceSegmentedButtonRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        VistaGastos.entries.forEachIndexed { indice, opcion ->
                            SegmentedButton(
                                selected = vistaGastos == opcion,
                                onClick = { viewModel.elegirGastos(opcion) },
                                shape = SegmentedButtonDefaults.itemShape(indice, VistaGastos.entries.size),
                            ) { Text(stringResource(opcion.titulo)) }
                        }
                    }
                    when (vistaGastos) {
                        VistaGastos.INSUMOS -> ComprasScreen(
                            onNuevaCompra = onNuevaCompra,
                            onEditarCompra = onEditarCompra,
                            onRepetirCompra = onRepetirCompra,
                            onAbrirInsumos = onAbrirInsumos,
                            onAbrirUnidades = onAbrirUnidades,
                        )
                        VistaGastos.SUELDOS -> PagosScreen(onNuevoPago = onNuevoPago, onEditarPago = onEditarPago)
                        VistaGastos.OTROS -> GastosOtrosScreen(onNuevoGasto = onNuevoGasto, onEditarGasto = onEditarGasto)
                    }
                }
            }
        }
    }
}
