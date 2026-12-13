package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.ui.LocalClock
import java.time.LocalDate

private const val MILLIS_POR_DIA = 86_400_000L

/**
 * Campo de fecha que abre el calendario de Material 3.
 * [maxDiasFuturos] = 0 no deja elegir fechas futuras; 7 deja elegir hasta una semana adelante.
 * Para una fecha opcional, [fecha] puede ser nula y [onQuitar] agrega «Quitar fecha» al calendario.
 */
@Composable
fun CampoFecha(
    fecha: LocalDate?,
    onFechaChange: (LocalDate) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    maxDiasFuturos: Int = 0,
    error: String? = null,
    onQuitar: (() -> Unit)? = null,
) {
    val clock = LocalClock.current
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = fecha?.let(Fechas::formatoCorto) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            placeholder = { Text(stringResource(R.string.sin_fecha)) },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = stringResource(R.string.elegir_fecha)) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        // Capa transparente para que todo el campo abra el calendario.
        Box(
            Modifier
                .matchParentSize()
                .clickable { abierto = true },
        )
    }
    if (abierto) {
        DialogoFecha(
            fechaInicial = fecha ?: LocalDate.now(clock),
            maxDiasFuturos = maxDiasFuturos,
            onAceptar = {
                abierto = false
                onFechaChange(it)
            },
            onCancelar = { abierto = false },
            onQuitar = if (onQuitar != null && fecha != null) {
                {
                    abierto = false
                    onQuitar()
                }
            } else {
                null
            },
        )
    }
}

/** Diálogo de calendario. Lo usan [CampoFecha] y `SelectorPeriodo`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DialogoFecha(
    fechaInicial: LocalDate,
    maxDiasFuturos: Int,
    onAceptar: (LocalDate) -> Unit,
    onCancelar: () -> Unit,
    onQuitar: (() -> Unit)? = null,
) {
    val clock = LocalClock.current
    val limite = remember(clock, maxDiasFuturos) { LocalDate.now(clock).plusDays(maxDiasFuturos.toLong()) }
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = fechaInicial.toEpochDay() * MILLIS_POR_DIA,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                Math.floorDiv(utcTimeMillis, MILLIS_POR_DIA) <= limite.toEpochDay()

            override fun isSelectableYear(year: Int) = year <= limite.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onCancelar,
        confirmButton = {
            TextButton(
                onClick = {
                    estado.selectedDateMillis?.let { onAceptar(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_POR_DIA))) }
                },
                enabled = estado.selectedDateMillis != null,
            ) { Text(stringResource(R.string.aceptar)) }
        },
        dismissButton = {
            if (onQuitar != null) TextButton(onClick = onQuitar) { Text(stringResource(R.string.quitar_fecha)) }
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
        },
    ) {
        DatePicker(state = estado)
    }
}
