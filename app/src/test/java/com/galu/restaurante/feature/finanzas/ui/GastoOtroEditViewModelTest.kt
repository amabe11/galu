package com.galu.restaurante.feature.finanzas.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.gastoOtro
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

@RunWith(RobolectricTestRunner::class)
class GastoOtroEditViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var gastos: GastosOtrosRepository
    private lateinit var mensajes: Mensajes

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026 a las 12:00. */
    private val hoy = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
        gastos = GastosOtrosRepository(db.gastoOtroDao(), relojFijo)
        mensajes = Mensajes()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(id: Long? = null): GastoOtroEditViewModel {
        val vm = GastoOtroEditViewModel(
            SavedStateHandle(if (id == null) emptyMap() else mapOf("id" to id)),
            gastos,
            mensajes,
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    /** Día 1 del escenario (ESPECIFICACION §11): garrafa de gas de Bs 22,50. */
    @Test
    fun nuevo_garrafaDeGas() = runTest {
        val vm = viewModel()
        val inicial = vm.uiState.value
        assertTrue(inicial.esNuevo)
        assertEquals(hoy, inicial.fecha)

        vm.elegirCategoria(CategoriaGasto.GAS)
        vm.cambiarDescripcion("  Garrafa de gas ")
        vm.cambiarMonto("22,50")
        vm.guardar()
        vm.uiState.first { it.terminado }

        val guardado = gastos.observarEntre(hoy, hoy).first().single()
        assertEquals("Garrafa de gas", guardado.descripcion)
        assertEquals(CategoriaGasto.GAS, guardado.categoria)
        assertEquals(2_250L, guardado.montoCentavos)
        assertEquals(R.string.guardado, mensajes.flujo.first().texto)
    }

    @Test
    fun camposObligatorios() = runTest {
        val vm = viewModel()
        vm.cambiarFecha(hoy.plusDays(1))
        vm.cambiarMonto("0")
        vm.guardar()
        val conErrores = vm.uiState.first { it.errorDescripcion != null }
        assertEquals(R.string.gasto_error_descripcion, conErrores.errorDescripcion)
        assertEquals(R.string.gasto_error_monto, conErrores.errorMonto)
        assertEquals(R.string.gasto_error_fecha, conErrores.errorFecha)
        assertTrue(gastos.observarEntre(hoy, hoy.plusDays(1)).first().isEmpty())
    }

    @Test
    fun editar_cargaYGuarda() = runTest {
        val id = db.gastoOtro(hoy, 2_250)
        val vm = viewModel(id)
        val cargado = vm.uiState.value
        assertEquals("Garrafa de gas", cargado.descripcion)
        assertEquals("22,50", cargado.montoTexto)
        assertEquals(listOf("Garrafa de gas"), vm.uiState.first { it.descripciones.isNotEmpty() }.descripciones)

        vm.cambiarMonto("25")
        vm.guardar()
        vm.uiState.first { it.terminado }
        assertEquals(2_500L, gastos.obtener(id)!!.montoCentavos)
    }

    @Test
    fun borrar_conDeshacer() = runTest {
        val id = db.gastoOtro(hoy, 2_250)
        val vm = viewModel(id)
        vm.pedirBorrar()
        vm.confirmarBorrado()
        vm.uiState.first { it.terminado }
        assertNull(gastos.obtener(id))

        val mensaje = mensajes.flujo.first()
        assertEquals(R.string.gasto_borrado, mensaje.texto)
        assertEquals(listOf("Garrafa de gas"), mensaje.argumentos)
        mensaje.accion!!.alTocar()
        assertEquals(2_250L, gastos.obtener(id)!!.montoCentavos)
    }
}
