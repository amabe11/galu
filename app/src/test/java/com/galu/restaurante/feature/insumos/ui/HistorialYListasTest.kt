package com.galu.restaurante.feature.insumos.ui

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.feature.insumos.data.CompraDetalle
import com.galu.restaurante.feature.insumos.data.CompraInsumoEntity
import com.galu.restaurante.feature.insumos.data.InsumoConUltimaCompra
import com.galu.restaurante.feature.insumos.data.InsumoEntity
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HistorialYListasTest {

    private val hoy = LocalDate.of(2026, 12, 13)

    private fun detalle(
        id: Long,
        fecha: LocalDate,
        cantidad: Double,
        precio: Long,
        unidadId: Long,
        abreviatura: String,
        tipo: TipoUnidad,
        factor: Double?,
        insumo: String = "Papa",
        proveedor: String? = null,
    ) = CompraDetalle(
        compra = CompraInsumoEntity(
            id = id,
            insumoId = 1,
            fecha = fecha,
            cantidad = cantidad,
            unidadId = unidadId,
            precioTotalCentavos = precio,
            proveedor = proveedor,
            creadoEn = 0,
            actualizadoEn = 0,
        ),
        insumoNombre = insumo,
        unidadNombre = abreviatura,
        unidadAbreviatura = abreviatura,
        unidadTipo = tipo,
        unidadFactorABase = factor,
    )

    @Test
    fun historial_variacionDeLaPapaKgContraKg() {
        // De la más nueva a la más vieja: 10 kg a Bs 40 (Bs 4,00/kg), 4 qq a Bs 600 (Bs 3,26/kg).
        val historial = listOf(
            detalle(2, LocalDate.of(2026, 12, 12), 10.0, 4000, 2, "kg", TipoUnidad.PESO, 1.0),
            detalle(1, LocalDate.of(2026, 12, 5), 4.0, 60000, 1, "qq", TipoUnidad.PESO, 46.0),
        )

        val filas = armarHistorial(historial, hoy)

        assertEquals(FilaHistorial(2, "12/12 · 10 kg · Bs 40,00", "Bs 4,00/kg", 23), filas[0])
        assertEquals(FilaHistorial(1, "05/12 · 4 qq · Bs 600,00", "Bs 3,26/kg", null), filas[1])
    }

    @Test
    fun historial_conCajonComparaPorCajon() {
        val historial = listOf(
            detalle(2, LocalDate.of(2026, 12, 12), 1.0, 14250, 9, "cajón", TipoUnidad.OTRO, null, "Tomate"),
            detalle(1, LocalDate.of(2026, 12, 5), 2.0, 30000, 9, "cajón", TipoUnidad.OTRO, null, "Tomate"),
        )

        val primera = armarHistorial(historial, hoy).first()

        assertEquals("Bs 142,50/cajón", primera.precio)
        assertEquals(-5, primera.variacion)
    }

    @Test
    fun compras_agrupadasPorDiaConSuTotal() {
        val sabado12 = LocalDate.of(2026, 12, 12)
        val lunes7 = LocalDate.of(2026, 12, 7)
        val compras = listOf(
            detalle(3, sabado12, 4.0, 60000, 1, "qq", TipoUnidad.PESO, 46.0, proveedor = "Doña Juana"),
            detalle(2, sabado12, 1.0, 65000, 9, "cajón", TipoUnidad.OTRO, null, "Tomate"),
            detalle(1, lunes7, 2.0, 5000, 2, "kg", TipoUnidad.PESO, 1.0, "Pollo"),
        )
        val totales = listOf(TotalPorDia(lunes7, 5000), TotalPorDia(sabado12, 125000))

        val dias = agruparPorDia(compras, totales, hoy)

        assertEquals(listOf("Sábado 12 de diciembre · Bs 1.250,00", "Lunes 7 de diciembre · Bs 50,00"), dias.map { it.encabezado })
        val papa = dias[0].filas[0]
        assertEquals("Papa · 4 qq · Bs 600,00", papa.titulo)
        assertEquals("Bs 150,00/qq · Bs 3,26/kg · Doña Juana", papa.detalle)
        assertEquals("Bs 650,00/cajón", dias[0].filas[1].detalle)
        assertEquals("Bs 25,00/kg", dias[1].filas[0].detalle)
    }

    @Test
    fun insumos_filtroSinTildesYSinInactivos() {
        val insumos = listOf(
            InsumoConUltimaCompra(InsumoEntity(id = 1, nombre = "Ají amarillo molido", categoria = "Condimentos"), null),
            InsumoConUltimaCompra(InsumoEntity(id = 2, nombre = "Papa", categoria = "Verduras y tubérculos"), null),
            InsumoConUltimaCompra(InsumoEntity(id = 3, nombre = "Ají colorado molido", activo = false), null),
        )

        assertEquals(listOf(1L), filtrarInsumos(insumos, "aji", mostrarInactivos = false).map { it.insumo.id })
        assertEquals(listOf(1L, 3L), filtrarInsumos(insumos, "AJI", mostrarInactivos = true).map { it.insumo.id })
        assertEquals(listOf(2L), filtrarInsumos(insumos, "tuberculos", mostrarInactivos = false).map { it.insumo.id })
        assertNull(filtrarInsumos(insumos, "", mostrarInactivos = false).find { it.insumo.id == 3L })
    }
}
