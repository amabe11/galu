package com.galu.restaurante.feature.finanzas.data

import androidx.annotation.StringRes
import com.galu.restaurante.R

/** Categoría de los otros gastos. */
enum class CategoriaGasto(@param:StringRes val etiqueta: Int) {
    GAS(R.string.categoria_gasto_gas),
    SERVICIOS(R.string.categoria_gasto_servicios),
    ALQUILER(R.string.categoria_gasto_alquiler),
    TRANSPORTE(R.string.categoria_gasto_transporte),
    MANTENIMIENTO(R.string.categoria_gasto_mantenimiento),
    OTRO(R.string.categoria_gasto_otro),
}
