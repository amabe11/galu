package com.galu.restaurante.feature.platos.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.platos.data.CatalogoPlatosBolivianos
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class OnboardingPlatosViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var db: AppDatabase
    private lateinit var repo: PlatosRepository
    private lateinit var ajustes: AjustesRepository
    private val alcanceDataStore = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo)
        ajustes = AjustesRepository(
            PreferenceDataStoreFactory.create(scope = alcanceDataStore) {
                File(carpeta.root, "ajustes.preferences_pb")
            },
        )
    }

    @After
    fun cerrar() {
        db.close()
        alcanceDataStore.cancel()
    }

    private suspend fun viewModel(): OnboardingPlatosViewModel {
        val vm = OnboardingPlatosViewModel(CatalogoPlatosBolivianos(contexto()), repo, ajustes, Mensajes())
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun cincoElegidosConTresPrecios_creaCincoYDosSinPrecio() = runTest {
        val vm = viewModel()
        val nombres = listOf("Silpancho", "Chairo", "Salteña", "Mocochinchi", "Anticucho")
        nombres.forEach(vm::alternar)
        vm.irAPrecios()
        assertEquals(PasoPrimerUso.PRECIOS, vm.uiState.value.paso)
        vm.cambiarPrecio("Silpancho", "25")
        vm.cambiarPrecio("Chairo", "12,50")
        vm.cambiarPrecio("Salteña", "8")

        vm.guardar()
        vm.uiState.first { it.terminado }

        val platos = db.platoDao().observar(true).first()
        assertEquals(5, platos.size)
        assertEquals(2, platos.count { it.precioCentavos == 0L })
        assertEquals(1250L, platos.single { it.nombre == "Chairo" }.precioCentavos)
        assertTrue(ajustes.onboardingPlatosHecho.first())
    }

    @Test
    fun elegirTodos_marcaYDesmarcaUnaCategoria() = runTest {
        val vm = viewModel()
        val sopas = vm.uiState.value.grupos.single { it.categoria == "Sopas" }.platos.map { it.nombre }.toSet()

        vm.elegirTodos("Sopas", true)
        assertEquals(sopas, vm.uiState.value.elegidos)

        vm.elegirTodos("Sopas", false)
        assertTrue(vm.uiState.value.elegidos.isEmpty())
    }

    @Test
    fun precioInvalido_noDejaGuardar() = runTest {
        val vm = viewModel()
        vm.alternar("Silpancho")
        vm.irAPrecios()
        vm.cambiarPrecio("Silpancho", "abc")

        assertTrue(vm.uiState.value.hayPreciosInvalidos)
        vm.guardar()
        assertFalse(vm.uiState.value.guardando)
        assertTrue(db.platoDao().observar(true).first().isEmpty())
    }

    @Test
    fun omitir_soloMarcaElAjuste() = runTest {
        val vm = viewModel()
        vm.omitir()
        vm.uiState.first { it.terminado }

        assertTrue(ajustes.onboardingPlatosHecho.first())
        assertTrue(db.platoDao().observar(true).first().isEmpty())
    }

    @Test
    fun desdeElMenu_muestraSoloLosPlatosQueNoExisten() = runTest {
        db.platoDao().insertar(
            PlatoEntity(nombre = "silpancho", categoria = "Platos", precioCentavos = 2500, creadoEn = 0, actualizadoEn = 0),
        )
        val catalogo = viewModel().uiState.value.grupos.flatMap { it.platos }.map { it.nombre }

        assertEquals(50, catalogo.size)
        assertFalse("Silpancho" in catalogo)
    }
}
