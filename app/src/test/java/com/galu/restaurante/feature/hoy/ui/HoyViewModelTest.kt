package com.galu.restaurante.feature.hoy.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.pedidos.data.PendientesPedidos
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.escenarioDosDias
import com.galu.restaurante.prueba.gastoOtro
import com.galu.restaurante.prueba.pedido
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class HoyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var db: AppDatabase
    private lateinit var ajustes: AjustesRepository
    private val alcanceDataStore = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val atajos = Atajos()

    /** Día 2 del escenario de la ESPECIFICACION §11: martes 8 de diciembre de 2026. */
    private val dia2 = LocalDate.of(2026, 12, 8)
    private val reloj = relojEn(dia2, "20:00")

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

    private suspend fun viewModel(): HoyViewModel {
        val vm = HoyViewModel(
            ajustes,
            db.resumenRepository(reloj),
            PedidosRepository(db, db.pedidoDao(), db.platoDao(), reloj),
            AsistenciaRepository(db.asistenciaDao()),
            atajos,
            reloj,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    @Test
    fun escenario_dia2() = runTest {
        db.escenarioDosDias()
        ajustes.guardarNombreRestaurante("Doña Galu")
        val estado = viewModel().uiState.first { it.nombreRestaurante == "Doña Galu" }

        assertEquals("Martes 8 de diciembre", estado.fechaTexto)
        val dia = estado.dia!!
        assertEquals(125_000L, dia.ingresosCentavos)
        assertEquals(4_000L, dia.cobradoPedidosCentavos)
        assertEquals(1, dia.pedidosCobrados)
        assertEquals(23_000L, dia.gastosInsumosCentavos)
        assertEquals(102_000L, dia.netoCentavos)
        assertEquals(PendientesPedidos(0, 0, 0), estado.pendientes)
        assertEquals(
            listOf("Ana" to "10:00 – 18:30", "Juan Pérez" to "08:00"),
            estado.personal.map { it.nombre to it.horas }.sortedBy { it.first },
        )
        assertEquals("lun 7 – dom 13 dic 2026", estado.semanaTexto)
        val semana = estado.semana!!
        assertEquals(275_000L, semana.ingresosCentavos)
        assertEquals(89_750L, semana.gastosTotalCentavos)
        assertEquals(185_250L, semana.netoCentavos)
    }

    /** Hoy cambia enseguida al registrar algo nuevo. */
    @Test
    fun seActualizaEnVivo() = runTest {
        val vm = viewModel()
        assertEquals(null, vm.uiState.value.dia!!.ingresosCentavos)

        db.gastoOtro(dia2, 2_250)
        db.pedido(db.cliente("Tienda Rosa"), dia2, 4_000)
        val estado = vm.uiState.first { it.dia!!.gastosOtrosCentavos == 2_250L && it.pendientes.porEntregar == 1 }
        assertEquals(-2_250L, estado.dia!!.netoCentavos)
        // Recién pedido y con vajilla: está por entregar, con la vajilla por recoger y por cobrar.
        assertEquals(PendientesPedidos(porEntregar = 1, vajillaPorRecoger = 1, porCobrar = 1), estado.pendientes)
    }

    @Test
    fun atajos_preparanLasOtrasPestanas() = runTest {
        val vm = viewModel()
        vm.abrirPendientes(EstadoPedido.POR_COBRAR)
        assertEquals(EstadoPedido.POR_COBRAR, atajos.filtroPedidosPendiente.value)
        vm.abrirAsistencia()
        assertEquals(dia2, atajos.fechaAsistenciaPendiente.value)
        vm.abrirResumenSemana()
        assertEquals(dia2, atajos.semanaResumenPendiente.value)
        assertEquals(true, atajos.pestanaResumenPendiente.value)
    }
}
