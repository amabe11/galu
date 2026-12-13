package com.galu.restaurante.feature.personal.data

import androidx.room.Embedded

/** Pago con el nombre del empleado, para la lista de Gastos › Sueldos. */
data class PagoDetalle(
    @Embedded val pago: PagoEmpleadoEntity,
    val empleadoNombre: String,
)
