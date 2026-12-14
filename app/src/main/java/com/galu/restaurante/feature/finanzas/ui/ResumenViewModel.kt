package com.galu.restaurante.feature.finanzas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.domain.Periodo
import com.galu.restaurante.core.domain.ResumenDia
import com.galu.restaurante.core.domain.ResumenPeriodo
import com.galu.restaurante.core.domain.TramoResumen
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.finanzas.data.ResumenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Una fila de la tabla: «Lun 7 · 1.500,00 · 667,50 · 832,50». */
data class FilaResumen(
    val fecha: LocalDate,
    val dia: String,
    /** Nulo si no tiene cierre. */
    val ingresosCentavos: Long?,
    val gastosCentavos: Long,
    val netoCentavos: Long,
    val faltaCierre: Boolean,
    val esFuturo: Boolean,
)

/** Un grupo de barras del gráfico: un día (Semana) o una semana (Mes). */
data class BarraResumen(
    val etiqueta: String,
    val ingresosCentavos: Long,
    val gastosCentavos: Long,
    val esFuturo: Boolean,
)

data class ResumenUiState(
    val cargando: Boolean = true,
    val modo: ModoPeriodo = ModoPeriodo.SEMANA,
    /** Primer día del periodo que se muestra. */
    val fecha: LocalDate,
    val primerDiaSemana: DayOfWeek = DayOfWeek.MONDAY,
    val resumen: ResumenPeriodo? = null,
    val barras: List<BarraResumen> = emptyList(),
    val filas: List<FilaResumen> = emptyList(),
)

/** Finanzas › Resumen: ingresos, gastos y neto de una semana o de un mes (ESPECIFICACION §5.11). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ResumenViewModel @Inject constructor(
    resumenes: ResumenRepository,
    ajustes: AjustesRepository,
    atajos: Atajos,
    private val clock: Clock,
) : ViewModel() {

    private val modo = MutableStateFlow(ModoPeriodo.SEMANA)
    private val fecha = MutableStateFlow(LocalDate.now(clock))

    val uiState: StateFlow<ResumenUiState> =
        combine(ajustes.primerDiaSemana, modo, fecha) { primerDia, m, f -> Triple(primerDia, m, f) }
            .flatMapLatest { (primerDia, m, f) ->
                val desde = Periodo.inicio(f, m, primerDia)
                val hasta = if (m == ModoPeriodo.MES) YearMonth.from(desde).atEndOfMonth() else desde.plusDays(6)
                resumenes.resumen(desde, hasta).map { resumen ->
                    val tramos = if (m == ModoPeriodo.MES) {
                        resumen.tramosPorSemana(Fechas.semanasDelMes(YearMonth.from(desde), primerDia))
                    } else {
                        resumen.tramosPorDia()
                    }
                    ResumenUiState(
                        cargando = false,
                        modo = m,
                        fecha = desde,
                        primerDiaSemana = primerDia,
                        resumen = resumen,
                        barras = tramos.map { barraDe(it, m) },
                        filas = resumen.dias.map(::filaDe),
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenUiState(fecha = LocalDate.now(clock)))

    init {
        // «Esta semana» en Hoy abre el resumen de la semana.
        viewModelScope.launch {
            atajos.semanaResumenPendiente.filterNotNull().collect {
                modo.value = ModoPeriodo.SEMANA
                fecha.value = it
                atajos.consumirSemanaResumen()
            }
        }
    }

    fun elegirModo(nuevo: ModoPeriodo) {
        modo.value = nuevo
    }

    fun cambiarFecha(nueva: LocalDate) {
        fecha.value = nueva
    }

    private fun barraDe(tramo: TramoResumen, modo: ModoPeriodo) = BarraResumen(
        etiqueta = if (modo == ModoPeriodo.MES) Fechas.formatoRangoDias(tramo.inicio, tramo.fin) else Fechas.inicialDia(tramo.inicio),
        ingresosCentavos = tramo.ingresosCentavos,
        gastosCentavos = tramo.gastosCentavos,
        esFuturo = tramo.esFuturo,
    )

    private fun filaDe(dia: ResumenDia) = FilaResumen(
        fecha = dia.fecha,
        dia = Fechas.formatoFila(dia.fecha),
        ingresosCentavos = dia.ingresosCentavos,
        gastosCentavos = dia.gastosTotalCentavos,
        netoCentavos = dia.netoCentavos,
        faltaCierre = dia.faltaCierre,
        esFuturo = dia.esFuturo,
    )
}
