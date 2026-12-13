package com.galu.restaurante.feature.personal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.ui.components.CampoHora
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Espacio al final de la lista para que el botón flotante no tape la última tarjeta. */
private val ESPACIO_FAB = 88.dp

/** Personal › Asistencia: una tarjeta por cada empleado que vino el día elegido. */
@Composable
fun AsistenciaScreen(
    onAbrirPedidos: (empleadoId: Long, fecha: LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AsistenciaViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SelectorPeriodo(
                fecha = estado.fecha,
                modo = ModoPeriodo.DIA,
                onFechaChange = viewModel::cambiarFecha,
                // En modo Día no se usa el primer día de la semana.
                primerDiaSemana = DayOfWeek.MONDAY,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            HorizontalDivider()
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                estado.tarjetas.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(R.string.asistencia_vacio),
                    icono = Icons.AutoMirrored.Filled.EventNote,
                    textoBoton = stringResource(R.string.asistencia_quien_vino),
                    onAccion = viewModel::abrirHoja,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = ESPACIO_FAB),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(estado.tarjetas, key = { it.id }) { tarjeta ->
                        TarjetaAsistenciaItem(
                            tarjeta = tarjeta,
                            mostrarAhora = estado.esHoy,
                            onEntrada = { viewModel.cambiarEntrada(tarjeta.id, it) },
                            onSalida = { viewModel.cambiarSalida(tarjeta.id, it) },
                            onEntradaAhora = { viewModel.entradaAhora(tarjeta.id) },
                            onSalidaAhora = { viewModel.salidaAhora(tarjeta.id) },
                            onNota = { viewModel.editarNota(tarjeta) },
                            onBorrar = { viewModel.pedirBorrar(tarjeta) },
                            onPedidos = { onAbrirPedidos(tarjeta.empleadoId, estado.fecha) },
                        )
                    }
                }
            }
        }
        if (!estado.cargando && estado.tarjetas.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = viewModel::abrirHoja,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.asistencia_quien_vino)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    if (estado.hojaAbierta) {
        HojaQuienVino(
            candidatos = estado.candidatos,
            seleccion = estado.seleccion,
            onAlternar = viewModel::alternarSeleccion,
            onAgregar = viewModel::agregarSeleccion,
            onCrear = viewModel::crearYAgregar,
            onCerrar = viewModel::cerrarHoja,
        )
    }
    estado.porBorrar?.let { tarjeta ->
        DialogoConfirmacion(
            titulo = stringResource(R.string.asistencia_borrar_titulo, tarjeta.empleadoNombre),
            mensaje = stringResource(R.string.asistencia_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
    estado.editandoNota?.let { tarjeta ->
        DialogoTexto(
            titulo = tarjeta.empleadoNombre,
            etiqueta = stringResource(R.string.asistencia_nota),
            textoInicial = tarjeta.nota.orEmpty(),
            textoConfirmar = stringResource(R.string.guardar),
            onConfirmar = viewModel::guardarNota,
            onCancelar = viewModel::cancelarNota,
            permitirVacio = true,
        )
    }
}

/** Tarjeta de un empleado: llegada y salida (con «Ahora» si es hoy), duración y nota. */
@Composable
private fun TarjetaAsistenciaItem(
    tarjeta: TarjetaAsistencia,
    mostrarAhora: Boolean,
    onEntrada: (LocalTime) -> Unit,
    onSalida: (LocalTime) -> Unit,
    onEntradaAhora: () -> Unit,
    onSalidaAhora: () -> Unit,
    onNota: () -> Unit,
    onBorrar: () -> Unit,
    onPedidos: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tarjeta.empleadoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    tarjeta.cargo?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                MenuTarjeta(tieneNota = tarjeta.nota != null, onNota = onNota, onBorrar = onBorrar)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 8.dp, end = 12.dp),
            ) {
                ColumnaHora(
                    etiqueta = stringResource(R.string.asistencia_llego),
                    hora = tarjeta.entrada,
                    onHora = onEntrada,
                    onAhora = onEntradaAhora.takeIf { mostrarAhora },
                    modifier = Modifier.weight(1f),
                )
                ColumnaHora(
                    etiqueta = stringResource(R.string.asistencia_salio),
                    hora = tarjeta.salida,
                    onHora = onSalida,
                    onAhora = onSalidaAhora.takeIf { mostrarAhora },
                    modifier = Modifier.weight(1f),
                )
            }
            LineaHoras(tarjeta, onPedidos, Modifier.padding(top = 4.dp, end = 4.dp))
            tarjeta.nota?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, end = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ColumnaHora(
    etiqueta: String,
    hora: LocalTime?,
    onHora: (LocalTime) -> Unit,
    onAhora: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        CampoHora(hora = hora, onHoraChange = onHora, etiqueta = etiqueta, modifier = Modifier.fillMaxWidth())
        if (onAhora != null) {
            FilledTonalButton(
                onClick = onAhora,
                contentPadding = ButtonDefaults.TextButtonContentPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) { Text(stringResource(R.string.ahora)) }
        }
    }
}

