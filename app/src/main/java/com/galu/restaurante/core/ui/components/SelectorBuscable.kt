package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Textos

/**
 * Campo para elegir una opción de una lista, escribiendo para filtrarla (sin distinguir
 * mayúsculas ni tildes). Si se pasa [onCrear], ofrece «Crear «texto»» cuando no hay una
 * opción con ese mismo nombre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectorBuscable(
    opciones: List<T>,
    seleccionado: T?,
    onSeleccionar: (T) -> Unit,
    textoDe: (T) -> String,
    etiqueta: String,
    modifier: Modifier = Modifier,
    onCrear: ((String) -> Unit)? = null,
    error: String? = null,
) {
    val textoSeleccionado = seleccionado?.let(textoDe) ?: ""
    var texto by rememberSaveable(textoSeleccionado) { mutableStateOf(textoSeleccionado) }
    var expandido by remember { mutableStateOf(false) }

    // Mientras el texto sea el de la opción elegida, se muestran todas las opciones.
    val busqueda = if (texto == textoSeleccionado) "" else texto
    val filtradas = opciones.filter { Textos.contiene(textoDe(it), busqueda) }
    val puedeCrear = onCrear != null && busqueda.isNotBlank() &&
        opciones.none { Textos.iguales(textoDe(it), busqueda) }

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = texto,
            onValueChange = {
                texto = it
                expandido = true
            },
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(
            expanded = expandido,
            onDismissRequest = {
                expandido = false
                texto = textoSeleccionado
            },
        ) {
            filtradas.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(textoDe(opcion)) },
                    onClick = {
                        texto = textoDe(opcion)
                        expandido = false
                        onSeleccionar(opcion)
                    },
                )
            }
            if (puedeCrear) {
                val nuevo = busqueda.trim()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.crear_opcion, nuevo)) },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = {
                        expandido = false
                        onCrear(nuevo)
                    },
                )
            }
            if (filtradas.isEmpty() && !puedeCrear) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sin_resultados)) },
                    onClick = {},
                    enabled = false,
                )
            }
        }
    }
}
