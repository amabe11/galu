package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cajon
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.kilo
import com.galu.restaurante.prueba.quintal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class CompraInsumoDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: CompraInsumoDao

    private val lunes7 = LocalDate.of(2026, 12, 7)
    private val martes8 = LocalDate.of(2026, 12, 8)
    private val domingo13 = LocalDate.of(2026, 12, 13)
    private val lunes14 = LocalDate.of(2026, 12, 14)

    private var quintal = 0L
    private var kilo = 0L
    private var cajon = 0L
    private var papa = 0L
    private var tomate = 0L

    @Before
    fun crear() = runTest {
        db = baseEnMemoria()
        dao = db.compraInsumoDao()
        quintal = db.quintal()
        kilo = db.kilo()
        cajon = db.cajon()
        papa = db.insumo("Papa", unidadPreferidaId = quintal)
        tomate = db.insumo("Tomate", unidadPreferidaId = cajon)
    }

    @After
    fun cerrar() = db.close()

    /** 3 compras en 2 días de la semana del 7 al 13, y una de la semana siguiente. */
    private suspend fun tresComprasEnDosDias() {
        db.compra(papa, quintal, lunes7, 4.0, 60000, proveedor = "Doña Juana")
        db.compra(tomate, cajon, lunes7, 1.0, 4500)
        db.compra(papa, kilo, martes8, 10.0, 4000, proveedor = "Mercado Rodríguez")
        db.compra(papa, quintal, lunes14, 1.0, 16000)
    }

    @Test
    fun totalesPorDiaYPorSemana() = runTest {
        tresComprasEnDosDias()

        assertEquals(
            listOf(TotalPorDia(lunes7, 64500), TotalPorDia(martes8, 4000)),
            dao.totalPorDiaEntre(lunes7, domingo13).first(),
        )
        assertEquals(68500L, dao.totalEntre(lunes7, domingo13).first())
        assertEquals(0L, dao.totalEntre(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).first())
    }

    @Test
    fun observarEntre_traeElDetalleOrdenadoDeLaMasNueva() = runTest {
        tresComprasEnDosDias()

        val compras = dao.observarEntre(lunes7, domingo13).first()

        assertEquals(listOf(martes8, lunes7, lunes7), compras.map { it.compra.fecha })
        val primera = compras.first()
        assertEquals("Papa", primera.insumoNombre)
        assertEquals("kg", primera.unidadAbreviatura)
        assertEquals(TipoUnidad.PESO, primera.unidadTipo)
        // En el mismo día, la registrada después va primero.
        assertEquals(listOf("Tomate", "Papa"), compras.drop(1).map { it.insumoNombre })
    }

    @Test
    fun ultimaCompraDe_devuelveLaMasReciente() = runTest {
        tresComprasEnDosDias()

        val ultima = dao.ultimaCompraDe(papa)

        assertEquals(lunes14, ultima?.compra?.fecha)
        assertEquals(quintal, ultima?.compra?.unidadId)
        // Sin contar la que se está editando:
        assertEquals(martes8, dao.ultimaCompraDe(papa, excluirId = ultima!!.compra.id)?.compra?.fecha)
        assertNull(dao.ultimaCompraDe(db.insumo("Arroz")))
    }

    @Test
    fun historialDe_vieneOrdenado() = runTest {
        tresComprasEnDosDias()

        val historial = dao.historialDe(papa).first()

        assertEquals(listOf(lunes14, martes8, lunes7), historial.map { it.compra.fecha })
        assertEquals(setOf("Papa"), historial.map { it.insumoNombre }.toSet())
    }

    @Test
    fun proveedores_distintosYSinVacios() = runTest {
        tresComprasEnDosDias()
        db.compra(tomate, cajon, martes8, 1.0, 4800, proveedor = "Doña Juana")
        db.compra(tomate, cajon, martes8, 1.0, 4800, proveedor = "")

        assertEquals(listOf("Doña Juana", "Mercado Rodríguez"), dao.proveedores().first())
    }
}
