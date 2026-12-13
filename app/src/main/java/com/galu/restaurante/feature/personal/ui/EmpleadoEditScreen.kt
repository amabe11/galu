package com.galu.restaurante.feature.personal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoConSugerencias
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar

/** Crear o editar un empleado: nombre, teléfono, cargo, sueldo de referencia, ingreso, nota y si está activo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmpleadoEditScreen(
    onVolver: () -> Unit,
    viewModel: EmpleadoEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.empleado_nuevo else R.string.empleado_editar)) },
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
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::cambiarNombre,
                label = { Text(stringResource(R.string.empleado_nombre)) },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.telefono,
                onValueChange = viewModel::cambiarTelefono,
                label = { Text(stringResource(R.string.empleado_telefono)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            CampoConSugerencias(
                texto = estado.cargo,
                onCambio = viewModel::cambiarCargo,
                sugerencias = estado.cargosSugeridos,
                etiqueta = stringResource(R.string.empleado_cargo),
                modifier = Modifier.fillMaxWidth(),
            )
            Column {
                CampoDinero(
                    texto = estado.sueldoTexto,
                    onCambio = { texto, _ -> viewModel.cambiarSueldo(texto) },
                    etiqueta = stringResource(R.string.empleado_sueldo),
                    error = estado.errorSueldo?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (estado.errorSueldo == null) {
                    Text(
                        text = stringResource(R.string.empleado_sueldo_ayuda),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
            CampoFecha(
                fecha = estado.fechaIngreso,
                onFechaChange = viewModel::cambiarFechaIngreso,
                etiqueta = stringResource(R.string.empleado_fecha_ingreso),
                onQuitar = { viewModel.cambiarFechaIngreso(null) },
            )
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.empleado_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FilaInterruptor(stringResource(R.string.activo), estado.activo, viewModel::cambiarActivo)
        }
    }

    when (estado.dialogo) {
        DialogoEmpleado.CONFIRMAR -> DialogoConfirmacion(
            titulo = stringResource(R.string.empleado_borrar_titulo, estado.nombre.trim()),
            mensaje = stringResource(R.string.empleado_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrar,
            onCancelar = viewModel::cerrarDialogo,
            peligroso = true,
        )
        DialogoEmpleado.TIENE_HISTORIAL -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.empleado_tiene_historial),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
}
