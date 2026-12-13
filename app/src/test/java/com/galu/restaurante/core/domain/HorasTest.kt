package com.galu.restaurante.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class HorasTest {

    @Test
    fun minutosTrabajados_mismoDia() {
        assertEquals(480, Horas.minutosTrabajados(LocalTime.of(8, 0), LocalTime.of(16, 0)))
        assertEquals(0, Horas.minutosTrabajados(LocalTime.of(8, 0), LocalTime.of(8, 0)))
    }

    @Test
    fun minutosTrabajados_cruzaLaMedianoche() {
        assertEquals(450, Horas.minutosTrabajados(LocalTime.of(18, 0), LocalTime.of(1, 30)))
    }

    @Test
    fun minutosTrabajados_conUnValorNulo() {
        assertNull(Horas.minutosTrabajados(LocalTime.of(8, 0), null))
        assertNull(Horas.minutosTrabajados(null, LocalTime.of(16, 0)))
        assertNull(Horas.minutosTrabajados(null, null))
    }

    @Test
    fun formatearDuracion() {
        assertEquals("8 h", Horas.formatearDuracion(480))
        assertEquals("7 h 30 min", Horas.formatearDuracion(450))
        assertEquals("45 min", Horas.formatearDuracion(45))
        assertEquals("0 min", Horas.formatearDuracion(0))
    }

    @Test
    fun formatearHora() {
        assertEquals("08:05", Horas.formatearHora(LocalTime.of(8, 5)))
        assertEquals("16:00", Horas.formatearHora(LocalTime.of(16, 0)))
    }
}
