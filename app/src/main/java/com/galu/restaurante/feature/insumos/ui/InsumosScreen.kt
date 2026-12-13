package com.galu.restaurante.feature.insumos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.EstadoVacio

/** Opacidad de los elementos inactivos («en gris»). */
internal const val ALFA_INACTIVO = 0.5f

/** Catálogo de insumos con la última compra de cada uno. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsumosScreen(
    onVolver: () -> Unit,
    onNuevoInsumo: () -> Unit,
    onAbrirInsumo: (Long) -> Unit,
    viewModel: InsumosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (estado.buscando) {
                        CampoBusqueda(
                            texto = estado.busqueda,
                            onCambio = viewModel::cambiarBusqueda,
                            onCerrar = viewModel::cerrarBusqueda,
                        )
                    } else {
                        Text(stringResource(R.string.insumos_titulo))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = {
                    if (!estado.buscando) {
                        IconButton(onClick = viewModel::abrirBusqueda) {
                            Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.buscar))
                        }
                    }
                    MenuInactivos(estado.mostrarInactivos, viewModel::cambiarMostrarInactivos)
                },
            )
        },
        floatingActionButton = {
            if (estado.hayInsumos) {
                FloatingActionButton(onClick = onNuevoInsumo) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.insumos_agregar))
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                estado.cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !estado.hayInsumos -> EstadoVacio(
                    mensaje = stringResource(R.string.insumos_vacio),
                    icono = Icons.Filled.ShoppingBasket,
                    textoBoton = stringResource(R.string.insumos_agregar),
                    onAccion = onNuevoInsumo,
                )
                estado.filas.isEmpty() -> EstadoVacio(stringResource(R.string.insumos_sin_resultados))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(estado.filas, key = { it.id }) { fila ->
                        ListItem(
                            headlineContent = { Text(fila.nombre) },
                            overlineContent = fila.categoria?.let { { Text(it) } },
                            supportingContent = {
                                Text(fila.ultimaCompra ?: stringResource(R.string.insumo_sin_compras))
                            },
                            modifier = Modifier
                                .clickable { onAbrirInsumo(fila.id) }
                                .alpha(if (fila.activo) 1f else ALFA_INACTIVO),
                        )
                    }
                }
            }
        }
    }
}

/** Campo de búsqueda dentro de la barra de arriba. */
@Composable
internal fun CampoBusqueda(texto: String, onCambio: (String) -> Unit, onCerrar: () -> Unit) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    TextField(
        value = texto,
        onValueChange = onCambio,
        placeholder = { Text(stringResource(R.string.insumos_buscar)) },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = onCerrar) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cerrar_busqueda))
            }
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(foco),
    )
}

/** Menú ⋮ con el interruptor «Mostrar inactivos». */
@Composable
internal fun MenuInactivos(mostrar: Boolean, onCambio: (Boolean) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.mostrar_inactivos)) },
                trailingIcon = { Switch(checked = mostrar, onCheckedChange = null) },
                onClick = { onCambio(!mostrar) },
            )
        }
    }
}
