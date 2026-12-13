package com.galu.restaurante.feature.personal.data

import androidx.annotation.StringRes
import com.galu.restaurante.R

/** Tipo de pago a un empleado. */
enum class TipoPago(@param:StringRes val etiqueta: Int) {
    SUELDO(R.string.tipo_pago_sueldo),
    ADELANTO(R.string.tipo_pago_adelanto),
    BONO(R.string.tipo_pago_bono),
    OTRO(R.string.tipo_pago_otro),
}
