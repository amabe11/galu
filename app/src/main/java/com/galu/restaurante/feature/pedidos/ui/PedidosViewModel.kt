package com.galu.restaurante.feature.pedidos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.CalculadoraPedido
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.pedidos.data.CobroAlRecoger
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoConDetalle
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Chips de la lista: los pedidos de un día o los pendientes de todas las fechas. */
enum class FiltroPedidos(val estado: EstadoPedido?) {
    DEL_DIA(null),
    POR_ENTREGAR(EstadoPedido.POR_ENTREGAR),
    VAJILLA(EstadoPedido.VAJILLA_POR_RECOGER),
    POR_COBRAR(EstadoPedido.POR_COBRAR),
}

/** Diálogo de una acción rápida (ESPECIFICACION §5.6), con lo que el usuario va eligiendo. */
sealed interface DialogoPedido {
    val pedidoId: Long

    /** Fecha con la que se ordenan los empleados (primero los que vinieron ese día). */
    val fechaEmpleados: LocalDate

    data class Entregado(
        override val pedidoId: Long,
        val fechaPedido: LocalDate,
        val empleadoId: Long?,
        val hora: LocalTime,
    ) : DialogoPedido {
        override val fechaEmpleados get() = fechaPedido
    }

    data class Recogido(
        override val pedidoId: Long,
        val totalCentavos: Long,
        val empleadoId: Long?,
        val fecha: LocalDate,
        val hora: LocalTime,
        val tambienCobrado: Boolean,
        val montoTexto: String,
        val metodo: MetodoPago,
        @param:StringRes val errorFecha: Int? = null,
        @param:StringRes val errorMonto: Int? = null,
    ) : DialogoPedido {
        override val fechaEmpleados get() = fecha
    }

    data class Cobrado(
        override val pedidoId: Long,
        val totalCentavos: Long,
        val montoTexto: String,
        val metodo: MetodoPago,
        val empleadoId: Long?,
        val fecha: LocalDate,
        @param:StringRes val errorFecha: Int? = null,
        @param:StringRes val errorMonto: Int? = null,
    ) : DialogoPedido {
        override val fechaEmpleados get() = fecha
    }
}

data class PedidosUiState(
    val cargando: Boolean = true,
    val filtro: FiltroPedidos = FiltroPedidos.DEL_DIA,
    val fecha: LocalDate,
    /** Lista filtrada por un empleado (abierta desde Personal): su nombre. */
    val empleadoNombre: String? = null,
    val tarjetas: List<TarjetaPedido> = emptyList(),
    val dialogo: DialogoPedido? = null,
    val opcionesEmpleado: List<OpcionEmpleado> = emptyList(),
)

