package com.galu.restaurante.feature.platos.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlatoEditViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var repo: PlatosRepository

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo)
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(id: Long? = null): PlatoEditViewModel {
        val handle = if (id == null) SavedStateHandle() else SavedStateHandle(mapOf("id" to id))
        val vm = PlatoEditViewModel(handle, repo, Mensajes(), CoroutineScope(Dispatchers.Unconfined))
        vm.uiState.first { !it.cargando }
        return vm
    }

    private suspend fun PlatoEditViewModel.llenar(nombre: String, categoria: String, precio: String) {
        cambiarNombre(nombre)
        cambiarCategoria(categoria)
        cambiarPrecio(precio)
    }

    private suspend fun PlatoEditViewModel.guardarYEsperar() =
        guardar().let { uiState.first { !it.guardando } }

    private suspend fun cantidadDePlatos() = db.platoDao().observar(true).first().size

    @Test
    fun noGuardaConNombreVacio() = runTest {
        val vm = viewModel()
        vm.llenar(nombre = "   ", categoria = "Platos", precio = "25")

        val estado = vm.guardarYEsperar()

        assertEquals(R.string.plato_error_nombre, estado.errorNombre)
        assertFalse(estado.terminado)
        assertEquals(0, cantidadDePlatos())
    }

    @Test
    fun noGuardaConPrecioCero() = runTest {
        val vm = viewModel()
        vm.llenar(nombre = "Silpancho", categoria = "Platos", precio = "0")

        val estado = vm.guardarYEsperar()

        assertEquals(R.string.plato_error_precio, estado.errorPrecio)
        assertEquals(0, cantidadDePlatos())
    }

    @Test
    fun noGuardaSinPrecioNiCategoria() = runTest {
        val vm = viewModel()
        vm.llenar(nombre = "Silpancho", categoria = "", precio = "")

        val estado = vm.guardarYEsperar()

        assertEquals(R.string.plato_error_precio, estado.errorPrecio)
        assertEquals(R.string.plato_error_categoria, estado.errorCategoria)
        assertEquals(0, cantidadDePlatos())
    }

    @Test
    fun platoSinPrecioDelPrimerUso_alEditarloPideUnPrecio() = runTest {
        val id = db.platoDao().insertar(
            PlatoEntity(nombre = "Chairo", categoria = "Sopas", precioCentavos = 0, creadoEn = 0, actualizadoEn = 0),
        )
        val vm = viewModel(id)
        assertEquals("", vm.uiState.value.precioTexto)

        assertEquals(R.string.plato_error_precio, vm.guardarYEsperar().errorPrecio)

        vm.cambiarPrecio("12,50")
        assertTrue(vm.guardarYEsperar().terminado)
        assertEquals(1250L, db.platoDao().obtenerPorId(id)!!.precioCentavos)
    }

    @Test
    fun guardaUnPlatoValido() = runTest {
        val vm = viewModel()
        vm.llenar(nombre = "Silpancho", categoria = "Platos", precio = "25,50")

        val estado = vm.guardarYEsperar()

        assertTrue(estado.terminado)
        val plato = db.platoDao().observar(true).first().single()
        assertEquals("Silpancho", plato.nombre)
        assertEquals(2550L, plato.precioCentavos)
    }

    @Test
    fun nombreRepetido_muestraError() = runTest {
        db.platoDao().insertar(
            PlatoEntity(nombre = "Silpancho", categoria = "Platos", precioCentavos = 2500, creadoEn = 0, actualizadoEn = 0),
        )
        val vm = viewModel()
        vm.llenar(nombre = "silpancho", categoria = "Platos", precio = "30")

        val estado = vm.guardarYEsperar()

        assertEquals(R.string.plato_error_nombre_repetido, estado.errorNombre)
        assertFalse(estado.terminado)
        assertEquals(1, cantidadDePlatos())
    }

    @Test
    fun editar_cargaLosDatosDelPlato() = runTest {
        val id = db.platoDao().insertar(
            PlatoEntity(nombre = "Silpancho", categoria = "Platos", precioCentavos = 123450, descripcion = "Con huevo", creadoEn = 0, actualizadoEn = 0),
        )
        val estado = viewModel(id).uiState.value

        assertFalse(estado.esNuevo)
        assertEquals("Silpancho", estado.nombre)
        assertEquals("1.234,50", estado.precioTexto)
        assertEquals("Con huevo", estado.descripcion)
        assertTrue("Platos" in estado.categoriasSugeridas)
    }
}
