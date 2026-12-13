package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.insumos.data.TipoUnidad
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Precios de una compra: por la unidad de la compra y, si se puede convertir, por unidad base. */
data class PreciosCompra(
    val porUnidadCentavos: Long,
    val porBaseCentavos: Long?,
    /** «kg», «L» o «u». Nulo si la unidad es de tipo OTRO. */
    val abreviaturaBase: String?,
)

/** Datos de una compra que se necesitan para comparar su precio con otra. */
data class PrecioComparable(
    val precioTotalCentavos: Long,
    val cantidad: Double,
    val unidadId: Long,
    val tipo: TipoUnidad,
    val factorABase: Double?,
)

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

    /** Factor que vale para convertir: nulo si el tipo es OTRO aunque haya un factor guardado. */
    fun factorUtil(tipo: TipoUnidad, factorABase: Double?): Double? =
        if (tipo == TipoUnidad.OTRO) null else factorABase?.takeIf { it > 0 }

    /** Precio por unidad y por unidad base de una compra. */
    fun precios(precioTotalCentavos: Long, cantidad: Double, tipo: TipoUnidad, factorABase: Double?): PreciosCompra {
        val factor = factorUtil(tipo, factorABase)
        return PreciosCompra(
            porUnidadCentavos = precioPorUnidad(precioTotalCentavos, cantidad),
            porBaseCentavos = precioPorBase(precioTotalCentavos, cantidad, factor),
            abreviaturaBase = if (factor != null) abreviaturaBase(tipo) else null,
        )
    }

    /**
     * «Bs 150,00/qq · Bs 3,26/kg». Solo el precio por unidad si no hay unidad base o si la
     * unidad de la compra ya es la base (por ejemplo, kg).
     */
    fun textoPrecios(precios: PreciosCompra, abreviatura: String): String {
        val porUnidad = "${Dinero.formatear(precios.porUnidadCentavos)}/$abreviatura"
        val porBase = precios.porBaseCentavos ?: return porUnidad
        val base = precios.abreviaturaBase ?: return porUnidad
        if (base == abreviatura) return porUnidad
        return "$porUnidad · ${Dinero.formatear(porBase)}/$base"
    }

    /** «1 qq = 46 kg». Nulo si la unidad es de tipo OTRO o si ya es la unidad base. */
    fun textoEquivalencia(abreviatura: String, tipo: TipoUnidad, factorABase: Double?): String? {
        val factor = factorUtil(tipo, factorABase) ?: return null
        val base = abreviaturaBase(tipo) ?: return null
        if (base == abreviatura) return null
        return "1 $abreviatura = ${formatearCantidad(factor)} $base"
    }

    /**
     * Variación en % del precio de [actual] frente a [anterior], redondeada al entero (HALF_UP).
     * Se compara por unidad base; si alguna no tiene base (o las bases son distintas), se
     * compara por la misma unidad. Nulo si no se pueden comparar.
     */
    fun variacionPorcentaje(actual: PrecioComparable, anterior: PrecioComparable): Int? {
        val factorActual = factorUtil(actual.tipo, actual.factorABase)
        val factorAnterior = factorUtil(anterior.tipo, anterior.factorABase)
        val (cantidadActual, cantidadAnterior) = when {
            factorActual != null && factorAnterior != null && actual.tipo == anterior.tipo ->
                enBase(actual.cantidad, factorActual) to enBase(anterior.cantidad, factorAnterior)
            actual.unidadId == anterior.unidadId ->
                BigDecimal.valueOf(actual.cantidad) to BigDecimal.valueOf(anterior.cantidad)
            else -> return null
        }
        if (cantidadActual.signum() <= 0 || cantidadAnterior.signum() <= 0) return null
        if (actual.precioTotalCentavos <= 0 || anterior.precioTotalCentavos <= 0) return null
        val precioActual = BigDecimal.valueOf(actual.precioTotalCentavos).divide(cantidadActual, MathContext.DECIMAL64)
        val precioAnterior = BigDecimal.valueOf(anterior.precioTotalCentavos).divide(cantidadAnterior, MathContext.DECIMAL64)
        return precioActual.subtract(precioAnterior)
            .multiply(CIEN)
            .divide(precioAnterior, 0, RoundingMode.HALF_UP)
            .toInt()
    }

    /** «▲ +12 %», «▼ −5 %» o «= 0 %». */
    fun textoVariacion(porcentaje: Int): String = when {
        porcentaje > 0 -> "▲ +$porcentaje %"
        porcentaje < 0 -> "▼ −${-porcentaje} %"
        else -> "= 0 %"
    }

    /**
     * Lee una cantidad escrita por el usuario: «4», «2,5», «0.46» o «1.234,5».
     * Con un solo punto, el punto es decimal. Nulo si está vacía, no es un número o no es mayor que 0.
     */
    fun parsearCantidad(texto: String): Double? {
        val limpio = texto.trim().replace(" ", "")
        if (limpio.isEmpty() || !limpio.all { it.isDigit() || it == '.' || it == ',' }) return null
        val ultimaComa = limpio.lastIndexOf(',')
        val ultimoPunto = limpio.lastIndexOf('.')
        val normal = when {
            ultimaComa >= 0 && ultimoPunto >= 0 -> {
                val decimal = if (ultimaComa > ultimoPunto) ',' else '.'
                val miles = if (decimal == ',') '.' else ','
                if (limpio.count { it == decimal } > 1) return null
                limpio.replace(miles.toString(), "").replace(decimal, '.')
            }
            ultimaComa >= 0 -> if (limpio.count { it == ',' } > 1) return null else limpio.replace(',', '.')
            limpio.count { it == '.' } > 1 -> limpio.replace(".", "")
            else -> limpio
        }
        val valor = normal.toBigDecimalOrNull() ?: return null
        return valor.takeIf { it.signum() > 0 }?.toDouble()
    }

    /** Cantidad sin ceros de más y con coma decimal: `4.0 → "4"`, `2.5 → "2,5"`. */
    fun formatearCantidad(cantidad: Double): String =
        BigDecimal.valueOf(cantidad).stripTrailingZeros().toPlainString().replace('.', ',')

    private val CIEN = BigDecimal(100)

    private fun enBase(cantidad: Double, factor: Double): BigDecimal =
        BigDecimal.valueOf(cantidad).multiply(BigDecimal.valueOf(factor))

    private fun dividir(centavos: Long, divisor: BigDecimal): Long =
        BigDecimal.valueOf(centavos).divide(divisor, 0, RoundingMode.HALF_UP).toLong()
}
