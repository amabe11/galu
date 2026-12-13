package com.galu.restaurante.feature.insumos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.core.ui.components.SelectorBuscable

/** Crear, editar o repetir una compra de insumo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompraEditScreen(
    onVolver: () -> Unit,
    viewModel: CompraEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.compra_nueva else R.string.compra_editar)) },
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
                etiqueta = stringResource(R.string.compra_fecha),
                error = estado.errorFecha?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            SelectorBuscable(
                opciones = estado.insumos,
                seleccionado = estado.insumo,
                onSeleccionar = viewModel::elegirInsumo,
                textoDe = { it.nombre },
                etiqueta = stringResource(R.string.compra_insumo),
                onCrear = viewModel::crearInsumo,
                error = estado.errorInsumo?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            estado.ultimaCompra?.let { ayuda ->
                AyudaUltima(ayuda = ayuda, onUsar = viewModel::usarMismosDatos)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = estado.cantidadTexto,
                    onValueChange = viewModel::cambiarCantidad,
                    label = { Text(stringResource(R.string.compra_cantidad)) },
                    isError = estado.errorCantidad != null,
                    supportingText = estado.errorCantidad?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f),
                )
                SelectorBuscable(
                    opciones = estado.unidades,
                    seleccionado = estado.unidad,
                    onSeleccionar = viewModel::elegirUnidad,
                    textoDe = { "${it.nombre} (${it.abreviatura})" },
                    etiqueta = stringResource(R.string.compra_unidad),
                    error = estado.errorUnidad?.let { stringResource(it) },
                    modifier = Modifier.weight(1.4f),
                )
            }
            CampoDinero(
                texto = estado.precioTexto,
                onCambio = { texto, _ -> viewModel.cambiarPrecio(texto) },
                etiqueta = stringResource(R.string.compra_precio_total),
                error = estado.errorPrecio?.let { stringResource(it) },
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth(),
            )
            estado.calculo?.let { calculo ->
                Text(
                    text = stringResource(R.string.compra_calculo, calculo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            CampoConSugerencias(
                texto = estado.proveedor,
                onCambio = viewModel::cambiarProveedor,
                sugerencias = estado.proveedores,
                etiqueta = stringResource(R.string.compra_proveedor),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.compra_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (estado.confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.compra_borrar_titulo),
            mensaje = stringResource(R.string.compra_borrar_mensaje, estado.insumo?.nombre.orEmpty()),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}

/** «Última compra: 4 qq a Bs 560,00 el 05/12» con el botón «Usar los mismos datos». */
@Composable
private fun AyudaUltima(ayuda: AyudaUltimaCompra, onUsar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
            Icon(Icons.Filled.History, contentDescription = null)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = stringResource(R.string.compra_ultima, ayuda.cantidad, ayuda.precio, ayuda.fecha),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onUsar) { Text(stringResource(R.string.compra_usar_mismos)) }
            }
        }
    }
}
