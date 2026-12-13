package com.galu.restaurante.feature.personal.data

import androidx.room.Embedded

/** Asistencia con el nombre y el cargo del empleado, para la lista del día. */
data class AsistenciaDetalle(
    @Embedded val asistencia: AsistenciaEntity,
    val empleadoNombre: String,
    val empleadoCargo: String?,
)
