package com.galu.restaurante.core.data.db

import com.galu.restaurante.feature.insumos.data.TipoUnidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class ConvertersTest {

    private val c = Converters()

    @Test
    fun fechas() {
        val fecha = LocalDate.of(2026, 12, 13)
        assertEquals(fecha.toEpochDay(), c.fechaALong(fecha))
        assertEquals(fecha, c.longAFecha(c.fechaALong(fecha)))
        assertNull(c.fechaALong(null))
    }

    @Test
    fun horas_comoMinutoDelDia() {
        assertEquals(510, c.horaAInt(LocalTime.of(8, 30)))
        assertEquals(LocalTime.of(23, 59), c.intAHora(1439))
        assertNull(c.intAHora(null))
    }

    @Test
    fun mesesYEnums() {
        assertEquals("2026-12", c.mesATexto(YearMonth.of(2026, 12)))
        assertEquals(YearMonth.of(2026, 12), c.textoAMes("2026-12"))
        assertEquals("PESO", c.tipoUnidadATexto(TipoUnidad.PESO))
        assertEquals(TipoUnidad.OTRO, c.textoATipoUnidad("OTRO"))
    }
}
