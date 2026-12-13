package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CalculadoraPedidoTest {

    private val dia1 = LocalDate.of(2026, 12, 7)

    private fun item(precio: Long, cantidad: Int) =
        PedidoItemEntity(pedidoId = 1, platoId = 1, nombrePlato = "Plato", precioUnitarioCentavos = precio, cantidad = cantidad)

    private fun pedido(
        llevaVajilla: Boolean = true,
        horaEntrega: LocalTime? = null,
        fechaRecojo: LocalDate? = null,
        cobrado: Long? = null,
    ) = PedidoExternoEntity(
        fecha = dia1,
        clienteId = 1,
        llevaVajilla = llevaVajilla,
        horaEntrega = horaEntrega,
        fechaRecojo = fechaRecojo,
        totalCentavos = 6_200,
        montoCobradoCentavos = cobrado,
        fechaCobro = cobrado?.let { dia1 },
        metodoPago = cobrado?.let { MetodoPago.EFECTIVO },
        creadoEn = 0,
        actualizadoEn = 0,
    )

    @Test
    fun total_sumaPrecioPorCantidad() {
        // 2 Silpancho a Bs 25 + 1 Sopa de maní a Bs 12 = Bs 62.
        val items = listOf(item(2_500, 2), item(1_200, 1))
        assertEquals(6_200L, CalculadoraPedido.totalItems(items))
        assertEquals(6_200L, CalculadoraPedido.total(items, totalManualCentavos = 9_999))
        assertEquals(3, CalculadoraPedido.cantidadPlatos(items))
    }

    @Test
    fun pedidoRapido_usaElTotalManual() {
        assertEquals(4_000L, CalculadoraPedido.total(emptyList(), 4_000))
        assertNull(CalculadoraPedido.total(emptyList(), null))
    }

    @Test
    fun diferencia_entreCobradoYTotal() {
        assertEquals(-200L, CalculadoraPedido.diferencia(6_000, 6_200))
        assertEquals(300L, CalculadoraPedido.diferencia(6_500, 6_200))
        assertEquals(0L, CalculadoraPedido.diferencia(6_200, 6_200))
    }

    @Test
    fun estados_pedidoNuevo_tieneLosTresPendientes() {
        assertEquals(
            setOf(EstadoPedido.POR_ENTREGAR, EstadoPedido.VAJILLA_POR_RECOGER, EstadoPedido.POR_COBRAR),
            CalculadoraPedido.estados(pedido()),
        )
    }

    @Test
    fun estados_entregadoYRecogido_quedaPorCobrar() {
        val p = pedido(horaEntrega = LocalTime.of(13, 0), fechaRecojo = dia1)
        assertEquals(setOf(EstadoPedido.POR_COBRAR), CalculadoraPedido.estados(p))
        assertFalse(CalculadoraPedido.completo(p))
    }

    @Test
    fun estados_sinVajilla_nuncaQuedaPorRecoger() {
        val p = pedido(llevaVajilla = false, horaEntrega = LocalTime.of(12, 45))
        assertEquals(setOf(EstadoPedido.POR_COBRAR), CalculadoraPedido.estados(p))
        assertTrue(CalculadoraPedido.completo(p.copy(montoCobradoCentavos = 6_200)))
    }

    @Test
    fun estados_todoHecho_esCompleto() {
        val p = pedido(horaEntrega = LocalTime.of(12, 45), fechaRecojo = dia1, cobrado = 6_200)
        assertTrue(CalculadoraPedido.estados(p).isEmpty())
        assertTrue(CalculadoraPedido.completo(p))
    }
}
