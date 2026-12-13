package com.galu.restaurante.feature.personal.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

/** Pago a un empleado (ESPECIFICACION §4.2, tabla `pagos_empleado`). */
@Entity(
    tableName = "pagos_empleado",
    foreignKeys = [
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empleadoId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("fecha"),
        Index(value = ["empleadoId", "periodo"]),
    ],
)
data class PagoEmpleadoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empleadoId: Long,
    /** Día en que se pagó. */
    val fecha: LocalDate,
    val montoCentavos: Long,
    val tipo: TipoPago,
    /** Mes al que corresponde el pago. */
    val periodo: YearMonth,
    val nota: String? = null,
)
