package com.galu.restaurante.feature.personal.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Empleado del restaurante (ESPECIFICACION §4.2, tabla `empleados`). */
@Entity(tableName = "empleados")
data class EmpleadoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String? = null,
    val cargo: String? = null,
    /** Sueldo mensual de referencia, opcional. */
    val sueldoMensualCentavos: Long? = null,
    val fechaIngreso: LocalDate? = null,
    val activo: Boolean = true,
    val nota: String? = null,
)
