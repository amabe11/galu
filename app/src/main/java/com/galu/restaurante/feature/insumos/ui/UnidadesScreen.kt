package com.galu.restaurante.feature.insumos.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.ALFA_INACTIVO
import com.galu.restaurante.core.ui.components.EstadoVacio

/** Unidades de medida con su tipo y equivalencia («1 qq = 46 kg»). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnidadesScreen(
    onVolver: () -> Unit,
    onNuevaUnidad: () -> Unit,
    onEditarUnidad: (Long) -> Unit,
    viewModel: UnidadesViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.unidades_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = { MenuInactivos(estado.mostrarInactivos, viewModel::cambiarMostrarInactivos) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevaUnidad) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.unidades_agregar))
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                estado.cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                estado.filas.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(R.string.unidades_vacio),
                    icono = Icons.Filled.Straighten,
                    textoBoton = stringResource(R.string.unidades_agregar),
                    onAccion = onNuevaUnidad,
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(estado.filas, key = { it.id }) { fila ->
                        val tipo = stringResource(fila.tipo)
                        ListItem(
                            headlineContent = { Text(fila.titulo) },
                            supportingContent = { Text(listOfNotNull(tipo, fila.equivalencia).joinToString(" · ")) },
                            modifier = Modifier
                                .clickable { onEditarUnidad(fila.id) }
                                .alpha(if (fila.activo) 1f else ALFA_INACTIVO),
                        )
                    }
                }
            }
        }
    }
}
