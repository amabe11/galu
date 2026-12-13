package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cajon
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.quintal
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

@RunWith(RobolectricTestRunner::class)
class ComprasRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: ComprasRepository
    private val sabado12 = LocalDate.of(2026, 12, 12)

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = ComprasRepository(db.compraInsumoDao(), relojFijo)
    }

    @After
    fun cerrar() = db.close()

    private fun compraNueva(insumoId: Long, unidadId: Long, cantidad: Double, precio: Long) = CompraInsumoEntity(
        insumoId = insumoId,
        fecha = sabado12,
        cantidad = cantidad,
        unidadId = unidadId,
        precioTotalCentavos = precio,
        proveedor = "  Doña Juana ",
        nota = "  ",
        creadoEn = 0,
        actualizadoEn = 0,
    )

    @Test
    fun guardar_cuatroQuintalesYLuegoCinco() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")

        val id = repo.guardar(compraNueva(papa, quintal, 4.0, 60000))
        var detalle = repo.observarEntre(sabado12, sabado12).first().single()
        assertEquals(15000L, detalle.precios.porUnidadCentavos)
        assertEquals(326L, detalle.precios.porBaseCentavos)
        assertEquals("Doña Juana", detalle.compra.proveedor)
        assertNull(detalle.compra.nota)
        assertEquals(relojFijo.millis(), detalle.compra.creadoEn)

        repo.guardar(detalle.compra.copy(cantidad = 5.0))
        detalle = repo.observarEntre(sabado12, sabado12).first().single()
        assertEquals(id, detalle.compra.id)
        assertEquals(12000L, detalle.precios.porUnidadCentavos)
        assertEquals(261L, detalle.precios.porBaseCentavos)
        assertEquals(relojFijo.millis(), detalle.compra.creadoEn)
    }

    @Test
    fun conCajon_soloPrecioPorUnidad() = runTest {
        val cajon = db.cajon()
        val tomate = db.insumo("Tomate")
        repo.guardar(compraNueva(tomate, cajon, 2.0, 30000))

        val precios = repo.observarEntre(sabado12, sabado12).first().single().precios
        assertEquals(15000L, precios.porUnidadCentavos)
        assertNull(precios.porBaseCentavos)
    }

    @Test
    fun borrarYDeshacer_vuelveConElMismoId() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        val id = repo.guardar(compraNueva(papa, quintal, 4.0, 60000))
        val original = repo.obtener(id)!!

        val borrada = repo.borrar(id)!!
        assertNull(repo.obtener(id))
        assertEquals(0L, repo.totalEntre(sabado12, sabado12).first())

        assertTrue(repo.restaurar(borrada))
        assertEquals(original, repo.obtener(id))
        assertEquals(60000L, repo.totalEntre(sabado12, sabado12).first())
    }

    @Test
    fun deshacer_noFallaSiYaNoExisteElInsumo() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        val id = db.compra(papa, quintal, sabado12, 1.0, 15000)
        val borrada = repo.borrar(id)!!
        db.insumoDao().borrar(db.insumoDao().obtenerPorId(papa)!!)

        assertFalse(repo.restaurar(borrada))
    }

    @Test
    fun proveedores_sinRepetirPorMayusculasNiTildes() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        db.compra(papa, quintal, sabado12, 1.0, 15000, proveedor = "Doña Juana")
        db.compra(papa, quintal, sabado12, 1.0, 15000, proveedor = "doña juana")
        db.compra(papa, quintal, sabado12, 1.0, 15000, proveedor = "Dona Juana")

        assertEquals(1, repo.proveedores().first().size)
    }
}
