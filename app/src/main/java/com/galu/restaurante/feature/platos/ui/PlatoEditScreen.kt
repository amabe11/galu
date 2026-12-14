package com.galu.restaurante.feature.platos.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.components.BarraGuardar
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.DialogoConfirmacion
import com.galu.restaurante.core.ui.components.FilaInterruptor
import com.galu.restaurante.core.ui.components.MenuBorrar
import com.galu.restaurante.core.ui.components.SelectorBuscable
import kotlinx.coroutines.launch
import java.io.IOException

/** Crear o editar un plato: foto, nombre, categoría, precio, descripción y si está activo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatoEditScreen(
    onVolver: () -> Unit,
    onBuscarFoto: (nombre: String, ofrecerDescripcion: Boolean) -> Unit,
    viewModel: PlatoEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val recursos = LocalResources.current
    val ventana = rememberCoroutineScope()

    LaunchedEffect(estado.terminado) { if (estado.terminado) onVolver() }
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let {
            avisos.showSnackbar(recursos.getString(it))
            viewModel.cerrarAviso()
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::fotoElegida)
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), viewModel::fotoDeCamara)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.esNuevo) R.string.plato_nuevo else R.string.plato_editar)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = { if (!estado.esNuevo) MenuBorrar(onBorrar = viewModel::pedirBorrar) },
            )
        },
        bottomBar = {
            BarraGuardar(
                onGuardar = viewModel::guardar,
                habilitado = !estado.cargando && !estado.guardando && !estado.procesandoFoto,
            )
        },
        snackbarHost = { SnackbarHost(avisos) },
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
            SeccionFoto(
                ruta = estado.fotoRuta,
                procesando = estado.procesandoFoto,
                onGaleria = {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onCamara = {
                    ventana.launch {
                        try {
                            camara.launch(viewModel.prepararCamara())
                        } catch (_: ActivityNotFoundException) {
                            viewModel.camaraNoDisponible()
                        } catch (_: IOException) {
                            viewModel.errorFoto()
                        }
                    }
                },
                onQuitar = viewModel::quitarFoto,
            )
            OutlinedButton(
                onClick = { onBuscarFoto(estado.nombre.trim(), estado.descripcion.isBlank()) },
                enabled = estado.nombre.isNotBlank() && !estado.guardando && !estado.procesandoFoto,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.foto_buscar_internet))
            }
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::cambiarNombre,
                label = { Text(stringResource(R.string.plato_nombre)) },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { { Text(stringResource(it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            SelectorBuscable(
                opciones = estado.categoriasSugeridas,
                seleccionado = estado.categoria.ifBlank { null },
                onSeleccionar = viewModel::cambiarCategoria,
                textoDe = { it },
                etiqueta = stringResource(R.string.plato_categoria),
                onCrear = viewModel::cambiarCategoria,
                error = estado.errorCategoria?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            CampoDinero(
                texto = estado.precioTexto,
                onCambio = { texto, _ -> viewModel.cambiarPrecio(texto) },
                etiqueta = stringResource(R.string.plato_precio),
                error = estado.errorPrecio?.let { stringResource(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = viewModel::cambiarDescripcion,
                label = { Text(stringResource(R.string.plato_descripcion)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FilaInterruptor(stringResource(R.string.activo), estado.activo, viewModel::cambiarActivo)
        }
    }

    when (estado.dialogo) {
        DialogoPlato.CONFIRMAR_BORRADO -> DialogoConfirmacion(
            titulo = stringResource(R.string.plato_borrar_titulo, estado.nombre),
            mensaje = stringResource(R.string.plato_borrar_mensaje),
            textoConfirmar = stringResource(R.string.borrar),
            onConfirmar = viewModel::confirmarBorrar,
            onCancelar = viewModel::cerrarDialogo,
            peligroso = true,
        )
        DialogoPlato.TIENE_HISTORIAL -> DialogoConfirmacion(
            titulo = stringResource(R.string.no_se_puede_borrar),
            mensaje = stringResource(R.string.plato_tiene_historial),
            textoConfirmar = stringResource(R.string.desactivar),
            onConfirmar = viewModel::desactivar,
            onCancelar = viewModel::cerrarDialogo,
        )
        null -> Unit
    }
}

private val BOTON_FOTO_RELLENO = PaddingValues(horizontal = 8.dp, vertical = 10.dp)

@Composable
private fun SeccionFoto(
    ruta: String?,
    procesando: Boolean,
    onGaleria: () -> Unit,
    onCamara: () -> Unit,
    onQuitar: () -> Unit,
) {
    Box(contentAlignment = Alignment.Center) {
        FotoPlato(
            ruta = ruta,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        )
        if (procesando) CircularProgressIndicator()
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (LocalDensity.current.fontScale >= 1.5f) 1 else 3,
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedButton(onClick = onGaleria, enabled = !procesando, contentPadding = BOTON_FOTO_RELLENO, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
            Text(stringResource(R.string.foto_galeria), Modifier.padding(start = 6.dp))
        }
        OutlinedButton(onClick = onCamara, enabled = !procesando, contentPadding = BOTON_FOTO_RELLENO, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.PhotoCamera, contentDescription = null)
            Text(stringResource(R.string.foto_camara), Modifier.padding(start = 6.dp))
        }
        OutlinedButton(onClick = onQuitar, enabled = ruta != null && !procesando, contentPadding = BOTON_FOTO_RELLENO, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.foto_quitar))
        }
    }
}
