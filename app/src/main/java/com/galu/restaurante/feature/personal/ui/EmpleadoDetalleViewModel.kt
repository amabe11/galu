package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.core.domain.CalculadoraEmpleado
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.domain.ResumenEmpleado
import com.galu.restaurante.feature.pedidos.data.CobradoPorDia
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.navigation.EmpleadoDetalleRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Un día trabajado: «Lun 7 · 08:00 – 16:00 · 8 h». */
data class FilaDiaTrabajado(
    val fecha: LocalDate,
    val dia: String,
    val horas: String,
    val duracion: String?,
    val aviso: AvisoHoras?,
)

/** Lo que cobró en pedidos un día: «Lun 7 · Bs 62,00 (1)». */
data class FilaCobroDia(
    val fecha: LocalDate,
    val dia: String,
    val totalCentavos: Long,
    val cantidad: Int,
)

/** Un pago del mes: «15/12 · Adelanto · Bs 500,00». */
data class FilaPagoEmpleado(
    val id: Long,
    val fecha: String,
    val tipo: TipoPago,
    val montoCentavos: Long,
)

data class EmpleadoDetalleUiState(
    val cargando: Boolean = true,
    val nombre: String = "",
    val cargo: String? = null,
    val activo: Boolean = true,
    /** Primer día del mes que se muestra. */
    val mes: LocalDate,
    val resumen: ResumenEmpleado? = null,
    /** «52 h 30 min». */
    val horasTexto: String = "",
    val dias: List<FilaDiaTrabajado> = emptyList(),
    /** Días del mes en que cobró pedidos de afuera (según la fecha de cobro). */
    val cobros: List<FilaCobroDia> = emptyList(),
    val pagos: List<FilaPagoEmpleado> = emptyList(),
    /** Se borró el empleado: la pantalla se cierra. */
    val terminado: Boolean = false,
) {
    /** Monto que se propone al «Registrar pago»: lo que falta pagar, si es más que 0. */
    val montoSugeridoCentavos: Long? get() = resumen?.saldoCentavos?.takeIf { it > 0 }
}

/**
 * Resumen de un empleado en un mes: días, horas, lo cobrado en pedidos, pagos y saldo
 * (ESPECIFICACION §5.8 y §5.9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EmpleadoDetalleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    empleados: EmpleadosRepository,
    asistencia: AsistenciaRepository,
    pagos: PagosRepository,
    pedidos: PedidosRepository,
    private val clock: Clock,
) : ViewModel() {

    private val empleadoId: Long = savedStateHandle.toRoute<EmpleadoDetalleRuta>().id

    private val mes = MutableStateFlow(LocalDate.now(clock).withDayOfMonth(1))

    private val delMes = mes.flatMapLatest { inicio ->
        val periodo = YearMonth.from(inicio)
        combine(
            asistencia.observarDeEmpleadoEntre(empleadoId, inicio, periodo.atEndOfMonth()),
            pagos.observarDeEmpleadoPorPeriodo(empleadoId, periodo),
            pedidos.cobradoDeEmpleadoEntre(empleadoId, inicio, periodo.atEndOfMonth()),
        ) { asistencias, pagosDelMes, cobros -> DatosMes(inicio, asistencias, pagosDelMes, cobros) }
    }

    val uiState: StateFlow<EmpleadoDetalleUiState> =
        combine(empleados.observarPorId(empleadoId), delMes) { empleado, datos ->
            if (empleado == null) return@combine EmpleadoDetalleUiState(mes = datos.inicio, terminado = true)
            val hoy = LocalDate.now(clock)
            val resumen = CalculadoraEmpleado.resumenMes(
                mes = YearMonth.from(datos.inicio),
                asistencias = datos.asistencias,
                pagos = datos.pagos,
                sueldoCentavos = empleado.sueldoMensualCentavos,
                cobradoEnPedidosCentavos = datos.cobros.sumOf { it.totalCentavos },
            )
            EmpleadoDetalleUiState(
                cargando = false,
                nombre = empleado.nombre,
                cargo = empleado.cargo,
                activo = empleado.activo,
                mes = datos.inicio,
                resumen = resumen,
                horasTexto = Horas.formatearDuracion(resumen.minutosTrabajados),
                dias = datos.asistencias.map { filaDiaDe(it, hoy) },
                cobros = datos.cobros.map { FilaCobroDia(it.fecha, Fechas.formatoFila(it.fecha), it.totalCentavos, it.cantidad) },
                pagos = datos.pagos.map { FilaPagoEmpleado(it.id, Fechas.formatoDiaMes(it.fecha, hoy), it.tipo, it.montoCentavos) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EmpleadoDetalleUiState(mes = mes.value))

    fun cambiarMes(fecha: LocalDate) {
        mes.value = fecha.withDayOfMonth(1)
    }

    private data class DatosMes(
        val inicio: LocalDate,
        val asistencias: List<AsistenciaEntity>,
        val pagos: List<PagoEmpleadoEntity>,
        val cobros: List<CobradoPorDia>,
    )
}

internal fun filaDiaDe(asistencia: AsistenciaEntity, hoy: LocalDate): FilaDiaTrabajado {
    val sinHora = "--:--"
    val entrada = asistencia.horaEntrada?.let(Horas::formatearHora) ?: sinHora
    val salida = asistencia.horaSalida?.let(Horas::formatearHora) ?: sinHora
    return FilaDiaTrabajado(
        fecha = asistencia.fecha,
        dia = Fechas.formatoFila(asistencia.fecha),
        horas = "$entrada – $salida",
        duracion = Horas.minutosTrabajados(asistencia.horaEntrada, asistencia.horaSalida)?.let(Horas::formatearDuracion),
        aviso = avisoHoras(asistencia.horaEntrada, asistencia.horaSalida, asistencia.fecha == hoy),
    )
}
