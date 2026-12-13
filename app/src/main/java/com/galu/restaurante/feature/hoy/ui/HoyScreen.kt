package com.galu.restaurante.feature.hoy.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.EstadoVacio

/** Panel del día. Se completa en la Fase 6. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoyScreen(onAbrirAjustes: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pestana_hoy)) },
                actions = {
                    IconButton(onClick = onAbrirAjustes) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.abrir_ajustes))
                    }
                },
            )
        },
    ) { padding ->
        EstadoVacio(stringResource(R.string.disponible_en_fase, 6), Modifier.padding(padding))
    }
}
