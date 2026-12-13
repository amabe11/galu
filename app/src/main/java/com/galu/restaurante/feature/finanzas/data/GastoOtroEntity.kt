package com.galu.restaurante.feature.finanzas.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Gasto que no es insumo ni sueldo (ESPECIFICACION §4.2, tabla `gastos_otros`). */
@Entity(tableName = "gastos_otros", indices = [Index("fecha")])
data class GastoOtroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: LocalDate,
    val categoria: CategoriaGasto,
    val descripcion: String,
    val montoCentavos: Long,
    val nota: String? = null,
)
