package com.galu.restaurante.feature.hoy.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class RecordatorioRespaldoTest {
    @Test
    fun apareceConDatosSiFaltaUnRespaldoOEsDeHaceMasDeUnaSemana() {
        val hoy = Instant.parse("2026-12-13T12:00:00Z")
        assertNull(diasSinRespaldo(false, 0, hoy))
        assertEquals(0L, diasSinRespaldo(true, 0, hoy))
        assertNull(diasSinRespaldo(true, hoy.minus(Duration.ofDays(7)).toEpochMilli(), hoy))
        assertEquals(8L, diasSinRespaldo(true, hoy.minus(Duration.ofDays(8)).toEpochMilli(), hoy))
        assertNull(diasSinRespaldo(true, hoy.toEpochMilli(), hoy))
    }
}
