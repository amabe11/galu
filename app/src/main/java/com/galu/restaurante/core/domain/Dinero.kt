package com.galu.restaurante.core.domain

import kotlin.math.abs

/**
 * Dinero en centavos (`Long`). Formatea como «Bs 1.234,50» y acepta al escribir
 * «12,5», «12.50» o «1.234,50» (ESPECIFICACION §5.1).
 */
object Dinero {

    private const val SIMBOLO = "Bs"

    /** `123450 → "Bs 1.234,50"`, `-30000 → "-Bs 300,00"`. */
    fun formatear(centavos: Long): String {
        val signo = if (centavos < 0) "-" else ""
        return "$signo$SIMBOLO ${formatearAbsoluto(centavos)}"
    }

    /** `123450 → "1.234,50"`, `-30000 → "-300,00"`. Para tablas y CSV. */
    fun formatearSinSimbolo(centavos: Long): String {
        val signo = if (centavos < 0) "-" else ""
        return signo + formatearAbsoluto(centavos)
    }

    private fun formatearAbsoluto(centavos: Long): String {
        val absoluto = abs(centavos)
        val enteros = (absoluto / 100).toString()
        val decimales = (absoluto % 100).toString().padStart(2, '0')
        val conMiles = enteros.reversed().chunked(3).joinToString(".").reversed()
        return "$conMiles,$decimales"
    }

    /**
     * Convierte el texto escrito por el usuario a centavos. Devuelve `null` si el texto
     * está vacío, tiene letras, más de 2 decimales o es negativo.
     */
    fun parsear(texto: String): Long? {
        var limpio = texto.filterNot { it.isWhitespace() }
        if (limpio.startsWith(SIMBOLO, ignoreCase = true)) {
            limpio = limpio.substring(SIMBOLO.length).removePrefix(".")
        }
        if (limpio.isEmpty() || limpio.any { it != '.' && it != ',' && !it.isAsciiDigit() }) return null

        val ultimoPunto = limpio.lastIndexOf('.')
        val ultimaComa = limpio.lastIndexOf(',')
        val (parteEntera, parteDecimal) = when {
            ultimoPunto >= 0 && ultimaComa >= 0 -> {
                // El último de los dos es el separador decimal; el otro, el de miles.
                val decimal = if (ultimoPunto > ultimaComa) '.' else ','
                val miles = if (decimal == '.') ',' else '.'
                dividir(limpio, decimal, miles) ?: return null
            }
            ultimaComa >= 0 -> dividir(limpio, ',', null) ?: return null
            ultimoPunto >= 0 -> {
                val puntos = limpio.count { it == '.' }
                val digitosDespues = limpio.length - ultimoPunto - 1
                if (puntos > 1 || digitosDespues == 3) {
                    limpio.replace(".", "") to ""
                } else {
                    dividir(limpio, '.', null) ?: return null
                }
            }
            else -> limpio to ""
        }

        if (parteDecimal.length > 2) return null
        if (parteEntera.isEmpty() && parteDecimal.isEmpty()) return null
        val enteros = if (parteEntera.isEmpty()) 0L else parteEntera.toLongOrNull() ?: return null
        val centavos = parteDecimal.padEnd(2, '0').toLong()
        if (enteros > (Long.MAX_VALUE - centavos) / 100) return null
        return enteros * 100 + centavos
    }

    /** Separa en parte entera (sin separadores de miles) y parte decimal. */
    private fun dividir(texto: String, decimal: Char, miles: Char?): Pair<String, String>? {
        if (texto.count { it == decimal } != 1) return null
        val indice = texto.indexOf(decimal)
        val entera = texto.substring(0, indice)
        val parteDecimal = texto.substring(indice + 1)
        if (parteDecimal.any { !it.isAsciiDigit() }) return null
        val enteraSinMiles = if (miles != null) entera.replace(miles.toString(), "") else entera
        if (enteraSinMiles.any { !it.isAsciiDigit() }) return null
        return enteraSinMiles to parteDecimal
    }

    private fun Char.isAsciiDigit() = this in '0'..'9'
}
