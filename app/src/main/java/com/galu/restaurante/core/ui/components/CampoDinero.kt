package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero

/**
 * Campo para escribir un monto en bolivianos, con teclado decimal y prefijo «Bs».
 * Cada cambio entrega el texto y su valor en centavos (`null` si está vacío o no es válido).
 * [error] reemplaza al mensaje de monto no válido (por ejemplo, «El monto es obligatorio»).
 */
@Composable
fun CampoDinero(
    texto: String,
    onCambio: (texto: String, centavos: Long?) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Done,
) {
    val noValido = texto.isNotBlank() && Dinero.parsear(texto) == null
    val mensaje = error ?: if (noValido) stringResource(R.string.monto_no_valido) else null
    OutlinedTextField(
        value = texto,
        onValueChange = { nuevo -> onCambio(nuevo, Dinero.parsear(nuevo)) },
        label = { Text(etiqueta) },
        prefix = { Text(stringResource(R.string.moneda_prefijo) + " ") },
        isError = mensaje != null,
        supportingText = mensaje?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        modifier = modifier,
    )
}
