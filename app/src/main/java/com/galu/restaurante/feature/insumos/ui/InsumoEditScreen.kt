package com.galu.restaurante.feature.insumos.ui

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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoConSugerencias
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.core.ui.components.SelectorBuscable
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity

/** Opción del selector de unidad preferida; [unidad] nula = «Ninguna». */
private data class OpcionUnidad(val unidad: UnidadMedidaEntity?)

/** Crear o editar un insumo: nombre, categoría, unidad preferida, nota y si está activo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsumoEditScreen(
    onVolver: () -> Unit,
    viewModel: InsumoEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.insumo_nuevo else R.string.insumo_editar)) },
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
                label = { Text(stringResource(R.string.insumo_nombre)) },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            CampoConSugerencias(
                texto = estado.categoria,
                onCambio = viewModel::cambiarCategoria,
                sugerencias = estado.categoriasSugeridas,
                etiqueta = stringResource(R.string.insumo_categoria),
                modifier = Modifier.fillMaxWidth(),
            )
            val ninguna = stringResource(R.string.ninguna)
            SelectorBuscable(
                opciones = listOf(OpcionUnidad(null)) + estado.unidades.map(::OpcionUnidad),
                seleccionado = OpcionUnidad(estado.unidadPreferida),
                onSeleccionar = { viewModel.elegirUnidad(it.unidad) },
                textoDe = { opcion -> opcion.unidad?.let { "${it.nombre} (${it.abreviatura})" } ?: ninguna },
                etiqueta = stringResource(R.string.insumo_unidad_preferida),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.insumo_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FilaInterruptor(stringResource(R.string.activo), estado.activo, viewModel::cambiarActivo)
        }
    }

    when (estado.dialogo) {
        DialogoBorrado.CONFIRMAR -> DialogoConfirmacion(
            titulo = stringResource(R.string.insumo_borrar_titulo, estado.nombre.trim()),
            mensaje = stringResource(R.string.insumo_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrar,
            onCancelar = viewModel::cerrarDialogo,
            peligroso = true,
        )
        DialogoBorrado.TIENE_HISTORIAL, DialogoBorrado.PREDEFINIDA -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.insumo_tiene_historial),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
}
