package com.galu.restaurante.core.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * Cálculos de semanas y meses, y formatos de fecha en español de Bolivia (ESPECIFICACION §5.2).
 *
 * Los nombres de días y meses están escritos aquí y no se piden a `DateTimeFormatter`,
 * porque con el locale `es-BO` Java agrega un punto a las abreviaturas («dic.», «dom.»).
 */
object Fechas {

    private val DIAS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
    private val DIAS_CORTOS = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")
    private val INICIALES = listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do")
    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    )
    private val MESES_CORTOS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

    /** Primer día de la semana que contiene [fecha]. */
    fun inicioSemana(fecha: LocalDate, primerDia: DayOfWeek): LocalDate =
        fecha.with(TemporalAdjusters.previousOrSame(primerDia))

    /** Último día de la semana que contiene [fecha] (inicio + 6 días). */
    fun finSemana(fecha: LocalDate, primerDia: DayOfWeek): LocalDate =
        inicioSemana(fecha, primerDia).plusDays(6)

    /** Los 7 días de la semana que contiene [fecha], en orden. */
    fun diasDeLaSemana(fecha: LocalDate, primerDia: DayOfWeek): List<LocalDate> {
        val inicio = inicioSemana(fecha, primerDia)
        return (0L until 7L).map { inicio.plusDays(it) }
    }

    /** Todos los días del mes, en orden. */
    fun diasDelMes(mes: YearMonth): List<LocalDate> =
        (1..mes.lengthOfMonth()).map { mes.atDay(it) }

    /**
     * Semanas que tocan el mes, recortadas a los días del mes. Así la suma de las semanas
     * da el total del mes.
     */
    fun semanasDelMes(mes: YearMonth, primerDia: DayOfWeek): List<SemanaDelMes> {
        val semanas = mutableListOf<SemanaDelMes>()
        var inicio = mes.atDay(1)
        val ultimo = mes.atEndOfMonth()
        while (!inicio.isAfter(ultimo)) {
            val fin = minOf(finSemana(inicio, primerDia), ultimo)
            semanas += SemanaDelMes(inicio, fin)
            inicio = fin.plusDays(1)
        }
        return semanas
    }

    /** «Domingo 13 de diciembre», o «Domingo 13 de diciembre de 2025» si no es del año de [hoy]. */
    fun formatoLargo(fecha: LocalDate, hoy: LocalDate): String {
        val texto = "${nombreDia(fecha).mayusculaInicial()} ${fecha.dayOfMonth} de ${nombreMes(fecha.monthValue)}"
        return if (fecha.year == hoy.year) texto else "$texto de ${fecha.year}"
    }

    /** «13/12/2026». */
    fun formatoCorto(fecha: LocalDate): String =
        "${dos(fecha.dayOfMonth)}/${dos(fecha.monthValue)}/${fecha.year}"

    /** «05/12» si es del año de [hoy]; si no, «05/12/2025». */
    fun formatoDiaMes(fecha: LocalDate, hoy: LocalDate): String =
        if (fecha.year == hoy.year) "${dos(fecha.dayOfMonth)}/${dos(fecha.monthValue)}" else formatoCorto(fecha)

    /** «Dom 13», para filas de tabla. */
    fun formatoFila(fecha: LocalDate): String =
        "${diaCorto(fecha).mayusculaInicial()} ${fecha.dayOfMonth}"

    /**
     * Rango de una semana: «lun 7 – dom 13 dic 2026». Si cruza de mes:
     * «lun 28 dic – dom 3 ene 2027» (y lo mismo si cruza de año).
     */
    fun formatoSemana(inicio: LocalDate, fin: LocalDate = inicio.plusDays(6)): String {
        val desde = if (inicio.monthValue == fin.monthValue && inicio.year == fin.year) {
            "${diaCorto(inicio)} ${inicio.dayOfMonth}"
        } else {
            "${diaCorto(inicio)} ${inicio.dayOfMonth} ${mesCorto(inicio.monthValue)}"
        }
        val hasta = "${diaCorto(fin)} ${fin.dayOfMonth} ${mesCorto(fin.monthValue)} ${fin.year}"
        return "$desde – $hasta"
    }

    /** «Lu», «Ma», «Mi»… para las barras del gráfico de una semana. */
    fun inicialDia(fecha: LocalDate): String = INICIALES[fecha.dayOfWeek.value - 1]

    /** «Lunes», «Domingo»… (para elegir el primer día de la semana). */
    fun nombreDia(dia: DayOfWeek): String = DIAS[dia.value - 1].mayusculaInicial()

    /** «1–6», o «31» si es un solo día: un tramo dentro de un mes (gráfico del mes). */
    fun formatoRangoDias(inicio: LocalDate, fin: LocalDate): String =
        if (inicio == fin) "${inicio.dayOfMonth}" else "${inicio.dayOfMonth}–${fin.dayOfMonth}"

    /** «Diciembre 2026». */
    fun formatoMes(mes: YearMonth): String =
        "${nombreMes(mes.monthValue).mayusculaInicial()} ${mes.year}"

    private fun nombreDia(fecha: LocalDate) = DIAS[fecha.dayOfWeek.value - 1]
    private fun diaCorto(fecha: LocalDate) = DIAS_CORTOS[fecha.dayOfWeek.value - 1]
    private fun nombreMes(mes: Int) = MESES[mes - 1]
    private fun mesCorto(mes: Int) = MESES_CORTOS[mes - 1]
    private fun dos(n: Int) = n.toString().padStart(2, '0')
    private fun String.mayusculaInicial() = replaceFirstChar { it.uppercaseChar() }
}

/** Una semana dentro de un mes, con los días recortados al mes. */
data class SemanaDelMes(val inicio: LocalDate, val fin: LocalDate)
