package com.galu.restaurante.feature.pedidos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.ClientesRepository
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoConDetalle
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.navigation.PedidoEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Un plato del pedido en el formulario. */
data class FilaItem(
    /** Identifica la fila en la pantalla (el plato puede repetirse en otro pedido). */
    val clave: Long,
    val platoId: Long,
    val nombre: String,
    val cantidad: Int,
    val precioTexto: String,
    /** El plato no tenía precio: se pide y se ofrece guardarlo también en el plato. */
    val platoSinPrecio: Boolean = false,
    val guardarPrecioEnPlato: Boolean = false,
    @param:StringRes val errorPrecio: Int? = null,
) {
    val precioCentavos: Long? get() = Dinero.parsear(precioTexto)?.takeIf { it > 0 }
    val subtotalCentavos: Long? get() = precioCentavos?.let { it * cantidad }
}

data class PedidoEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val fecha: LocalDate,
    val hora: LocalTime? = null,
    val clientes: List<ClienteEntity> = emptyList(),
    val cliente: ClienteEntity? = null,
    val direccion: String = "",
    val llevaVajilla: Boolean = true,
    val items: List<FilaItem> = emptyList(),
    val totalManualTexto: String = "",
    /** Total calculado (o el escrito en un pedido rápido); nulo si falta algún precio. */
    val totalCentavos: Long? = null,
    val opcionesLlevo: List<OpcionEmpleado> = emptyList(),
    val llevoId: Long? = null,
    val entregado: Boolean = false,
    val horaEntrega: LocalTime,
    val opcionesRecogio: List<OpcionEmpleado> = emptyList(),
    val recogido: Boolean = false,
    val recogioId: Long? = null,
    val fechaRecojo: LocalDate,
    val horaRecojo: LocalTime,
    val opcionesCobro: List<OpcionEmpleado> = emptyList(),
    val cobrado: Boolean = false,
    val montoTexto: String = "",
    val metodo: MetodoPago = MetodoPago.EFECTIVO,
    val cobroId: Long? = null,
    val fechaCobro: LocalDate,
    val nota: String = "",
    val hojaPlatos: Boolean = false,
    val busquedaPlato: String = "",
    /** Platos activos que coinciden con la búsqueda. */
    val platos: List<PlatoEntity> = emptyList(),
    @param:StringRes val errorCliente: Int? = null,
    @param:StringRes val errorFecha: Int? = null,
    @param:StringRes val errorTotal: Int? = null,
    @param:StringRes val errorFechaRecojo: Int? = null,
    @param:StringRes val errorMonto: Int? = null,
    @param:StringRes val errorFechaCobro: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/** Lo que el usuario va llenando; los clientes, platos y empleados vienen de la base de datos. */
private data class FormularioPedido(
    val cargando: Boolean = true,
    val fecha: LocalDate,
    val hora: LocalTime? = null,
    val clienteId: Long? = null,
    /** Cliente elegido que no está entre los activos (desactivado o recién creado). */
    val clienteExtra: ClienteEntity? = null,
    val direccion: String = "",
    /** Dirección que se rellenó sola con la del cliente: si no se tocó, cambia con el cliente. */
    val direccionAuto: String? = null,
    val llevaVajilla: Boolean = true,
    val items: List<FilaItem> = emptyList(),
    val totalManualTexto: String = "",
    val llevoId: Long? = null,
    val entregado: Boolean = false,
    val horaEntrega: LocalTime,
    val recogido: Boolean = false,
    val recogioId: Long? = null,
    val fechaRecojo: LocalDate,
    val horaRecojo: LocalTime,
    val cobrado: Boolean = false,
    val montoTexto: String = "",
    val metodo: MetodoPago = MetodoPago.EFECTIVO,
    val cobroId: Long? = null,
    val fechaCobro: LocalDate,
    val nota: String = "",
    /** Empleados desactivados que figuran en el pedido (para poder mostrarlos). */
    val empleadosExtra: List<EmpleadoEntity> = emptyList(),
    val hojaPlatos: Boolean = false,
    val busquedaPlato: String = "",
    val errorCliente: Int? = null,
    val errorFecha: Int? = null,
    val errorTotal: Int? = null,
    val errorFechaRecojo: Int? = null,
    val errorMonto: Int? = null,
    val errorFechaCobro: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
) {
    val totalCentavos: Long?
        get() = if (items.isEmpty()) {
            Dinero.parsear(totalManualTexto)?.takeIf { it > 0 }
        } else {
            items.map { it.subtotalCentavos ?: return null }.sum()
        }
}

