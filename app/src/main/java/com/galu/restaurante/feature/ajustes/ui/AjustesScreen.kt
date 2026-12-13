package com.galu.restaurante.feature.ajustes.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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

/** Ajustes de la app. Se completa en la Fase 6 (respaldo y CSV en la 7). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(onVolver: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ajustes_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
            )
        },
    ) { padding ->
        EstadoVacio(stringResource(R.string.disponible_en_fase, 6), Modifier.padding(padding))
    }
}
