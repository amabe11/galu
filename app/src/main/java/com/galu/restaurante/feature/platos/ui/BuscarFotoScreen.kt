package com.galu.restaurante.feature.platos.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.galu.restaurante.R
import com.galu.restaurante.feature.platos.data.FotoSugerida

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuscarFotoScreen(
    onVolver: () -> Unit,
    onUsarFoto: (String, String?) -> Boolean,
    viewModel: BuscarFotoViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val previa = estado.previa
    val cerrar = if (previa == null) onVolver else viewModel::descartarPrevia
    val foco = LocalFocusManager.current
    val buscar = {
        foco.clearFocus()
        viewModel.buscar()
    }
    BackHandler(enabled = previa != null, onBack = cerrar)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.foto_buscar_internet)) },
            navigationIcon = {
                IconButton(onClick = cerrar) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                }
            },
        )
    }) { espacio ->
        val contenido = Modifier.fillMaxSize().padding(espacio).padding(horizontal = 16.dp)
        if (previa != null) {
            VistaPrevia(
                previa,
                estado.incluirDescripcion,
                viewModel::elegirDescripcion,
                onUsar = { if (viewModel.entregarFoto(onUsarFoto)) onVolver() },
                modifier = contenido,
            )
        } else {
            Column(contenido, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = viewModel::cambiarConsulta,
                    label = { Text(stringResource(R.string.foto_internet_consulta)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { buscar() }),
                    trailingIcon = {
                        IconButton(onClick = buscar, enabled = estado.consulta.isNotBlank()) {
                            Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.foto_internet_buscar))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (estado.buscando || estado.descargando) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                estado.error?.let { error ->
                    Text(
                        if (error == R.string.foto_internet_sin_resultados) stringResource(error, estado.consultaEjecutada)
                        else stringResource(error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(estado.resultados, key = { it.clave }) { sugerencia ->
                        TarjetaFoto(sugerencia, !estado.descargando) { viewModel.elegir(sugerencia) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaFoto(foto: FotoSugerida, habilitada: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(enabled = habilitada, onClick = onClick)) {
        AsyncImage(
            model = foto.miniatura.toString(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
        )
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(foto.titulo, style = MaterialTheme.typography.titleSmall)
            foto.descripcion?.let {
                Text(it, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun VistaPrevia(
    previa: VistaPreviaFoto,
    incluirDescripcion: Boolean,
    onIncluirDescripcion: (Boolean) -> Unit,
    onUsar: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FotoPlato(previa.ruta, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        Text(previa.sugerencia.titulo, style = MaterialTheme.typography.titleLarge)
        previa.descripcion?.let { descripcion ->
            Row(
                Modifier.fillMaxWidth().toggleable(incluirDescripcion, role = Role.Checkbox, onValueChange = onIncluirDescripcion),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = incluirDescripcion, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                Text(stringResource(R.string.foto_internet_usar_descripcion))
            }
            Text(descripcion, style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = onUsar, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.foto_internet_usar))
        }
        TextButton(onClick = {
            val clave = Uri.encode(previa.sugerencia.clave.replace(' ', '_'))
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://es.wikipedia.org/wiki/$clave")))
            } catch (_: ActivityNotFoundException) {
                android.widget.Toast.makeText(context, R.string.foto_internet_sin_navegador, android.widget.Toast.LENGTH_SHORT).show()
            }
        }) {
            Text(stringResource(R.string.foto_internet_fuente))
        }
    }
}
