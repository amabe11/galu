package com.galu.restaurante.feature.insumos.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Compra de un insumo (ESPECIFICACION §4.2, tabla `compras_insumo`). */
@Entity(
    tableName = "compras_insumo",
    foreignKeys = [
        ForeignKey(
            entity = InsumoEntity::class,
            parentColumns = ["id"],
            childColumns = ["insumoId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = UnidadMedidaEntity::class,
            parentColumns = ["id"],
            childColumns = ["unidadId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("fecha"), Index("insumoId"), Index("unidadId")],
)
data class CompraInsumoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val insumoId: Long,
    val fecha: LocalDate,
    val cantidad: Double,
    val unidadId: Long,
    val precioTotalCentavos: Long,
    val proveedor: String? = null,
    val nota: String? = null,
    val creadoEn: Long,
    val actualizadoEn: Long,
)
