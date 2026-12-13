package com.galu.restaurante.feature.pedidos.data

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.item
import com.galu.restaurante.prueba.pedido
import com.galu.restaurante.prueba.plato
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class PedidoDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: PedidoDao

    private val dia1 = LocalDate.of(2026, 12, 7)
    private val dia2 = dia1.plusDays(1)

    @Before
    fun crear() {
        db = baseEnMemoria()
        dao = db.pedidoDao()
    }

    @After
    fun cerrar() = db.close()

    /** Pedidos A y B del escenario (ESPECIFICACION §11), sin cobrar el B. */
    private suspend fun escenario(): Escenario {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val pedro = db.empleado("Pedro")
        val silpancho = db.plato("Silpancho", 2_500)
        val sopa = db.plato("Sopa de maní", 1_200)
        val notaria = db.cliente("Notaría López")
        val tienda = db.cliente("Tienda Rosa")
        val a = db.pedido(
            notaria, dia1, 6_200,
            items = listOf(item(silpancho, "Silpancho", 2_500, 2), item(sopa, "Sopa de maní", 1_200, 1)),
            entregadoPorId = juan, horaEntrega = "12:45",
            recogidoPorId = maria, fechaRecojo = dia1,
            cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = dia1,
        )
        val b = db.pedido(
            tienda, dia1, 4_000,
            entregadoPorId = pedro, horaEntrega = "13:00",
            recogidoPorId = pedro, fechaRecojo = dia1,
        )
        return Escenario(juan, maria, pedro, notaria, tienda, a, b)
    }

    private data class Escenario(
        val juan: Long,
        val maria: Long,
        val pedro: Long,
        val notaria: Long,
        val tienda: Long,
        val a: Long,
        val b: Long,
    )

    @Test
    fun observarPorFecha_traeClienteEItems() = runTest {
        val e = escenario()
        val pedidos = dao.observarPorFecha(dia1).first()
        assertEquals(listOf(e.a, e.b), pedidos.map { it.pedido.id })
        assertEquals("Notaría López", pedidos[0].cliente.nombre)
        assertEquals(listOf("Silpancho", "Sopa de maní"), pedidos[0].items.map { it.nombrePlato })
        assertTrue(pedidos[1].items.isEmpty())
        assertTrue(dao.observarPorFecha(dia2).first().isEmpty())
    }

    @Test
    fun cobradoPorEmpleadoEnFecha_mariaCobro6200() = runTest {
        val e = escenario()
        assertEquals(listOf(CobradoPorEmpleado(e.maria, 6_200, 1)), dao.cobradoPorEmpleadoEnFecha(dia1).first())
        assertEquals(
            setOf(LlevadosPorEmpleado(e.juan, 1), LlevadosPorEmpleado(e.pedro, 1)),
            dao.llevadosPorEmpleadoEnFecha(dia1).first().toSet(),
        )
    }

    @Test
    fun cobradoEnFecha_usaFechaDeCobroYNoFechaDelPedido() = runTest {
        val e = escenario()
        val ana = db.empleado("Ana")
        // El pedido B (del día 1) se cobra el día 2 por QR.
        val b = dao.obtenerPorId(e.b)!!
        dao.actualizar(b.copy(montoCobradoCentavos = 4_000, cobradoPorId = ana, fechaCobro = dia2, metodoPago = MetodoPago.QR))

        assertEquals(TotalCobrado(6_200, 1), dao.cobradoEnFecha(dia1).first())
        assertEquals(TotalCobrado(4_000, 1), dao.cobradoEnFecha(dia2).first())
        assertEquals(TotalCobrado(0, 0), dao.cobradoEnFecha(dia2.plusDays(1)).first())
        assertEquals(
            listOf(CobradoPorDia(dia1, 6_200, 1), CobradoPorDia(dia2, 4_000, 1)),
            dao.cobradoPorDiaEntre(dia1, dia2.plusDays(5)).first(),
        )
        assertEquals(listOf(CobradoPorDia(dia2, 4_000, 1)), dao.cobradoDeEmpleadoEntre(ana, dia1, dia2).first())
        assertEquals(listOf(CobradoPorEmpleado(ana, 4_000, 1)), dao.cobradoPorEmpleadoEnFecha(dia2).first())
    }

    @Test
    fun observarPendientes_traePedidosDeDiasAnteriores() = runTest {
        val e = escenario()
        val nuevo = db.pedido(e.notaria, dia2, 2_500)
        val sinVajilla = db.pedido(
            e.notaria, dia2, 2_500, llevaVajilla = false,
            horaEntrega = "12:00", montoCobradoCentavos = 2_500, fechaCobro = dia2,
        )

        // A está completo; B (día 1) sigue por cobrar; el nuevo tiene todo pendiente.
        val pendientes = dao.observarPendientes().first().map { it.pedido.id }
        assertEquals(listOf(e.b, nuevo), pendientes)
        assertTrue(sinVajilla !in pendientes)
    }

    @Test
    fun observarDeEmpleadoEnFecha_llevoRecogioOCobro() = runTest {
        val e = escenario()
        assertEquals(listOf(e.a), dao.observarDeEmpleadoEnFecha(e.juan, dia1).first().map { it.pedido.id })
        assertEquals(listOf(e.a), dao.observarDeEmpleadoEnFecha(e.maria, dia1).first().map { it.pedido.id })
        assertEquals(listOf(e.b), dao.observarDeEmpleadoEnFecha(e.pedro, dia1).first().map { it.pedido.id })
        assertTrue(dao.observarDeEmpleadoEnFecha(e.juan, dia2).first().isEmpty())
    }

    @Test
    fun deudaDe_sumaLosPedidosSinCobrar() = runTest {
        val e = escenario()
        val clientes = db.clienteDao()
        assertEquals(0L, clientes.deudaDe(e.notaria).first())
        assertEquals(4_000L, clientes.deudaDe(e.tienda).first())
        assertEquals(listOf(DeudaCliente(e.tienda, 4_000)), clientes.deudasPorCliente().first())

        val b = dao.obtenerPorId(e.b)!!
        dao.actualizar(b.copy(montoCobradoCentavos = 4_000, fechaCobro = dia2, metodoPago = MetodoPago.QR))
        assertEquals(0L, clientes.deudaDe(e.tienda).first())
        assertTrue(clientes.deudasPorCliente().first().isEmpty())
    }

    @Test
    fun actualizarConItems_reemplazaLosItems() = runTest {
        val e = escenario()
        val silpancho = db.platoDao().observar(true).first().first { it.nombre == "Silpancho" }.id
        val a = dao.obtenerPorId(e.a)!!
        dao.actualizarConItems(a.copy(totalCentavos = 2_500), listOf(item(silpancho, "Silpancho", 2_500, 1)))

        val detalle = dao.obtenerConDetalle(e.a)!!
        assertEquals(1, detalle.items.size)
        assertEquals(1, detalle.items[0].cantidad)
        assertEquals(1, db.platoDao().contarUsosEnPedidos(silpancho))
    }

    @Test
    fun borrar_borraLosItemsEnCascada() = runTest {
        val e = escenario()
        dao.borrar(dao.obtenerPorId(e.a)!!)
        assertNull(dao.obtenerConDetalle(e.a))
        val silpancho = db.platoDao().observar(true).first().first { it.nombre == "Silpancho" }.id
        assertEquals(0, db.platoDao().contarUsosEnPedidos(silpancho))
        assertEquals(1, db.clienteDao().contarPedidos(e.tienda))
        assertEquals(0, db.clienteDao().contarPedidos(e.notaria))
    }

    @Test
    fun ultimoQueLlevo_elDeLaHoraDeEntregaMasTarde() = runTest {
        val e = escenario()
        assertEquals(e.pedro, dao.ultimoQueLlevo(dia1))
        assertNull(dao.ultimoQueLlevo(dia2))
    }
}
