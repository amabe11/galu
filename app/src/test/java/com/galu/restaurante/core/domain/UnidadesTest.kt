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

    // --- Precios de una compra (Fase 3) ---

    @Test
    fun precios_cuatroQuintalesABs600() {
        val precios = Unidades.precios(60000, 4.0, TipoUnidad.PESO, factorQuintal)
        assertEquals(PreciosCompra(15000, 326, "kg"), precios)
        assertEquals("Bs 150,00/qq · Bs 3,26/kg", Unidades.textoPrecios(precios, "qq"))
    }

    @Test
    fun precios_alEditarACincoQuintales() {
        val precios = Unidades.precios(60000, 5.0, TipoUnidad.PESO, factorQuintal)
        assertEquals(PreciosCompra(12000, 261, "kg"), precios)
        assertEquals("Bs 120,00/qq · Bs 2,61/kg", Unidades.textoPrecios(precios, "qq"))
    }

    @Test
    fun precios_conCajonSoloPorUnidad() {
        val precios = Unidades.precios(30000, 2.0, TipoUnidad.OTRO, null)
        assertEquals(PreciosCompra(15000, null, null), precios)
        assertEquals("Bs 150,00/cajón", Unidades.textoPrecios(precios, "cajón"))
    }

    @Test
    fun precios_tipoOtroIgnoraUnFactorGuardado() {
        assertNull(Unidades.precios(30000, 2.0, TipoUnidad.OTRO, 5.0).porBaseCentavos)
    }

    @Test
    fun textoPrecios_siLaUnidadEsLaBaseNoSeRepite() {
        val precios = Unidades.precios(5000, 2.0, TipoUnidad.PESO, 1.0)
        assertEquals("Bs 25,00/kg", Unidades.textoPrecios(precios, "kg"))
    }

    @Test
    fun textoEquivalencia() {
        assertEquals("1 qq = 46 kg", Unidades.textoEquivalencia("qq", TipoUnidad.PESO, 46.0))
        assertEquals("1 lb = 0,46 kg", Unidades.textoEquivalencia("lb", TipoUnidad.PESO, 0.46))
        assertEquals("1 doc = 12 u", Unidades.textoEquivalencia("doc", TipoUnidad.CANTIDAD, 12.0))
        assertNull(Unidades.textoEquivalencia("kg", TipoUnidad.PESO, 1.0))
        assertNull(Unidades.textoEquivalencia("cajón", TipoUnidad.OTRO, null))
    }

    // --- Variación de precio ---

    private fun compra(precio: Long, cantidad: Double, unidadId: Long, tipo: TipoUnidad, factor: Double?) =
        PrecioComparable(precio, cantidad, unidadId, tipo, factor)

    @Test
    fun variacion_papaKgContraKg() {
        // 4 qq a Bs 600 (Bs 3,26/kg) y después 10 kg a Bs 40 (Bs 4,00/kg): subió 23 %.
        val anterior = compra(60000, 4.0, unidadId = 1, TipoUnidad.PESO, 46.0)
        val actual = compra(4000, 10.0, unidadId = 2, TipoUnidad.PESO, 1.0)
        assertEquals(23, Unidades.variacionPorcentaje(actual, anterior))
        assertEquals(-18, Unidades.variacionPorcentaje(anterior, actual))
    }

    @Test
    fun variacion_mismoPrecioEsCero() {
        val anterior = compra(60000, 4.0, 1, TipoUnidad.PESO, 46.0)
        val actual = compra(15000, 1.0, 1, TipoUnidad.PESO, 46.0)
        assertEquals(0, Unidades.variacionPorcentaje(actual, anterior))
    }

    @Test
    fun variacion_sinUnidadBaseComparaLaMismaUnidad() {
        // Tomate: 2 cajones a Bs 300 y después 1 cajón a Bs 165: +10 %.
        val anterior = compra(30000, 2.0, unidadId = 9, TipoUnidad.OTRO, null)
        val actual = compra(16500, 1.0, unidadId = 9, TipoUnidad.OTRO, null)
        assertEquals(10, Unidades.variacionPorcentaje(actual, anterior))
    }

    @Test
    fun variacion_unidadesDistintasSinBaseNoSeComparan() {
        val anterior = compra(30000, 2.0, unidadId = 9, TipoUnidad.OTRO, null)
        val actual = compra(4000, 10.0, unidadId = 2, TipoUnidad.PESO, 1.0)
        assertNull(Unidades.variacionPorcentaje(actual, anterior))
    }

    @Test
    fun variacion_basesDistintasNoSeComparan() {
        val anterior = compra(1000, 1.0, unidadId = 1, TipoUnidad.PESO, 1.0)
        val actual = compra(1000, 1.0, unidadId = 2, TipoUnidad.VOLUMEN, 1.0)
        assertNull(Unidades.variacionPorcentaje(actual, anterior))
    }

    @Test
    fun textoVariacion() {
        assertEquals("▲ +12 %", Unidades.textoVariacion(12))
        assertEquals("▼ −5 %", Unidades.textoVariacion(-5))
        assertEquals("= 0 %", Unidades.textoVariacion(0))
    }

    // --- Cantidades escritas por el usuario ---

    @Test
    fun parsearCantidad_valida() {
        assertEquals(4.0, Unidades.parsearCantidad("4")!!, 0.0)
        assertEquals(2.5, Unidades.parsearCantidad("2,5")!!, 0.0)
        assertEquals(0.46, Unidades.parsearCantidad("0.46")!!, 0.0)
        assertEquals(1234.5, Unidades.parsearCantidad("1.234,5")!!, 0.0)
        assertEquals(1234.5, Unidades.parsearCantidad("1,234.5")!!, 0.0)
        assertEquals(1234567.0, Unidades.parsearCantidad("1.234.567")!!, 0.0)
        assertEquals(3.0, Unidades.parsearCantidad(" 3 ")!!, 0.0)
    }

    @Test
    fun parsearCantidad_noValida() {
        listOf("", "  ", "abc", "0", "0,0", "-2", "2,5,1", "1.2,3,4", ",", "2 kg").forEach {
            assertNull("«$it» no tendría que ser válida", Unidades.parsearCantidad(it))
        }
    }
}
