package com.galu.restaurante.feature.pedidos.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pedido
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
class PedidosViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var pedidos: PedidosRepository
    private val atajos = Atajos()

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026 a las 12:00. */
    private val hoy = LocalDate.of(2026, 12, 7)
    private val ayer = hoy.minusDays(1)

    @Before
    fun crear() {
        db = baseEnMemoria()
        pedidos = PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo)
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(empleadoId: Long? = null, fecha: LocalDate? = null): PedidosViewModel {
        val argumentos = buildMap {
            if (empleadoId != null) put("empleadoId", empleadoId)
            if (fecha != null) put("fecha", fecha.toEpochDay())
        }
        val vm = PedidosViewModel(
            SavedStateHandle(argumentos),
            pedidos,
            EmpleadosRepository(db.empleadoDao()),
            AsistenciaRepository(db.asistenciaDao()),
            atajos,
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun filtros_delDiaYPendientesDeTodasLasFechas() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val a = db.pedido(
            db.cliente("Notaría López"), hoy, 6_200,
            entregadoPorId = juan, horaEntrega = "12:45", recogidoPorId = maria, fechaRecojo = hoy,
            cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = hoy,
        )
        val b = db.pedido(db.cliente("Tienda Rosa"), ayer, 4_000, horaEntrega = "13:00", fechaRecojo = ayer)

        val vm = viewModel()
        assertEquals(listOf(a), vm.uiState.value.tarjetas.map { it.id })
        assertTrue(vm.uiState.value.tarjetas.single().estados.isEmpty())
        assertNull(vm.uiState.value.tarjetas.single().dia)

        vm.elegirFiltro(FiltroPedidos.POR_COBRAR)
        val porCobrar = vm.uiState.first { it.filtro == FiltroPedidos.POR_COBRAR }.tarjetas
        assertEquals(listOf(b), porCobrar.map { it.id })
        assertEquals("06/12", porCobrar.single().dia)
        assertEquals(0, porCobrar.single().cantidadPlatos)

        vm.elegirFiltro(FiltroPedidos.VAJILLA)
        assertTrue(vm.uiState.first { it.filtro == FiltroPedidos.VAJILLA }.tarjetas.isEmpty())
        assertNull(vm.fechaParaNuevo)
    }

    @Test
    fun entregado_sugiereAlUltimoQueLlevoYGuarda() = runTest {
        val juan = db.empleado("Juan")
        val cliente = db.cliente("Notaría López")
        db.pedido(cliente, hoy, 6_200, entregadoPorId = juan, horaEntrega = "11:30")
        val nuevo = db.pedido(cliente, hoy, 2_500)

        val vm = viewModel()
        vm.abrirEntregado(nuevo)
        val dialogo = vm.uiState.first { it.dialogo != null }.dialogo as DialogoPedido.Entregado
        assertEquals(juan, dialogo.empleadoId)
        assertEquals(LocalTime.of(12, 0), dialogo.hora)

        vm.cambiarHora(LocalTime.of(12, 45))
        vm.confirmarDialogo()
        val guardado = pedidos.observarPorId(nuevo).first { it?.pedido?.horaEntrega != null }!!.pedido
        assertEquals(LocalTime.of(12, 45), guardado.horaEntrega)
        assertEquals(juan, guardado.entregadoPorId)
    }

    @Test
    fun recogido_conTambienSeCobro_cobraQuienRecogio() = runTest {
        val pedro = db.empleado("Pedro")
        val ana = db.empleado("Ana")
        db.asistencia(pedro, hoy, "09:00")
        val b = db.pedido(db.cliente("Tienda Rosa"), hoy, 4_000, entregadoPorId = pedro, horaEntrega = "13:00")

        val vm = viewModel()
        vm.abrirRecogido(b)
        val estado = vm.uiState.first { it.dialogo != null && it.opcionesEmpleado.isNotEmpty() }
        val dialogo = estado.dialogo as DialogoPedido.Recogido
        assertTrue(dialogo.tambienCobrado)
        assertEquals("40,00", dialogo.montoTexto)
        assertEquals(MetodoPago.EFECTIVO, dialogo.metodo)
        // Primero «Sin indicar», después los que vinieron hoy y al final los demás.
        assertEquals(listOf(null, pedro, ana), estado.opcionesEmpleado.map { it.id })

        vm.elegirEmpleado(pedro)
        vm.confirmarDialogo()
        val guardado = pedidos.observarPorId(b).first { it?.pedido?.fechaRecojo != null }!!.pedido
        assertEquals(pedro, guardado.recogidoPorId)
        assertEquals(pedro, guardado.cobradoPorId)
        assertEquals(hoy, guardado.fechaCobro)
        assertEquals(4_000L, guardado.montoCobradoCentavos)
    }

    @Test
    fun cobrado_validaElMontoYGuardaOtroDia() = runTest {
        val ana = db.empleado("Ana")
        val b = db.pedido(db.cliente("Tienda Rosa"), ayer, 4_000, horaEntrega = "13:00", fechaRecojo = ayer)

        val vm = viewModel()
        vm.abrirCobrado(b)
        vm.uiState.first { it.dialogo != null }
        vm.cambiarMonto("")
        vm.confirmarDialogo()
        val conError = vm.uiState.first { (it.dialogo as? DialogoPedido.Cobrado)?.errorMonto != null }
        assertEquals(R.string.pedido_error_monto, (conError.dialogo as DialogoPedido.Cobrado).errorMonto)

        vm.cambiarMonto("40")
        vm.elegirMetodo(MetodoPago.QR)
        vm.elegirEmpleado(ana)
        vm.confirmarDialogo()
        val guardado = pedidos.observarPorId(b).first { it?.pedido?.montoCobradoCentavos != null }!!.pedido
        assertEquals(MetodoPago.QR, guardado.metodoPago)
        assertEquals(ana, guardado.cobradoPorId)
        // Se cobra hoy (día 2 del pedido): cuenta para hoy, no para el día del pedido.
        assertEquals(hoy, guardado.fechaCobro)
    }

    @Test
    fun filtroDeEmpleado_soloSusPedidosDeEseDia() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val cliente = db.cliente("Notaría López")
        val a = db.pedido(cliente, hoy, 6_200, entregadoPorId = juan, cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = hoy)
        db.pedido(cliente, hoy, 2_500, entregadoPorId = juan)

        val vm = viewModel(empleadoId = maria, fecha = hoy)
        val estado = vm.uiState.first { it.empleadoNombre != null }
        assertEquals("María", estado.empleadoNombre)
        assertEquals(listOf(a), estado.tarjetas.map { it.id })
        assertEquals("María", estado.tarjetas.single().cobro)
        assertEquals("Juan", estado.tarjetas.single().llevo)
        assertEquals(hoy, vm.fechaParaNuevo)
        assertEquals(maria, vm.empleadoDelFiltro)
    }

    /** Desde Hoy, «Por cobrar 1» abre la pestaña Pedidos con ese filtro, y el pedido se consume. */
    @Test
    fun atajoDeHoy_aplicaElFiltro() = runTest {
        val vm = viewModel()
        atajos.abrirPedidos(EstadoPedido.POR_COBRAR)
        vm.uiState.first { it.filtro == FiltroPedidos.POR_COBRAR }
        assertNull(atajos.filtroPedidosPendiente.value)
    }
}
