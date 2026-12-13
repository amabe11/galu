package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.quintal
import com.galu.restaurante.prueba.unidad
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
class UnidadesRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: UnidadesRepository

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = UnidadesRepository(db.unidadMedidaDao())
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun noSeBorraUnaPredefinida() = runTest {
        val quintal = db.quintal()

        assertEquals(ResultadoBorrado.Predefinida, repo.borrar(quintal))
        assertTrue(repo.obtener(quintal) != null)
    }

    @Test
    fun noSeBorraUnaQueSeUsaEnCompras() = runTest {
        val bolsa = db.unidad("Bolsita", "bolsita", TipoUnidad.OTRO, null)
        db.compra(db.insumo("Sal"), bolsa, LocalDate.of(2026, 12, 7), 2.0, 400)

        assertEquals(ResultadoBorrado.TieneHistorial, repo.borrar(bolsa))
        repo.desactivar(bolsa)
        assertFalse(repo.obtener(bolsa)!!.activo)
        assertTrue(repo.observarActivas().first().none { it.id == bolsa })
    }

    @Test
    fun seBorraUnaPropiaSinUsar() = runTest {
        val tonelada = db.unidad("Tonelada", "t", TipoUnidad.PESO, 1000.0)

        assertEquals(ResultadoBorrado.Borrado, repo.borrar(tonelada))
        assertNull(repo.obtener(tonelada))
    }

    @Test
    fun nombreYAbreviaturaUnicos() = runTest {
        db.quintal()

        val repetida = repo.guardar(UnidadMedidaEntity(nombre = "quintal", abreviatura = "QQ", tipo = TipoUnidad.PESO, factorABase = 46.0))
        assertEquals(ResultadoGuardadoUnidad.Repetida(nombre = true, abreviatura = true), repetida)

        val soloAbreviatura = repo.guardar(UnidadMedidaEntity(nombre = "Quintalito", abreviatura = "qq", tipo = TipoUnidad.PESO, factorABase = 1.0))
        assertEquals(ResultadoGuardadoUnidad.Repetida(nombre = false, abreviatura = true), soloAbreviatura)
    }

    @Test
    fun editarConservaPredefinidaYQuitaFactorSiEsOtro() = runTest {
        val quintal = db.quintal()
        val editada = repo.obtener(quintal)!!.copy(nombre = " Quintal grande ", predefinida = false)

        repo.guardar(editada)
        val guardada = repo.obtener(quintal)!!
        assertEquals("Quintal grande", guardada.nombre)
        assertTrue(guardada.predefinida)

        repo.guardar(guardada.copy(tipo = TipoUnidad.OTRO))
        assertNull(repo.obtener(quintal)!!.factorABase)
    }
}
