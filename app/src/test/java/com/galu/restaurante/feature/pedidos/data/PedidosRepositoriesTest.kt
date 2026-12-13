package com.galu.restaurante.feature.pedidos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.item
import com.galu.restaurante.prueba.plato
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class PedidosRepositoriesTest {
    private lateinit var db: AppDatabase
    private lateinit var pedidos: PedidosRepository
    private lateinit var clientes: ClientesRepository

    private val dia1 = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
        pedidos = PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo)
        clientes = ClientesRepository(db.clienteDao())
    }

    @After
    fun cerrar() = db.close()

    private fun pedidoNuevo(clienteId: Long, totalManual: Long = 0) = PedidoExternoEntity(
        fecha = dia1,
        clienteId = clienteId,
        totalCentavos = totalManual,
        creadoEn = 0,
        actualizadoEn = 0,
    )

    @Test
    fun guardar_calculaElTotalConLosItems() = runTest {
        val silpancho = db.plato("Silpancho", 2_500)
        val sopa = db.plato("Sopa de maní", 1_200)
        val id = pedidos.guardar(
            pedidoNuevo(db.cliente("Notaría López"), totalManual = 1),
            listOf(item(silpancho, "Silpancho", 2_500, 2), item(sopa, "Sopa de maní", 1_200, 1)),
        )
        val guardado = pedidos.obtener(id)!!
        assertEquals(6_200L, guardado.pedido.totalCentavos)
        assertEquals(relojFijo.millis(), guardado.pedido.creadoEn)
        assertEquals(2, guardado.items.size)
    }

    @Test
    fun precioHistorico_cambiarElPlatoNoCambiaElPedido() = runTest {
        val silpanchoId = db.plato("Silpancho", 2_500)
        val id = pedidos.guardar(pedidoNuevo(db.cliente("Notaría López")), listOf(item(silpanchoId, "Silpancho", 2_500, 2)))

        val plato = db.platoDao().obtenerPorId(silpanchoId)!!
        db.platoDao().actualizar(plato.copy(nombre = "Silpancho especial", precioCentavos = 3_000))

        val guardado = pedidos.obtener(id)!!
        assertEquals("Silpancho", guardado.items[0].nombrePlato)
        assertEquals(2_500L, guardado.items[0].precioUnitarioCentavos)
        assertEquals(5_000L, guardado.pedido.totalCentavos)
    }

    @Test
    fun guardar_platoSinPrecio_puedeGuardarElPrecioDelPlato() = runTest {
        val chairo = db.plato("Chairo", 0)
        pedidos.guardar(
            pedidoNuevo(db.cliente("Notaría López")),
            listOf(item(chairo, "Chairo", 1_500, 1)),
            preciosDePlatos = mapOf(chairo to 1_500L),
        )
        assertEquals(1_500L, db.platoDao().obtenerPorId(chairo)!!.precioCentavos)
    }

    @Test
    fun guardar_limpiaElCobroYElRecojoIncompletos() = runTest {
        val pedro = db.empleado("Pedro")
        val id = pedidos.guardar(
            pedidoNuevo(db.cliente("Tienda Rosa"), totalManual = 4_000).copy(
                llevaVajilla = false,
                recogidoPorId = pedro,
                fechaRecojo = dia1,
                cobradoPorId = pedro,
                direccionEntrega = "   ",
            ),
            emptyList(),
        )
        val p = pedidos.obtener(id)!!.pedido
        assertNull(p.recogidoPorId)
        assertNull(p.fechaRecojo)
        assertNull(p.cobradoPorId)
        assertNull(p.direccionEntrega)
        assertEquals(4_000L, p.totalCentavos)
    }

    @Test(expected = IllegalArgumentException::class)
    fun guardar_pedidoRapidoSinTotal_falla() = runTest {
        pedidos.guardar(pedidoNuevo(db.cliente("Tienda Rosa")), emptyList())
    }

    @Test
    fun accionesRapidas_entregadoRecogidoConCobro() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val id = pedidos.guardar(pedidoNuevo(db.cliente("Notaría López"), totalManual = 6_200), emptyList())

        pedidos.marcarEntregado(id, juan, LocalTime.of(12, 45))
        pedidos.marcarRecogido(id, maria, dia1, LocalTime.of(15, 10), CobroAlRecoger(6_200, MetodoPago.EFECTIVO))

        val p = pedidos.obtener(id)!!.pedido
        assertEquals(juan, p.entregadoPorId)
        assertEquals(LocalTime.of(12, 45), p.horaEntrega)
        assertEquals(maria, p.recogidoPorId)
        assertEquals(maria, p.cobradoPorId)
        assertEquals(dia1, p.fechaCobro)
        assertEquals(6_200L, p.montoCobradoCentavos)
        assertEquals(MetodoPago.EFECTIVO, p.metodoPago)
    }

    @Test
    fun registrarCobro_otroDia() = runTest {
        val ana = db.empleado("Ana")
        val id = pedidos.guardar(pedidoNuevo(db.cliente("Tienda Rosa"), totalManual = 4_000), emptyList())
        pedidos.registrarCobro(id, 4_000, MetodoPago.QR, ana, dia1.plusDays(1))

        val p = pedidos.obtener(id)!!.pedido
        assertEquals(dia1.plusDays(1), p.fechaCobro)
        assertEquals(ana, p.cobradoPorId)
        assertEquals(MetodoPago.QR, p.metodoPago)
    }

    @Test
    fun borrarYDeshacer_vuelveConSusItemsYLosMismosIds() = runTest {
        val silpancho = db.plato("Silpancho", 2_500)
        val sopa = db.plato("Sopa de maní", 1_200)
        val id = pedidos.guardar(
            pedidoNuevo(db.cliente("Notaría López")),
            listOf(item(silpancho, "Silpancho", 2_500, 2), item(sopa, "Sopa de maní", 1_200, 1)),
        )
        val antes = pedidos.obtener(id)!!

        val borrado = pedidos.borrar(id)!!
        assertNull(pedidos.obtener(id))
        assertTrue(pedidos.restaurar(borrado))

        val despues = pedidos.obtener(id)!!
        assertEquals(antes.pedido, despues.pedido)
        assertEquals(antes.items, despues.items)
    }

    @Test
    fun platoEnUnPedido_soloSePuedeDesactivar() = runTest {
        val silpancho = db.plato("Silpancho", 2_500)
        pedidos.guardar(pedidoNuevo(db.cliente("Notaría López")), listOf(item(silpancho, "Silpancho", 2_500, 1)))
        val platos = PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo)

        assertEquals(ResultadoBorrado.TieneHistorial, platos.borrar(silpancho))
        assertNotNull(db.platoDao().obtenerPorId(silpancho))
    }

    @Test
    fun clientes_nombreUnicoYBorrarSoloSinPedidos() = runTest {
        assertTrue(clientes.guardar(ClienteEntity(nombre = "  Tienda Rosa ")) is ResultadoGuardado.Guardado)
        assertEquals(ResultadoGuardado.NombreRepetido, clientes.guardar(ClienteEntity(nombre = "TIENDA ROSA")))
        val tienda = clientes.observar(false).first().single()
        assertEquals("Tienda Rosa", tienda.nombre)

        pedidos.guardar(pedidoNuevo(tienda.id, totalManual = 4_000), emptyList())
        assertEquals(ResultadoBorrado.TieneHistorial, clientes.borrar(tienda.id))
        clientes.desactivar(tienda.id)
        assertFalse(clientes.obtener(tienda.id)!!.activo)
        assertEquals(mapOf(tienda.id to 4_000L), clientes.deudas().first())

        val sinPedidos = db.cliente("Doña Juana")
        assertEquals(ResultadoBorrado.Borrado, clientes.borrar(sinPedidos))
        assertNull(clientes.obtener(sinPedidos))
    }

    @Test
    fun crearRapido_reusaUnClienteDesactivado() = runTest {
        val viejo = db.cliente("Tienda Rosa", activo = false)
        val cliente = clientes.crearRapido("tienda rosa")
        assertEquals(viejo, cliente.id)
        assertTrue(clientes.obtener(viejo)!!.activo)

        val nuevo = clientes.crearRapido(" Notaría López ")
        assertEquals("Notaría López", nuevo.nombre)
        assertNotNull(clientes.obtener(nuevo.id))
    }
}
