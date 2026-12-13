package com.galu.restaurante.feature.insumos.ui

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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.feature.insumos.data.TipoUnidad

/** Crear o editar una unidad: nombre, abreviatura, tipo, equivalencia y si está activa. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnidadEditScreen(
    onVolver: () -> Unit,
    viewModel: UnidadEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.unidad_nueva else R.string.unidad_editar)) },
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
            if (estado.predefinida) {
                Text(
                    text = stringResource(R.string.unidad_predefinida_nota),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::cambiarNombre,
                label = { Text(stringResource(R.string.unidad_nombre)) },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.abreviatura,
                onValueChange = viewModel::cambiarAbreviatura,
                label = { Text(stringResource(R.string.unidad_abreviatura)) },
                isError = estado.errorAbreviatura != null,
                supportingText = estado.errorAbreviatura?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.unidad_tipo), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                TipoUnidad.entries.forEach { tipo ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = estado.tipo == tipo,
                                onClick = { viewModel.cambiarTipo(tipo) },
                                role = Role.RadioButton,
                            ),
                    ) {
                        RadioButton(selected = estado.tipo == tipo, onClick = null)
                        Text(stringResource(tipo.etiqueta), Modifier.padding(start = 12.dp))
                    }
                }
            }
            if (estado.pideFactor) {
                val ayuda = estado.nombreEnAyuda?.let { stringResource(ayudaFactor(estado.tipo), it) }
                    ?: stringResource(ejemploFactor(estado.tipo))
                OutlinedTextField(
                    value = estado.factorTexto,
                    onValueChange = viewModel::cambiarFactor,
                    label = { Text(stringResource(R.string.unidad_factor)) },
                    suffix = estado.abreviaturaBase?.let { { Text(it) } },
                    isError = estado.errorFactor != null,
                    supportingText = { Text(estado.errorFactor?.let { stringResource(it) } ?: ayuda) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FilaInterruptor(stringResource(R.string.activo), estado.activo, viewModel::cambiarActivo)
        }
    }

    when (estado.dialogo) {
        DialogoBorrado.CONFIRMAR -> DialogoConfirmacion(
            titulo = stringResource(R.string.unidad_borrar_titulo, estado.nombre.trim()),
            mensaje = stringResource(R.string.unidad_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrar,
            onCancelar = viewModel::cerrarDialogo,
            peligroso = true,
        )
        DialogoBorrado.PREDEFINIDA -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.unidad_predefinida),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        DialogoBorrado.TIENE_HISTORIAL -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.unidad_tiene_historial),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
}

/** «¿Cuántos kg tiene 1 %1$s?» según el tipo. */
private fun ayudaFactor(tipo: TipoUnidad): Int = when (tipo) {
    TipoUnidad.VOLUMEN -> R.string.unidad_factor_ayuda_volumen
    TipoUnidad.CANTIDAD -> R.string.unidad_factor_ayuda_cantidad
    else -> R.string.unidad_factor_ayuda_peso
}

/** «¿Cuántos kg tiene 1 quintal? → 46» según el tipo, cuando todavía no hay nombre. */
private fun ejemploFactor(tipo: TipoUnidad): Int = when (tipo) {
    TipoUnidad.VOLUMEN -> R.string.unidad_factor_ejemplo_volumen
    TipoUnidad.CANTIDAD -> R.string.unidad_factor_ejemplo_cantidad
    else -> R.string.unidad_factor_ejemplo_peso
}
