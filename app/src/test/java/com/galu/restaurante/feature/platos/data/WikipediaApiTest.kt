package com.galu.restaurante.feature.platos.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal fun ejemploWikipedia(nombre: String): String =
    checkNotNull(WikipediaApiTest::class.java.getResource("/wikipedia/$nombre.json")).readText()

class WikipediaApiTest {
    @Test
    fun parseaCamposOpcionalesSinDependerDeCamposNuevos() {
        val busqueda = jsonWikipedia.decodeFromString<WikipediaBusqueda>(ejemploWikipedia("busqueda"))
        assertEquals(3, busqueda.pages.size)
        assertNull(busqueda.pages[1].thumbnail)
        assertNull(busqueda.pages[1].description)
        val resumen = jsonWikipedia.decodeFromString<WikipediaResumen>(ejemploWikipedia("resumen"))
        assertEquals("La sopa de maní es un plato boliviano.", resumen.extract)
        val desambiguacion = jsonWikipedia.decodeFromString<WikipediaResumen>(ejemploWikipedia("desambiguacion"))
        assertEquals("disambiguation", desambiguacion.type)
        assertNull(desambiguacion.thumbnail)
    }

    @Test
    fun normalizaHttpsYAumentaSoloElTamanoDeLaMiniatura() {
        val original = checkNotNull(urlMiniatura("//upload.wikimedia.org/thumb/sopa.jpg/330px-sopa.jpg"))
        assertEquals("https://upload.wikimedia.org/thumb/sopa.jpg/330px-sopa.jpg", original.toString())
        assertEquals("/thumb/sopa.jpg/960px-sopa.jpg", miniaturaGrande(original).encodedPath)
        assertEquals("https://upload.wikimedia.org/sopa.jpg".toHttpUrl(), miniaturaGrande("https://upload.wikimedia.org/sopa.jpg".toHttpUrl()))
        assertNull(urlMiniatura("http://upload.wikimedia.org/sopa.jpg"))
        assertNull(urlMiniatura("https://otrositio.example/sopa.jpg"))
    }
}
