package com.galu.restaurante.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DineroTest {

    @Test
    fun formatear_ejemplosDeLaEspecificacion() {
        assertEquals("Bs 0,00", Dinero.formatear(0))
        assertEquals("Bs 0,05", Dinero.formatear(5))
        assertEquals("Bs 1.234,50", Dinero.formatear(123450))
        assertEquals("Bs 1.234.567,89", Dinero.formatear(123456789))
        assertEquals("-Bs 300,00", Dinero.formatear(-30000))
    }

    @Test
    fun formatearSinSimbolo() {
        assertEquals("1.234,50", Dinero.formatearSinSimbolo(123450))
        assertEquals("0,00", Dinero.formatearSinSimbolo(0))
        assertEquals("-300,00", Dinero.formatearSinSimbolo(-30000))
    }

    @Test
    fun parsear_ejemplosValidos() {
        assertEquals(1200L, Dinero.parsear("12"))
        assertEquals(1250L, Dinero.parsear("12,5"))
        assertEquals(1250L, Dinero.parsear("12.50"))
        assertEquals(123450L, Dinero.parsear("1.234,50"))
        assertEquals(123450L, Dinero.parsear("1,234.50"))
        assertEquals(123400L, Dinero.parsear("1.234"))
        assertEquals(123456700L, Dinero.parsear("1.234.567"))
        assertEquals(1500L, Dinero.parsear("Bs 15"))
        assertEquals(5L, Dinero.parsear("0,05"))
    }

    @Test
    fun parsear_ejemplosInvalidos() {
        assertNull(Dinero.parsear(""))
        assertNull(Dinero.parsear("abc"))
        assertNull(Dinero.parsear("12,345"))
        assertNull(Dinero.parsear("-5"))
    }

    @Test
    fun parsear_otrosCasos() {
        assertEquals(1500L, Dinero.parsear("Bs. 15"))
        assertEquals(1500L, Dinero.parsear("  15  "))
        assertEquals(1250L, Dinero.parsear("12.5"))
        assertNull(Dinero.parsear("Bs"))
        assertNull(Dinero.parsear("1,2,3"))
        assertNull(Dinero.parsear("12.345,678"))
        assertNull(Dinero.parsear("99999999999999999999"))
    }

    @Test
    fun formatearYParsear_sonInversos() {
        listOf(0L, 5L, 1250L, 123450L, 123456789L).forEach {
            assertEquals(it, Dinero.parsear(Dinero.formatear(it)))
        }
    }
}
