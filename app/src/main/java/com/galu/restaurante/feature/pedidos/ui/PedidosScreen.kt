package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.ui.LocalClock
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.SelectorPeriodo
import java.time.DayOfWeek
import java.time.LocalDate

/** Días hacia adelante que se pueden ver y registrar (encargos), ESPECIFICACION §3.4. */
const val DIAS_FUTUROS_PEDIDOS = 7

/** Espacio al final de la lista para que el botón flotante no tape el último pedido. */
private val ESPACIO_FAB = 88.dp

/**
 * Pestaña Pedidos (con [onClientes]) o pedidos de un empleado en un día (con [onVolver]).
 * [onNuevoPedido] recibe la fecha y el empleado con que se abre el formulario.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosScreen(
    onNuevoPedido: (fecha: LocalDate?, empleadoId: Long?) -> Unit,
    onEditarPedido: (Long) -> Unit,
    onClientes: (() -> Unit)? = null,
    onVolver: (() -> Unit)? = null,
    viewModel: PedidosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val hoy = LocalDate.now(LocalClock.current)
    val delEmpleado = onVolver != null
    val nuevo = { onNuevoPedido(viewModel.fechaParaNuevo, viewModel.empleadoDelFiltro) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (delEmpleado) {
                        Column {
                            Text(stringResource(R.string.pedidos_de_empleado, estado.empleadoNombre.orEmpty()))
                            Text(
                                text = Fechas.formatoLargo(estado.fecha, hoy),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Text(stringResource(R.string.pestana_pedidos))
                    }
                },
                navigationIcon = {
                    if (onVolver != null) {
                        IconButton(onClick = onVolver) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                        }
                    }
                },
                actions = { if (onClientes != null) MenuPedidos(onClientes) },
            )
        },
        floatingActionButton = {
            if (!estado.cargando && estado.tarjetas.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = nuevo,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.pedidos_boton)) },
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (!delEmpleado) {
                ChipsFiltro(estado.filtro, viewModel::elegirFiltro)
                if (estado.filtro == FiltroPedidos.DEL_DIA) {
                    SelectorPeriodo(
                        fecha = estado.fecha,
                        modo = ModoPeriodo.DIA,
                        onFechaChange = viewModel::cambiarFecha,
                        // En modo Día no se usa el primer día de la semana.
                        primerDiaSemana = DayOfWeek.MONDAY,
                        maxDiasFuturos = DIAS_FUTUROS_PEDIDOS,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                estado.tarjetas.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(mensajeVacio(estado.filtro, delEmpleado)),
                    icono = Icons.Filled.TwoWheeler,
                    textoBoton = stringResource(R.string.pedidos_agregar),
                    onAccion = nuevo,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ESPACIO_FAB),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(estado.tarjetas, key = { it.id }) { tarjeta ->
                        TarjetaPedidoItem(
                            tarjeta = tarjeta,
                            onClick = { onEditarPedido(tarjeta.id) },
                            onEntregado = { viewModel.abrirEntregado(tarjeta.id) },
                            onRecogido = { viewModel.abrirRecogido(tarjeta.id) },
                            onCobrado = { viewModel.abrirCobrado(tarjeta.id) },
                        )
                    }
                }
            }
        }
    }

    estado.dialogo?.let { dialogo ->
        DialogoAccionPedido(
            dialogo = dialogo,
            opciones = estado.opcionesEmpleado,
            onEmpleado = viewModel::elegirEmpleado,
            onHora = viewModel::cambiarHora,
            onFecha = viewModel::cambiarFechaDialogo,
            onTambienCobrado = viewModel::cambiarTambienCobrado,
            onMonto = viewModel::cambiarMonto,
            onMetodo = viewModel::elegirMetodo,
            onConfirmar = viewModel::confirmarDialogo,
            onCancelar = viewModel::cerrarDialogo,
        )
    }
}

@Composable
private fun ChipsFiltro(filtro: FiltroPedidos, onElegir: (FiltroPedidos) -> Unit) {
    val estadoFila = rememberLazyListState()
    // Si el filtro llega desde Hoy, el chip elegido puede estar fuera de la pantalla.
    LaunchedEffect(filtro) { estadoFila.animateScrollToItem(filtro.ordinal) }
    LazyRow(
        state = estadoFila,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(FiltroPedidos.entries, key = { it.name }) { opcion ->
            FilterChip(
                selected = opcion == filtro,
                onClick = { onElegir(opcion) },
                label = { Text(stringResource(etiquetaFiltro(opcion))) },
            )
        }
    }
}

@Composable
private fun MenuPedidos(onClientes: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.pedidos_clientes)) },
                leadingIcon = { Icon(Icons.Filled.People, contentDescription = null) },
                onClick = {
                    abierto = false
                    onClientes()
                },
            )
        }
    }
}

private fun etiquetaFiltro(filtro: FiltroPedidos): Int = when (filtro) {
    FiltroPedidos.DEL_DIA -> R.string.pedidos_filtro_del_dia
    FiltroPedidos.POR_ENTREGAR -> R.string.pedidos_filtro_por_entregar
    FiltroPedidos.VAJILLA -> R.string.pedidos_filtro_vajilla
    FiltroPedidos.POR_COBRAR -> R.string.pedidos_filtro_por_cobrar
}

private fun mensajeVacio(filtro: FiltroPedidos, delEmpleado: Boolean): Int = when {
    delEmpleado -> R.string.pedidos_vacio_empleado
    filtro == FiltroPedidos.DEL_DIA -> R.string.pedidos_vacio_dia
    filtro == FiltroPedidos.POR_ENTREGAR -> R.string.pedidos_vacio_por_entregar
    filtro == FiltroPedidos.VAJILLA -> R.string.pedidos_vacio_vajilla
    else -> R.string.pedidos_vacio_por_cobrar
}
