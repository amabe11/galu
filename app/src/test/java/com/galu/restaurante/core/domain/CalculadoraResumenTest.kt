package com.galu.restaurante.core.domain

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.feature.pedidos.data.CobradoPorDia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Escenario de la ESPECIFICACION §11: el Día 1 es el lunes 7 de diciembre de 2026. */
class CalculadoraResumenTest {

    private val dia1 = LocalDate.of(2026, 12, 7)
    private val dia2 = dia1.plusDays(1)
    private val domingo = LocalDate.of(2026, 12, 13)

    private val cierres = mapOf(dia1 to 150_000L, dia2 to 125_000L)

    // Papa Bs 600 y cebolla Bs 45 el día 1; pollo Bs 230 el día 2.
    private val insumos = listOf(
        TotalPorDia(dia1, 60_000),
        TotalPorDia(dia1, 4_500),
        TotalPorDia(dia2, 23_000),
    )
    private val otros = listOf(TotalPorDia(dia1, 2_250))
    private val cobrados = listOf(CobradoPorDia(dia1, 6_200, 1), CobradoPorDia(dia2, 4_000, 1))

    private fun semana(
        hoy: LocalDate,
        primerDia: DayOfWeek = DayOfWeek.MONDAY,
        fecha: LocalDate = dia1,
        sueldos: List<TotalPorDia> = emptyList(),
    ) = CalculadoraResumen.resumen(
        desde = Fechas.inicioSemana(fecha, primerDia),
        hasta = Fechas.finSemana(fecha, primerDia),
        hoy = hoy,
        cierres = cierres,
        insumos = insumos,
        sueldos = sueldos,
        otros = otros,
        cobrados = cobrados,
    )

    @Test
    fun dia1_ingresosPedidosGastosYNeto() {
        val dia = semana(hoy = domingo).dias.first()
        assertEquals(dia1, dia.fecha)
        assertEquals(150_000L, dia.ingresosCentavos)
        assertEquals(6_200L, dia.cobradoPedidosCentavos)
        assertEquals(1, dia.pedidosCobrados)
        assertEquals(64_500L, dia.gastosInsumosCentavos)
        assertEquals(2_250L, dia.gastosOtrosCentavos)
        assertEquals(66_750L, dia.gastosTotalCentavos)
        assertEquals(83_250L, dia.netoCentavos)
        assertTrue(dia.tieneCierre)
        assertFalse(dia.faltaCierre)
    }

    @Test
    fun dia2_ingresosPedidosGastosYNeto() {
        val dia = semana(hoy = domingo).dias[1]
        assertEquals(125_000L, dia.ingresosCentavos)
        assertEquals(4_000L, dia.cobradoPedidosCentavos)
        assertEquals(23_000L, dia.gastosTotalCentavos)
        assertEquals(102_000L, dia.netoCentavos)
    }

    @Test
    fun semana_totalesYCincoDiasSinCierre() {
        val resumen = semana(hoy = domingo)
        assertEquals(7, resumen.dias.size)
        assertEquals(275_000L, resumen.ingresosCentavos)
        assertEquals(89_750L, resumen.gastosTotalCentavos)
        assertEquals(87_500L, resumen.gastosInsumosCentavos)
        assertEquals(0L, resumen.gastosSueldosCentavos)
        assertEquals(2_250L, resumen.gastosOtrosCentavos)
        assertEquals(185_250L, resumen.netoCentavos)
        assertEquals(10_200L, resumen.cobradoPedidosCentavos)
        assertEquals(2, resumen.pedidosCobrados)
        // Del miércoles 9 al domingo 13 (hoy incluido) falta el cierre.
        assertEquals(5, resumen.diasSinCierre)
        assertEquals((9..13).toList(), resumen.dias.filter { it.faltaCierre }.map { it.fecha.dayOfMonth })
        // Un día sin cierre cuenta como 0 en las sumas.
        assertNull(resumen.dias[2].ingresosCentavos)
        assertEquals(0L, resumen.dias[2].netoCentavos)
    }

    @Test
    fun desglose_conPorcentajesRedondeados() {
        val desglose = semana(hoy = domingo).desglose
        assertEquals(
            listOf(
                GastoPorTipo(TipoGasto.INSUMOS, 87_500, 97),
                GastoPorTipo(TipoGasto.SUELDOS, 0, null),
                GastoPorTipo(TipoGasto.OTROS, 2_250, 3),
            ),
            desglose,
        )
    }

