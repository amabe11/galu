package com.galu.restaurante.feature.personal.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

/** Asistencia de un empleado en un día (ESPECIFICACION §4.2, tabla `asistencias`). */
@Entity(
    tableName = "asistencias",
    foreignKeys = [
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empleadoId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["empleadoId", "fecha"], unique = true),
        Index("fecha"),
    ],
)
data class AsistenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empleadoId: Long,
    val fecha: LocalDate,
    val horaEntrada: LocalTime? = null,
    val horaSalida: LocalTime? = null,
    val nota: String? = null,
)
