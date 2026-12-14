package com.galu.restaurante.core.data.backup

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.domain.CalculadoraResumen
import com.galu.restaurante.feature.pedidos.data.CobradoPorDia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExportadorCsvTest {
    @Test
    fun resumenTieneBomEncabezadoExactoMontosYTotal() {
        val lunes = LocalDate.of(2026, 12, 7)
        val martes = lunes.plusDays(1)
        val domingo = lunes.plusDays(6)
        val resumen = CalculadoraResumen.resumen(
            desde = lunes,
            hasta = domingo,
            hoy = domingo,
            cierres = mapOf(lunes to 150_000L, martes to 125_000L),
            insumos = listOf(TotalPorDia(lunes, 64_500), TotalPorDia(martes, 23_000)),
            sueldos = emptyList(),
            otros = listOf(TotalPorDia(lunes, 2_250)),
            cobrados = listOf(CobradoPorDia(lunes, 6_200, 1), CobradoPorDia(martes, 4_000, 1)),
        )
        val filas = ExportadorCsv.resumen(resumen).trimEnd().lines()
        assertEquals(
            "\uFEFFFecha;Ingresos;Pedidos cobrados;Insumos;Sueldos;Otros gastos;Gastos totales;Neto;Tiene cierre",
            filas.first(),
        )
        assertEquals("07/12/2026;1500,00;62,00;645,00;0,00;22,50;667,50;832,50;Sí", filas[1])
        assertEquals("09/12/2026;;0,00;0,00;0,00;0,00;0,00;0,00;No", filas[3])
        assertEquals("TOTAL;2750,00;102,00;875,00;0,00;22,50;897,50;1852,50;", filas.last())
    }

    @Test
    fun escapaSeparadorComillasYSaltosDeLinea() {
        assertEquals(
            "\uFEFFNota;Monto\r\n\"Gas; factura \"\"A\"\"\nPendiente\";-15,50\r\n",
            ExportadorCsv.documento(listOf("Nota", "Monto"), sequenceOf(listOf("Gas; factura \"A\"\nPendiente", "-15,50"))),
        )
        assertEquals("'=1+1", ExportadorCsv.texto("=1+1"))
    }
}
