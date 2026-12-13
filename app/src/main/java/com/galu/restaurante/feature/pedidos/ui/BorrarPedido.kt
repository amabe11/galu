package com.galu.restaurante.feature.pedidos.ui

import com.galu.restaurante.R
import com.galu.restaurante.core.ui.AccionMensaje
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.PedidosRepository

/** Borra un pedido con sus platos y muestra «Se borró el pedido de «X» · Deshacer» (ESPECIFICACION §3.4). */
internal suspend fun borrarPedidoConDeshacer(
    repository: PedidosRepository,
    mensajes: Mensajes,
    pedidoId: Long,
    clienteNombre: String,
) {
    val borrado = repository.borrar(pedidoId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.pedido_borrado,
        argumentos = listOf(clienteNombre),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrado)) mensajes.mostrar(R.string.pedido_no_se_pudo_deshacer)
        },
    )
}
