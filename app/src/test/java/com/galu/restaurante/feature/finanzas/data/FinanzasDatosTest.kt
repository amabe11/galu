package com.galu.restaurante.feature.finanzas.data

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.pedidos.data.PendientesPedidos
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cierre
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.gastoOtro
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Consultas de cierres, otros gastos y pedidos pendientes, y los repositorios de Finanzas. */
@RunWith(RobolectricTestRunner::class)
class FinanzasDatosTest {

    private lateinit var db: AppDatabase
    private lateinit var cierres: CierresRepository
    private lateinit var gastos: GastosOtrosRepository

    /** Hoy, según el reloj de prueba. */
    private val dia1 = LocalDate.of(2026, 12, 7)
    private val ayer = dia1.minusDays(1)

    @Before
    fun crear() {
        db = baseEnMemoria()
        cierres = CierresRepository(db.cierreDiarioDao(), relojFijo)
        gastos = GastosOtrosRepository(db.gastoOtroDao(), relojFijo)
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun cierre_insertarOActualizarPorFecha() = runTest {
        val id = cierres.guardar(null, dia1, 150_000, "  ")
        // Sin id, un segundo cierre del mismo día actualiza el primero.
        assertEquals(id, cierres.guardar(null, dia1, 160_000, "Corregido"))
        val cierre = db.cierreDiarioDao().obtenerPorFecha(dia1)!!
        assertEquals(160_000L, cierre.montoTotalCentavos)
        assertEquals("Corregido", cierre.nota)
        assertEquals(1, db.cierreDiarioDao().observarEntre(ayer, dia1).first().size)
    }

    @Test
    fun cierre_conIdCambiaDeFecha() = runTest {
        val id = cierres.guardar(null, dia1, 150_000, null)
        assertEquals(id, cierres.guardar(id, ayer, 0, "No se abrió"))
        assertNull(cierres.obtenerPorFecha(dia1))
        assertEquals(0L, cierres.obtenerPorFecha(ayer)!!.montoTotalCentavos)
        assertEquals("No se abrió", cierres.obtenerPorFecha(ayer)!!.nota)
    }

    @Test(expected = IllegalArgumentException::class)
    fun cierre_noPuedeSerFuturo() = runTest {
        cierres.guardar(null, dia1.plusDays(1), 1_000, null)
    }

    @Test
    fun cierre_borrarYDeshacer() = runTest {
        val id = db.cierre(dia1, 150_000)
        val borrado = cierres.borrar(id)!!
        assertNull(cierres.obtenerPorFecha(dia1))
        assertTrue(cierres.restaurar(borrado))
        assertEquals(id, cierres.obtenerPorFecha(dia1)!!.id)

        // Si mientras tanto se registró otro cierre ese día, no se puede deshacer.
        val otraVez = cierres.borrar(id)!!
        db.cierre(dia1, 1_000)
        assertFalse(cierres.restaurar(otraVez))
    }

    @Test
    fun gastos_totalPorDiaYDescripcionesSinRepetir() = runTest {
        db.gastoOtro(ayer, 2_000, "Garrafa de gas")
        db.gastoOtro(dia1, 2_250, "garrafa de gas")
        db.gastoOtro(dia1, 15_000, "Luz de noviembre", CategoriaGasto.SERVICIOS)
        db.gastoOtro(dia1.minusDays(10), 500, "Pasaje")

        assertEquals(
            listOf(TotalPorDia(ayer, 2_000), TotalPorDia(dia1, 17_250)),
            gastos.totalPorDiaEntre(ayer, dia1).first(),
        )
        assertEquals(19_250L, gastos.totalEntre(ayer, dia1).first())
        assertEquals(3, gastos.observarEntre(ayer, dia1).first().size)
        // La más reciente primero, sin repetir «garrafa de gas».
        val sugerencias = gastos.descripciones().first()
        assertEquals(3, sugerencias.size)
        assertEquals("Pasaje", sugerencias.last())
    }

    @Test
    fun gastos_guardarLimpiaYDeshacer() = runTest {
        val id = gastos.guardar(
            GastoOtroEntity(fecha = dia1, categoria = CategoriaGasto.GAS, descripcion = "  Garrafa  ", montoCentavos = 2_250, nota = " "),
        )
        val guardado = gastos.obtener(id)!!
        assertEquals("Garrafa", guardado.descripcion)
        assertNull(guardado.nota)

        val borrado = gastos.borrar(id)!!
        assertNull(gastos.obtener(id))
        assertTrue(gastos.restaurar(borrado))
        assertEquals(guardado, gastos.obtener(id))
    }

    @Test
    fun pedidos_pendientesYCobradosEnUnDia() = runTest {
        val dao = db.pedidoDao()
        assertEquals(PendientesPedidos(0, 0, 0), dao.contarPendientes().first())
        val cliente = db.cliente("Tienda Rosa")
        // Sin entregar, sin recoger y sin cobrar.
        db.pedido(cliente, dia1, 4_000)
        // Entregado sin vajilla, sin cobrar.
        db.pedido(cliente, ayer, 2_000, llevaVajilla = false, horaEntrega = "12:00")
        // Completo, cobrado hoy aunque es de ayer.
        val cobrado = db.pedido(
            cliente, ayer, 6_200, horaEntrega = "12:00", fechaRecojo = ayer,
            montoCobradoCentavos = 6_200, fechaCobro = dia1,
        )
        assertEquals(PendientesPedidos(porEntregar = 1, vajillaPorRecoger = 1, porCobrar = 2), dao.contarPendientes().first())
        assertEquals(listOf(cobrado), dao.observarCobradosEn(dia1).first().map { it.pedido.id })
        assertTrue(dao.observarCobradosEn(ayer).first().isEmpty())
    }
}
