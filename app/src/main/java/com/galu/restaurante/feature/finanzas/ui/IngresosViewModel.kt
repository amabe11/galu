package com.galu.restaurante.feature.finanzas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.ResumenDia
import com.galu.restaurante.feature.finanzas.data.ResumenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/** Un día en Ingresos: «Lun 7 · Bs 1.500,00 · pedidos: Bs 62,00 (1)», o «Falta cierre». */
data class FilaIngreso(
    val fecha: LocalDate,
    val dia: String,
    /** Nulo si el día no tiene cierre. */
    val montoCentavos: Long?,
    val cobradoPedidosCentavos: Long,
    val pedidosCobrados: Int,
)

data class IngresosUiState(
    val cargando: Boolean = true,
    /** Primer día de la semana que se muestra. */
    val semana: LocalDate,
    val primerDiaSemana: DayOfWeek = DayOfWeek.MONDAY,
    val totalCentavos: Long = 0,
    val cobradoPedidosCentavos: Long = 0,
    val pedidosCobrados: Int = 0,
    /** Solo los días que ya llegaron (los futuros no se muestran). */
    val filas: List<FilaIngreso> = emptyList(),
)

/** Finanzas › Ingresos: el cierre de cada día de una semana (ESPECIFICACION §5.5). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class IngresosViewModel @Inject constructor(
    resumenes: ResumenRepository,
    ajustes: AjustesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val semana = MutableStateFlow(LocalDate.now(clock))

    val uiState: StateFlow<IngresosUiState> =
        combine(ajustes.primerDiaSemana, semana) { primerDia, fecha -> primerDia to fecha }
            .flatMapLatest { (primerDia, fecha) ->
                val desde = Fechas.inicioSemana(fecha, primerDia)
                resumenes.resumen(desde, desde.plusDays(6)).map { resumen ->
                    IngresosUiState(
                        cargando = false,
                        semana = desde,
                        primerDiaSemana = primerDia,
                        totalCentavos = resumen.ingresosCentavos,
                        cobradoPedidosCentavos = resumen.cobradoPedidosCentavos,
                        pedidosCobrados = resumen.pedidosCobrados,
                        filas = resumen.dias.filterNot { it.esFuturo }.map(::filaDe),
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IngresosUiState(semana = LocalDate.now(clock)))

    fun cambiarSemana(fecha: LocalDate) {
        semana.value = fecha
    }

    private fun filaDe(dia: ResumenDia) = FilaIngreso(
        fecha = dia.fecha,
        dia = Fechas.formatoFila(dia.fecha),
        montoCentavos = dia.ingresosCentavos,
        cobradoPedidosCentavos = dia.cobradoPedidosCentavos,
        pedidosCobrados = dia.pedidosCobrados,
    )
}
