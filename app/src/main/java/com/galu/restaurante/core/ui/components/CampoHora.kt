package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.ui.LocalClock
import java.time.LocalTime

/** Campo de hora (24 h) que abre un reloj de Material 3, con un botón «Ahora». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(
    hora: LocalTime?,
    onHoraChange: (LocalTime) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    val clock = LocalClock.current
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = hora?.let(Horas::formatearHora) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            placeholder = { Text(stringResource(R.string.sin_hora)) },
            trailingIcon = { Icon(Icons.Filled.Schedule, contentDescription = stringResource(R.string.elegir_hora)) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable { abierto = true },
        )
    }
    if (abierto) {
        val inicial = hora ?: LocalTime.now(clock)
        val estado = rememberTimePickerState(
            initialHour = inicial.hour,
            initialMinute = inicial.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { abierto = false },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    abierto = false
                    onHoraChange(LocalTime.of(estado.hour, estado.minute))
                }) { Text(stringResource(R.string.aceptar)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    abierto = false
                    val ahora = LocalTime.now(clock)
                    onHoraChange(LocalTime.of(ahora.hour, ahora.minute))
                }) { Text(stringResource(R.string.ahora)) }
                TextButton(onClick = { abierto = false }) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
}
