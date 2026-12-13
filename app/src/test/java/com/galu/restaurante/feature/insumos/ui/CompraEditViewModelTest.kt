package com.galu.restaurante.feature.insumos.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.insumos.data.InsumosRepository
import com.galu.restaurante.feature.insumos.data.UnidadesRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cajon
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.kilo
import com.galu.restaurante.prueba.quintal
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

@RunWith(RobolectricTestRunner::class)
class CompraEditViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var compras: ComprasRepository
    private val hoy = LocalDate.of(2026, 12, 7)
    private val sabado5 = LocalDate.of(2026, 12, 5)

    @Before
    fun crear() {
        db = baseEnMemoria()
        compras = ComprasRepository(db.compraInsumoDao(), relojFijo)
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(id: Long? = null, copiarDeId: Long? = null): CompraEditViewModel {
        val argumentos = buildMap {
            if (id != null) put("id", id)
            if (copiarDeId != null) put("copiarDeId", copiarDeId)
        }
        val vm = CompraEditViewModel(
            SavedStateHandle(argumentos),
            compras,
            InsumosRepository(db.insumoDao()),
            UnidadesRepository(db.unidadMedidaDao()),
            Mensajes(),
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun nueva_fechaDeHoyYCalculoEnVivo() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa", unidadPreferidaId = quintal)
        val vm = viewModel()
        assertEquals(hoy, vm.uiState.value.fecha)

        vm.elegirInsumo(db.insumoDao().obtenerPorId(papa)!!)
        vm.uiState.first { it.unidad?.id == quintal }
        vm.cambiarCantidad("4")
        vm.cambiarPrecio("600")
        assertEquals("Bs 150,00/qq · Bs 3,26/kg", vm.uiState.first { it.calculo != null }.calculo)

        vm.cambiarCantidad("5")
        assertEquals("Bs 120,00/qq · Bs 2,61/kg", vm.uiState.first { it.cantidadTexto == "5" }.calculo)
    }

    @Test
    fun conCajon_soloPrecioPorCajon() = runTest {
        val cajon = db.cajon()
        val tomate = db.insumo("Tomate", unidadPreferidaId = cajon)
        val vm = viewModel()

        vm.elegirInsumo(db.insumoDao().obtenerPorId(tomate)!!)
        vm.uiState.first { it.unidad?.id == cajon }
        vm.cambiarCantidad("2")
        vm.cambiarPrecio("300")

        assertEquals("Bs 150,00/cajón", vm.uiState.first { it.calculo != null }.calculo)
    }

    @Test
    fun alElegirInsumo_usaLaUnidadDeLaUltimaCompraYMuestraLaAyuda() = runTest {
        val quintal = db.quintal()
        val kilo = db.kilo()
        val papa = db.insumo("Papa", unidadPreferidaId = kilo)
        db.compra(papa, quintal, sabado5, 4.0, 56000, proveedor = "Doña Juana")
        val vm = viewModel()

        vm.elegirInsumo(db.insumoDao().obtenerPorId(papa)!!)
        val estado = vm.uiState.first { it.ultimaCompra != null }

        assertEquals(quintal, estado.unidad?.id)
        assertEquals(AyudaUltimaCompra("4 qq", "Bs 560,00", "05/12"), estado.ultimaCompra)

        vm.usarMismosDatos()
        val copiado = vm.uiState.first { it.precioTexto.isNotEmpty() }
        assertEquals("4", copiado.cantidadTexto)
        assertEquals("560,00", copiado.precioTexto)
        assertEquals("Doña Juana", copiado.proveedor)
        assertEquals(hoy, copiado.fecha)
    }

    @Test
    fun alElegirInsumoSinCompras_usaSuUnidadPreferida() = runTest {
        db.quintal()
        val kilo = db.kilo()
        val carne = db.insumo("Carne de res", unidadPreferidaId = kilo)
        val vm = viewModel()

        vm.elegirInsumo(db.insumoDao().obtenerPorId(carne)!!)

        assertEquals(kilo, vm.uiState.first { it.unidad != null }.unidad?.id)
        assertNull(vm.uiState.value.ultimaCompra)
    }

    @Test
    fun repetirCompra_copiaTodoConLaFechaDeHoy() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        val original = db.compra(papa, quintal, sabado5, 4.0, 60000, proveedor = "Doña Juana")

        val vm = viewModel(copiarDeId = original)
        val estado = vm.uiState.first { it.insumo != null && it.unidad != null }

        assertEquals(true, estado.esNuevo)
        assertEquals(hoy, estado.fecha)
        assertEquals("Papa", estado.insumo?.nombre)
        assertEquals(quintal, estado.unidad?.id)
        assertEquals("4", estado.cantidadTexto)
        assertEquals("600,00", estado.precioTexto)
        assertEquals("Doña Juana", estado.proveedor)

        vm.guardar()
        vm.uiState.first { it.terminado }
        val guardadas = db.compraInsumoDao().historialDe(papa).first()
        assertEquals(2, guardadas.size)
        assertEquals(hoy, guardadas.first().compra.fecha)
        assertEquals(60000L, guardadas.first().compra.precioTotalCentavos)
    }

    @Test
    fun editar_corregirCantidadA5() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        val id = db.compra(papa, quintal, sabado5, 4.0, 60000)
        val vm = viewModel(id = id)
        assertEquals(false, vm.uiState.value.esNuevo)
        assertEquals(sabado5, vm.uiState.value.fecha)

        vm.cambiarCantidad("5")
        vm.guardar()
        vm.uiState.first { it.terminado }

        val compra = db.compraInsumoDao().obtenerPorId(id)!!
        assertEquals(5.0, compra.cantidad, 0.0)
        assertEquals(sabado5, compra.fecha)
    }

    @Test
    fun crearInsumoAlVuelo() = runTest {
        val vm = viewModel()

        vm.crearInsumo("Ají panca")
        val estado = vm.uiState.first { it.insumo != null }

        assertEquals("Ají panca", estado.insumo?.nombre)
        assertEquals("Otros", db.insumoDao().obtenerPorId(estado.insumo!!.id)?.categoria)
    }

    @Test
    fun validaciones() = runTest {
        val vm = viewModel()
        vm.cambiarFecha(hoy.plusDays(1))
        vm.cambiarCantidad("0")
        vm.cambiarPrecio("0")

        vm.guardar()
        val estado = vm.uiState.first { it.errorInsumo != null }

        assertEquals(R.string.compra_error_fecha, estado.errorFecha)
        assertEquals(R.string.compra_error_insumo, estado.errorInsumo)
        assertEquals(R.string.compra_error_cantidad, estado.errorCantidad)
        assertEquals(R.string.compra_error_unidad, estado.errorUnidad)
        assertEquals(R.string.compra_error_precio, estado.errorPrecio)
        assertEquals(0L, compras.totalEntre(hoy, hoy.plusDays(1)).first())
    }
}
