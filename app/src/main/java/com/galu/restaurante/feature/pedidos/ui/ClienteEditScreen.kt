package com.galu.restaurante.feature.pedidos.ui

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
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar

/**
 * Crear o editar un cliente: nombre, teléfono, dirección, referencia, nota y «Activo».
 * Si el cliente se borra, se llama a [onBorrado] (su detalle ya no tiene nada que mostrar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteEditScreen(
    onVolver: () -> Unit,
    onBorrado: () -> Unit,
    viewModel: ClienteEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) {
        if (estado.terminado) if (estado.borrado) onBorrado() else onVolver()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.cliente_nuevo else R.string.cliente_editar)) },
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
                label = { Text(stringResource(R.string.cliente_nombre)) },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.telefono,
                onValueChange = viewModel::cambiarTelefono,
                label = { Text(stringResource(R.string.cliente_telefono)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.direccion,
                onValueChange = viewModel::cambiarDireccion,
                label = { Text(stringResource(R.string.cliente_direccion)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.referencia,
                onValueChange = viewModel::cambiarReferencia,
                label = { Text(stringResource(R.string.cliente_referencia)) },
                supportingText = { Text(stringResource(R.string.cliente_referencia_ayuda)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.cliente_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FilaInterruptor(
                texto = stringResource(R.string.activo),
                activo = estado.activo,
                onCambio = viewModel::cambiarActivo,
            )
        }
    }

    when (estado.dialogo) {
        DialogoCliente.CONFIRMAR -> DialogoConfirmacion(
            titulo = stringResource(R.string.cliente_borrar_titulo, estado.nombre.trim()),
            mensaje = stringResource(R.string.cliente_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrar,
            onCancelar = viewModel::cerrarDialogo,
            peligroso = true,
        )
        DialogoCliente.TIENE_PEDIDOS -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.cliente_tiene_pedidos),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
}
