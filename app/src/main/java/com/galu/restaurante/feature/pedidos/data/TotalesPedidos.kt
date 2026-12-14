package com.galu.restaurante.feature.pedidos.data

import java.time.LocalDate

/** Lo que cobró un empleado en pedidos (suma y cantidad de pedidos), ESPECIFICACION §5.8. */
data class CobradoPorEmpleado(val empleadoId: Long, val totalCentavos: Long, val cantidad: Int)

/** Cuántos pedidos llevó un empleado. */
data class LlevadosPorEmpleado(val empleadoId: Long, val cantidad: Int)

/** Lo cobrado en pedidos un día, según la fecha de cobro. */
data class CobradoPorDia(val fecha: LocalDate, val totalCentavos: Long, val cantidad: Int)

/** Suma y cantidad de pedidos cobrados. */
data class TotalCobrado(val totalCentavos: Long, val cantidad: Int)

/** Cantidad de pedidos en cada estado pendiente (un pedido puede contar en varios). */
data class PendientesPedidos(val porEntregar: Int, val vajillaPorRecoger: Int, val porCobrar: Int)

/** Lo que debe un cliente: la suma de sus pedidos sin cobrar. */
data class DeudaCliente(val clienteId: Long, val totalCentavos: Long)
