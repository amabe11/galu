package com.galu.restaurante.feature.platos.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CatalogoPlatosTest {

    private val catalogo = CatalogoPlatosBolivianos(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun cargaLos51Platos() = runTest {
        assertEquals(51, catalogo.cargar().size)
    }

    @Test
    fun noHayNombresRepetidos() = runTest {
        val nombres = catalogo.cargar().map { it.nombre.lowercase() }
        assertEquals(nombres.size, nombres.toSet().size)
    }

    @Test
    fun cuatroTienenWiki() = runTest {
        val conWiki = catalogo.cargar().filter { it.wiki != null }
        assertEquals(4, conWiki.size)
        assertTrue(conWiki.any { it.nombre == "Silpancho" && it.wiki == "Silpancho" })
    }

    @Test
    fun todosTienenCategoria() = runTest {
        assertTrue(catalogo.cargar().all { it.categoria.isNotBlank() })
    }
}
