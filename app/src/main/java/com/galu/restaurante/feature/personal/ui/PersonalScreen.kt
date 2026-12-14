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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import java.time.LocalDate

/** Título de cada sub-pestaña, en el orden de [PestanaPersonal]. */
private val TITULOS = mapOf(
    PestanaPersonal.ASISTENCIA to R.string.personal_asistencia,
    PestanaPersonal.EMPLEADOS to R.string.personal_empleados,
)

/** Personal: Asistencia · Empleados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalScreen(
    onNuevoEmpleado: () -> Unit,
    onAbrirEmpleado: (Long) -> Unit,
    onAbrirPedidos: (empleadoId: Long, fecha: LocalDate) -> Unit,
    viewModel: PersonalViewModel = hiltViewModel(),
) {
    val pestana by viewModel.pestana.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_personal)) }) }) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = pestana.ordinal) {
                PestanaPersonal.entries.forEach { opcion ->
                    Tab(
                        selected = pestana == opcion,
                        onClick = { viewModel.elegir(opcion) },
                        text = { Text(stringResource(TITULOS.getValue(opcion))) },
                    )
                }
            }
            when (pestana) {
                PestanaPersonal.ASISTENCIA -> AsistenciaScreen(onAbrirPedidos = onAbrirPedidos)
                PestanaPersonal.EMPLEADOS ->
                    EmpleadosScreen(onNuevoEmpleado = onNuevoEmpleado, onAbrirEmpleado = onAbrirEmpleado)
            }
        }
    }
}
