package com.galu.restaurante.feature.platos.ui

import com.galu.restaurante.feature.platos.data.PlatoEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PlatosFiltrosTest {

    private fun plato(nombre: String, categoria: String, precio: Long = 2500) =
        PlatoEntity(nombre = nombre, categoria = categoria, precioCentavos = precio, creadoEn = 0, actualizadoEn = 0)

    private val platos = listOf(
        plato("Silpancho", "Platos"),
        plato("Sopa de maní", "Sopas"),
        plato("Chairo", "sopas", precio = 0),
        plato("Salteña", "Desayunos y masitas", precio = 0),
    )

    private fun nombres(filtros: FiltrosPlatos) = filtrarPlatos(platos, filtros).map { it.nombre }

    @Test
    fun busqueda_sinMayusculasNiTildes() {
        assertEquals(listOf("Silpancho"), nombres(FiltrosPlatos(busqueda = "silp")))
        assertEquals(listOf("Sopa de maní"), nombres(FiltrosPlatos(busqueda = "MANI")))
        assertEquals(listOf("Salteña"), nombres(FiltrosPlatos(busqueda = "saltena")))
    }

    @Test
    fun categoria_sinDistinguirMayusculas() {
        assertEquals(listOf("Sopa de maní", "Chairo"), nombres(FiltrosPlatos(categoria = "Sopas")))
    }

    @Test
    fun soloSinPrecio_yCombinado() {
        assertEquals(listOf("Chairo", "Salteña"), nombres(FiltrosPlatos(soloSinPrecio = true)))
        assertEquals(listOf("Chairo"), nombres(FiltrosPlatos(soloSinPrecio = true, categoria = "Sopas")))
    }

    @Test
    fun categoriasDe_sinRepetir() {
        assertEquals(listOf("Desayunos y masitas", "Platos", "Sopas"), categoriasDe(platos))
    }
}
