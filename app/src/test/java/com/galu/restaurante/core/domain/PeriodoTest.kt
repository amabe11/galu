package com.galu.restaurante.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PeriodoTest {

    private val lunes = DayOfWeek.MONDAY
    private val hoy = LocalDate.of(2026, 12, 13) // domingo

    @Test
    fun mover() {
        assertEquals(LocalDate.of(2026, 12, 12), Periodo.mover(hoy, ModoPeriodo.DIA, -1, lunes))
        assertEquals(LocalDate.of(2026, 11, 30), Periodo.mover(hoy, ModoPeriodo.SEMANA, -1, lunes))
        assertEquals(LocalDate.of(2026, 11, 1), Periodo.mover(hoy, ModoPeriodo.MES, -1, lunes))
        assertEquals(LocalDate.of(2027, 1, 1), Periodo.mover(hoy, ModoPeriodo.MES, 1, lunes))
    }

    @Test
    fun puedeAvanzar_noPasaDelPeriodoActual() {
        assertFalse(Periodo.puedeAvanzar(hoy, ModoPeriodo.DIA, hoy, lunes))
        assertTrue(Periodo.puedeAvanzar(hoy.minusDays(1), ModoPeriodo.DIA, hoy, lunes))
        assertFalse(Periodo.puedeAvanzar(hoy, ModoPeriodo.SEMANA, hoy, lunes))
        assertTrue(Periodo.puedeAvanzar(hoy.minusWeeks(1), ModoPeriodo.SEMANA, hoy, lunes))
        assertFalse(Periodo.puedeAvanzar(hoy, ModoPeriodo.MES, hoy, lunes))
    }

    @Test
    fun puedeAvanzar_hastaSieteDiasParaPedidos() {
        assertTrue(Periodo.puedeAvanzar(hoy.plusDays(6), ModoPeriodo.DIA, hoy, lunes, maxDiasFuturos = 7))
        assertFalse(Periodo.puedeAvanzar(hoy.plusDays(7), ModoPeriodo.DIA, hoy, lunes, maxDiasFuturos = 7))
    }

    @Test
    fun etiqueta() {
        assertEquals("Domingo 13 de diciembre", Periodo.etiqueta(hoy, ModoPeriodo.DIA, hoy, lunes))
        assertEquals("lun 7 – dom 13 dic 2026", Periodo.etiqueta(hoy, ModoPeriodo.SEMANA, hoy, lunes))
        assertEquals("Diciembre 2026", Periodo.etiqueta(hoy, ModoPeriodo.MES, hoy, lunes))
    }
}
