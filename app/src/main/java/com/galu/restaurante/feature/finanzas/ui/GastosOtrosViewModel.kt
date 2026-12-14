package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.feature.finanzas.data.GastoOtroEntity
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/** Un gasto en la lista: «Garrafa de gas · Bs 22,50», con su categoría y su nota debajo. */
data class FilaGasto(
    val id: Long,
    val descripcion: String,
    @param:StringRes val categoria: Int,
    val nota: String?,
    val montoCentavos: Long,
)

/** Gastos de un día, con el encabezado «Lunes 7 de diciembre · Bs 22,50». */
data class DiaGastos(val fecha: LocalDate, val encabezado: String, val filas: List<FilaGasto>)

data class GastosOtrosUiState(
    val cargando: Boolean = true,
    val semana: LocalDate,
    val primerDiaSemana: DayOfWeek = DayOfWeek.MONDAY,
    val totalSemanaCentavos: Long = 0,
    val dias: List<DiaGastos> = emptyList(),
)

/** Finanzas › Gastos › Otros: los otros gastos de una semana agrupados por día. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GastosOtrosViewModel @Inject constructor(
    repository: GastosOtrosRepository,
    ajustes: AjustesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val semana = MutableStateFlow(LocalDate.now(clock))

    val uiState: StateFlow<GastosOtrosUiState> =
        combine(ajustes.primerDiaSemana, semana) { primerDia, fecha -> primerDia to fecha }
            .flatMapLatest { (primerDia, fecha) ->
                val desde = Fechas.inicioSemana(fecha, primerDia)
                val hasta = desde.plusDays(6)
                combine(
                    repository.observarEntre(desde, hasta),
                    repository.totalPorDiaEntre(desde, hasta),
                ) { gastos, totales ->
                    GastosOtrosUiState(
                        cargando = false,
                        semana = desde,
                        primerDiaSemana = primerDia,
                        totalSemanaCentavos = totales.sumOf { it.totalCentavos },
                        dias = agruparGastos(gastos, totales, LocalDate.now(clock)),
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GastosOtrosUiState(semana = LocalDate.now(clock)))

    fun cambiarSemana(fecha: LocalDate) {
        semana.value = fecha
    }
}

/** Agrupa los gastos (del más nuevo al más viejo) por día, con el total de cada día. */
internal fun agruparGastos(gastos: List<GastoOtroEntity>, totales: List<TotalPorDia>, hoy: LocalDate): List<DiaGastos> {
    val totalDe = totales.associate { it.fecha to it.totalCentavos }
    return gastos.groupBy { it.fecha }.map { (fecha, delDia) ->
        DiaGastos(
            fecha = fecha,
            encabezado = "${Fechas.formatoLargo(fecha, hoy)} · ${Dinero.formatear(totalDe[fecha] ?: 0)}",
            filas = delDia.map { FilaGasto(it.id, it.descripcion, it.categoria.etiqueta, it.nota, it.montoCentavos) },
        )
    }
}
