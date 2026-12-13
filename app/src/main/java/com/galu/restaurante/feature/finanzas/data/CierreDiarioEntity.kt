package com.galu.restaurante.feature.finanzas.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Cierre del día (ESPECIFICACION §4.2, tabla `cierres_diarios`). Su monto son los ingresos
 * del día y ya incluye lo cobrado en los pedidos de afuera.
 */
@Entity(
    tableName = "cierres_diarios",
    indices = [Index(value = ["fecha"], unique = true)],
)
data class CierreDiarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: LocalDate,
    val montoTotalCentavos: Long,
    val nota: String? = null,
    val creadoEn: Long,
    val actualizadoEn: Long,
)
