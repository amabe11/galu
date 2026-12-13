package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.CampoHora
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaCasilla
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.core.ui.components.SelectorBuscable
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.ui.FotoPlato

/** Crear o editar un pedido: datos, platos, entrega, recojo, cobro y nota (ESPECIFICACION §3.3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoEditScreen(
    onVolver: () -> Unit,
    viewModel: PedidoEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.pedido_nuevo else R.string.pedido_editar)) },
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
            DatosPedido(estado, viewModel)
            HorizontalDivider()
            PlatosPedido(estado, viewModel)
            HorizontalDivider()
            Entrega(estado, viewModel)
            if (estado.llevaVajilla) {
                HorizontalDivider()
                Recojo(estado, viewModel)
            }
            HorizontalDivider()
            Cobro(estado, viewModel)
            HorizontalDivider()
            OutlinedTextField(
                value = estado.nota,
                onValueChange = viewModel::cambiarNota,
                label = { Text(stringResource(R.string.pedido_nota)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (estado.hojaPlatos) {
        HojaPlatos(
            busqueda = estado.busquedaPlato,
            platos = estado.platos,
            onBuscar = viewModel::buscarPlato,
            onElegir = viewModel::agregarPlato,
            onCerrar = viewModel::cerrarHojaPlatos,
        )
    }

    if (estado.confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.pedido_borrar_titulo),
            mensaje = stringResource(R.string.pedido_borrar_mensaje, estado.cliente?.nombre.orEmpty()),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}

@Composable
private fun DatosPedido(estado: PedidoEditUiState, viewModel: PedidoEditViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CampoFecha(
            fecha = estado.fecha,
            onFechaChange = viewModel::cambiarFecha,
            etiqueta = stringResource(R.string.pedido_fecha),
            maxDiasFuturos = DIAS_FUTUROS_PEDIDOS,
            error = estado.errorFecha?.let { stringResource(it) },
            modifier = Modifier.weight(1.4f),
        )
        CampoHora(
            hora = estado.hora,
            onHoraChange = viewModel::cambiarHora,
            etiqueta = stringResource(R.string.pedido_hora),
            modifier = Modifier.weight(1f),
        )
    }
    SelectorBuscable(
        opciones = estado.clientes,
        seleccionado = estado.cliente,
        onSeleccionar = viewModel::elegirCliente,
        textoDe = { it.nombre },
        etiqueta = stringResource(R.string.pedido_cliente),
        onCrear = viewModel::crearCliente,
        error = estado.errorCliente?.let { stringResource(it) },
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = estado.direccion,
        onValueChange = viewModel::cambiarDireccion,
        label = { Text(stringResource(R.string.pedido_direccion)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
    FilaCasilla(
        texto = stringResource(R.string.pedido_lleva_vajilla),
        marcada = estado.llevaVajilla,
        onCambio = viewModel::cambiarLlevaVajilla,
    )
}

@Composable
private fun PlatosPedido(estado: PedidoEditUiState, viewModel: PedidoEditViewModel) {
    Titulo(stringResource(R.string.pedido_platos))
    estado.items.forEach { item ->
        FilaItemPedido(
            item = item,
            onMenos = { viewModel.cambiarCantidad(item.clave, -1) },
            onMas = { viewModel.cambiarCantidad(item.clave, 1) },
            onPrecio = { viewModel.cambiarPrecio(item.clave, it) },
            onGuardarPrecio = { viewModel.cambiarGuardarPrecio(item.clave, it) },
            onQuitar = { viewModel.quitarItem(item.clave) },
        )
    }
    OutlinedButton(onClick = viewModel::abrirHojaPlatos, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Text(stringResource(R.string.pedido_agregar_plato), Modifier.padding(start = 8.dp))
    }
    if (estado.items.isEmpty()) {
        CampoDinero(
            texto = estado.totalManualTexto,
            onCambio = { texto, _ -> viewModel.cambiarTotalManual(texto) },
            etiqueta = stringResource(R.string.pedido_total_manual),
            error = estado.errorTotal?.let { stringResource(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.pedido_total_manual_ayuda),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.pedido_total),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = estado.totalCentavos?.let(Dinero::formatear) ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** «Silpancho [−] 2 [+] × 25,00 = 50,00 🗑», con el aviso si el plato no tenía precio. */
