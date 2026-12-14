package com.galu.restaurante.feature.finanzas.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.finanzas.data.CierresRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cierre
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pedido
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class CierreDiaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var cierres: CierresRepository
    private lateinit var mensajes: Mensajes

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026 a las 12:00. */
    private val hoy = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
        cierres = CierresRepository(db.cierreDiarioDao(), relojFijo)
        mensajes = Mensajes()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(fecha: LocalDate = hoy): CierreDiaViewModel {
        val vm = CierreDiaViewModel(
            SavedStateHandle(mapOf("fecha" to fecha.toEpochDay())),
            cierres,
            PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo),
            mensajes,
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun avisoMenorQuePedidos_reglas() {
        assertTrue(avisoMenorQuePedidos(5_000, 6_200))
        assertFalse(avisoMenorQuePedidos(6_200, 6_200))
        assertFalse(avisoMenorQuePedidos(150_000, 6_200))
        assertFalse("sin monto escrito no se avisa", avisoMenorQuePedidos(null, 6_200))
        assertFalse(avisoMenorQuePedidos(0, 0))
    }

    /** Pedido A del escenario: Bs 62 cobrados el día 1. Un cierre de Bs 50 avisa; uno de Bs 1.500 no. */
    @Test
    fun aviso_seActivaCuandoElCierreEsMenorQueLoCobrado() = runTest {
        val maria = db.empleado("María")
        db.pedido(db.cliente("Notaría López"), hoy, 6_200, cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = hoy)
        val vm = viewModel()
        val inicial = vm.uiState.first { it.pedidosCobrados == 1 }
        assertEquals(6_200L, inicial.cobradoPedidosCentavos)
        assertFalse(inicial.avisoMenorQuePedidos)

        vm.cambiarMonto("50")
        assertTrue(vm.uiState.first { it.montoTexto == "50" }.avisoMenorQuePedidos)
        vm.cambiarMonto("1.500")
        assertFalse(vm.uiState.first { it.montoTexto == "1.500" }.avisoMenorQuePedidos)

        // El aviso no impide guardar.
        vm.cambiarMonto("50")
        vm.guardar()
        vm.uiState.first { it.terminado }
        assertEquals(5_000L, cierres.obtenerPorFecha(hoy)!!.montoTotalCentavos)
    }

    @Test
    fun cierreDeCero_conNota() = runTest {
        val vm = viewModel()
        assertFalse(vm.uiState.value.editando)
        vm.cambiarMonto("0")
        vm.cambiarNota("No se abrió")
        vm.guardar()
        vm.uiState.first { it.terminado }

        val guardado = cierres.obtenerPorFecha(hoy)!!
        assertEquals(0L, guardado.montoTotalCentavos)
        assertEquals("No se abrió", guardado.nota)
        assertEquals(R.string.guardado, mensajes.flujo.first().texto)
    }

    @Test
    fun sinMonto_muestraError() = runTest {
        val vm = viewModel()
        vm.guardar()
        assertEquals(R.string.cierre_error_monto, vm.uiState.first { it.errorMonto != null }.errorMonto)
        assertNull(cierres.obtenerPorFecha(hoy))
    }

    @Test
    fun fechaFutura_muestraError() = runTest {
        val vm = viewModel()
        vm.cambiarFecha(hoy.plusDays(1))
        vm.cambiarMonto("100")
        vm.guardar()
        assertEquals(R.string.cierre_error_fecha, vm.uiState.first { it.errorFecha != null }.errorFecha)
    }

    /** Si el día ya tiene cierre se edita; al cambiar a otro día con cierre se carga ese, sin duplicar. */
    @Test
    fun diaConCierre_seEditaSinDuplicar() = runTest {
        val ayer = hoy.minusDays(1)
        db.cierre(hoy, 150_000)
        db.cierre(ayer, 90_000, nota = "Feriado")

        val vm = viewModel()
        val editando = vm.uiState.first { it.montoTexto.isNotEmpty() }
        assertTrue(editando.editando)
        assertEquals("1.500,00", editando.montoTexto)

        vm.cambiarFecha(ayer)
        val otro = vm.uiState.first { it.fecha == ayer && it.montoTexto == "900,00" }
        assertEquals("Feriado", otro.nota)

        vm.cambiarMonto("950")
        vm.guardar()
        vm.uiState.first { it.terminado }
        assertEquals(95_000L, cierres.obtenerPorFecha(ayer)!!.montoTotalCentavos)
        assertEquals(150_000L, cierres.obtenerPorFecha(hoy)!!.montoTotalCentavos)
        assertEquals(2, db.cierreDiarioDao().observarEntre(ayer, hoy).first().size)
    }

    /** Un cierre abierto se puede pasar a un día libre: se mueve, no se copia. */
    @Test
    fun cambiarAFechaLibre_mueveElCierre() = runTest {
        val ayer = hoy.minusDays(1)
        db.cierre(hoy, 150_000)
        val vm = viewModel()
        vm.uiState.first { it.montoTexto.isNotEmpty() }

        vm.cambiarFecha(ayer)
        vm.guardar()
        vm.uiState.first { it.terminado }
        assertNull(cierres.obtenerPorFecha(hoy))
        assertEquals(150_000L, cierres.obtenerPorFecha(ayer)!!.montoTotalCentavos)
    }

    @Test
    fun borrar_conDeshacer() = runTest {
        db.cierre(hoy, 150_000)
        val vm = viewModel()
        vm.pedirBorrar()
        vm.confirmarBorrado()
        vm.uiState.first { it.terminado }
        assertNull(cierres.obtenerPorFecha(hoy))

        val mensaje = mensajes.flujo.first()
        assertEquals(R.string.cierre_borrado, mensaje.texto)
        assertEquals(listOf("07/12/2026"), mensaje.argumentos)
        mensaje.accion!!.alTocar()
        assertEquals(150_000L, cierres.obtenerPorFecha(hoy)!!.montoTotalCentavos)
    }
}
