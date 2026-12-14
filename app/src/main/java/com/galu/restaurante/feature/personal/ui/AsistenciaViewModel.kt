package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaDetalle
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Aviso debajo de las horas cuando todavía no se puede calcular la duración. */
enum class AvisoHoras {
    /** Es hoy, ya llegó y todavía no se fue. */
    TRABAJANDO,

    /** Falta la hora de llegada o la de salida. */
    FALTA_HORA,
}

/** Lo que un empleado cobró y llevó en pedidos de afuera un día (ESPECIFICACION §5.8). */
data class PedidosDelDia(val cobradoCentavos: Long = 0, val cobrados: Int = 0, val llevados: Int = 0)

/** Tarjeta de un empleado en la asistencia del día. */
data class TarjetaAsistencia(
    val id: Long,
    val empleadoId: Long,
    val empleadoNombre: String,
    val cargo: String?,
    val entrada: LocalTime?,
    val salida: LocalTime?,
    /** «7 h 30 min» si tiene las dos horas. */
    val duracion: String?,
    val aviso: AvisoHoras?,
    val nota: String?,
    /** «Cobró Bs X (n) · Llevó n». No se suma a ningún total: ya está dentro del cierre del día. */
    val pedidos: PedidosDelDia = PedidosDelDia(),
)

data class AsistenciaUiState(
    val cargando: Boolean = true,
    val fecha: LocalDate,
    val esHoy: Boolean = true,
    val tarjetas: List<TarjetaAsistencia> = emptyList(),
    /** Empleados activos que todavía no tienen asistencia ese día («¿Quién vino?»). */
    val candidatos: List<EmpleadoEntity> = emptyList(),
    val hojaAbierta: Boolean = false,
    val seleccion: Set<Long> = emptySet(),
    val porBorrar: TarjetaAsistencia? = null,
    val editandoNota: TarjetaAsistencia? = null,
)

/** Lo que el usuario abre o elige en la pantalla; el resto sale de la base de datos. */
private data class Interfaz(
    val hojaAbierta: Boolean = false,
    val seleccion: Set<Long> = emptySet(),
    val porBorrar: TarjetaAsistencia? = null,
    val editandoNota: TarjetaAsistencia? = null,
)

