package com.galu.restaurante.feature.pedidos.data

import androidx.room.Embedded
import androidx.room.Relation

/** Pedido con su cliente y sus platos. */
data class PedidoConDetalle(
    @Embedded val pedido: PedidoExternoEntity,
    @Relation(parentColumn = "clienteId", entityColumn = "id")
    val cliente: ClienteEntity,
    @Relation(parentColumn = "id", entityColumn = "pedidoId")
    val items: List<PedidoItemEntity>,
)