    @Test
    fun diasFuturos_noSeMarcanComoFaltaCierre() {
        val resumen = semana(hoy = LocalDate.of(2026, 12, 9))
        assertEquals(listOf(10, 11, 12, 13), resumen.dias.filter { it.esFuturo }.map { it.fecha.dayOfMonth })
        assertEquals(listOf(9), resumen.dias.filter { it.faltaCierre }.map { it.fecha.dayOfMonth })
        assertEquals(1, resumen.diasSinCierre)
    }

    @Test
    fun semanaQueEmpiezaEnDomingo_cambiaElRango() {
        val resumen = semana(hoy = domingo, primerDia = DayOfWeek.SUNDAY)
        assertEquals(LocalDate.of(2026, 12, 6), resumen.desde)
        assertEquals(LocalDate.of(2026, 12, 12), resumen.hasta)
        assertEquals(275_000L, resumen.ingresosCentavos)
        // El domingo 6 y del miércoles 9 al sábado 12.
        assertEquals(5, resumen.diasSinCierre)

        // La semana del domingo 13 empieza ese mismo día y no tiene datos.
        val siguiente = semana(hoy = domingo, primerDia = DayOfWeek.SUNDAY, fecha = domingo)
        assertEquals(domingo, siguiente.desde)
        assertEquals(LocalDate.of(2026, 12, 19), siguiente.hasta)
        assertEquals(0L, siguiente.ingresosCentavos)
        assertEquals(1, siguiente.diasSinCierre)
    }

    @Test
    fun mes_losSueldosCuentanPorFechaDePago() {
        val mes = YearMonth.of(2026, 12)
        val sueldos = listOf(TotalPorDia(mes.atDay(15), 50_000), TotalPorDia(mes.atEndOfMonth(), 200_000))
        val resumen = CalculadoraResumen.resumen(
            desde = mes.atDay(1),
            hasta = mes.atEndOfMonth(),
            hoy = LocalDate.of(2027, 1, 5),
            cierres = cierres,
            insumos = insumos,
            sueldos = sueldos + TotalPorDia(LocalDate.of(2027, 1, 2), 99_900),
            otros = otros,
            cobrados = cobrados,
        )
        assertEquals(31, resumen.dias.size)
        assertEquals(250_000L, resumen.gastosSueldosCentavos)
        assertEquals(339_750L, resumen.gastosTotalCentavos)
        assertEquals(-64_750L, resumen.netoCentavos)

        // Las semanas del mes suman lo mismo que el mes.
        val tramos = resumen.tramosPorSemana(Fechas.semanasDelMes(mes, DayOfWeek.MONDAY))
        assertEquals(5, tramos.size)
        assertEquals(resumen.ingresosCentavos, tramos.sumOf { it.ingresosCentavos })
        assertEquals(resumen.gastosTotalCentavos, tramos.sumOf { it.gastosCentavos })
        assertEquals(66_750L + 23_000L, tramos[1].gastosCentavos)
    }

    @Test
    fun tramos_semanasFuturasSinBarras() {
        val mes = YearMonth.of(2026, 12)
        val resumen = CalculadoraResumen.resumen(
            mes.atDay(1), mes.atEndOfMonth(), domingo, cierres, insumos, emptyList(), otros, cobrados,
        )
        val tramos = resumen.tramosPorSemana(Fechas.semanasDelMes(mes, DayOfWeek.MONDAY))
        // Semanas: 1–6, 7–13, 14–20, 21–27 y 28–31. Hoy es el 13.
        assertEquals(listOf(false, false, true, true, true), tramos.map { it.esFuturo })
        assertEquals(7, resumen.tramosPorDia().take(7).size)
    }

    @Test
    fun porcentaje_redondeaYSinTotal() {
        assertEquals(97, CalculadoraResumen.porcentaje(87_500, 89_750))
        assertEquals(3, CalculadoraResumen.porcentaje(2_250, 89_750))
        assertEquals(50, CalculadoraResumen.porcentaje(1, 2))
        assertEquals(100, CalculadoraResumen.porcentaje(5, 5))
        assertNull(CalculadoraResumen.porcentaje(0, 10))
        assertNull(CalculadoraResumen.porcentaje(10, 0))
    }
}
