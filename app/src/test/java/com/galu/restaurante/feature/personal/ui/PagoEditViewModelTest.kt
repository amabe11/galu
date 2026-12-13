package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pago
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class PagoEditViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var pagos: PagosRepository

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026. */
    private val hoy = LocalDate.of(2026, 12, 7)
    private val noviembre = YearMonth.of(2026, 11)
    private val diciembre = YearMonth.of(2026, 12)

    @Before
    fun crear() {
        db = baseEnMemoria()
        pagos = PagosRepository(db.pagoEmpleadoDao())
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(
        id: Long? = null,
        empleadoId: Long? = null,
        periodo: String? = null,
        montoCentavos: Long? = null,
    ): PagoEditViewModel {
        val argumentos = buildMap {
            if (id != null) put("id", id)
            if (empleadoId != null) put("empleadoId", empleadoId)
            if (periodo != null) put("periodo", periodo)
            if (montoCentavos != null) put("montoCentavos", montoCentavos)
        }
        val vm = PagoEditViewModel(
            SavedStateHandle(argumentos),
            pagos,
            EmpleadosRepository(db.empleadoDao()),
            Mensajes(),
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun nuevo_periodoSugeridoSegunFechaYTipo() = runTest {
        val vm = viewModel()
        // Sueldo pagado el día 7: se sugiere noviembre.
        assertEquals(hoy, vm.uiState.value.fecha)
        assertEquals(TipoPago.SUELDO, vm.uiState.value.tipo)
        assertEquals(noviembre, vm.uiState.value.periodo)
        assertEquals(YearMonth.of(2027, 1), vm.uiState.value.periodoMaximo)

        vm.elegirTipo(TipoPago.ADELANTO)
        assertEquals(diciembre, vm.uiState.first { it.tipo == TipoPago.ADELANTO }.periodo)

        vm.elegirTipo(TipoPago.SUELDO)
        vm.cambiarFecha(LocalDate.of(2026, 11, 30))
        assertEquals(noviembre, vm.uiState.first { it.fecha.dayOfMonth == 30 }.periodo)
    }

    @Test
    fun periodoElegidoAMano_yaNoCambiaSolo() = runTest {
        val vm = viewModel()
        vm.elegirPeriodo(diciembre)
        vm.elegirTipo(TipoPago.SUELDO)
        vm.cambiarFecha(LocalDate.of(2026, 12, 2))
        assertEquals(diciembre, vm.uiState.first { it.fecha.dayOfMonth == 2 }.periodo)
    }

    @Test
    fun desdeElDetalle_traeEmpleadoPeriodoYMonto() = runTest {
        val juan = db.empleado("Juan", sueldoCentavos = 250_000)
        val vm = viewModel(empleadoId = juan, periodo = "2026-12", montoCentavos = 200_000)

        val estado = vm.uiState.value
        assertEquals("Juan", estado.empleado?.nombre)
        assertEquals(diciembre, estado.periodo)
        assertEquals("2.000,00", estado.montoTexto)
    }

    @Test
    fun guardar_validaEmpleadoYMonto() = runTest {
        val vm = viewModel()
        vm.cambiarMonto("0")
        vm.guardar()
        val estado = vm.uiState.first { it.errorMonto != null }
        assertEquals(R.string.pago_error_monto, estado.errorMonto)
        assertEquals(R.string.pago_error_empleado, estado.errorEmpleado)
        assertNull(estado.errorFecha)
    }

    @Test
    fun guardar_creaElPago() = runTest {
        val juan = db.empleado("Juan")
        val vm = viewModel()
        vm.elegirEmpleado(db.empleadoDao().obtenerPorId(juan)!!)
        vm.elegirTipo(TipoPago.ADELANTO)
        vm.cambiarMonto("500")
        vm.cambiarNota(" Para el pasaje ")
        vm.guardar()
        vm.uiState.first { it.terminado }

        val pago = pagos.observarDeEmpleadoPorPeriodo(juan, diciembre).first().single()
        assertEquals(50_000L, pago.montoCentavos)
        assertEquals(TipoPago.ADELANTO, pago.tipo)
        assertEquals(hoy, pago.fecha)
        assertEquals("Para el pasaje", pago.nota)
    }

    @Test
    fun editar_pagoDeUnEmpleadoDesactivado() = runTest {
        val beto = db.empleado("Beto", activo = false)
        val id = db.pago(beto, LocalDate.of(2026, 12, 5), 200_000, TipoPago.SUELDO, periodo = noviembre)
        val vm = viewModel(id = id)

        val estado = vm.uiState.value
        assertEquals("Beto", estado.empleado?.nombre)
        assertEquals(listOf("Beto"), estado.empleados.map { it.nombre })
        assertEquals(noviembre, estado.periodo)
        assertEquals("2.000,00", estado.montoTexto)

        // Al cambiar el tipo no se pierde el periodo guardado.
        vm.elegirTipo(TipoPago.BONO)
        assertEquals(noviembre, vm.uiState.first { it.tipo == TipoPago.BONO }.periodo)
    }
}
