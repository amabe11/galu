package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.insumos.data.TipoUnidad
import java.math.BigDecimal
import java.math.RoundingMode

/** Conversión de unidades y precios unitarios de insumos (ESPECIFICACION §5.4). */
object Unidades {

    /** Cantidad expresada en la unidad base (kg, L o u). Nulo si la unidad no tiene factor. */
    fun cantidadEnBase(cantidad: Double, factorABase: Double?): Double? =
        factorABase?.let { enBase(cantidad, it).toDouble() }

    /** Precio por la unidad de la compra, en centavos, redondeado HALF_UP. */
    fun precioPorUnidad(precioTotalCentavos: Long, cantidad: Double): Long =
        dividir(precioTotalCentavos, BigDecimal.valueOf(cantidad))

    /** Precio por unidad base, en centavos, redondeado HALF_UP. Nulo si la unidad no tiene factor. */
    fun precioPorBase(precioTotalCentavos: Long, cantidad: Double, factorABase: Double?): Long? =
        factorABase?.let { dividir(precioTotalCentavos, enBase(cantidad, it)) }

    /** Abreviatura de la unidad base del tipo: «kg», «L» o «u». Nulo para OTRO. */
    fun abreviaturaBase(tipo: TipoUnidad): String? = when (tipo) {
        TipoUnidad.PESO -> "kg"
        TipoUnidad.VOLUMEN -> "L"
        TipoUnidad.CANTIDAD -> "u"
        TipoUnidad.OTRO -> null
    }

    /** Cantidad sin ceros de más y con coma decimal: `4.0 → "4"`, `2.5 → "2,5"`. */
    fun formatearCantidad(cantidad: Double): String =
        BigDecimal.valueOf(cantidad).stripTrailingZeros().toPlainString().replace('.', ',')

    private fun enBase(cantidad: Double, factor: Double): BigDecimal =
        BigDecimal.valueOf(cantidad).multiply(BigDecimal.valueOf(factor))

    private fun dividir(centavos: Long, divisor: BigDecimal): Long =
        BigDecimal.valueOf(centavos).divide(divisor, 0, RoundingMode.HALF_UP).toLong()
}
