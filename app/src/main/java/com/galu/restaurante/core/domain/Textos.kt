package com.galu.restaurante.core.domain

import java.text.Normalizer

/** Comparación de textos para búsquedas: sin distinguir mayúsculas ni tildes. */
object Textos {

    private val MARCAS = Regex("\\p{Mn}+")
    private val ESPACIOS = Regex("\\s+")

    /** «  Ají  Colorado » → «aji colorado». También «Piña» → «pina», para buscar sin tildes. */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto.trim().lowercase(), Normalizer.Form.NFD)
            .replace(MARCAS, "")
            .replace(ESPACIOS, " ")

    /** Si [texto] contiene la [busqueda], sin distinguir mayúsculas ni tildes. */
    fun contiene(texto: String, busqueda: String): Boolean =
        normalizar(texto).contains(normalizar(busqueda))

    /** Si los dos textos son iguales, sin distinguir mayúsculas ni tildes. */
    fun iguales(a: String, b: String): Boolean = normalizar(a) == normalizar(b)
}
