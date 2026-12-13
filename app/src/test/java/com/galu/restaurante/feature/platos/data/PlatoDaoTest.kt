package com.galu.restaurante.feature.platos.data

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.item
import com.galu.restaurante.prueba.pedido
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class PlatoDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: PlatoDao

    @Before
    fun crear() {
        db = baseEnMemoria()
        dao = db.platoDao()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun plato(nombre: String, categoria: String, activo: Boolean = true) =
        dao.insertar(
            PlatoEntity(
                nombre = nombre,
                categoria = categoria,
                precioCentavos = 2500,
                activo = activo,
                creadoEn = 0,
                actualizadoEn = 0,
            ),
        )

    @Test
    fun observar_ordenaPorCategoriaYNombre_yFiltraInactivos() = runTest {
        plato("Silpancho", "Platos")
        plato("Chairo", "Sopas")
        plato("Majadito", "Platos", activo = false)
        plato("Sopa de maní", "Sopas")

        val todos = dao.observar(incluirInactivos = true).first().map { it.nombre }
        assertEquals(listOf("Majadito", "Silpancho", "Chairo", "Sopa de maní"), todos)
        val activos = dao.observar(incluirInactivos = false).first().map { it.nombre }
        assertEquals(listOf("Silpancho", "Chairo", "Sopa de maní"), activos)
    }

    @Test
    fun categorias_distintasSinDistinguirMayusculas() = runTest {
        plato("Chairo", "Sopas")
        plato("Sopa de maní", "sopas")
        plato("Silpancho", "Platos")

        assertEquals(2, dao.categorias().first().size)
        assertEquals(listOf("platos", "sopas"), dao.categorias().first().map { it.lowercase() })
    }

    @Test
    fun existeNombre_sinDistinguirMayusculas_yExcluyendoElMismo() = runTest {
        val id = plato("Silpancho", "Platos")

        assertTrue(dao.existeNombre("silpancho", excluirId = 0))
        assertTrue(dao.existeNombre("SILPANCHO", excluirId = 0))
        assertFalse(dao.existeNombre("Silpancho", excluirId = id))
        assertFalse(dao.existeNombre("Chairo", excluirId = 0))
    }

    @Test
    fun contarUsosEnPedidos() = runTest {
        val silpancho = plato("Silpancho", "Platos")
        val chairo = plato("Chairo", "Sopas")
        db.pedido(
            db.cliente("Notaría López"),
            LocalDate.of(2026, 12, 7),
            5000,
            items = listOf(item(silpancho, "Silpancho", 2500, 2)),
        )

        assertEquals(1, dao.contarUsosEnPedidos(silpancho))
        assertEquals(0, dao.contarUsosEnPedidos(chairo))
    }
}
