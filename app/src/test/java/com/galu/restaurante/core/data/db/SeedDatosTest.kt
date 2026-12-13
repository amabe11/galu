package com.galu.restaurante.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeedDatosTest {

    private lateinit var db: AppDatabase

    @Before
    fun crearBase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(SeedDatos)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    @Test
    fun insertaLas20Unidades() = runTest {
        val unidades = db.unidadMedidaDao().observarTodas().first()
        assertEquals(20, unidades.size)
        assertTrue(unidades.all { it.predefinida && it.activo })
        assertTrue(unidades.filter { it.tipo == TipoUnidad.OTRO }.all { it.factorABase == null })
    }

    @Test
    fun elQuintalTieneFactor46() = runTest {
        val quintal = db.unidadMedidaDao().observarTodas().first().single { it.abreviatura == "qq" }
        assertEquals("Quintal", quintal.nombre)
        assertEquals(TipoUnidad.PESO, quintal.tipo)
        assertEquals(46.0, quintal.factorABase!!, 0.0)
    }

    @Test
    fun insertaLos53Insumos() = runTest {
        val insumos = insumos()
        assertEquals(53, insumos.size)
        assertTrue(insumos.all { it.activo && it.unidadPreferidaId != null && it.categoria != null })
    }

    @Test
    fun laPapaTieneUnidadPreferidaQuintal() = runTest {
        val papa = insumos().single { it.nombre == "Papa" }
        val unidad = db.unidadMedidaDao().obtenerPorId(papa.unidadPreferidaId!!)
        assertEquals("qq", unidad?.abreviatura)
        assertEquals("Verduras y tubérculos", papa.categoria)
    }

    @Test
    fun elGasNoEsInsumo() = runTest {
        // El gas (garrafa) va en Otros gastos, no en insumos (ESPECIFICACION §6.2).
        assertTrue(insumos().none { it.nombre == "Gas" || it.nombre == "Garrafa" })
    }

    private suspend fun insumos() = db.insumoDao().observar(incluirInactivos = true).first().map { it.insumo }
}
