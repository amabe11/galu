package com.galu.restaurante.feature.finanzas.ui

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
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.MenuBorrar

/** Registrar o editar el cierre de un día: todo lo vendido, incluidos los pedidos de afuera. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CierreDiaScreen(
    onVolver: () -> Unit,
    viewModel: CierreDiaViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.editando) R.string.cierre_editar else R.string.cierre_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = { if (estado.editando) MenuBorrar(onBorrar = viewModel::pedirBorrar) },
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
                etiqueta = stringResource(R.string.cierre_fecha),
                error = estado.errorFecha?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Column {
                CampoDinero(
                    texto = estado.montoTexto,
                    onCambio = { texto, _ -> viewModel.cambiarMonto(texto) },
                    etiqueta = stringResource(R.string.cierre_monto),
                    error = estado.errorMonto?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Ayuda(stringResource(R.string.cierre_monto_ayuda))
            }
            Nota(
                icono = Icons.Filled.DeliveryDining,
                texto = stringResource(
                    R.string.cierre_pedidos_dia,
                    Dinero.formatear(estado.cobradoPedidosCentavos),
                    estado.pedidosCobrados,
                ),
                fondo = MaterialTheme.colorScheme.secondaryContainer,
                contenido = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (estado.avisoMenorQuePedidos) {
                Nota(
                    icono = Icons.Filled.Warning,
                    texto = stringResource(R.string.cierre_aviso_menor),
                    fondo = MaterialTheme.colorScheme.errorContainer,
                    contenido = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Column {
                OutlinedTextField(
                    value = estado.nota,
                    onValueChange = viewModel::cambiarNota,
                    label = { Text(stringResource(R.string.cierre_nota)) },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Ayuda(stringResource(R.string.cierre_nota_ayuda))
            }
        }
    }

    if (estado.confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.cierre_borrar_titulo),
            mensaje = stringResource(R.string.cierre_borrar_mensaje, Fechas.formatoCorto(estado.fecha)),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrado,
            onCancelar = viewModel::cancelarBorrado,
            peligroso = true,
        )
    }
}

@Composable
private fun Ayuda(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 4.dp),
    )
}

@Composable
private fun Nota(icono: ImageVector, texto: String, fondo: Color, contenido: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = fondo, contentColor = contenido),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Icon(icono, contentDescription = null)
            Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
        }
    }
}
