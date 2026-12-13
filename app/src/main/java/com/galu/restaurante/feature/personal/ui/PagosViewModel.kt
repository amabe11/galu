package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.personal.data.PagoDetalle
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Un pago en la lista: empleado, «15/12 · Diciembre 2026» con su tipo, y el monto. */
data class FilaPago(
    val id: Long,
    val empleadoNombre: String,
    val fecha: String,
    val tipo: TipoPago,
    val periodo: String,
    val montoCentavos: Long,
)

data class PagosUiState(
    val cargando: Boolean = true,
    /** Primer día del mes que se muestra. */
    val mes: LocalDate,
    val totalCentavos: Long = 0,
    val filas: List<FilaPago> = emptyList(),
    val porBorrar: FilaPago? = null,
)

/** Finanzas › Gastos › Sueldos: pagos hechos en un mes (por fecha de pago). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PagosViewModel @Inject constructor(
    private val repository: PagosRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val mes = MutableStateFlow(LocalDate.now(clock).withDayOfMonth(1))
    private val porBorrar = MutableStateFlow<FilaPago?>(null)

    val uiState: StateFlow<PagosUiState> = mes
        .flatMapLatest { inicio ->
            val fin = YearMonth.from(inicio).atEndOfMonth()
            combine(
                repository.observarEntre(inicio, fin),
                repository.totalEntre(inicio, fin),
                porBorrar,
            ) { pagos, total, borrar ->
                PagosUiState(
                    cargando = false,
                    mes = inicio,
                    totalCentavos = total,
                    filas = pagos.map { filaPagoDe(it, LocalDate.now(clock)) },
                    porBorrar = borrar,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PagosUiState(mes = mes.value))

    fun cambiarMes(fecha: LocalDate) {
        mes.value = fecha.withDayOfMonth(1)
    }

    fun pedirBorrar(fila: FilaPago) {
        porBorrar.value = fila
    }

    fun cancelarBorrado() {
        porBorrar.value = null
    }

    fun confirmarBorrado() {
        val fila = porBorrar.value ?: return
        porBorrar.value = null
        viewModelScope.launch { borrarPagoConDeshacer(repository, mensajes, fila.id, fila.empleadoNombre) }
    }
}

internal fun filaPagoDe(detalle: PagoDetalle, hoy: LocalDate): FilaPago = FilaPago(
    id = detalle.pago.id,
    empleadoNombre = detalle.empleadoNombre,
    fecha = Fechas.formatoDiaMes(detalle.pago.fecha, hoy),
    tipo = detalle.pago.tipo,
    periodo = Fechas.formatoMes(detalle.pago.periodo),
    montoCentavos = detalle.pago.montoCentavos,
)
