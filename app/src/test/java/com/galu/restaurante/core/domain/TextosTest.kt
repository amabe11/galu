package com.galu.restaurante.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextosTest {

    @Test
    fun normalizar_sinMayusculasNiTildes() {
        assertEquals("aji colorado", Textos.normalizar("  Ají   Colorado "))
        assertEquals("pina", Textos.normalizar("Piña"))
    }

    @Test
    fun contieneEIguales() {
        assertTrue(Textos.contiene("Sopa de maní", "MANI"))
        assertFalse(Textos.contiene("Silpancho", "pique"))
        assertTrue(Textos.iguales("Cajón", "cajon"))
    }
}
