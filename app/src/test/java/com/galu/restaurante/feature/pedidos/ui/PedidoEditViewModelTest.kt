package com.galu.restaurante.feature.pedidos.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.ClientesRepository
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.item
import com.galu.restaurante.prueba.pedido
import com.galu.restaurante.prueba.plato
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class PedidoEditViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var pedidos: PedidosRepository
    private lateinit var mensajes: Mensajes

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026 a las 12:00. */
    private val hoy = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
        pedidos = PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo)
        mensajes = Mensajes()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(id: Long? = null, fecha: LocalDate? = null, empleadoId: Long? = null): PedidoEditViewModel {
        val argumentos = buildMap {
            if (id != null) put("id", id)
            if (fecha != null) put("fecha", fecha.toEpochDay())
            if (empleadoId != null) put("empleadoId", empleadoId)
        }
        val vm = PedidoEditViewModel(
            SavedStateHandle(argumentos),
            pedidos,
            ClientesRepository(db.clienteDao()),
            EmpleadosRepository(db.empleadoDao()),
            AsistenciaRepository(db.asistenciaDao()),
            PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo),
            mensajes,
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    /** Pedido A del escenario (ESPECIFICACION §11), creado completo desde el formulario. */
    @Test
    fun pedidoA_completo() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val silpancho = db.platoDao().obtenerPorId(db.plato("Silpancho", 2_500))!!
        val sopa = db.platoDao().obtenerPorId(db.plato("Sopa de maní", 1_200))!!
        val notaria = db.clienteDao().obtenerPorId(db.cliente("Notaría López", direccion = "Calle Sucre 123"))!!

        val vm = viewModel()
        assertEquals(hoy, vm.uiState.value.fecha)
        assertEquals(LocalTime.of(12, 0), vm.uiState.value.hora)
        assertTrue(vm.uiState.value.llevaVajilla)

        vm.elegirCliente(notaria)
        vm.agregarPlato(silpancho)
        vm.agregarPlato(silpancho)
        vm.agregarPlato(sopa)
        val conPlatos = vm.uiState.first { it.items.size == 2 }
        assertEquals("Calle Sucre 123", conPlatos.direccion)
        assertEquals(listOf(2, 1), conPlatos.items.map { it.cantidad })
        assertEquals(6_200L, conPlatos.totalCentavos)

        vm.elegirLlevo(juan)
        vm.cambiarEntregado(true)
        vm.cambiarHoraEntrega(LocalTime.of(12, 45))
        vm.cambiarRecogido(true)
        vm.elegirRecogio(maria)
        vm.cambiarHoraRecojo(LocalTime.of(15, 10))
        vm.cambiarCobrado(true)
        val conCobro = vm.uiState.first { it.cobrado }
        assertEquals("62,00", conCobro.montoTexto)
        // Se propone que cobró quien recogió la vajilla.
        assertEquals(maria, conCobro.cobroId)
        vm.guardar()
        vm.uiState.first { it.terminado }

        val guardado = pedidos.observarPorFecha(hoy).first().single()
        val p = guardado.pedido
        assertEquals(6_200L, p.totalCentavos)
        assertEquals(juan, p.entregadoPorId)
        assertEquals(LocalTime.of(12, 45), p.horaEntrega)
        assertEquals(maria, p.recogidoPorId)
        assertEquals(hoy, p.fechaRecojo)
        assertEquals(LocalTime.of(15, 10), p.horaRecojo)
        assertEquals(6_200L, p.montoCobradoCentavos)
        assertEquals(maria, p.cobradoPorId)
        assertEquals(MetodoPago.EFECTIVO, p.metodoPago)
        assertEquals(hoy, p.fechaCobro)
        assertEquals(listOf("Silpancho", "Sopa de maní"), guardado.items.map { it.nombrePlato })
        assertEquals(R.string.guardado, mensajes.flujo.first().texto)
    }

    @Test
    fun cobro_proponeElDiaDelRecojo() = runTest {
        val maria = db.empleado("María")
        val ayer = hoy.minusDays(1)
        val vm = viewModel(fecha = ayer)
        vm.cambiarRecogido(true)
        vm.elegirRecogio(maria)
        vm.cambiarFechaRecojo(ayer)
        vm.cambiarCobrado(true)
        val estado = vm.uiState.first { it.cobrado }
        assertEquals(ayer, estado.fechaCobro)
        assertEquals(maria, estado.cobroId)
    }

    @Test
    fun pedidoRapido_pideElTotal() = runTest {
        val tienda = db.clienteDao().obtenerPorId(db.cliente("Tienda Rosa"))!!
        val vm = viewModel()
        vm.elegirCliente(tienda)
        vm.guardar()
        assertEquals(R.string.pedido_error_total, vm.uiState.first { it.errorTotal != null }.errorTotal)

        vm.cambiarTotalManual("40")
        vm.guardar()
        vm.uiState.first { it.terminado }
        val p = pedidos.observarPorFecha(hoy).first().single()
        assertEquals(4_000L, p.pedido.totalCentavos)
        assertTrue(p.items.isEmpty())
        assertNull(p.pedido.montoCobradoCentavos)
    }

    @Test
    fun sinCliente_yFechaMuyAdelante_sonErrores() = runTest {
        val vm = viewModel()
        vm.cambiarTotalManual("40")
        vm.cambiarFecha(hoy.plusDays(8))
        vm.guardar()
        val estado = vm.uiState.first { it.errorCliente != null }
        assertEquals(R.string.pedido_error_cliente, estado.errorCliente)
        assertEquals(R.string.pedido_error_fecha, estado.errorFecha)

        vm.cambiarFecha(hoy.plusDays(7))
        assertNull(vm.uiState.first { it.fecha == hoy.plusDays(7) }.errorFecha)
    }

    @Test
    fun platoSinPrecio_pideElPrecioYLoGuardaEnElPlato() = runTest {
        val chairo = db.platoDao().obtenerPorId(db.plato("Chairo", 0))!!
        val cliente = db.clienteDao().obtenerPorId(db.cliente("Tienda Rosa"))!!
        val vm = viewModel()
        vm.elegirCliente(cliente)
        vm.agregarPlato(chairo)
        val fila = vm.uiState.first { it.items.isNotEmpty() }.items.single()
        assertTrue(fila.platoSinPrecio)
        assertTrue(fila.guardarPrecioEnPlato)
        assertEquals("", fila.precioTexto)

        vm.guardar()
        assertEquals(R.string.pedido_error_precio, vm.uiState.first { it.items.single().errorPrecio != null }.items.single().errorPrecio)

        vm.cambiarPrecio(fila.clave, "15")
        vm.guardar()
        vm.uiState.first { it.terminado }
        assertEquals(1_500L, db.platoDao().obtenerPorId(chairo.id)!!.precioCentavos)
    }

    @Test
    fun editar_cargaElPedidoYReemplazaLosItems() = runTest {
        val maria = db.empleado("María")
        val silpancho = db.plato("Silpancho", 2_500)
        val sopa = db.plato("Sopa de maní", 1_200)
        val id = db.pedido(
            db.cliente("Notaría López"), hoy, 6_200,
            items = listOf(item(silpancho, "Silpancho", 2_500, 2), item(sopa, "Sopa de maní", 1_200, 1)),
            cobradoPorId = maria, montoCobradoCentavos = 6_000, fechaCobro = hoy,
        )

        val vm = viewModel(id = id)
        val estado = vm.uiState.value
        assertTrue(!estado.esNuevo)
        assertEquals("Notaría López", estado.cliente?.nombre)
        assertEquals(6_200L, estado.totalCentavos)
        assertTrue(estado.cobrado)
        assertEquals("60,00", estado.montoTexto)
        assertEquals(maria, estado.cobroId)

        vm.quitarItem(estado.items[1].clave)
        vm.cambiarCantidad(estado.items[0].clave, 1)
        vm.guardar()
        vm.uiState.first { it.terminado }
        val guardado = pedidos.obtener(id)!!
        assertEquals(7_500L, guardado.pedido.totalCentavos)
        assertEquals(listOf(3), guardado.items.map { it.cantidad })
    }

    @Test
    fun desdePersonal_traeFechaYEmpleadoConLosQueVinieronPrimero() = runTest {
        val ana = db.empleado("Ana")
        val juan = db.empleado("Juan")
        val ayer = hoy.minusDays(1)
        db.asistencia(juan, ayer, "08:00")

        val vm = viewModel(fecha = ayer, empleadoId = juan)
        val estado = vm.uiState.first { it.opcionesLlevo.size == 3 }
        assertEquals(ayer, estado.fecha)
        assertNull(estado.hora)
        assertEquals(juan, estado.llevoId)
        assertEquals(listOf(null, juan, ana), estado.opcionesLlevo.map { it.id })
    }

    @Test
    fun crearCliente_loCreaYLoElige() = runTest {
        val vm = viewModel()
        vm.crearCliente("Doña Juana")
        val estado = vm.uiState.first { it.cliente != null }
        assertEquals("Doña Juana", estado.cliente?.nombre)
        assertEquals(1, db.clienteDao().observar(false).first().size)
    }

    @Test
    fun borrar_conDeshacer() = runTest {
        val silpancho = db.plato("Silpancho", 2_500)
        val id = db.pedido(db.cliente("Notaría López"), hoy, 2_500, items = listOf(item(silpancho, "Silpancho", 2_500, 1)))

        val vm = viewModel(id = id)
        vm.pedirBorrar()
        vm.confirmarBorrado()
        vm.uiState.first { it.terminado }
        assertNull(pedidos.obtener(id))

        val mensaje = mensajes.flujo.first()
        assertEquals(R.string.pedido_borrado, mensaje.texto)
        assertEquals(listOf("Notaría López"), mensaje.argumentos)
        mensaje.accion!!.alTocar()
        assertEquals(1, pedidos.obtener(id)!!.items.size)
    }
}
