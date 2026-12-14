package com.galu.restaurante.feature.ajustes.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Fechas
import java.time.DayOfWeek

/** Ajustes de la app y acceso al respaldo y la exportación. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    onVolver: () -> Unit,
    onAbrirUnidades: () -> Unit,
    onAbrirInsumos: () -> Unit,
    mostrarRespaldo: Boolean = false,
    viewModel: AjustesViewModel = hiltViewModel(),
    respaldo: RespaldoViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val seccionRespaldo = remember { BringIntoViewRequester() }
    var seccionColocada by remember { mutableStateOf(false) }
    var mostrarAyuda by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(mostrarRespaldo, seccionColocada) {
        if (mostrarRespaldo && seccionColocada) seccionRespaldo.bringIntoView()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ajustes_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            if (estado.trabajando) LinearProgressIndicator(Modifier.fillMaxWidth())
            Seccion(R.string.ajustes_general)
            Opcion(Icons.Filled.Storefront, stringResource(R.string.ajustes_nombre), estado.nombreRestaurante, viewModel::editarNombre)
            Opcion(
                icono = Icons.Filled.CalendarMonth,
                titulo = stringResource(R.string.ajustes_primer_dia),
                detalle = Fechas.nombreDia(estado.primerDiaSemana),
                onClick = viewModel::editarPrimerDia,
            )
            HorizontalDivider()
            Seccion(R.string.ajustes_catalogos)
            Opcion(Icons.Filled.Scale, stringResource(R.string.ajustes_unidades), null, onAbrirUnidades, flecha = true)
            Opcion(Icons.Filled.Inventory2, stringResource(R.string.ajustes_insumos), null, onAbrirInsumos, flecha = true)
            HorizontalDivider()
            Column(Modifier.bringIntoViewRequester(seccionRespaldo).onGloballyPositioned { seccionColocada = true }) {
                Seccion(R.string.ajustes_respaldo)
                RespaldoControles(respaldo, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), !estado.trabajando)
            }
            if (estado.herramientasPrueba) {
                HorizontalDivider()
                Seccion(R.string.ajustes_pruebas)
                Opcion(
                    icono = Icons.Filled.Science,
                    titulo = stringResource(R.string.ajustes_cargar_prueba),
                    detalle = stringResource(R.string.ajustes_cargar_prueba_ayuda),
                    onClick = if (estado.trabajando) null else viewModel::cargarDatosPrueba,
                )
                Opcion(
                    icono = Icons.Filled.DeleteForever,
                    titulo = stringResource(R.string.ajustes_borrar_todo),
                    detalle = stringResource(R.string.ajustes_borrar_todo_ayuda),
                    onClick = if (estado.trabajando) null else viewModel::pedirBorrarTodo,
                    peligroso = true,
                )
            }
            HorizontalDivider()
            Opcion(Icons.AutoMirrored.Filled.HelpOutline, stringResource(R.string.ajustes_ayuda), null,
                { mostrarAyuda = true }, flecha = true)
            Opcion(Icons.Filled.Info, stringResource(R.string.ajustes_acerca_de),
                stringResource(R.string.ajustes_version, estado.version), null)
        }
    }

    when (val dialogo = estado.dialogo) {
        is DialogoAjustes.Nombre -> DialogoNombre(dialogo, viewModel::cambiarNombre, viewModel::guardarNombre, viewModel::cerrarDialogo)
        DialogoAjustes.PrimerDia -> DialogoPrimerDia(estado.primerDiaSemana, viewModel::elegirPrimerDia, viewModel::cerrarDialogo)
        is DialogoAjustes.BorrarTodo -> DialogoBorrarTodo(
            dialogo = dialogo,
            onCambio = viewModel::cambiarConfirmacion,
            onConfirmar = viewModel::confirmarBorrarTodo,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
    if (mostrarAyuda) DialogoAyuda { mostrarAyuda = false }
    DialogosRespaldo(respaldo)
}

@Composable
private fun DialogoAyuda(cerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(stringResource(R.string.ajustes_ayuda)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (consejo in CONSEJOS) Text(stringResource(consejo))
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text(stringResource(R.string.ajustes_cerrar_ayuda)) } },
    )
}

private val CONSEJOS = listOf(
    R.string.ayuda_cierre, R.string.ayuda_pedidos, R.string.ayuda_sueldos,
    R.string.ayuda_asistencia, R.string.ayuda_respaldo, R.string.ayuda_csv,
)

@Composable
private fun Seccion(@StringRes titulo: Int) {
    Text(
        text = stringResource(titulo),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Opcion(
    icono: ImageVector,
    titulo: String,
    detalle: String?,
    onClick: (() -> Unit)?,
    flecha: Boolean = false,
    peligroso: Boolean = false,
) {
    val color = if (peligroso) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        leadingContent = { Icon(icono, contentDescription = null) },
        headlineContent = { Text(titulo) },
        supportingContent = detalle?.let { { Text(it) } },
        trailingContent = if (flecha) ({ Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }) else null,
        colors = ListItemDefaults.colors(headlineColor = color, leadingIconColor = color),
        modifier = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun DialogoNombre(dialogo: DialogoAjustes.Nombre, onCambio: (String) -> Unit, onGuardar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.ajustes_nombre)) },
        text = {
            OutlinedTextField(
                value = dialogo.texto,
                onValueChange = onCambio,
                singleLine = true,
                isError = dialogo.error != null,
                supportingText = dialogo.error?.let { { Text(stringResource(it)) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = onGuardar) { Text(stringResource(R.string.guardar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
private fun DialogoPrimerDia(actual: DayOfWeek, onElegir: (DayOfWeek) -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.ajustes_primer_dia)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                DayOfWeek.entries.forEach { dia ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = dia == actual, onClick = { onElegir(dia) }, role = Role.RadioButton),
                    ) {
                        RadioButton(selected = dia == actual, onClick = null)
                        Text(Fechas.nombreDia(dia), Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
private fun DialogoBorrarTodo(
    dialogo: DialogoAjustes.BorrarTodo,
    onCambio: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.ajustes_borrar_todo_titulo)) },
        text = {
            Column {
                Text(stringResource(R.string.ajustes_borrar_todo_mensaje), style = MaterialTheme.typography.bodyLarge)
                OutlinedTextField(
                    value = dialogo.texto,
                    onValueChange = onCambio,
                    singleLine = true,
                    label = { Text(stringResource(R.string.ajustes_escribe_borrar, PALABRA_BORRAR)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar, enabled = dialogo.confirmado) {
                Text(stringResource(R.string.borrar), color = if (dialogo.confirmado) MaterialTheme.colorScheme.error else Color.Unspecified)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}