/**
 * Pestaña Pedidos, o los pedidos de un empleado en un día cuando la ruta trae `empleadoId` y
 * `fecha` (`PedidosEmpleadoRuta`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PedidosViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pedidos: PedidosRepository,
    private val empleados: EmpleadosRepository,
    private val asistencia: AsistenciaRepository,
    atajos: Atajos,
    private val clock: Clock,
) : ViewModel() {

    private val hoy: LocalDate get() = LocalDate.now(clock)

    /** Empleado y día del filtro de Personal; nulos en la pestaña. */
    private val empleadoId: Long? = savedStateHandle.get<Long>("empleadoId")
    private val fechaEmpleado: LocalDate? = savedStateHandle.get<Long>("fecha")?.let(LocalDate::ofEpochDay)

    private val filtro = MutableStateFlow(FiltroPedidos.DEL_DIA)
    private val fecha = MutableStateFlow(fechaEmpleado ?: hoy)
    private val dialogo = MutableStateFlow<DialogoPedido?>(null)

    private val listaPedidos: Flow<Pair<FiltroPedidos, List<PedidoConDetalle>>> =
        combine(filtro, fecha) { f, d -> f to d }.flatMapLatest { (f, d) ->
            when {
                empleadoId != null -> pedidos.observarDeEmpleadoEnFecha(empleadoId, d)
                f == FiltroPedidos.DEL_DIA -> pedidos.observarPorFecha(d)
                else -> pedidos.observarPendientes()
            }.map { f to it }
        }

    private val opciones: Flow<List<OpcionEmpleado>> = dialogo
        .map { it?.fechaEmpleados }
        .distinctUntilChanged()
        .flatMapLatest { dia ->
            if (dia == null) {
                flowOf(emptyList())
            } else {
                combine(empleados.observar(incluirInactivos = false), asistencia.observarPorFecha(dia)) { activos, delDia ->
                    opcionesEmpleado(activos, delDia.map { it.asistencia.empleadoId }.toSet())
                }
            }
        }

    private val nombreEmpleado: Flow<String?> =
        empleadoId?.let { id -> empleados.observarPorId(id).map { it?.nombre } } ?: flowOf(null)

    val uiState: StateFlow<PedidosUiState> = combine(
        listaPedidos,
        empleados.observar(incluirInactivos = true),
        fecha,
        combine(dialogo, opciones) { d, o -> d to o },
        nombreEmpleado,
    ) { (f, lista), todos, dia, (d, o), nombre ->
        val nombres = todos.associate { it.id to it.nombre }
        val pendientes = empleadoId == null && f != FiltroPedidos.DEL_DIA
        val visibles = if (pendientes) lista.filter { f.estado in CalculadoraPedido.estados(it.pedido) } else lista
        PedidosUiState(
            cargando = false,
            filtro = f,
            fecha = dia,
            empleadoNombre = nombre,
            tarjetas = visibles.map { tarjetaPedidoDe(it, nombres, hoy.takeIf { pendientes }) },
            dialogo = d,
            opcionesEmpleado = o,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PedidosUiState(fecha = fecha.value))

    /** En la lista filtrada por empleado, el día del filtro; si no, el día elegido o nulo (hoy). */
    val fechaParaNuevo: LocalDate?
        get() = if (empleadoId != null || filtro.value == FiltroPedidos.DEL_DIA) fecha.value else null

    val empleadoDelFiltro: Long? get() = empleadoId

    init {
        // Desde Hoy, cada cantidad de pendientes abre la pestaña con ese filtro.
        if (empleadoId == null) {
            viewModelScope.launch {
                atajos.filtroPedidosPendiente.filterNotNull().collect { estado ->
                    filtro.value = FiltroPedidos.entries.first { it.estado == estado }
                    atajos.consumirFiltroPedidos()
                }
            }
        }
    }

    fun cambiarFecha(nueva: LocalDate) {
        fecha.value = nueva
    }

    fun elegirFiltro(nuevo: FiltroPedidos) {
        filtro.value = nuevo
    }

    fun abrirEntregado(id: Long) = abrir(id) { detalle ->
        val p = detalle.pedido
        DialogoPedido.Entregado(
            pedidoId = id,
            fechaPedido = p.fecha,
            empleadoId = p.entregadoPorId ?: pedidos.ultimoQueLlevo(p.fecha),
            hora = ahora(),
        )
    }

    fun abrirRecogido(id: Long) = abrir(id) { detalle ->
        val p = detalle.pedido
        DialogoPedido.Recogido(
            pedidoId = id,
            totalCentavos = p.totalCentavos,
            empleadoId = p.recogidoPorId,
            fecha = hoy,
            hora = ahora(),
            tambienCobrado = p.montoCobradoCentavos == null,
            montoTexto = Dinero.formatearSinSimbolo(p.totalCentavos),
            metodo = MetodoPago.EFECTIVO,
        )
    }

    fun abrirCobrado(id: Long) = abrir(id) { detalle ->
        val p = detalle.pedido
        DialogoPedido.Cobrado(
            pedidoId = id,
            totalCentavos = p.totalCentavos,
            montoTexto = Dinero.formatearSinSimbolo(p.totalCentavos),
            metodo = MetodoPago.EFECTIVO,
            empleadoId = null,
            fecha = hoy,
        )
    }

    fun cerrarDialogo() {
        dialogo.value = null
    }

    fun elegirEmpleado(id: Long?) = dialogo.update {
        when (it) {
            is DialogoPedido.Entregado -> it.copy(empleadoId = id)
            is DialogoPedido.Recogido -> it.copy(empleadoId = id)
            is DialogoPedido.Cobrado -> it.copy(empleadoId = id)
            null -> null
        }
    }

    fun cambiarHora(hora: LocalTime) = dialogo.update {
        when (it) {
            is DialogoPedido.Entregado -> it.copy(hora = hora)
            is DialogoPedido.Recogido -> it.copy(hora = hora)
            else -> it
        }
    }

    fun cambiarFechaDialogo(nueva: LocalDate) = dialogo.update {
        when (it) {
            is DialogoPedido.Recogido -> it.copy(fecha = nueva, errorFecha = null)
            is DialogoPedido.Cobrado -> it.copy(fecha = nueva, errorFecha = null)
            else -> it
        }
    }

    fun cambiarTambienCobrado(valor: Boolean) = dialogo.update {
        if (it is DialogoPedido.Recogido) it.copy(tambienCobrado = valor, errorMonto = null) else it
    }

    fun cambiarMonto(texto: String) = dialogo.update {
        when (it) {
            is DialogoPedido.Recogido -> it.copy(montoTexto = texto, errorMonto = null)
            is DialogoPedido.Cobrado -> it.copy(montoTexto = texto, errorMonto = null)
            else -> it
        }
    }

    fun elegirMetodo(metodo: MetodoPago) = dialogo.update {
        when (it) {
            is DialogoPedido.Recogido -> it.copy(metodo = metodo)
            is DialogoPedido.Cobrado -> it.copy(metodo = metodo)
            else -> it
        }
    }

    /** Guarda la acción rápida si los datos están bien; si no, muestra los errores. */
    fun confirmarDialogo() {
        when (val d = dialogo.value) {
            is DialogoPedido.Entregado -> {
                dialogo.value = null
                viewModelScope.launch { pedidos.marcarEntregado(d.pedidoId, d.empleadoId, d.hora) }
            }
            is DialogoPedido.Recogido -> {
                val monto = Dinero.parsear(d.montoTexto)?.takeIf { it > 0 }
                val conErrores = d.copy(
                    errorFecha = if (d.fecha.isAfter(hoy)) R.string.pedido_error_fecha_futura else null,
                    errorMonto = if (d.tambienCobrado && monto == null) R.string.pedido_error_monto else null,
                )
                if (conErrores.errorFecha != null || conErrores.errorMonto != null) {
                    dialogo.value = conErrores
                    return
                }
                dialogo.value = null
                val cobro = if (d.tambienCobrado) CobroAlRecoger(monto!!, d.metodo) else null
                viewModelScope.launch { pedidos.marcarRecogido(d.pedidoId, d.empleadoId, d.fecha, d.hora, cobro) }
            }
            is DialogoPedido.Cobrado -> {
                val monto = Dinero.parsear(d.montoTexto)?.takeIf { it > 0 }
                val conErrores = d.copy(
                    errorFecha = if (d.fecha.isAfter(hoy)) R.string.pedido_error_fecha_futura else null,
                    errorMonto = if (monto == null) R.string.pedido_error_monto else null,
                )
                if (conErrores.errorFecha != null || conErrores.errorMonto != null) {
                    dialogo.value = conErrores
                    return
                }
                dialogo.value = null
                viewModelScope.launch { pedidos.registrarCobro(d.pedidoId, monto!!, d.metodo, d.empleadoId, d.fecha) }
            }
            null -> Unit
        }
    }

    private fun abrir(id: Long, crear: suspend (PedidoConDetalle) -> DialogoPedido) {
        viewModelScope.launch {
            val detalle = pedidos.obtener(id) ?: return@launch
            dialogo.value = crear(detalle)
        }
    }

    private fun ahora(): LocalTime = LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES)
}
