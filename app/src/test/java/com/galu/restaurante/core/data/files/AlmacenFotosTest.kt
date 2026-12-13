package com.galu.restaurante.core.data.files

import com.galu.restaurante.core.data.files.AlmacenFotos.Companion.calcularMuestreo
import com.galu.restaurante.core.data.files.AlmacenFotos.Companion.calcularTamano
import org.junit.Assert.assertEquals
import org.junit.Test

class AlmacenFotosTest {

    @Test
    fun calcularTamano_horizontalGrande() {
        assertEquals(AlmacenFotos.Tamano(1024, 683), calcularTamano(3000, 2000, 1024))
    }

    @Test
    fun calcularTamano_chicaQuedaIgual() {
        assertEquals(AlmacenFotos.Tamano(800, 600), calcularTamano(800, 600, 1024))
        assertEquals(AlmacenFotos.Tamano(1024, 768), calcularTamano(1024, 768, 1024))
    }

    @Test
    fun calcularTamano_vertical() {
        assertEquals(AlmacenFotos.Tamano(341, 1024), calcularTamano(1000, 3000, 1024))
    }

    @Test
    fun calcularMuestreo_noBajaDelMaximo() {
        assertEquals(1, calcularMuestreo(800, 600, 1024))
        assertEquals(1, calcularMuestreo(2000, 1500, 1024))
        assertEquals(2, calcularMuestreo(3000, 2000, 1024))
        assertEquals(4, calcularMuestreo(4096, 3072, 1024))
    }
}
