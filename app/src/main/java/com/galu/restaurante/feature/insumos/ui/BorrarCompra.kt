package com.galu.restaurante.feature.insumos.ui

import com.galu.restaurante.R
import com.galu.restaurante.core.ui.AccionMensaje
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.ComprasRepository

/**
 * Borra una compra y muestra «Se borró la compra de «X» · Deshacer». «Deshacer» la vuelve a
 * insertar con el mismo id (ESPECIFICACION §3.4).
 */
internal suspend fun borrarCompraConDeshacer(
    repository: ComprasRepository,
    mensajes: Mensajes,
    compraId: Long,
    insumoNombre: String,
) {
    val borrada = repository.borrar(compraId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.compra_borrada,
        argumentos = listOf(insumoNombre),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrada)) mensajes.mostrar(R.string.compra_no_se_pudo_deshacer)
        },
    )
}
