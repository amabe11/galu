package com.galu.restaurante.core.ui

import com.galu.restaurante.core.domain.EstadoPedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedidos para abrir una pestaña ya posicionada (desde Hoy o desde el detalle de un día): Pedidos
 * con un filtro, Personal › Asistencia en una fecha o Finanzas › Resumen en una semana.
 *
 * Quien navega deja el pedido aquí y cambia de pestaña; el ViewModel de la pestaña lo aplica y lo
 * consume. Cada pedido queda guardado hasta que alguien lo consume, así funciona aunque la pestaña
 * todavía no se haya abierto nunca.
 */
@Singleton
class Atajos @Inject constructor() {

    private val filtroPedidos = MutableStateFlow<EstadoPedido?>(null)
    private val pestanaAsistencia = MutableStateFlow(false)
    private val fechaAsistencia = MutableStateFlow<LocalDate?>(null)
    private val pestanaResumen = MutableStateFlow(false)
    private val semanaResumen = MutableStateFlow<LocalDate?>(null)

    /** Filtro pendiente para la pestaña Pedidos. */
    val filtroPedidosPendiente: StateFlow<EstadoPedido?> = filtroPedidos.asStateFlow()

    /** Hay que mostrar la sub-pestaña Asistencia de Personal. */
    val pestanaAsistenciaPendiente: StateFlow<Boolean> = pestanaAsistencia.asStateFlow()

    /** Fecha pendiente para Personal › Asistencia. */
    val fechaAsistenciaPendiente: StateFlow<LocalDate?> = fechaAsistencia.asStateFlow()

    /** Hay que mostrar la sub-pestaña Resumen de Finanzas. */
    val pestanaResumenPendiente: StateFlow<Boolean> = pestanaResumen.asStateFlow()

    /** Un día de la semana que tiene que mostrar Finanzas › Resumen (en modo Semana). */
    val semanaResumenPendiente: StateFlow<LocalDate?> = semanaResumen.asStateFlow()

    fun abrirPedidos(estado: EstadoPedido) {
        filtroPedidos.value = estado
    }

    fun abrirAsistencia(fecha: LocalDate) {
        fechaAsistencia.value = fecha
        pestanaAsistencia.value = true
    }

    fun abrirResumenSemana(fecha: LocalDate) {
        semanaResumen.value = fecha
        pestanaResumen.value = true
    }

    fun consumirFiltroPedidos() {
        filtroPedidos.value = null
    }

    fun consumirPestanaAsistencia() {
        pestanaAsistencia.value = false
    }

    fun consumirFechaAsistencia() {
        fechaAsistencia.value = null
    }

    fun consumirPestanaResumen() {
        pestanaResumen.value = false
    }

    fun consumirSemanaResumen() {
        semanaResumen.value = null
    }
}
