package com.galu.restaurante.core.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Tipo de periodo que muestra `SelectorPeriodo`. */
enum class ModoPeriodo { DIA, SEMANA, MES }

/** Navegación entre periodos (día, semana o mes) para `SelectorPeriodo`. */
object Periodo {

    /** Primer día del periodo que contiene [fecha]. */
    fun inicio(fecha: LocalDate, modo: ModoPeriodo, primerDia: DayOfWeek): LocalDate = when (modo) {
        ModoPeriodo.DIA -> fecha
        ModoPeriodo.SEMANA -> Fechas.inicioSemana(fecha, primerDia)
        ModoPeriodo.MES -> fecha.withDayOfMonth(1)
    }

    /** Inicio del periodo que está [pasos] periodos antes (negativo) o después (positivo). */
    fun mover(fecha: LocalDate, modo: ModoPeriodo, pasos: Long, primerDia: DayOfWeek): LocalDate {
        val base = inicio(fecha, modo, primerDia)
        return when (modo) {
            ModoPeriodo.DIA -> base.plusDays(pasos)
            ModoPeriodo.SEMANA -> base.plusWeeks(pasos)
            ModoPeriodo.MES -> base.plusMonths(pasos)
        }
    }

    /**
     * Si se puede pasar al periodo siguiente: su primer día no puede quedar después de
     * [hoy] + [maxDiasFuturos].
     */
    fun puedeAvanzar(
        fecha: LocalDate,
        modo: ModoPeriodo,
        hoy: LocalDate,
        primerDia: DayOfWeek,
        maxDiasFuturos: Int = 0,
    ): Boolean = !mover(fecha, modo, 1, primerDia).isAfter(hoy.plusDays(maxDiasFuturos.toLong()))

    /** Texto del periodo: «Domingo 13 de diciembre», «lun 7 – dom 13 dic 2026» o «Diciembre 2026». */
    fun etiqueta(fecha: LocalDate, modo: ModoPeriodo, hoy: LocalDate, primerDia: DayOfWeek): String =
        when (modo) {
            ModoPeriodo.DIA -> Fechas.formatoLargo(fecha, hoy)
            ModoPeriodo.SEMANA -> Fechas.formatoSemana(Fechas.inicioSemana(fecha, primerDia))
            ModoPeriodo.MES -> Fechas.formatoMes(YearMonth.from(fecha))
        }
}
