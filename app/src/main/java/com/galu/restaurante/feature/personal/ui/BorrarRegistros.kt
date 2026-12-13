package com.galu.restaurante.feature.personal.ui

import com.galu.restaurante.R
import com.galu.restaurante.core.ui.AccionMensaje
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.PagosRepository

/** Borra una asistencia y muestra «Se borró la asistencia de «X» · Deshacer» (ESPECIFICACION §3.4). */
internal suspend fun borrarAsistenciaConDeshacer(
    repository: AsistenciaRepository,
    mensajes: Mensajes,
    asistenciaId: Long,
    empleadoNombre: String,
) {
    val borrada = repository.borrar(asistenciaId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.asistencia_borrada,
        argumentos = listOf(empleadoNombre),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrada)) mensajes.mostrar(R.string.asistencia_no_se_pudo_deshacer)
        },
    )
}

/** Borra un pago y muestra «Se borró el pago a «X» · Deshacer». */
internal suspend fun borrarPagoConDeshacer(
    repository: PagosRepository,
    mensajes: Mensajes,
    pagoId: Long,
    empleadoNombre: String,
) {
    val borrado = repository.borrar(pagoId) ?: return
    mensajes.mostrarConAccion(
        texto = R.string.pago_borrado,
        argumentos = listOf(empleadoNombre),
        accion = AccionMensaje(R.string.deshacer) {
            if (!repository.restaurar(borrado)) mensajes.mostrar(R.string.pago_no_se_pudo_deshacer)
        },
    )
}
