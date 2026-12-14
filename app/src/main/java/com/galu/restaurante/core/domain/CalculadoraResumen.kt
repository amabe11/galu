package com.galu.restaurante.core.domain

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.feature.pedidos.data.CobradoPorDia
import java.time.LocalDate

/** Ingresos, gastos y neto de un día (ESPECIFICACION §5.5, §5.10 y §5.11). */
data class ResumenDia(
    val fecha: LocalDate,
    /** Monto del cierre del día. Nulo si el día no tiene cierre (en las sumas cuenta como 0). */
    val ingresosCentavos: Long?,
    /** Lo cobrado en pedidos ese día. Ya está dentro de los ingresos: no se suma. */
    val cobradoPedidosCentavos: Long,
    val pedidosCobrados: Int,
    val gastosInsumosCentavos: Long,
    val gastosSueldosCentavos: Long,
    val gastosOtrosCentavos: Long,
    /** Día posterior a hoy: no se marca «falta cierre». */
    val esFuturo: Boolean,
) {
    val gastosTotalCentavos: Long get() = gastosInsumosCentavos + gastosSueldosCentavos + gastosOtrosCentavos
    val tieneCierre: Boolean get() = ingresosCentavos != null

    /** Día que ya llegó y todavía no tiene cierre: se muestra «⚠ falta cierre». */
    val faltaCierre: Boolean get() = !tieneCierre && !esFuturo
    val netoCentavos: Long get() = (ingresosCentavos ?: 0) - gastosTotalCentavos
}

/** Los tres tipos de gasto del resumen. */
enum class TipoGasto { INSUMOS, SUELDOS, OTROS }

/**
 * Un tipo de gasto en el desglose. [porcentaje] es la parte del total de gastos, redondeada al
 * entero; es nulo cuando ese tipo no tuvo gastos.
 */
data class GastoPorTipo(val tipo: TipoGasto, val totalCentavos: Long, val porcentaje: Int?)

/** Ingresos y gastos de un tramo (un día, o una semana en el resumen del mes) para el gráfico. */
data class TramoResumen(
    val inicio: LocalDate,
    val fin: LocalDate,
    val ingresosCentavos: Long,
    val gastosCentavos: Long,
    /** El tramo empieza después de hoy: no tiene barras. */
    val esFuturo: Boolean,
)

/** Resumen de un periodo: un [ResumenDia] por cada día de [desde] a [hasta], y sus totales. */
data class ResumenPeriodo(
    val desde: LocalDate,
    val hasta: LocalDate,
    val dias: List<ResumenDia>,
) {
    val ingresosCentavos: Long = dias.sumOf { it.ingresosCentavos ?: 0 }
    val cobradoPedidosCentavos: Long = dias.sumOf { it.cobradoPedidosCentavos }
    val pedidosCobrados: Int = dias.sumOf { it.pedidosCobrados }
    val gastosInsumosCentavos: Long = dias.sumOf { it.gastosInsumosCentavos }
    val gastosSueldosCentavos: Long = dias.sumOf { it.gastosSueldosCentavos }
    val gastosOtrosCentavos: Long = dias.sumOf { it.gastosOtrosCentavos }
    val gastosTotalCentavos: Long = gastosInsumosCentavos + gastosSueldosCentavos + gastosOtrosCentavos
    val netoCentavos: Long = ingresosCentavos - gastosTotalCentavos
    val diasSinCierre: Int = dias.count { it.faltaCierre }

    /** Insumos · Sueldos · Otros, con su porcentaje del total de gastos. */
    val desglose: List<GastoPorTipo> = listOf(
        TipoGasto.INSUMOS to gastosInsumosCentavos,
        TipoGasto.SUELDOS to gastosSueldosCentavos,
        TipoGasto.OTROS to gastosOtrosCentavos,
    ).map { (tipo, monto) -> GastoPorTipo(tipo, monto, CalculadoraResumen.porcentaje(monto, gastosTotalCentavos)) }

    /** Un tramo por día (gráfico de la semana). */
    fun tramosPorDia(): List<TramoResumen> = dias.map {
        TramoResumen(it.fecha, it.fecha, it.ingresosCentavos ?: 0, it.gastosTotalCentavos, it.esFuturo)
    }

    /** Un tramo por cada semana de [semanas] (gráfico del mes, con `Fechas.semanasDelMes`). */
    fun tramosPorSemana(semanas: List<SemanaDelMes>): List<TramoResumen> = semanas.map { semana ->
        val delTramo = dias.filter { !it.fecha.isBefore(semana.inicio) && !it.fecha.isAfter(semana.fin) }
        TramoResumen(
            inicio = semana.inicio,
            fin = semana.fin,
            ingresosCentavos = delTramo.sumOf { it.ingresosCentavos ?: 0 },
            gastosCentavos = delTramo.sumOf { it.gastosTotalCentavos },
            esFuturo = delTramo.all { it.esFuturo },
        )
    }
}

/** Arma los resúmenes de Finanzas y de Hoy. Funciones puras (ESPECIFICACION §5.11). */
object CalculadoraResumen {

    /**
     * Resumen de [desde] a [hasta] (los dos incluidos). Los datos de fechas fuera del rango se
     * ignoran. Los días posteriores a [hoy] son futuros.
     *
     * @param cierres monto del cierre por fecha.
     * @param insumos total de las compras por día.
     * @param sueldos total de los pagos a empleados por día (según la fecha de pago).
     * @param otros total de los otros gastos por día.
     * @param cobrados lo cobrado en pedidos por día (según la fecha de cobro).
     */
    fun resumen(
        desde: LocalDate,
        hasta: LocalDate,
        hoy: LocalDate,
        cierres: Map<LocalDate, Long>,
        insumos: List<TotalPorDia>,
        sueldos: List<TotalPorDia>,
        otros: List<TotalPorDia>,
        cobrados: List<CobradoPorDia>,
    ): ResumenPeriodo {
        val insumosPorDia = sumarPorDia(insumos)
        val sueldosPorDia = sumarPorDia(sueldos)
        val otrosPorDia = sumarPorDia(otros)
        val cobradosPorDia = cobrados.groupBy { it.fecha }
        val dias = generateSequence(desde) { it.plusDays(1) }
            .takeWhile { !it.isAfter(hasta) }
            .map { fecha ->
                val cobradosDelDia = cobradosPorDia[fecha].orEmpty()
                ResumenDia(
                    fecha = fecha,
                    ingresosCentavos = cierres[fecha],
                    cobradoPedidosCentavos = cobradosDelDia.sumOf { it.totalCentavos },
                    pedidosCobrados = cobradosDelDia.sumOf { it.cantidad },
                    gastosInsumosCentavos = insumosPorDia[fecha] ?: 0,
                    gastosSueldosCentavos = sueldosPorDia[fecha] ?: 0,
                    gastosOtrosCentavos = otrosPorDia[fecha] ?: 0,
                    esFuturo = fecha.isAfter(hoy),
                )
            }
            .toList()
        return ResumenPeriodo(desde, hasta, dias)
    }

    /**
     * Porcentaje entero (redondeado hacia arriba desde ,5) de [parte] sobre [total]. Nulo si la
     * parte o el total son 0.
     */
    fun porcentaje(parte: Long, total: Long): Int? {
        if (parte <= 0 || total <= 0) return null
        return ((parte * 200 + total) / (total * 2)).toInt()
    }

    private fun sumarPorDia(totales: List<TotalPorDia>): Map<LocalDate, Long> =
        totales.groupBy { it.fecha }.mapValues { (_, lista) -> lista.sumOf { it.totalCentavos } }
}
