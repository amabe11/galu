package com.galu.restaurante.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Abre el marcador del teléfono con el número escrito; no hace falta ningún permiso. */
fun marcarTelefono(context: Context, telefono: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", telefono, null))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Un celular sin marcador (por ejemplo, una tablet): no se hace nada.
    }
}
