package com.galu.restaurante.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class FechasTest {

    private val domingo13 = LocalDate.of(2026, 12, 13)
    private val miercoles9 = LocalDate.of(2026, 12, 9)

    @Test
    fun inicioSemana_empiezaEnLunes() {
        assertEquals(LocalDate.of(2026, 12, 7), Fechas.inicioSemana(miercoles9, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 12, 7), Fechas.inicioSemana(domingo13, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 12, 13), Fechas.finSemana(miercoles9, DayOfWeek.MONDAY))
    }

    @Test
    fun inicioSemana_empiezaEnDomingo() {
        assertEquals(LocalDate.of(2026, 12, 6), Fechas.inicioSemana(miercoles9, DayOfWeek.SUNDAY))
        assertEquals(domingo13, Fechas.inicioSemana(domingo13, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 19), Fechas.finSemana(domingo13, DayOfWeek.SUNDAY))
    }

    @Test
    fun diasDeLaSemana_sonSieteEnOrden() {
        val dias = Fechas.diasDeLaSemana(miercoles9, DayOfWeek.MONDAY)
        assertEquals(7, dias.size)
        assertEquals(LocalDate.of(2026, 12, 7), dias.first())
        assertEquals(domingo13, dias.last())
    }

    @Test
    fun diasDelMes_incluidoFebrero() {
        assertEquals(31, Fechas.diasDelMes(YearMonth.of(2026, 12)).size)
        assertEquals(30, Fechas.diasDelMes(YearMonth.of(2026, 11)).size)
        assertEquals(28, Fechas.diasDelMes(YearMonth.of(2026, 2)).size)
        assertEquals(29, Fechas.diasDelMes(YearMonth.of(2028, 2)).size)
        assertEquals(LocalDate.of(2028, 2, 29), Fechas.diasDelMes(YearMonth.of(2028, 2)).last())
    }

    @Test
    fun semanasDelMes_recortadasAlMes() {
        // Diciembre 2026 empieza en martes y termina en jueves.
        val semanas = Fechas.semanasDelMes(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(5, semanas.size)
        assertEquals(SemanaDelMes(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6)), semanas.first())
        assertEquals(SemanaDelMes(LocalDate.of(2026, 12, 7), domingo13), semanas[1])
        assertEquals(SemanaDelMes(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31)), semanas.last())
        // Febrero 2027 empieza en lunes: 4 semanas completas.
        assertEquals(4, Fechas.semanasDelMes(YearMonth.of(2027, 2), DayOfWeek.MONDAY).size)
    }

    @Test
    fun formatoLargo() {
        assertEquals("Domingo 13 de diciembre", Fechas.formatoLargo(domingo13, hoy = domingo13))
        assertEquals("Lunes 7 de diciembre", Fechas.formatoLargo(LocalDate.of(2026, 12, 7), hoy = domingo13))
        assertEquals(
            "Domingo 13 de diciembre de 2026",
            Fechas.formatoLargo(domingo13, hoy = LocalDate.of(2027, 1, 5)),
        )
        assertEquals("Miércoles 9 de diciembre", Fechas.formatoLargo(miercoles9, hoy = domingo13))
    }

    @Test
    fun formatoCortoYFila() {
        assertEquals("13/12/2026", Fechas.formatoCorto(domingo13))
        assertEquals("05/01/2027", Fechas.formatoCorto(LocalDate.of(2027, 1, 5)))
        assertEquals("Dom 13", Fechas.formatoFila(domingo13))
        assertEquals("Mié 9", Fechas.formatoFila(miercoles9))
    }

    @Test
    fun formatoDiaMes_conAnioSoloSiEsDeOtroAnio() {
        assertEquals("05/12", Fechas.formatoDiaMes(LocalDate.of(2026, 12, 5), hoy = domingo13))
        assertEquals("28/12/2025", Fechas.formatoDiaMes(LocalDate.of(2025, 12, 28), hoy = domingo13))
    }

    @Test
    fun formatoSemana() {
        assertEquals("lun 7 – dom 13 dic 2026", Fechas.formatoSemana(LocalDate.of(2026, 12, 7)))
    }

    @Test
    fun formatoSemana_cruzaDeMesYDeAno() {
        assertEquals("lun 28 dic – dom 3 ene 2027", Fechas.formatoSemana(LocalDate.of(2026, 12, 28)))
        assertEquals("lun 30 nov – dom 6 dic 2026", Fechas.formatoSemana(LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun formatoMes() {
        assertEquals("Diciembre 2026", Fechas.formatoMes(YearMonth.of(2026, 12)))
        assertEquals("Enero 2027", Fechas.formatoMes(YearMonth.of(2027, 1)))
    }

    @Test
    fun inicialYNombreDelDia() {
        assertEquals("Lu", Fechas.inicialDia(LocalDate.of(2026, 12, 7)))
        assertEquals("Sá", Fechas.inicialDia(LocalDate.of(2026, 12, 12)))
        assertEquals("Do", Fechas.inicialDia(LocalDate.of(2026, 12, 13)))
        assertEquals("Lunes", Fechas.nombreDia(DayOfWeek.MONDAY))
        assertEquals("Miércoles", Fechas.nombreDia(DayOfWeek.WEDNESDAY))
    }

    @Test
    fun formatoRangoDias() {
        assertEquals("1–6", Fechas.formatoRangoDias(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6)))
        assertEquals("31", Fechas.formatoRangoDias(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 31)))
    }
}
