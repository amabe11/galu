package com.galu.restaurante.core.data.demo

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.db.SeedDatos
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.prueba.cierre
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
import java.time.DayOfWeek
import java.time.LocalDate

/** «Cargar datos de prueba» y «Borrar todos los datos» de Ajustes (solo debug). */
@RunWith(RobolectricTestRunner::class)
class DatosPruebaTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private val bases = mutableListOf<AppDatabase>()
    private lateinit var ajustes: AjustesRepository
    private val alcanceDataStore = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026: las 5 semanas van del 3/11 al 7/12. */
    private val hoy = LocalDate.of(2026, 12, 7)
    private val desde = hoy.minusDays(34)

    @Before
    fun crear() {
        ajustes = AjustesRepository(
            PreferenceDataStoreFactory.create(scope = alcanceDataStore) { File(carpeta.root, "ajustes.preferences_pb") },
        )
    }

    @After
    fun cerrar() {
        bases.forEach(AppDatabase::close)
        alcanceDataStore.cancel()
    }

    /** Base en memoria con las unidades y los insumos predefinidos, como la de la app. */
    private fun baseConSemilla(): AppDatabase =
        Room.inMemoryDatabaseBuilder(contexto(), AppDatabase::class.java)
            .addCallback(SeedDatos)
            .allowMainThreadQueries()
            .build()
            .also(bases::add)

    private fun datosPrueba(db: AppDatabase) = DatosPrueba(db, AlmacenFotos(contexto(), relojFijo), ajustes, relojFijo)

    @Test
    fun cargar_creaCincoSemanas() = runTest {
        val db = baseConSemilla()
        assertTrue(datosPrueba(db).cargar())

        assertEquals(5, db.empleadoDao().observar(incluirInactivos = true).first().size)
        assertEquals(6, db.clienteDao().observar(incluirInactivos = true).first().size)
        assertEquals(10, db.platoDao().observarTodos().first().size)

        // Todos los días tienen cierre menos hoy; los domingos, Bs 0 con la nota.
        val cierres = db.cierreDiarioDao().observarEntre(desde, hoy).first().associateBy { it.fecha }
        assertEquals(34, cierres.size)
        assertFalse(hoy in cierres)
        cierres.values.filter { it.fecha.dayOfWeek == DayOfWeek.SUNDAY }.forEach {
            assertEquals(0L, it.montoTotalCentavos)
            assertEquals("No se abrió", it.nota)
        }
        cierres.values.filter { it.fecha.dayOfWeek != DayOfWeek.SUNDAY }.forEach {
            assertTrue(it.montoTotalCentavos in 80_000L..200_000L)
        }
        // Lo cobrado en pedidos nunca pasa del cierre del día.
        db.pedidoDao().cobradoPorDiaEntre(desde, hoy).first().forEach { cobrado ->
            cierres[cobrado.fecha]?.let { assertTrue(cobrado.totalCentavos <= it.montoTotalCentavos) }
        }

        // Sueldo de noviembre pagado el 30 a los 5 empleados.
        val pagos = db.pagoEmpleadoDao().observarEntre(desde, hoy).first()
        assertEquals(5, pagos.size)
        assertTrue(pagos.all { it.pago.tipo == TipoPago.SUELDO && it.pago.fecha == LocalDate.of(2026, 11, 30) })

        assertTrue(db.compraInsumoDao().totalEntre(desde, hoy).first() > 0)
        assertTrue(db.gastoOtroDao().totalEntre(desde, hoy).first() > 0)
    }

    @Test
    fun cargarDosVeces_noDuplica() = runTest {
        val db = baseConSemilla()
        val datos = datosPrueba(db)
        assertTrue(datos.cargar())
        val compras = db.compraInsumoDao().totalEntre(desde, hoy).first()

        assertFalse(datos.cargar())
        assertEquals(5, db.empleadoDao().observar(incluirInactivos = true).first().size)
        assertEquals(compras, db.compraInsumoDao().totalEntre(desde, hoy).first())
    }

    @Test
    fun respetaLosCierresQueYaExisten() = runTest {
        val db = baseConSemilla()
        db.cierre(hoy.minusDays(1), 99_950, nota = "Mío")
        datosPrueba(db).cargar()
        val propio = db.cierreDiarioDao().obtenerPorFecha(hoy.minusDays(1))!!
        assertEquals(99_950L, propio.montoTotalCentavos)
        assertEquals("Mío", propio.nota)
    }

    @Test
    fun semillaFija_siempreLosMismosDatos() = runTest {
        val una = baseConSemilla()
        val otra = baseConSemilla()
        datosPrueba(una).cargar()
        datosPrueba(otra).cargar()
        assertEquals(
            una.cierreDiarioDao().observarEntre(desde, hoy).first().map { it.fecha to it.montoTotalCentavos },
            otra.cierreDiarioDao().observarEntre(desde, hoy).first().map { it.fecha to it.montoTotalCentavos },
        )
        assertEquals(
            una.compraInsumoDao().totalEntre(desde, hoy).first(),
            otra.compraInsumoDao().totalEntre(desde, hoy).first(),
        )
    }

    @Test
    fun borrarTodo_dejaLaAppComoNueva() = runTest {
        val db = baseConSemilla()
        val datos = datosPrueba(db)
        ajustes.guardarNombreRestaurante("Doña Galu")
        ajustes.guardarPrimerDiaSemana(DayOfWeek.SUNDAY)
        ajustes.guardarOnboardingPlatosHecho(true)
        datos.cargar()

        datos.borrarTodo()

        assertTrue(db.empleadoDao().observar(incluirInactivos = true).first().isEmpty())
        assertTrue(db.platoDao().observarTodos().first().isEmpty())
        assertTrue(db.cierreDiarioDao().observarEntre(desde, hoy).first().isEmpty())
        assertEquals(0L, db.compraInsumoDao().totalEntre(desde, hoy).first())
        // Vuelven las unidades y los insumos predefinidos.
        assertEquals(20, db.unidadMedidaDao().observarTodas().first().size)
        assertEquals(53, db.insumoDao().observar(incluirInactivos = true).first().size)
        // Ajustes: se conservan el nombre y el primer día; el primer uso de Platos vuelve a salir.
        assertEquals("Doña Galu", ajustes.nombreRestaurante.first())
        assertEquals(DayOfWeek.SUNDAY, ajustes.primerDiaSemana.first())
        assertFalse(ajustes.onboardingPlatosHecho.first())

        // Después de borrar se pueden volver a cargar.
        assertTrue(datos.cargar())
    }
}
