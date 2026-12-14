package com.galu.restaurante.feature.finanzas.ui

import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.ui.AccionMensaje
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.finanzas.data.CierresRepository
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository

/**
 * Borra un cierre y muestra «Se borró el cierre del 07/12/2026 · Deshacer». «Deshacer» lo vuelve a
 * insertar con el mismo id (ESPECIFICACION §3.4).
 */
internal suspend fun borrarCierreConDeshacer(repository: CierresRepository, mensajes: Mensajes, cierreId: Long) {
    val borrado = repository.borrar(cierreId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.cierre_borrado,
        argumentos = listOf(Fechas.formatoCorto(borrado.fecha)),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrado)) mensajes.mostrar(R.string.cierre_no_se_pudo_deshacer)
        },
    )
}

/** Borra un otro gasto y muestra «Se borró «Garrafa de gas» · Deshacer». */
internal suspend fun borrarGastoConDeshacer(repository: GastosOtrosRepository, mensajes: Mensajes, gastoId: Long) {
    val borrado = repository.borrar(gastoId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.gasto_borrado,
        argumentos = listOf(borrado.descripcion),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrado)) mensajes.mostrar(R.string.gasto_no_se_pudo_deshacer)
        },
    )
}
