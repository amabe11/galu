package com.galu.restaurante.feature.finanzas.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.escenarioDosDias
import com.galu.restaurante.prueba.relojEn
import com.galu.restaurante.prueba.resumenRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ResumenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var db: AppDatabase
    private lateinit var ajustes: AjustesRepository
    private val alcanceDataStore = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val atajos = Atajos()

    /** «Hoy» = domingo 13 de diciembre de 2026, el último día de la semana del escenario. */
    private val hoy = LocalDate.of(2026, 12, 13)
    private val reloj = relojEn(hoy)

    @Before
    fun crear() {
        db = baseEnMemoria()
        ajustes = AjustesRepository(
            PreferenceDataStoreFactory.create(scope = alcanceDataStore) { File(carpeta.root, "ajustes.preferences_pb") },
        )
    }

    @After
    fun cerrar() {
        db.close()
        alcanceDataStore.cancel()
    }

    private suspend fun viewModel(): ResumenViewModel {
        val vm = ResumenViewModel(db.resumenRepository(reloj), ajustes, atajos, reloj)
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun semanaDelEscenario_tablaYGrafico() = runTest {
        db.escenarioDosDias()
        val estado = viewModel().uiState.first { it.resumen?.ingresosCentavos == 275_000L }

        assertEquals(LocalDate.of(2026, 12, 7), estado.fecha)
        assertEquals(listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do"), estado.barras.map { it.etiqueta })
        assertEquals(7, estado.filas.size)
        val lunes = estado.filas.first()
        assertEquals("Lun 7", lunes.dia)
        assertEquals(83_250L, lunes.netoCentavos)
        assertEquals(listOf(false, false, true, true, true, true, true), estado.filas.map { it.faltaCierre })
        assertEquals(185_250L, estado.resumen!!.netoCentavos)
    }

    @Test
    fun mes_barrasPorSemana() = runTest {
        val vm = viewModel()
        vm.elegirModo(ModoPeriodo.MES)
        val estado = vm.uiState.first { it.modo == ModoPeriodo.MES && !it.cargando }
        assertEquals(LocalDate.of(2026, 12, 1), estado.fecha)
        assertEquals(31, estado.filas.size)
        assertEquals(listOf("1–6", "7–13", "14–20", "21–27", "28–31"), estado.barras.map { it.etiqueta })
        assertEquals(listOf(false, false, true, true, true), estado.barras.map { it.esFuturo })
    }

    /** Con la semana empezando en domingo, el rango del resumen cambia. */
    @Test
    fun semanaQueEmpiezaEnDomingo() = runTest {
        ajustes.guardarPrimerDiaSemana(DayOfWeek.SUNDAY)
        val estado = viewModel().uiState.first { it.primerDiaSemana == DayOfWeek.SUNDAY && !it.cargando }
        assertEquals(hoy, estado.fecha)
        assertEquals("Do", estado.barras.first().etiqueta)
    }

    /** «Esta semana» en Hoy abre el resumen de esa semana, en modo Semana. */
    @Test
    fun atajoDeHoy_abreLaSemana() = runTest {
        val vm = viewModel()
        vm.elegirModo(ModoPeriodo.MES)
        atajos.abrirResumenSemana(LocalDate.of(2026, 11, 18))
        val estado = vm.uiState.first { it.modo == ModoPeriodo.SEMANA && it.fecha == LocalDate.of(2026, 11, 16) }
        assertEquals(7, estado.filas.size)
        assertNull(atajos.semanaResumenPendiente.value)
    }
}
