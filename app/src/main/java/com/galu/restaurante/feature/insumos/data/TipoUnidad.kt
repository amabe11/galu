package com.galu.restaurante.feature.insumos.data

import androidx.annotation.StringRes
import com.galu.restaurante.R

/** Tipo de una unidad de medida. Define la unidad base (kg, L o u). */
enum class TipoUnidad(@param:StringRes val etiqueta: Int) {
    PESO(R.string.tipo_unidad_peso),
    VOLUMEN(R.string.tipo_unidad_volumen),
    CANTIDAD(R.string.tipo_unidad_cantidad),
    OTRO(R.string.tipo_unidad_otro),
}
