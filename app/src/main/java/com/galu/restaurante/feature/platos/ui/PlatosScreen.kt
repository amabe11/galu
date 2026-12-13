package com.galu.restaurante.feature.platos.ui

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

/** Menú con fotos y precios. Se completa en la Fase 2. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatosScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.pestana_platos)) }) }) { padding ->
        EstadoVacio(stringResource(R.string.disponible_en_fase, 2), Modifier.padding(padding))
    }
}
