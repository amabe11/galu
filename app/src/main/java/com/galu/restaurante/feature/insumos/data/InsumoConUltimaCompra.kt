package com.galu.restaurante.feature.insumos.data

import androidx.room.Embedded
import com.galu.restaurante.core.domain.PreciosCompra
import com.galu.restaurante.core.domain.Unidades
import java.time.LocalDate

/** Datos de la compra más reciente de un insumo. */
data class UltimaCompra(
    val fecha: LocalDate,
    val cantidad: Double,
    val precioTotalCentavos: Long,
    val unidadAbreviatura: String,
    val unidadTipo: TipoUnidad,
    val unidadFactorABase: Double?,
) {
    val precios: PreciosCompra
        get() = Unidades.precios(precioTotalCentavos, cantidad, unidadTipo, unidadFactorABase)
}

/** Insumo con su última compra (nula si nunca se compró). */
data class InsumoConUltimaCompra(
    @Embedded val insumo: InsumoEntity,
    @Embedded(prefix = "ultima_") val ultimaCompra: UltimaCompra?,
)
