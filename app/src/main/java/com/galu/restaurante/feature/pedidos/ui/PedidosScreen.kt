package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.EstadoVacio

/** Pedidos de afuera. Se completa en la Fase 5. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_pedidos)) }) }) { padding ->
        EstadoVacio(stringResource(R.string.disponible_en_fase, 5), Modifier.padding(padding))
    }
}