/** Personal › Asistencia: quién vino un día y a qué hora llegó y se fue. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AsistenciaViewModel @Inject constructor(
    private val asistencia: AsistenciaRepository,
    private val empleados: EmpleadosRepository,
    pedidos: PedidosRepository,
    atajos: Atajos,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val hoy: LocalDate get() = LocalDate.now(clock)

    private val fecha = MutableStateFlow(hoy)
    private val interfaz = MutableStateFlow(Interfaz())

    val uiState: StateFlow<AsistenciaUiState> = fecha
        .flatMapLatest { dia ->
            combine(
                asistencia.observarPorFecha(dia),
                empleados.observar(incluirInactivos = false),
                interfaz,
                pedidos.cobradoPorEmpleadoEnFecha(dia),
                pedidos.llevadosPorEmpleadoEnFecha(dia),
            ) { delDia, activos, ui, cobrados, llevados ->
                val cobradoPor = cobrados.associateBy { it.empleadoId }
                val llevadosPor = llevados.associate { it.empleadoId to it.cantidad }
                val esHoy = dia == hoy
                val presentes = delDia.map { it.asistencia.empleadoId }.toSet()
                val candidatos = activos.filter { it.id !in presentes }
                AsistenciaUiState(
                    cargando = false,
                    fecha = dia,
                    esHoy = esHoy,
                    tarjetas = delDia.map { detalle ->
                        val id = detalle.asistencia.empleadoId
                        val cobro = cobradoPor[id]
                        tarjetaDe(
                            detalle,
                            esHoy,
                            PedidosDelDia(cobro?.totalCentavos ?: 0, cobro?.cantidad ?: 0, llevadosPor[id] ?: 0),
                        )
                    },
                    candidatos = candidatos,
                    hojaAbierta = ui.hojaAbierta,
                    seleccion = ui.seleccion.filterTo(mutableSetOf()) { id -> candidatos.any { it.id == id } },
                    porBorrar = ui.porBorrar,
                    editandoNota = ui.editandoNota,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AsistenciaUiState(fecha = hoy))

    init {
        // Desde Hoy o desde el detalle de un día se puede abrir la asistencia de una fecha.
        viewModelScope.launch {
            atajos.fechaAsistenciaPendiente.filterNotNull().collect {
                cambiarFecha(it)
                atajos.consumirFechaAsistencia()
            }
        }
    }

    fun cambiarFecha(nueva: LocalDate) {
        fecha.value = nueva
        interfaz.value = Interfaz()
    }

    fun cambiarEntrada(id: Long, hora: LocalTime) {
        viewModelScope.launch { asistencia.cambiarEntrada(id, hora) }
    }

    fun cambiarSalida(id: Long, hora: LocalTime) {
        viewModelScope.launch { asistencia.cambiarSalida(id, hora) }
    }

    fun entradaAhora(id: Long) = cambiarEntrada(id, ahora())

    fun salidaAhora(id: Long) = cambiarSalida(id, ahora())

    fun abrirHoja() = interfaz.update { it.copy(hojaAbierta = true, seleccion = emptySet()) }

    fun cerrarHoja() = interfaz.update { it.copy(hojaAbierta = false, seleccion = emptySet()) }

    fun alternarSeleccion(empleadoId: Long) = interfaz.update {
        val seleccion = if (empleadoId in it.seleccion) it.seleccion - empleadoId else it.seleccion + empleadoId
        it.copy(seleccion = seleccion)
    }

    /** Agrega a los elegidos. Si el día es hoy, con la hora de llegada actual; si no, sin hora. */
    fun agregarSeleccion() {
        // Si alguno ya tenía asistencia ese día, el repositorio no lo repite.
        val ids = interfaz.value.seleccion
        if (ids.isEmpty()) return
        val dia = fecha.value
        interfaz.update { it.copy(hojaAbierta = false, seleccion = emptySet()) }
        viewModelScope.launch { asistencia.agregar(ids.toList(), dia, horaDeLlegadaPara(dia)) }
    }

    /** «Nuevo empleado»: lo crea solo con el nombre y lo agrega a ese día. */
    fun crearYAgregar(nombre: String) {
        if (nombre.isBlank()) return
        val dia = fecha.value
        viewModelScope.launch {
            val empleado = empleados.crearRapido(nombre)
            asistencia.agregar(listOf(empleado.id), dia, horaDeLlegadaPara(dia))
        }
    }

    fun editarNota(tarjeta: TarjetaAsistencia) = interfaz.update { it.copy(editandoNota = tarjeta) }

    fun cancelarNota() = interfaz.update { it.copy(editandoNota = null) }

    fun guardarNota(texto: String) {
        val tarjeta = interfaz.value.editandoNota ?: return
        interfaz.update { it.copy(editandoNota = null) }
        viewModelScope.launch { asistencia.cambiarNota(tarjeta.id, texto) }
    }

    fun pedirBorrar(tarjeta: TarjetaAsistencia) = interfaz.update { it.copy(porBorrar = tarjeta) }

    fun cancelarBorrado() = interfaz.update { it.copy(porBorrar = null) }

    fun confirmarBorrado() {
        val tarjeta = interfaz.value.porBorrar ?: return
        interfaz.update { it.copy(porBorrar = null) }
        viewModelScope.launch { borrarAsistenciaConDeshacer(asistencia, mensajes, tarjeta.id, tarjeta.empleadoNombre) }
    }

    private fun ahora(): LocalTime = LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES)

    private fun horaDeLlegadaPara(dia: LocalDate): LocalTime? = if (dia == hoy) ahora() else null
}

/** Arma la tarjeta: duración si tiene las dos horas, o el aviso que corresponda. */
internal fun tarjetaDe(
    detalle: AsistenciaDetalle,
    esHoy: Boolean,
    pedidos: PedidosDelDia = PedidosDelDia(),
): TarjetaAsistencia {
    val a = detalle.asistencia
    return TarjetaAsistencia(
        id = a.id,
        empleadoId = a.empleadoId,
        empleadoNombre = detalle.empleadoNombre,
        cargo = detalle.empleadoCargo,
        entrada = a.horaEntrada,
        salida = a.horaSalida,
        duracion = Horas.minutosTrabajados(a.horaEntrada, a.horaSalida)?.let(Horas::formatearDuracion),
        aviso = avisoHoras(a.horaEntrada, a.horaSalida, esHoy),
        nota = a.nota,
        pedidos = pedidos,
    )
}

/**
 * Nulo si tiene las dos horas. Si es hoy y ya llegó pero no se fue, «trabajando»; si es otro día
 * y falta alguna hora, el aviso de que falta.
 */
internal fun avisoHoras(entrada: LocalTime?, salida: LocalTime?, esHoy: Boolean): AvisoHoras? = when {
    entrada != null && salida != null -> null
    // Hoy todavía puede faltar la salida (o las dos horas, si recién se anotó).
    esHoy && salida == null -> if (entrada != null) AvisoHoras.TRABAJANDO else null
    else -> AvisoHoras.FALTA_HORA
}
