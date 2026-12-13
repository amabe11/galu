package com.galu.restaurante.feature.platos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.EstadoVacio

/**
 * Primer uso de Platos: elegir platos del catálogo boliviano (paso 1) y ponerles precio (paso 2).
 * Si [onVolver] no es nulo, se muestra la flecha para volver (cuando se abre desde el menú ⋮).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingPlatosScreen(
    onTerminado: () -> Unit,
    onVolver: (() -> Unit)? = null,
    viewModel: OnboardingPlatosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(estado.terminado) { if (estado.terminado) onTerminado() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (estado.paso == PasoPrimerUso.ELEGIR) R.string.primer_uso_titulo else R.string.primer_uso_precios_titulo,
                        ),
                    )
                },
                navigationIcon = {
                    when {
                        estado.paso == PasoPrimerUso.PRECIOS -> IconButton(onClick = viewModel::volverAElegir) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                        }
                        onVolver != null -> IconButton(onClick = onVolver) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!estado.cargando && estado.grupos.isNotEmpty()) {
                BarraAcciones(
                    estado = estado,
                    onOmitir = viewModel::omitir,
                    onSiguiente = viewModel::irAPrecios,
                    onGuardar = viewModel::guardar,
                )
            }
        },
    ) { padding ->
        when {
            estado.cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            estado.grupos.isEmpty() -> EstadoVacio(
                mensaje = stringResource(R.string.primer_uso_catalogo_completo),
                icono = Icons.Filled.CheckCircle,
                modifier = Modifier.padding(padding),
            )
            estado.paso == PasoPrimerUso.ELEGIR -> PasoElegir(
                estado = estado,
                onAlternar = viewModel::alternar,
                onElegirTodos = viewModel::elegirTodos,
                modifier = Modifier.padding(padding),
            )
            else -> PasoPrecios(
                estado = estado,
                onCambiarPrecio = viewModel::cambiarPrecio,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun PasoElegir(
    estado: OnboardingPlatosUiState,
    onAlternar: (String) -> Unit,
    onElegirTodos: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "explicacion") {
            Text(
                text = stringResource(R.string.primer_uso_explicacion),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
        estado.grupos.forEach { grupo ->
            val elegidosDelGrupo = grupo.platos.count { it.nombre in estado.elegidos }
            val marca = when (elegidosDelGrupo) {
                0 -> ToggleableState.Off
                grupo.platos.size -> ToggleableState.On
                else -> ToggleableState.Indeterminate
            }
            item(key = "categoria_${grupo.categoria}") {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onElegirTodos(grupo.categoria, marca != ToggleableState.On) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(grupo.categoria, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.primer_uso_elegir_todos),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    TriStateCheckbox(
                        state = marca,
                        onClick = { onElegirTodos(grupo.categoria, marca != ToggleableState.On) },
                    )
                }
            }
            items(grupo.platos, key = { "plato_${it.nombre}" }) { plato ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAlternar(plato.nombre) }
                        .padding(start = 32.dp, end = 16.dp),
                ) {
                    Text(plato.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Checkbox(checked = plato.nombre in estado.elegidos, onCheckedChange = { onAlternar(plato.nombre) })
                }
            }
        }
    }
}

@Composable
private fun PasoPrecios(
    estado: OnboardingPlatosUiState,
    onCambiarPrecio: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val platos = estado.platosElegidos
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "explicacion") {
            Text(
                text = stringResource(R.string.primer_uso_precios_explicacion),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(platos, key = { it.nombre }) { plato ->
            CampoDinero(
                texto = estado.precios[plato.nombre].orEmpty(),
                onCambio = { texto, _ -> onCambiarPrecio(plato.nombre, texto) },
                etiqueta = plato.nombre,
                imeAction = if (plato == platos.last()) ImeAction.Done else ImeAction.Next,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BarraAcciones(
    estado: OnboardingPlatosUiState,
    onOmitir: () -> Unit,
    onSiguiente: () -> Unit,
    onGuardar: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
        ) {
            val modificador = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
            if (estado.paso == PasoPrimerUso.ELEGIR) {
                OutlinedButton(onClick = onOmitir, modifier = modificador) {
                    Text(stringResource(R.string.omitir))
                }
                Button(onClick = onSiguiente, enabled = estado.elegidos.isNotEmpty(), modifier = modificador) {
                    Text(pluralStringResource(R.plurals.primer_uso_siguiente, estado.elegidos.size, estado.elegidos.size))
                }
            } else {
                Button(
                    onClick = onGuardar,
                    enabled = !estado.guardando && !estado.hayPreciosInvalidos,
                    modifier = modificador,
                ) {
                    Text(stringResource(R.string.guardar))
                }
            }
        }
    }
}
