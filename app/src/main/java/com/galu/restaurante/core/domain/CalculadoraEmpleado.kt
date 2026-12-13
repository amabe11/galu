package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.TipoPago
import java.time.LocalDate
import java.time.YearMonth

/** Resumen de un empleado en un mes (ESPECIFICACION §5.9). */
data class ResumenEmpleado(
    val diasTrabajados: Int,
    /** Suma de las asistencias completas (con llegada y salida). */
    val minutosTrabajados: Int,
    /** Pagos cuyo periodo es el mes, sin importar la fecha en que se hicieron. */
    val pagosCentavos: Long,
    val sueldoCentavos: Long?,
    /** Sueldo − pagos. Nulo si el empleado no tiene sueldo de referencia. */
    val saldoCentavos: Long?,
    /** Cobrado en pedidos de afuera en el mes (ESPECIFICACION §5.8). No se suma a ningún total. */
    val cobradoEnPedidosCentavos: Long,
) {
    /** Tiene sueldo de referencia y ya no se le debe nada. */
    val pagadoCompleto: Boolean get() = saldoCentavos != null && saldoCentavos <= 0
}

/** Cálculos de sueldos y asistencia de un empleado. Funciones puras. */
object CalculadoraEmpleado {

    /** Último día del mes en que todavía se sugiere pagar el sueldo del mes anterior. */
    private const val ULTIMO_DIA_SUELDO_ATRASADO = 10

    /**
     * Resumen del [mes]. Las asistencias cuentan por su fecha y los pagos por su periodo:
     * los que no son de ese mes se ignoran.
     */
    fun resumenMes(
        mes: YearMonth,
        asistencias: List<AsistenciaEntity>,
        pagos: List<PagoEmpleadoEntity>,
        sueldoCentavos: Long?,
        cobradoEnPedidosCentavos: Long = 0,
    ): ResumenEmpleado {
        val delMes = asistencias.filter { YearMonth.from(it.fecha) == mes }
        val minutos = delMes.sumOf { Horas.minutosTrabajados(it.horaEntrada, it.horaSalida) ?: 0 }
        val pagado = pagos.filter { it.periodo == mes }.sumOf { it.montoCentavos }
        return ResumenEmpleado(
            diasTrabajados = delMes.size,
            minutosTrabajados = minutos,
            pagosCentavos = pagado,
            sueldoCentavos = sueldoCentavos,
            saldoCentavos = sueldoCentavos?.let { it - pagado },
            cobradoEnPedidosCentavos = cobradoEnPedidosCentavos,
        )
    }

    /**
     * Mes al que se sugiere asignar un pago: el de la fecha, salvo un sueldo pagado entre el
     * día 1 y el 10, que se sugiere para el mes anterior.
     */
    fun periodoSugerido(fecha: LocalDate, tipo: TipoPago): YearMonth {
        val mes = YearMonth.from(fecha)
        return if (tipo == TipoPago.SUELDO && fecha.dayOfMonth <= ULTIMO_DIA_SUELDO_ATRASADO) mes.minusMonths(1) else mes
    }
}
