package com.galu.restaurante.feature.pedidos.data

import androidx.annotation.StringRes
import com.galu.restaurante.R

/** Forma en que se cobró un pedido. */
enum class MetodoPago(@param:StringRes val etiqueta: Int) {
    EFECTIVO(R.string.metodo_pago_efectivo),
    QR(R.string.metodo_pago_qr),
    TRANSFERENCIA(R.string.metodo_pago_transferencia),
}
