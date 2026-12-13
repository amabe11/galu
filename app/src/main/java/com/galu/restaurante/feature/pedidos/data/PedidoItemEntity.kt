package com.galu.restaurante.feature.pedidos.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.galu.restaurante.feature.platos.data.PlatoEntity

/**
 * Plato dentro de un pedido (ESPECIFICACION §4.2, tabla `pedido_items`).
 * Guarda una copia del nombre y del precio al momento del pedido.
 */
@Entity(
    tableName = "pedido_items",
    foreignKeys = [
        ForeignKey(
            entity = PedidoExternoEntity::class,
            parentColumns = ["id"],
            childColumns = ["pedidoId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlatoEntity::class,
            parentColumns = ["id"],
            childColumns = ["platoId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("pedidoId"), Index("platoId")],
)
data class PedidoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pedidoId: Long,
    val platoId: Long,
    val nombrePlato: String,
    val precioUnitarioCentavos: Long,
    val cantidad: Int,
)
