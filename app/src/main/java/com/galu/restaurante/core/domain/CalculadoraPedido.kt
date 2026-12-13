package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity

/** Estados de un pedido (ESPECIFICACION §5.6). Se calculan y no se guardan; puede tener varios. */
enum class EstadoPedido { POR_ENTREGAR, VAJILLA_POR_RECOGER, POR_COBRAR }

/** Cálculos de los pedidos de afuera (ESPECIFICACION §5.6). */
object CalculadoraPedido {

    fun subtotal(precioUnitarioCentavos: Long, cantidad: Int): Long = precioUnitarioCentavos * cantidad

    /** Suma de precio × cantidad de los ítems. */
    fun totalItems(items: List<PedidoItemEntity>): Long =
        items.sumOf { subtotal(it.precioUnitarioCentavos, it.cantidad) }

    /**
     * Total del pedido: la suma de los ítems o, en un pedido rápido (sin ítems), el total escrito
     * a mano. Nulo si es un pedido rápido sin total.
     */
    fun total(items: List<PedidoItemEntity>, totalManualCentavos: Long?): Long? =
        if (items.isEmpty()) totalManualCentavos else totalItems(items)

    /** Cuántos platos lleva el pedido (la suma de las cantidades). */
    fun cantidadPlatos(items: List<PedidoItemEntity>): Int = items.sumOf { it.cantidad }

    /** Lo cobrado menos el total: positivo si se cobró de más, negativo si de menos. */
    fun diferencia(cobradoCentavos: Long, totalCentavos: Long): Long = cobradoCentavos - totalCentavos

    fun estados(pedido: PedidoExternoEntity): Set<EstadoPedido> = buildSet {
        if (pedido.horaEntrega == null) add(EstadoPedido.POR_ENTREGAR)
        if (pedido.llevaVajilla && pedido.fechaRecojo == null) add(EstadoPedido.VAJILLA_POR_RECOGER)
        if (pedido.montoCobradoCentavos == null) add(EstadoPedido.POR_COBRAR)
    }

    /** Sin nada pendiente: entregado, con la vajilla recogida (si llevaba) y cobrado. */
    fun completo(pedido: PedidoExternoEntity): Boolean = estados(pedido).isEmpty()
}
