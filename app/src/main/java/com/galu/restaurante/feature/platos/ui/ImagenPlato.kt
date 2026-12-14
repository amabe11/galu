package com.galu.restaurante.feature.platos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.compose.rememberConstraintsSizeResolver
import coil3.request.ImageRequest

@Composable
internal fun ImagenPlato(modelo: Any, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tamano = rememberConstraintsSizeResolver()
    val solicitud = remember(context, modelo, tamano) {
        ImageRequest.Builder(context).data(modelo).size(tamano).build()
    }
    AsyncImage(
        model = solicitud,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.then(tamano),
    )
}
