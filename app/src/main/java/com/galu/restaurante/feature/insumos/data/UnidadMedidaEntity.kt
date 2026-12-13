package com.galu.restaurante.feature.insumos.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Unidad de medida para las compras (ESPECIFICACION §4.2, tabla `unidades_medida`). */
@Entity(
    tableName = "unidades_medida",
    indices = [
        Index(value = ["nombre"], unique = true),
        Index(value = ["abreviatura"], unique = true),
    ],
)
data class UnidadMedidaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val abreviatura: String,
    val tipo: TipoUnidad,
    /** Unidades base que tiene 1 de esta unidad. Nulo si el tipo es OTRO. */
    val factorABase: Double?,
    val predefinida: Boolean = false,
    val activo: Boolean = true,
)
