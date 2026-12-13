package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.compra
import com.galu.restaurante.prueba.insumo
import com.galu.restaurante.prueba.quintal
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class InsumosRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: InsumosRepository

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = InsumosRepository(db.insumoDao())
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun nombreRepetidoSinDistinguirMayusculas() = runTest {
        db.insumo("Papa")

        assertEquals(ResultadoGuardado.NombreRepetido, repo.guardar(InsumoEntity(nombre = " PAPA ")))
    }

    @Test
    fun guardarLimpiaLosTextos() = runTest {
        val id = (repo.guardar(InsumoEntity(nombre = "  Ají panca ", categoria = " ", nota = " picante ")) as ResultadoGuardado.Guardado).id

        val guardado = repo.obtener(id)!!
        assertEquals("Ají panca", guardado.nombre)
        assertNull(guardado.categoria)
        assertEquals("picante", guardado.nota)
    }

    @Test
    fun crearAlVuelo_conCategoriaOtros() = runTest {
        val nuevo = repo.obtenerOCrear(" Ají panca ")

        assertEquals("Ají panca", nuevo.nombre)
        assertEquals("Otros", nuevo.categoria)
        assertEquals(nuevo, repo.obtener(nuevo.id))
    }

    @Test
    fun crearAlVuelo_reactivaUnoDesactivadoConEseNombre() = runTest {
        val chuno = db.insumo("Chuño", activo = false)

        val resultado = repo.obtenerOCrear("chuño")

        assertEquals(chuno, resultado.id)
        assertTrue(repo.obtener(chuno)!!.activo)
    }

    @Test
    fun borrar_soloSiNoTieneCompras() = runTest {
        val quintal = db.quintal()
        val papa = db.insumo("Papa")
        val arroz = db.insumo("Arroz")
        db.compra(papa, quintal, LocalDate.of(2026, 12, 7), 1.0, 15000)

        assertEquals(ResultadoBorrado.TieneHistorial, repo.borrar(papa))
        assertEquals(ResultadoBorrado.Borrado, repo.borrar(arroz))
        assertNull(repo.obtener(arroz))
    }
}
