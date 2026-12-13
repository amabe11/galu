package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.TipoPago
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class CalculadoraEmpleadoTest {

    private val diciembre = YearMonth.of(2026, 12)

    private fun asistencia(dia: Int, entrada: String?, salida: String?, mes: YearMonth = diciembre) = AsistenciaEntity(
        empleadoId = 1,
        fecha = mes.atDay(dia),
        horaEntrada = entrada?.let(LocalTime::parse),
        horaSalida = salida?.let(LocalTime::parse),
    )

    private fun pago(fecha: LocalDate, monto: Long, tipo: TipoPago, periodo: YearMonth) =
        PagoEmpleadoEntity(empleadoId = 1, fecha = fecha, montoCentavos = monto, tipo = tipo, periodo = periodo)

    @Test
    fun tresCompletasYUnaSinSalida_cuatroDiasYSoloLasCompletasSumanHoras() {
        val asistencias = listOf(
            asistencia(7, "08:00", "16:00"), // 8 h
            asistencia(8, "07:30", "15:00"), // 7 h 30 min
            asistencia(9, "18:00", "01:30"), // 7 h 30 min, pasa la medianoche
            asistencia(10, "08:00", null), // sin salida: cuenta el día, no las horas
        )
        val resumen = CalculadoraEmpleado.resumenMes(diciembre, asistencias, emptyList(), sueldoCentavos = null)
        assertEquals(4, resumen.diasTrabajados)
        assertEquals(480 + 450 + 450, resumen.minutosTrabajados)
    }

    @Test
    fun asistenciasDeOtroMes_noCuentan() {
        val asistencias = listOf(
            asistencia(30, "08:00", "16:00", mes = YearMonth.of(2026, 11)),
            asistencia(1, "08:00", "16:00"),
        )
        val resumen = CalculadoraEmpleado.resumenMes(diciembre, asistencias, emptyList(), sueldoCentavos = null)
        assertEquals(1, resumen.diasTrabajados)
        assertEquals(480, resumen.minutosTrabajados)
    }

    @Test
    fun adelantoYSueldoQueCompletanElSueldo_saldoCeroYPagadoCompleto() {
        val pagos = listOf(
            pago(diciembre.atDay(15), 50_000, TipoPago.ADELANTO, diciembre),
            pago(diciembre.atDay(30), 200_000, TipoPago.SUELDO, diciembre),
        )
        val resumen = CalculadoraEmpleado.resumenMes(diciembre, emptyList(), pagos, sueldoCentavos = 250_000)
        assertEquals(250_000, resumen.pagosCentavos)
        assertEquals(0L, resumen.saldoCentavos)
        assertTrue(resumen.pagadoCompleto)
    }

    @Test
    fun pagoConFechaDeEsteMesYPeriodoDelAnterior_noCuentaParaEsteMes() {
        val noviembre = YearMonth.of(2026, 11)
        val pagos = listOf(pago(diciembre.atDay(5), 200_000, TipoPago.SUELDO, noviembre))

        val diciembreResumen = CalculadoraEmpleado.resumenMes(diciembre, emptyList(), pagos, sueldoCentavos = 250_000)
        assertEquals(0L, diciembreResumen.pagosCentavos)
        assertEquals(250_000L, diciembreResumen.saldoCentavos)
        assertFalse(diciembreResumen.pagadoCompleto)

        val noviembreResumen = CalculadoraEmpleado.resumenMes(noviembre, emptyList(), pagos, sueldoCentavos = 250_000)
        assertEquals(200_000L, noviembreResumen.pagosCentavos)
        assertEquals(50_000L, noviembreResumen.saldoCentavos)
    }

    @Test
    fun pagoDeMas_saldoNegativoYPagadoCompleto() {
        val pagos = listOf(pago(diciembre.atDay(30), 300_000, TipoPago.SUELDO, diciembre))
        val resumen = CalculadoraEmpleado.resumenMes(diciembre, emptyList(), pagos, sueldoCentavos = 250_000)
        assertEquals(-50_000L, resumen.saldoCentavos)
        assertTrue(resumen.pagadoCompleto)
    }

    @Test
    fun sinSueldoDeReferencia_noHaySaldo() {
        val pagos = listOf(pago(diciembre.atDay(30), 100_000, TipoPago.BONO, diciembre))
        val resumen = CalculadoraEmpleado.resumenMes(diciembre, emptyList(), pagos, sueldoCentavos = null)
        assertEquals(100_000L, resumen.pagosCentavos)
        assertNull(resumen.saldoCentavos)
        assertFalse(resumen.pagadoCompleto)
    }

    @Test
    fun periodoSugerido_sueldoEl05SugiereElMesAnterior() {
        assertEquals(YearMonth.of(2026, 11), CalculadoraEmpleado.periodoSugerido(LocalDate.of(2026, 12, 5), TipoPago.SUELDO))
    }

    @Test
    fun periodoSugerido_adelantoEl05SugiereElMismoMes() {
        assertEquals(diciembre, CalculadoraEmpleado.periodoSugerido(LocalDate.of(2026, 12, 5), TipoPago.ADELANTO))
    }

    @Test
    fun periodoSugerido_limitesDelDia10() {
        assertEquals(YearMonth.of(2026, 11), CalculadoraEmpleado.periodoSugerido(LocalDate.of(2026, 12, 10), TipoPago.SUELDO))
        assertEquals(diciembre, CalculadoraEmpleado.periodoSugerido(LocalDate.of(2026, 12, 11), TipoPago.SUELDO))
        // Enero pasa al diciembre del año anterior.
        assertEquals(YearMonth.of(2026, 12), CalculadoraEmpleado.periodoSugerido(LocalDate.of(2027, 1, 3), TipoPago.SUELDO))
    }
}