/**
 * «8 h · Cobró Bs 0,00 (0) · Llevó 1 ›» (ESPECIFICACION §3.3). En vez de la duración puede decir
 * «Trabajando» o que falta una hora. Al tocarla se abren los pedidos del empleado ese día.
 */
@Composable
private fun LineaHoras(tarjeta: TarjetaAsistencia, onPedidos: () -> Unit, modifier: Modifier = Modifier) {
    val (horas, color) = when {
        tarjeta.duracion != null -> tarjeta.duracion to MaterialTheme.colorScheme.onSurface
        tarjeta.aviso == AvisoHoras.TRABAJANDO ->
            stringResource(R.string.asistencia_trabajando) to MaterialTheme.colorScheme.primary
        tarjeta.aviso == AvisoHoras.FALTA_HORA ->
            stringResource(R.string.asistencia_falta_hora) to MaterialTheme.colorScheme.error
        else -> null to MaterialTheme.colorScheme.onSurface
    }
    val pedidos = tarjeta.pedidos
    val textoPedidos = listOfNotNull(
        stringResource(R.string.asistencia_cobro_pedidos, Dinero.formatear(pedidos.cobradoCentavos), pedidos.cobrados),
        pedidos.llevados.takeIf { it > 0 }?.let { stringResource(R.string.asistencia_llevo_pedidos, it) },
    ).joinToString(" · ")
    val linea = buildAnnotatedString {
        if (horas != null) {
            withStyle(SpanStyle(color = color)) { append(horas) }
            append(" · ")
        }
        append(textoPedidos)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                onClickLabel = stringResource(R.string.asistencia_ver_pedidos, tarjeta.empleadoNombre),
                onClick = onPedidos,
            ),
    ) {
        Text(text = linea, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun MenuTarjeta(tieneNota: Boolean, onNota: () -> Unit, onBorrar: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = {
                    Text(stringResource(if (tieneNota) R.string.asistencia_editar_nota else R.string.asistencia_agregar_nota))
                },
                leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
                onClick = {
                    abierto = false
                    onNota()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.borrar)) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    abierto = false
                    onBorrar()
                },
            )
        }
    }
}

/** Hoja «¿Quién vino?»: empleados activos sin asistencia ese día, con casillas, y «Nuevo empleado». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaQuienVino(
    candidatos: List<EmpleadoEntity>,
    seleccion: Set<Long>,
    onAlternar: (Long) -> Unit,
    onAgregar: () -> Unit,
    onCrear: (String) -> Unit,
    onCerrar: () -> Unit,
) {
    var nuevoAbierto by rememberSaveable { mutableStateOf(false) }
    // Se abre completa para que los botones de abajo se vean también con la pantalla horizontal.
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(
            text = stringResource(R.string.asistencia_quien_vino),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (candidatos.isEmpty()) {
            Text(
                text = stringResource(R.string.asistencia_hoja_vacia),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        } else {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(candidatos, key = { it.id }) { empleado ->
                    val elegido = empleado.id in seleccion
                    ListItem(
                        headlineContent = { Text(empleado.nombre) },
                        supportingContent = empleado.cargo?.let { { Text(it) } },
                        leadingContent = { Checkbox(checked = elegido, onCheckedChange = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.toggleable(
                            value = elegido,
                            role = Role.Checkbox,
                            onValueChange = { onAlternar(empleado.id) },
                        ),
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            OutlinedButton(onClick = { nuevoAbierto = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.asistencia_nuevo_empleado))
            }
            Button(onClick = onAgregar, enabled = seleccion.isNotEmpty(), modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.asistencia_agregar, seleccion.size))
            }
        }
    }
    if (nuevoAbierto) {
        DialogoTexto(
            titulo = stringResource(R.string.asistencia_nuevo_empleado),
            etiqueta = stringResource(R.string.asistencia_nuevo_nombre),
            textoInicial = "",
            textoConfirmar = stringResource(R.string.asistencia_nuevo_agregar),
            onConfirmar = {
                nuevoAbierto = false
                onCrear(it)
            },
            onCancelar = { nuevoAbierto = false },
            capitalizacion = KeyboardCapitalization.Words,
        )
    }
}

/** Diálogo con un campo de texto (nota de la asistencia o nombre de un empleado nuevo). */
@Composable
private fun DialogoTexto(
    titulo: String,
    etiqueta: String,
    textoInicial: String,
    textoConfirmar: String,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit,
    permitirVacio: Boolean = false,
    capitalizacion: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    var texto by rememberSaveable { mutableStateOf(textoInicial) }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text(etiqueta) },
                keyboardOptions = KeyboardOptions(capitalization = capitalizacion),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(texto) }, enabled = permitirVacio || texto.isNotBlank()) {
                Text(textoConfirmar)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
        },
    )
}
