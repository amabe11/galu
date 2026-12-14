package com.galu.restaurante.feature.finanzas.ui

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
import com.galu.restaurante.core.ui.components.CampoConSugerencias
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto

/** Crear o editar un otro gasto (gas, luz, alquiler, transporte…). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastoOtroEditScreen(
    onVolver: () -> Unit,
    viewModel: GastoOtroEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.gasto_nuevo else R.string.gasto_editar)) },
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
            CampoFecha(
                fecha = estado.fecha,
                onFechaChange = viewModel::cambiarFecha,
                etiqueta = stringResource(R.string.gasto_fecha),
                error = estado.errorFecha?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            CampoConSugerencias(
                texto = estado.descripcion,
                onCambio = viewModel::cambiarDescripcion,
                sugerencias = estado.descripciones,
                etiqueta = stringResource(R.string.gasto_descripcion),
                error = estado.errorDescripcion?.let { stringResource(it) },
                ayuda = stringResource(R.string.gasto_descripcion_ayuda),
                modifier = Modifier.fillMaxWidth(),
            )
            CampoDinero(
                texto = estado.montoTexto,
                onCambio = { texto, _ -> viewModel.cambiarMonto(texto) },
                etiqueta = stringResource(R.string.gasto_monto),
                error = estado.errorMonto?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.gasto_categoria), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                CategoriaGasto.entries.forEach { categoria ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = estado.categoria == categoria,
                                onClick = { viewModel.elegirCategoria(categoria) },
                                role = Role.RadioButton,
                            ),
                    ) {
                        RadioButton(selected = estado.categoria == categoria, onClick = null)
                        Text(stringResource(categoria.etiqueta), Modifier.padding(start = 12.dp))
                    }
                }
            }
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.gasto_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (estado.confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.gasto_borrar_titulo),
            mensaje = stringResource(R.string.gasto_borrar_mensaje, estado.descripcion),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}
