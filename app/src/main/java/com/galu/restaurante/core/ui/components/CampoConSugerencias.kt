package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import com.galu.restaurante.core.domain.Textos

/** Cuántas sugerencias se muestran como máximo. */
private const val MAXIMO_SUGERENCIAS = 6

/**
 * Variante de [SelectorBuscable] para texto libre (proveedor, categoría): lo que se escribe
 * queda como valor, y mientras se escribe aparecen las [sugerencias] que coinciden (sin
 * distinguir mayúsculas ni tildes) para elegir una con un toque.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoConSugerencias(
    texto: String,
    onCambio: (String) -> Unit,
    sugerencias: List<String>,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
) {
    var expandido by remember { mutableStateOf(false) }
    // El campo guarda también la posición del cursor. Si el texto cambia desde afuera (al cargar
    // el formulario o al elegir una sugerencia), el cursor queda al final del texto nuevo.
    var valor by remember { mutableStateOf(alFinal(texto)) }
    LaunchedEffect(texto) { if (valor.text != texto) valor = alFinal(texto) }
    val filtradas = sugerencias
        .filter { Textos.contiene(it, texto) && !Textos.iguales(it, texto) }
        .take(MAXIMO_SUGERENCIAS)

    ExposedDropdownMenuBox(
        expanded = expandido && filtradas.isNotEmpty(),
        onExpandedChange = { expandido = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = { nuevo ->
                valor = nuevo
                if (nuevo.text != texto) {
                    onCambio(nuevo.text)
                    expandido = true
                }
            },
            label = { Text(etiqueta) },
            isError = error != null,
            supportingText = (error ?: ayuda)?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(
            expanded = expandido && filtradas.isNotEmpty(),
            onDismissRequest = { expandido = false },
        ) {
            filtradas.forEach { sugerencia ->
                DropdownMenuItem(
                    text = { Text(sugerencia) },
                    onClick = {
                        valor = alFinal(sugerencia)
                        onCambio(sugerencia)
                        expandido = false
                    },
                )
            }
        }
    }
}

private fun alFinal(texto: String) = TextFieldValue(texto, TextRange(texto.length))
