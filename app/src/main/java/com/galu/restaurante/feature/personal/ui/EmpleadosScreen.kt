package com.galu.restaurante.feature.personal.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.ALFA_INACTIVO
import com.galu.restaurante.core.ui.components.EstadoVacio
import com.galu.restaurante.core.ui.components.FilaInterruptor

/** Espacio al final de la lista para que el botón flotante no tape al último empleado. */
private val ESPACIO_FAB = 88.dp

/** Personal › Empleados: lista con cargo y teléfono, y el interruptor «Mostrar inactivos». */
@Composable
fun EmpleadosScreen(
    onNuevoEmpleado: () -> Unit,
    onAbrirEmpleado: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EmpleadosViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            FilaInterruptor(
                texto = stringResource(R.string.mostrar_inactivos),
                activo = estado.mostrarInactivos,
                onCambio = viewModel::cambiarMostrarInactivos,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            HorizontalDivider()
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                estado.filas.isEmpty() -> EstadoVacio(
                    mensaje = stringResource(R.string.empleados_vacio),
                    icono = Icons.Filled.Badge,
                    textoBoton = stringResource(R.string.empleados_agregar),
                    onAccion = onNuevoEmpleado,
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = ESPACIO_FAB)) {
                    items(estado.filas, key = { it.id }) { fila ->
                        ListItem(
                            headlineContent = { Text(fila.nombre) },
                            supportingContent = listOfNotNull(fila.cargo, fila.telefono)
                                .takeIf { it.isNotEmpty() }
                                ?.let { partes -> { Text(partes.joinToString(" · ")) } },
                            trailingContent = fila.telefono?.let { telefono ->
                                {
                                    IconButton(onClick = { llamar(context, telefono) }) {
                                        Icon(
                                            Icons.Filled.Call,
                                            contentDescription = stringResource(R.string.empleado_llamar, fila.nombre),
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .clickable { onAbrirEmpleado(fila.id) }
                                .alpha(if (fila.activo) 1f else ALFA_INACTIVO),
                        )
                    }
                }
            }
        }
        if (!estado.cargando && estado.filas.isNotEmpty()) {
            FloatingActionButton(
                onClick = onNuevoEmpleado,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.empleado_nuevo)) }
        }
    }
}

/** Abre el marcador del teléfono con el número escrito; no hace falta ningún permiso. */
private fun llamar(context: Context, telefono: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", telefono, null))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Un celular sin marcador (por ejemplo, una tablet): no se hace nada.
    }
}
