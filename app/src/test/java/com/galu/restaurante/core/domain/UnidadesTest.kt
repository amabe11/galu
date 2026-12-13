package com.galu.restaurante.core.domain

import com.galu.restaurante.feature.insumos.data.TipoUnidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnidadesTest {

    private val factorQuintal = 46.0

    @Test
    fun cuatroQuintalesDePapa() {
        assertEquals(184.0, Unidades.cantidadEnBase(4.0, factorQuintal)!!, 0.0)
        assertEquals(15000L, Unidades.precioPorUnidad(60000, 4.0))
        assertEquals(326L, Unidades.precioPorBase(60000, 4.0, factorQuintal))
    }

    @Test
    fun corregidoACincoQuintales() {
        assertEquals(12000L, Unidades.precioPorUnidad(60000, 5.0))
        assertEquals(261L, Unidades.precioPorBase(60000, 5.0, factorQuintal))
    }

    @Test
    fun unidadSinFactor_soloPrecioPorUnidad() {
        assertNull(Unidades.cantidadEnBase(2.0, null))
        assertNull(Unidades.precioPorBase(30000, 2.0, null))
        assertEquals(15000L, Unidades.precioPorUnidad(30000, 2.0))
    }

    @Test
    fun redondeoHalfUp() {
        // 1000 / 3 = 333,33 → 333; 500 / 3 = 166,67 → 167; 5 / 2 = 2,5 → 3
        assertEquals(333L, Unidades.precioPorUnidad(1000, 3.0))
        assertEquals(167L, Unidades.precioPorUnidad(500, 3.0))
        assertEquals(3L, Unidades.precioPorUnidad(5, 2.0))
    }

    @Test
    fun abreviaturaBase() {
        assertEquals("kg", Unidades.abreviaturaBase(TipoUnidad.PESO))
        assertEquals("L", Unidades.abreviaturaBase(TipoUnidad.VOLUMEN))
        assertEquals("u", Unidades.abreviaturaBase(TipoUnidad.CANTIDAD))
        assertNull(Unidades.abreviaturaBase(TipoUnidad.OTRO))
    }

    @Test
    fun formatearCantidad_sinCerosDeMas() {
        assertEquals("4", Unidades.formatearCantidad(4.0))
        assertEquals("2,5", Unidades.formatearCantidad(2.5))
        assertEquals("0,46", Unidades.formatearCantidad(0.46))
        assertEquals("100", Unidades.formatearCantidad(100.0))
    }
}
