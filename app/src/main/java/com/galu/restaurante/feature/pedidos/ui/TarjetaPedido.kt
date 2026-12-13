package com.galu.restaurante.feature.pedidos.ui

import com.galu.restaurante.core.domain.CalculadoraPedido
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoConDetalle
import java.time.LocalDate

/** Un pedido en una lista: cliente, platos, total, estados y quién lo llevó, recogió y cobró. */
data class TarjetaPedido(
    val id: Long,
    val fecha: LocalDate,
    /** «07/12», solo cuando la lista mezcla días (pendientes o pedidos de un cliente). */
    val dia: String?,
    val hora: String?,
    val cliente: String,
    val direccion: String?,
    /** 0 = pedido rápido (sin platos). */
    val cantidadPlatos: Int,
    val totalCentavos: Long,
    val estados: Set<EstadoPedido>,
    val llevo: String?,
    val recogio: String?,
    val cobradoCentavos: Long?,
    val metodo: MetodoPago?,
    val cobro: String?,
)

/**
 * Arma la tarjeta; [nombres] son los nombres de los empleados por id (también los inactivos).
 * Con [hoy] se muestra también la fecha del pedido (en listas que mezclan días).
 */
internal fun tarjetaPedidoDe(
    detalle: PedidoConDetalle,
    nombres: Map<Long, String>,
    hoy: LocalDate? = null,
): TarjetaPedido {
    val p = detalle.pedido
    return TarjetaPedido(
        id = p.id,
        fecha = p.fecha,
        dia = hoy?.let { Fechas.formatoDiaMes(p.fecha, it) },
        hora = p.horaPedido?.let(Horas::formatearHora),
        cliente = detalle.cliente.nombre,
        direccion = p.direccionEntrega ?: direccionDe(detalle.cliente.direccion, detalle.cliente.referencia),
        cantidadPlatos = CalculadoraPedido.cantidadPlatos(detalle.items),
        totalCentavos = p.totalCentavos,
        estados = CalculadoraPedido.estados(p),
        llevo = p.entregadoPorId?.let(nombres::get),
        recogio = p.recogidoPorId?.let(nombres::get),
        cobradoCentavos = p.montoCobradoCentavos,
        metodo = p.metodoPago,
        cobro = p.cobradoPorId?.let(nombres::get),
    )
}

/** «Calle Sucre 123, 2º piso»: la dirección y la referencia del cliente, si tiene. */
internal fun direccionDe(direccion: String?, referencia: String?): String? =
    listOfNotNull(direccion, referencia).filter { it.isNotBlank() }.joinToString(", ").ifEmpty { null }
