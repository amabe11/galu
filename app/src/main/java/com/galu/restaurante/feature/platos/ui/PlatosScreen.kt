package com.galu.restaurante.feature.platos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.feature.platos.data.PlatoEntity
import java.io.File

/** Pestaña Platos: el menú con fotos y precios, o el primer uso si todavía no hay platos. */
@Composable
fun PlatosScreen(
    onNuevoPlato: () -> Unit,
    onEditarPlato: (Long) -> Unit,
    onAgregarDesdeCatalogo: () -> Unit,
    viewModel: PlatosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    when {
        estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        estado.mostrarPrimerUso -> OnboardingPlatosScreen(onTerminado = {})
        else -> ListaPlatos(
            estado = estado,
            onNuevoPlato = onNuevoPlato,
            onEditarPlato = onEditarPlato,
            onAgregarDesdeCatalogo = onAgregarDesdeCatalogo,
            onAbrirBusqueda = viewModel::abrirBusqueda,
            onCerrarBusqueda = viewModel::cerrarBusqueda,
            onCambiarBusqueda = viewModel::cambiarBusqueda,
            onElegirCategoria = viewModel::elegirCategoria,
            onAlternarSinPrecio = viewModel::alternarSinPrecio,
            onAlternarInactivos = viewModel::alternarInactivos,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListaPlatos(
    estado: PlatosUiState,
    onNuevoPlato: () -> Unit,
    onEditarPlato: (Long) -> Unit,
    onAgregarDesdeCatalogo: () -> Unit,
    onAbrirBusqueda: () -> Unit,
    onCerrarBusqueda: () -> Unit,
    onCambiarBusqueda: (String) -> Unit,
    onElegirCategoria: (String?) -> Unit,
    onAlternarSinPrecio: () -> Unit,
    onAlternarInactivos: () -> Unit,
) {
    var menuAbierto by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (estado.buscando) {
                        CampoBusqueda(estado.filtros.busqueda, onCambiarBusqueda)
                    } else {
                        Text(stringResource(R.string.pestana_platos))
                    }
                },
                navigationIcon = {
                    if (estado.buscando) {
                        IconButton(onClick = onCerrarBusqueda) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cerrar_busqueda))
                        }
                    }
                },
                actions = {
                    if (estado.buscando) {
                        if (estado.filtros.busqueda.isNotEmpty()) {
                            IconButton(onClick = { onCambiarBusqueda("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.borrar_busqueda))
                            }
                        }
                    } else {
                        IconButton(onClick = onAbrirBusqueda) {
                            Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.buscar))
                        }
                    }
                    IconButton(onClick = { menuAbierto = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
                    }
                    DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.platos_agregar_catalogo)) },
                            onClick = {
                                menuAbierto = false
                                onAgregarDesdeCatalogo()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.mostrar_inactivos)) },
                            trailingIcon = {
                                Switch(checked = estado.filtros.mostrarInactivos, onCheckedChange = { onAlternarInactivos() })
                            },
                            onClick = onAlternarInactivos,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevoPlato) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.plato_nuevo))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (!estado.hayPlatos) {
                EstadoVacio(
                    mensaje = stringResource(R.string.platos_vacio),
                    icono = Icons.Filled.RestaurantMenu,
                    textoBoton = stringResource(R.string.plato_nuevo),
                    onAccion = onNuevoPlato,
                )
                return@Column
            }
            FiltrosCategoria(estado.categorias, estado.filtros.categoria, onElegirCategoria)
            if (estado.cantidadSinPrecio > 0) {
                AvisoSinPrecio(estado.cantidadSinPrecio, estado.filtros.soloSinPrecio, onAlternarSinPrecio)
            }
            if (estado.platos.isEmpty()) {
                EstadoVacio(mensaje = stringResource(R.string.platos_sin_resultados), icono = Icons.Filled.Search)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(estado.platos, key = { it.id }) { plato ->
                        TarjetaPlato(plato, onClick = { onEditarPlato(plato.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoBusqueda(texto: String, onCambiar: (String) -> Unit) {
    val foco = remember { FocusRequester() }
    TextField(
        value = texto,
        onValueChange = onCambiar,
        placeholder = { Text(stringResource(R.string.platos_buscar)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(foco),
    )
    LaunchedEffect(Unit) { foco.requestFocus() }
}

@Composable
private fun FiltrosCategoria(categorias: List<String>, elegida: String?, onElegir: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "todas") {
            FilterChip(
                selected = elegida == null,
                onClick = { onElegir(null) },
                label = { Text(stringResource(R.string.platos_todas)) },
            )
        }
        items(categorias, key = { it }) { categoria ->
            FilterChip(
                selected = categoria == elegida,
                onClick = { onElegir(categoria) },
                label = { Text(categoria) },
            )
        }
    }
}

@Composable
private fun AvisoSinPrecio(cantidad: Int, activo: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = activo,
        onClick = onClick,
        leadingIcon = { Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
        label = { Text(pluralStringResource(R.plurals.platos_sin_precio, cantidad, cantidad)) },
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun TarjetaPlato(plato: PlatoEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (plato.activo) 1f else 0.5f),
    ) {
        FotoPlato(
            ruta = plato.fotoRuta,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        )
        Column(Modifier.padding(12.dp)) {
            Text(
                text = plato.nombre,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (plato.precioCentavos == 0L) {
                Text(
                    text = stringResource(R.string.sin_precio),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            } else {
                Text(text = Dinero.formatear(plato.precioCentavos), style = MaterialTheme.typography.titleLarge)
            }
            if (!plato.activo) {
                Text(
                    text = stringResource(R.string.inactivo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Foto del plato, o un ícono de plato si no tiene. */
@Composable
internal fun FotoPlato(ruta: String?, modifier: Modifier = Modifier) {
    if (ruta != null) {
        AsyncImage(
            model = File(ruta),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(48.dp),
            )
        }
    }
}
