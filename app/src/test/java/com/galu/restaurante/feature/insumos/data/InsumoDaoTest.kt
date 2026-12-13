package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.quintal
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

@RunWith(RobolectricTestRunner::class)
class InsumoDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: InsumoDao

    @Before
    fun crear() {
        db = baseEnMemoria()
        dao = db.insumoDao()
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun observar_conLaUltimaCompraDeCadaInsumo() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa", quintal)
        db.insumo("Arroz")
        db.insumo("Chuño", activo = false)
        db.compra(papa, quintal, LocalDate.of(2026, 12, 5), 4.0, 56000)
        db.compra(papa, quintal, LocalDate.of(2026, 12, 7), 4.0, 60000)

        val activos = dao.observar(incluirInactivos = false).first()

        assertEquals(listOf("Arroz", "Papa"), activos.map { it.insumo.nombre })
        assertNull(activos[0].ultimaCompra)
        val ultima = activos[1].ultimaCompra!!
        assertEquals(LocalDate.of(2026, 12, 7), ultima.fecha)
        assertEquals(60000L, ultima.precioTotalCentavos)
        assertEquals("qq", ultima.unidadAbreviatura)
        assertEquals(326L, ultima.precios.porBaseCentavos)
        assertEquals(3, dao.observar(incluirInactivos = true).first().size)
    }

    @Test
    fun buscarYExisteNombre() = runTest {
        val papa = db.insumo("Papa")
        db.insumo("Papa lisa")
        db.insumo("Arroz")

        assertEquals(listOf("Papa", "Papa lisa"), dao.buscar("pap").map { it.nombre })
        assertTrue(dao.existeNombre("PAPA", excluirId = 0))
        assertFalse(dao.existeNombre("Papa", excluirId = papa))
    }

    @Test
    fun contarCompras() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        assertEquals(0, dao.contarCompras(papa))
        db.compra(papa, quintal, LocalDate.of(2026, 12, 7), 1.0, 15000)
        assertEquals(1, dao.contarCompras(papa))
    }
}