@Composable
private fun FilaItemPedido(
    item: FilaItem,
    onMenos: () -> Unit,
    onMas: () -> Unit,
    onPrecio: (String) -> Unit,
    onGuardarPrecio: (Boolean) -> Unit,
    onQuitar: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onQuitar) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.pedido_quitar_plato, item.nombre))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                FilledTonalIconButton(onClick = onMenos, enabled = item.cantidad > 1) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.pedido_menos, item.nombre))
                }
                Text(
                    text = item.cantidad.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.Center,
                )
                FilledTonalIconButton(onClick = onMas) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.pedido_mas, item.nombre))
                }
                CampoDinero(
                    texto = item.precioTexto,
                    onCambio = { texto, _ -> onPrecio(texto) },
                    etiqueta = stringResource(R.string.pedido_precio),
                    error = item.errorPrecio?.let { stringResource(it) },
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "= ${item.subtotalCentavos?.let(Dinero::formatear) ?: "—"}",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, end = 8.dp),
            )
            if (item.platoSinPrecio) {
                Text(
                    text = stringResource(R.string.pedido_sin_precio_aviso),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                FilaCasilla(
                    texto = stringResource(R.string.pedido_guardar_precio_plato),
                    marcada = item.guardarPrecioEnPlato,
                    onCambio = onGuardarPrecio,
                )
            }
        }
    }
}

@Composable
private fun Entrega(estado: PedidoEditUiState, viewModel: PedidoEditViewModel) {
    Titulo(stringResource(R.string.pedido_entrega))
    SelectorEmpleado(estado.opcionesLlevo, estado.llevoId, viewModel::elegirLlevo, stringResource(R.string.pedido_llevo))
    FilaInterruptor(
        texto = stringResource(R.string.pedido_ya_entregado),
        activo = estado.entregado,
        onCambio = viewModel::cambiarEntregado,
    )
    if (estado.entregado) {
        CampoHora(estado.horaEntrega, viewModel::cambiarHoraEntrega, stringResource(R.string.pedido_hora_entrega))
    }
}

@Composable
private fun Recojo(estado: PedidoEditUiState, viewModel: PedidoEditViewModel) {
    Titulo(stringResource(R.string.pedido_recojo))
    FilaInterruptor(
        texto = stringResource(R.string.pedido_ya_recogido),
        activo = estado.recogido,
        onCambio = viewModel::cambiarRecogido,
    )
    if (estado.recogido) {
        SelectorEmpleado(estado.opcionesRecogio, estado.recogioId, viewModel::elegirRecogio, stringResource(R.string.pedido_recogio))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CampoFecha(
                fecha = estado.fechaRecojo,
                onFechaChange = viewModel::cambiarFechaRecojo,
                etiqueta = stringResource(R.string.pedido_fecha_recojo),
                error = estado.errorFechaRecojo?.let { stringResource(it) },
                modifier = Modifier.weight(1.4f),
            )
            CampoHora(
                hora = estado.horaRecojo,
                onHoraChange = viewModel::cambiarHoraRecojo,
                etiqueta = stringResource(R.string.pedido_hora),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Cobro(estado: PedidoEditUiState, viewModel: PedidoEditViewModel) {
    Titulo(stringResource(R.string.pedido_cobro))
    FilaInterruptor(
        texto = stringResource(R.string.pedido_ya_cobrado),
        activo = estado.cobrado,
        onCambio = viewModel::cambiarCobrado,
    )
    if (estado.cobrado) {
        CamposCobro(
            montoTexto = estado.montoTexto,
            totalCentavos = estado.totalCentavos,
            errorMonto = estado.errorMonto,
            metodo = estado.metodo,
            onMonto = viewModel::cambiarMonto,
            onMetodo = viewModel::elegirMetodo,
        )
        SelectorEmpleado(estado.opcionesCobro, estado.cobroId, viewModel::elegirCobro, stringResource(R.string.pedido_cobro_quien))
        CampoFecha(
            fecha = estado.fechaCobro,
            onFechaChange = viewModel::cambiarFechaCobro,
            etiqueta = stringResource(R.string.pedido_fecha_cobro),
            error = estado.errorFechaCobro?.let { stringResource(it) },
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

/** Buscador de platos activos con su foto y precio; al tocar uno se agrega al pedido. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaPlatos(
    busqueda: String,
    platos: List<PlatoEntity>,
    onBuscar: (String) -> Unit,
    onElegir: (PlatoEntity) -> Unit,
    onCerrar: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = onBuscar,
            placeholder = { Text(stringResource(R.string.pedido_buscar_plato)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        if (platos.isEmpty() && busqueda.isBlank()) {
            Text(
                text = stringResource(R.string.pedido_sin_platos_activos),
                modifier = Modifier.padding(24.dp),
            )
        }
        LazyColumn(Modifier.padding(top = 8.dp)) {
            items(platos, key = { it.id }) { plato ->
                ListItem(
                    leadingContent = {
                        FotoPlato(
                            ruta = plato.fotoRuta,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    },
                    headlineContent = { Text(plato.nombre) },
                    supportingContent = { Text(plato.categoria) },
                    trailingContent = {
                        if (plato.precioCentavos == 0L) {
                            Text(stringResource(R.string.sin_precio), color = MaterialTheme.colorScheme.secondary)
                        } else {
                            Text(Dinero.formatear(plato.precioCentavos), style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onElegir(plato) },
                )
            }
        }
    }
}
