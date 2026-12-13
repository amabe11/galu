package com.galu.restaurante.core.data

import java.time.LocalDate

/** Suma de montos de un día. La usan las compras y, desde la Fase 6, los resúmenes. */
data class TotalPorDia(val fecha: LocalDate, val totalCentavos: Long)
