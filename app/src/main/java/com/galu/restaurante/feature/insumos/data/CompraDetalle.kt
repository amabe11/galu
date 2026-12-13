package com.galu.restaurante.feature.insumos.data

import androidx.room.Embedded
import com.galu.restaurante.core.domain.PrecioComparable
import com.galu.restaurante.core.domain.PreciosCompra
import com.galu.restaurante.core.domain.Unidades

/** Compra con el nombre del insumo y los datos de su unidad (JOIN). */
data class CompraDetalle(
    @Embedded val compra: CompraInsumoEntity,
    val insumoNombre: String,
    val unidadNombre: String,
    val unidadAbreviatura: String,
    val unidadTipo: TipoUnidad,
    val unidadFactorABase: Double?,
) {
    /** Precios calculados con el factor actual de la unidad. */
    val precios: PreciosCompra
        get() = Unidades.precios(compra.precioTotalCentavos, compra.cantidad, unidadTipo, unidadFactorABase)

    val comparable: PrecioComparable
        get() = PrecioComparable(compra.precioTotalCentavos, compra.cantidad, compra.unidadId, unidadTipo, unidadFactorABase)
}
