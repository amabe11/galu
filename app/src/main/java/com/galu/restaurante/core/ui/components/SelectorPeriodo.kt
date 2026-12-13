package com.galu.restaurante.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.domain.Periodo
import com.galu.restaurante.core.ui.LocalClock
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * «◀ etiqueta ▶ 📅» para moverse por días, semanas o meses. No deja pasar más allá del
 * periodo actual, salvo los [maxDiasFuturos] permitidos (Pedidos usa 7).
 * Siempre entrega el primer día del periodo elegido.
 */
@Composable
fun SelectorPeriodo(
    fecha: LocalDate,
    modo: ModoPeriodo,
    onFechaChange: (LocalDate) -> Unit,
    primerDiaSemana: DayOfWeek,
    modifier: Modifier = Modifier,
    maxDiasFuturos: Int = 0,
) {
    val hoy = LocalDate.now(LocalClock.current)
    var calendarioAbierto by rememberSaveable { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onFechaChange(Periodo.mover(fecha, modo, -1, primerDiaSemana)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.periodo_anterior))
        }
        Text(
            text = Periodo.etiqueta(fecha, modo, hoy, primerDiaSemana),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = { onFechaChange(Periodo.mover(fecha, modo, 1, primerDiaSemana)) },
            enabled = Periodo.puedeAvanzar(fecha, modo, hoy, primerDiaSemana, maxDiasFuturos),
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.periodo_siguiente))
        }
        IconButton(onClick = { calendarioAbierto = true }) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = stringResource(R.string.elegir_fecha))
        }
    }
    if (calendarioAbierto) {
        DialogoFecha(
            fechaInicial = fecha,
            maxDiasFuturos = maxDiasFuturos,
            onAceptar = {
                calendarioAbierto = false
                onFechaChange(Periodo.inicio(it, modo, primerDiaSemana))
            },
            onCancelar = { calendarioAbierto = false },
        )
    }
}