/** Fechas con las que se ordenan los empleados de cada sección (los que vinieron ese día, primero). */
private data class FechasEmpleados(val pedido: LocalDate, val recojo: LocalDate, val cobro: LocalDate)

/** Crear o editar un pedido de afuera (ESPECIFICACION §3.3 y §5.6). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PedidoEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pedidos: PedidosRepository,
    private val clientes: ClientesRepository,
    private val empleados: EmpleadosRepository,
    private val asistencia: AsistenciaRepository,
    platos: PlatosRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val ruta = savedStateHandle.toRoute<PedidoEditRuta>()
    private val pedidoId: Long? = ruta.id

    private val hoy: LocalDate get() = LocalDate.now(clock)

    private var siguienteClave = 1L

    private val formulario = MutableStateFlow(formularioInicial())

    /** Ids de los empleados con asistencia en la fecha del pedido, del recojo y del cobro. */
    private val conAsistencia: Flow<Triple<Set<Long>, Set<Long>, Set<Long>>> = formulario
        .map { FechasEmpleados(it.fecha, it.fechaRecojo, it.fechaCobro) }
        .distinctUntilChanged()
        .flatMapLatest { f ->
            combine(
                asistencia.observarPorFecha(f.pedido),
                asistencia.observarPorFecha(f.recojo),
                asistencia.observarPorFecha(f.cobro),
            ) { a, b, c ->
                Triple(
                    a.map { it.asistencia.empleadoId }.toSet(),
                    b.map { it.asistencia.empleadoId }.toSet(),
                    c.map { it.asistencia.empleadoId }.toSet(),
                )
            }
        }

    val uiState: StateFlow<PedidoEditUiState> = combine(
        formulario,
        clientes.observar(incluirInactivos = false),
        platos.observar(incluirInactivos = false),
        empleados.observar(incluirInactivos = false),
        conAsistencia,
    ) { form, activosClientes, activosPlatos, activos, (vinoPedido, vinoRecojo, vinoCobro) ->
        val listaClientes = form.clienteExtra
            ?.takeIf { extra -> activosClientes.none { it.id == extra.id } }
            ?.let { activosClientes + it }
            ?: activosClientes
        fun extra(id: Long?) = form.empleadosExtra.find { it.id == id }
        PedidoEditUiState(
            cargando = form.cargando,
            esNuevo = pedidoId == null,
            fecha = form.fecha,
            hora = form.hora,
            clientes = listaClientes,
            cliente = listaClientes.find { it.id == form.clienteId },
            direccion = form.direccion,
            llevaVajilla = form.llevaVajilla,
            items = form.items,
            totalManualTexto = form.totalManualTexto,
            totalCentavos = form.totalCentavos,
            opcionesLlevo = opcionesEmpleado(activos, vinoPedido, extra(form.llevoId)),
            llevoId = form.llevoId,
            entregado = form.entregado,
            horaEntrega = form.horaEntrega,
            opcionesRecogio = opcionesEmpleado(activos, vinoRecojo, extra(form.recogioId)),
            recogido = form.recogido,
            recogioId = form.recogioId,
            fechaRecojo = form.fechaRecojo,
            horaRecojo = form.horaRecojo,
            opcionesCobro = opcionesEmpleado(activos, vinoCobro, extra(form.cobroId)),
            cobrado = form.cobrado,
            montoTexto = form.montoTexto,
            metodo = form.metodo,
            cobroId = form.cobroId,
            fechaCobro = form.fechaCobro,
            nota = form.nota,
            hojaPlatos = form.hojaPlatos,
            busquedaPlato = form.busquedaPlato,
            platos = activosPlatos.filter { Textos.contiene(it.nombre, form.busquedaPlato) },
            errorCliente = form.errorCliente,
            errorFecha = form.errorFecha,
            errorTotal = form.errorTotal,
            errorFechaRecojo = form.errorFechaRecojo,
            errorMonto = form.errorMonto,
            errorFechaCobro = form.errorFechaCobro,
            guardando = form.guardando,
            confirmarBorrado = form.confirmarBorrado,
            terminado = form.terminado,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        formulario.value.let {
            PedidoEditUiState(
                fecha = it.fecha,
                horaEntrega = it.horaEntrega,
                fechaRecojo = it.fechaRecojo,
                horaRecojo = it.horaRecojo,
                fechaCobro = it.fechaCobro,
            )
        },
    )

    init {
        viewModelScope.launch {
            val detalle = pedidoId?.let { pedidos.obtener(it) }
            if (detalle == null) {
                val llevo = ruta.empleadoId?.let { empleados.obtener(it) }
                formulario.update { form ->
                    form.copy(cargando = false, empleadosExtra = listOfNotNull(llevo?.takeUnless { it.activo }))
                }
            } else {
                cargar(detalle)
            }
        }
    }

    fun cambiarFecha(fecha: LocalDate) = formulario.update { it.copy(fecha = fecha, errorFecha = null) }

    fun cambiarHora(hora: LocalTime) = formulario.update { it.copy(hora = hora) }

    fun elegirCliente(cliente: ClienteEntity) = formulario.update { form ->
        val auto = direccionDe(cliente.direccion, cliente.referencia)
        val rellenar = form.direccion.isBlank() || form.direccion == form.direccionAuto
        form.copy(
            clienteId = cliente.id,
            clienteExtra = if (cliente.activo) form.clienteExtra else cliente,
            direccion = if (rellenar) auto.orEmpty() else form.direccion,
            direccionAuto = if (rellenar) auto else form.direccionAuto,
            errorCliente = null,
        )
    }

    /** Cliente escrito que no existe: se crea solo con el nombre y queda elegido. */
    fun crearCliente(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            val cliente = clientes.crearRapido(nombre)
            formulario.update { it.copy(clienteExtra = cliente) }
            elegirCliente(cliente)
        }
    }

    fun cambiarDireccion(texto: String) = formulario.update { it.copy(direccion = texto) }

    fun cambiarLlevaVajilla(valor: Boolean) = formulario.update { it.copy(llevaVajilla = valor) }

    fun abrirHojaPlatos() = formulario.update { it.copy(hojaPlatos = true, busquedaPlato = "") }

    fun cerrarHojaPlatos() = formulario.update { it.copy(hojaPlatos = false) }

    fun buscarPlato(texto: String) = formulario.update { it.copy(busquedaPlato = texto) }

    /** Agrega el plato con cantidad 1; si ya estaba en el pedido, le suma uno. */
    fun agregarPlato(plato: PlatoEntity) = formulario.update { form ->
        val existente = form.items.find { it.platoId == plato.id }
        val items = if (existente != null) {
            form.items.map { if (it.clave == existente.clave) it.copy(cantidad = it.cantidad + 1) else it }
        } else {
            val sinPrecio = plato.precioCentavos == 0L
            form.items + FilaItem(
                clave = siguienteClave++,
                platoId = plato.id,
                nombre = plato.nombre,
                cantidad = 1,
                precioTexto = if (sinPrecio) "" else Dinero.formatearSinSimbolo(plato.precioCentavos),
                platoSinPrecio = sinPrecio,
                guardarPrecioEnPlato = sinPrecio,
            )
        }
        form.copy(items = items, hojaPlatos = false, errorTotal = null)
    }

    fun cambiarCantidad(clave: Long, cambio: Int) = cambiarItem(clave) {
        it.copy(cantidad = (it.cantidad + cambio).coerceAtLeast(1))
    }

    fun cambiarPrecio(clave: Long, texto: String) = cambiarItem(clave) { it.copy(precioTexto = texto, errorPrecio = null) }

    fun cambiarGuardarPrecio(clave: Long, valor: Boolean) = cambiarItem(clave) { it.copy(guardarPrecioEnPlato = valor) }

    fun quitarItem(clave: Long) = formulario.update { form -> form.copy(items = form.items.filterNot { it.clave == clave }) }

    fun cambiarTotalManual(texto: String) = formulario.update { it.copy(totalManualTexto = texto, errorTotal = null) }

    fun elegirLlevo(id: Long?) = formulario.update { it.copy(llevoId = id) }

    fun cambiarEntregado(valor: Boolean) = formulario.update {
        it.copy(entregado = valor, horaEntrega = if (valor && !it.entregado) ahora() else it.horaEntrega)
    }

    fun cambiarHoraEntrega(hora: LocalTime) = formulario.update { it.copy(horaEntrega = hora) }

    fun cambiarRecogido(valor: Boolean) = formulario.update {
        if (valor && !it.recogido) {
            it.copy(recogido = true, fechaRecojo = hoy, horaRecojo = ahora(), errorFechaRecojo = null)
        } else {
            it.copy(recogido = valor, errorFechaRecojo = null)
        }
    }

    fun elegirRecogio(id: Long?) = formulario.update { it.copy(recogioId = id) }

    fun cambiarFechaRecojo(fecha: LocalDate) = formulario.update { it.copy(fechaRecojo = fecha, errorFechaRecojo = null) }

    fun cambiarHoraRecojo(hora: LocalTime) = formulario.update { it.copy(horaRecojo = hora) }

    /** Al marcar «Ya se cobró», el monto empieza igual al total y la fecha es hoy (§5.6). */
    /**
     * Al marcar «Ya se cobró» se propone el total y hoy. Si la vajilla ya se recogió, se propone
     * que cobró quien la recogió, el día del recojo (igual que la acción rápida «Recogido»).
     */
    fun cambiarCobrado(valor: Boolean) = formulario.update {
        if (valor && !it.cobrado) {
            val recogido = it.llevaVajilla && it.recogido
            it.copy(
                cobrado = true,
                montoTexto = it.totalCentavos?.let(Dinero::formatearSinSimbolo).orEmpty(),
                fechaCobro = if (recogido) it.fechaRecojo else hoy,
                cobroId = it.cobroId ?: it.recogioId.takeIf { recogido },
                errorMonto = null,
                errorFechaCobro = null,
            )
        } else {
            it.copy(cobrado = valor, errorMonto = null, errorFechaCobro = null)
        }
    }

    fun cambiarMonto(texto: String) = formulario.update { it.copy(montoTexto = texto, errorMonto = null) }

    fun elegirMetodo(metodo: MetodoPago) = formulario.update { it.copy(metodo = metodo) }

    fun elegirCobro(id: Long?) = formulario.update { it.copy(cobroId = id) }

    fun cambiarFechaCobro(fecha: LocalDate) = formulario.update { it.copy(fechaCobro = fecha, errorFechaCobro = null) }

    fun cambiarNota(texto: String) = formulario.update { it.copy(nota = texto) }

    fun guardar() {
        val form = formulario.value
        if (form.cargando || form.guardando) return
        val monto = Dinero.parsear(form.montoTexto)?.takeIf { it > 0 }
        val conErrores = form.copy(
            errorCliente = if (form.clienteId == null) R.string.pedido_error_cliente else null,
            errorFecha = if (form.fecha.isAfter(hoy.plusDays(DIAS_FUTUROS_PEDIDOS.toLong()))) R.string.pedido_error_fecha else null,
            items = form.items.map { it.copy(errorPrecio = if (it.precioCentavos == null) R.string.pedido_error_precio else null) },
            errorTotal = if (form.items.isEmpty() && form.totalCentavos == null) R.string.pedido_error_total else null,
            errorFechaRecojo = if (form.llevaVajilla && form.recogido && form.fechaRecojo.isAfter(hoy)) {
                R.string.pedido_error_fecha_futura
            } else {
                null
            },
            errorMonto = if (form.cobrado && monto == null) R.string.pedido_error_monto else null,
            errorFechaCobro = if (form.cobrado && form.fechaCobro.isAfter(hoy)) R.string.pedido_error_fecha_futura else null,
        )
        val hayErrores = listOf(
            conErrores.errorCliente,
            conErrores.errorFecha,
            conErrores.errorTotal,
            conErrores.errorFechaRecojo,
            conErrores.errorMonto,
            conErrores.errorFechaCobro,
        ).any { it != null } || conErrores.items.any { it.errorPrecio != null }
        if (hayErrores) {
            formulario.value = conErrores
            return
        }
        formulario.update { it.copy(guardando = true) }
        val recogido = form.llevaVajilla && form.recogido
        val pedido = PedidoExternoEntity(
            id = pedidoId ?: 0,
            fecha = form.fecha,
            horaPedido = form.hora,
            clienteId = form.clienteId!!,
            direccionEntrega = form.direccion,
            llevaVajilla = form.llevaVajilla,
            entregadoPorId = form.llevoId,
            horaEntrega = form.horaEntrega.takeIf { form.entregado },
            recogidoPorId = form.recogioId.takeIf { recogido },
            fechaRecojo = form.fechaRecojo.takeIf { recogido },
            horaRecojo = form.horaRecojo.takeIf { recogido },
            // En un pedido con platos, el repositorio calcula el total.
            totalCentavos = if (form.items.isEmpty()) form.totalCentavos!! else 0,
            montoCobradoCentavos = monto.takeIf { form.cobrado },
            cobradoPorId = form.cobroId.takeIf { form.cobrado },
            fechaCobro = form.fechaCobro.takeIf { form.cobrado },
            metodoPago = form.metodo.takeIf { form.cobrado },
            nota = form.nota,
            creadoEn = 0,
            actualizadoEn = 0,
        )
        val items = form.items.map {
            PedidoItemEntity(
                pedidoId = pedidoId ?: 0,
                platoId = it.platoId,
                nombrePlato = it.nombre,
                precioUnitarioCentavos = it.precioCentavos!!,
                cantidad = it.cantidad,
            )
        }
        val preciosDePlatos = form.items
            .filter { it.platoSinPrecio && it.guardarPrecioEnPlato }
            .associate { it.platoId to it.precioCentavos!! }
        viewModelScope.launch {
            pedidos.guardar(pedido, items, preciosDePlatos)
            mensajes.mostrar(R.string.guardado)
            formulario.update { it.copy(guardando = false, terminado = true) }
        }
    }

    fun pedirBorrar() = formulario.update { it.copy(confirmarBorrado = true) }

    fun cancelarBorrado() = formulario.update { it.copy(confirmarBorrado = false) }

    fun confirmarBorrado() {
        val id = pedidoId ?: return
        val cliente = uiState.value.cliente?.nombre.orEmpty()
        formulario.update { it.copy(confirmarBorrado = false) }
        viewModelScope.launch {
            borrarPedidoConDeshacer(pedidos, mensajes, id, cliente)
            formulario.update { it.copy(terminado = true) }
        }
    }

    private fun cambiarItem(clave: Long, cambio: (FilaItem) -> FilaItem) = formulario.update { form ->
        form.copy(items = form.items.map { if (it.clave == clave) cambio(it) else it })
    }

    private suspend fun cargar(detalle: PedidoConDetalle) {
        val p = detalle.pedido
        val extras = listOfNotNull(p.entregadoPorId, p.recogidoPorId, p.cobradoPorId)
            .distinct()
            .mapNotNull { empleados.obtener(it) }
            .filterNot { it.activo }
        formulario.update { form ->
            form.copy(
                cargando = false,
                fecha = p.fecha,
                hora = p.horaPedido,
                clienteId = p.clienteId,
                clienteExtra = detalle.cliente.takeUnless { it.activo },
                direccion = p.direccionEntrega.orEmpty(),
                llevaVajilla = p.llevaVajilla,
                items = detalle.items.map {
                    FilaItem(
                        clave = siguienteClave++,
                        platoId = it.platoId,
                        nombre = it.nombrePlato,
                        cantidad = it.cantidad,
                        precioTexto = Dinero.formatearSinSimbolo(it.precioUnitarioCentavos),
                    )
                },
                totalManualTexto = if (detalle.items.isEmpty()) Dinero.formatearSinSimbolo(p.totalCentavos) else "",
                llevoId = p.entregadoPorId,
                entregado = p.horaEntrega != null,
                horaEntrega = p.horaEntrega ?: form.horaEntrega,
                recogido = p.fechaRecojo != null,
                recogioId = p.recogidoPorId,
                fechaRecojo = p.fechaRecojo ?: form.fechaRecojo,
                horaRecojo = p.horaRecojo ?: form.horaRecojo,
                cobrado = p.montoCobradoCentavos != null,
                montoTexto = p.montoCobradoCentavos?.let(Dinero::formatearSinSimbolo).orEmpty(),
                metodo = p.metodoPago ?: MetodoPago.EFECTIVO,
                cobroId = p.cobradoPorId,
                fechaCobro = p.fechaCobro ?: form.fechaCobro,
                nota = p.nota.orEmpty(),
                empleadosExtra = extras,
            )
        }
    }

    /** Pedido nuevo: fecha de la ruta (o hoy), hora actual si es hoy, y quién lo llevó si llega en la ruta. */
    private fun formularioInicial(): FormularioPedido {
        val fecha = ruta.fecha?.let(LocalDate::ofEpochDay) ?: hoy
        return FormularioPedido(
            fecha = fecha,
            hora = ahora().takeIf { fecha == hoy },
            llevoId = ruta.empleadoId,
            horaEntrega = ahora(),
            fechaRecojo = hoy,
            horaRecojo = ahora(),
            fechaCobro = hoy,
        )
    }

    private fun ahora(): LocalTime = LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES)
}
