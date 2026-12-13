package com.galu.restaurante.feature.personal.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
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
import com.galu.restaurante.R
import java.time.LocalDate

private val PESTANAS = listOf(R.string.personal_asistencia, R.string.personal_empleados)
private const val TAB_ASISTENCIA = 0

/** Personal: Asistencia · Empleados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalScreen(
    onNuevoEmpleado: () -> Unit,
    onAbrirEmpleado: (Long) -> Unit,
    onAbrirPedidos: (empleadoId: Long, fecha: LocalDate) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_personal)) }) }) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                PESTANAS.forEachIndexed { indice, titulo ->
                    Tab(
                        selected = tab == indice,
                        onClick = { tab = indice },
                        text = { Text(stringResource(titulo)) },
                    )
                }
            }
            if (tab == TAB_ASISTENCIA) {
                AsistenciaScreen(onAbrirPedidos = onAbrirPedidos)
            } else {
                EmpleadosScreen(onNuevoEmpleado = onNuevoEmpleado, onAbrirEmpleado = onAbrirEmpleado)
            }
        }
    }
}
