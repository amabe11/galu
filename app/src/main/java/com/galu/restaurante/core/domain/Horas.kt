package com.galu.restaurante.core.domain

import java.time.LocalTime

/** Cálculo y formato de horas trabajadas (ESPECIFICACION §5.3). */
object Horas {

    private const val MINUTOS_DEL_DIA = 1440

    /**
     * Minutos entre la entrada y la salida. Si la salida es antes que la entrada,
     * se pasó la medianoche y se suma un día. Nulo si falta alguna de las dos horas.
     */
    fun minutosTrabajados(entrada: LocalTime?, salida: LocalTime?): Int? {
        if (entrada == null || salida == null) return null
        val diferencia = minutoDelDia(salida) - minutoDelDia(entrada)
        return if (diferencia >= 0) diferencia else diferencia + MINUTOS_DEL_DIA
    }

    /** `480 → "8 h"`, `450 → "7 h 30 min"`, `45 → "45 min"`. */
    fun formatearDuracion(minutos: Int): String {
        val horas = minutos / 60
        val resto = minutos % 60
        return when {
            horas == 0 -> "$resto min"
            resto == 0 -> "$horas h"
            else -> "$horas h $resto min"
        }
    }

    /** «08:05». */
    fun formatearHora(hora: LocalTime): String = "${hora.hour.toString().padStart(2, '0')}:${hora.minute.toString().padStart(2, '0')}"

    private fun minutoDelDia(hora: LocalTime) = hora.hour * 60 + hora.minute
}
