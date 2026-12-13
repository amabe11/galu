package com.galu.restaurante.feature.insumos.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Insumo que se compra (ESPECIFICACION §4.2, tabla `insumos`). */
@Entity(
    tableName = "insumos",
    foreignKeys = [
        ForeignKey(
            entity = UnidadMedidaEntity::class,
            parentColumns = ["id"],
            childColumns = ["unidadPreferidaId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["nombre"], unique = true),
        Index("unidadPreferidaId"),
    ],
)
data class InsumoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val categoria: String? = null,
    val unidadPreferidaId: Long? = null,
    val activo: Boolean = true,
    val nota: String? = null,
)
