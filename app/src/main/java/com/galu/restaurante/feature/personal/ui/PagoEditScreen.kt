package com.galu.restaurante.feature.personal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.core.ui.components.SelectorBuscable
import com.galu.restaurante.core.ui.components.SelectorMes
import com.galu.restaurante.feature.personal.data.TipoPago

/** Crear o editar un pago: empleado, fecha, monto, tipo, mes al que corresponde y nota. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagoEditScreen(
    onVolver: () -> Unit,
    viewModel: PagoEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.pago_nuevo else R.string.pago_editar)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = { if (!estado.esNuevo) MenuBorrar(onBorrar = viewModel::pedirBorrar) },
            )
        },
        bottomBar = { BarraGuardar(onGuardar = viewModel::guardar, habilitado = !estado.cargando && !estado.guardando) },
    ) { padding ->
        if (estado.cargando) {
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
            SelectorBuscable(
                opciones = estado.empleados,
                seleccionado = estado.empleado,
                onSeleccionar = viewModel::elegirEmpleado,
                textoDe = { it.nombre },
                etiqueta = stringResource(R.string.pago_empleado),
                error = estado.errorEmpleado?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            CampoFecha(
                fecha = estado.fecha,
                onFechaChange = viewModel::cambiarFecha,
                etiqueta = stringResource(R.string.pago_fecha),
                error = estado.errorFecha?.let { stringResource(it) },
            )
            CampoDinero(
                texto = estado.montoTexto,
                onCambio = { texto, _ -> viewModel.cambiarMonto(texto) },
                etiqueta = stringResource(R.string.pago_monto),
                error = estado.errorMonto?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.pago_tipo), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                TipoPago.entries.forEach { tipo ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = estado.tipo == tipo,
                                onClick = { viewModel.elegirTipo(tipo) },
                                role = Role.RadioButton,
                            ),
                    ) {
                        RadioButton(selected = estado.tipo == tipo, onClick = null)
                        Text(stringResource(tipo.etiqueta), Modifier.padding(start = 12.dp))
                    }
                }
            }
            SelectorMes(
                mes = estado.periodo,
                onMesChange = viewModel::elegirPeriodo,
                etiqueta = stringResource(R.string.pago_periodo),
                maximo = estado.periodoMaximo,
                ayuda = if (estado.tipo == TipoPago.SUELDO) stringResource(R.string.pago_periodo_ayuda) else null,
            )
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.pago_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (estado.confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.pago_borrar_titulo),
            mensaje = stringResource(
                R.string.pago_borrar_mensaje,
                estado.montoTexto.let { "${stringResource(R.string.moneda_prefijo)} $it" },
                estado.empleado?.nombre.orEmpty(),
            ),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}
