package com.galu.restaurante.feature.insumos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.CompraDetalle
import com.galu.restaurante.feature.insumos.data.ComprasRepository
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
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/** Una compra en la lista: «Papa · 4 qq · Bs 600,00» y debajo «Bs 150,00/qq · Bs 3,26/kg · Proveedor». */
data class FilaCompra(
    val id: Long,
    val insumoNombre: String,
    val titulo: String,
    val detalle: String,
)

/** Compras de un día, con el encabezado «Sábado 12 de diciembre · Bs 1.250,00». */
data class DiaCompras(val fecha: LocalDate, val encabezado: String, val filas: List<FilaCompra>)

data class ComprasUiState(
    val cargando: Boolean = true,
    /** Cualquier día de la semana que se muestra (SelectorPeriodo entrega el primero). */
    val semana: LocalDate,
    val primerDiaSemana: DayOfWeek = DayOfWeek.MONDAY,
    val totalSemanaCentavos: Long = 0,
    val dias: List<DiaCompras> = emptyList(),
    /** Compra que espera la confirmación para borrarse. */
    val porBorrar: FilaCompra? = null,
)

/** Finanzas › Gastos › Insumos: compras de una semana agrupadas por día. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ComprasViewModel @Inject constructor(
    private val repository: ComprasRepository,
    ajustes: AjustesRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val semana = MutableStateFlow(LocalDate.now(clock))
    private val porBorrar = MutableStateFlow<FilaCompra?>(null)

    val uiState: StateFlow<ComprasUiState> =
        combine(ajustes.primerDiaSemana, semana) { primerDia, fecha -> primerDia to fecha }
            .flatMapLatest { (primerDia, fecha) ->
                val desde = Fechas.inicioSemana(fecha, primerDia)
                val hasta = desde.plusDays(6)
                combine(
                    repository.observarEntre(desde, hasta),
                    repository.totalPorDiaEntre(desde, hasta),
                    repository.totalEntre(desde, hasta),
                    porBorrar,
                ) { compras, totales, total, borrar ->
                    ComprasUiState(
                        cargando = false,
                        semana = desde,
                        primerDiaSemana = primerDia,
                        totalSemanaCentavos = total,
                        dias = agruparPorDia(compras, totales, LocalDate.now(clock)),
                        porBorrar = borrar,
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ComprasUiState(semana = LocalDate.now(clock)))

    fun cambiarSemana(fecha: LocalDate) {
        semana.value = fecha
    }

    fun pedirBorrar(fila: FilaCompra) {
        porBorrar.value = fila
    }

    fun cancelarBorrado() {
        porBorrar.value = null
    }

    fun confirmarBorrado() {
        val fila = porBorrar.value ?: return
        porBorrar.value = null
        viewModelScope.launch { borrarCompraConDeshacer(repository, mensajes, fila.id, fila.insumoNombre) }
    }
}

/** Agrupa las compras (ya ordenadas de la más nueva a la más vieja) por día, con el total de cada día. */
internal fun agruparPorDia(compras: List<CompraDetalle>, totales: List<TotalPorDia>, hoy: LocalDate): List<DiaCompras> {
    val totalDe = totales.associate { it.fecha to it.totalCentavos }
    return compras.groupBy { it.compra.fecha }.map { (fecha, delDia) ->
        DiaCompras(
            fecha = fecha,
            encabezado = "${Fechas.formatoLargo(fecha, hoy)} · ${Dinero.formatear(totalDe[fecha] ?: 0)}",
            filas = delDia.map(::filaDe),
        )
    }
}

private fun filaDe(detalle: CompraDetalle): FilaCompra {
    val compra = detalle.compra
    val cantidad = "${Unidades.formatearCantidad(compra.cantidad)} ${detalle.unidadAbreviatura}"
    val precios = Unidades.textoPrecios(detalle.precios, detalle.unidadAbreviatura)
    return FilaCompra(
        id = compra.id,
        insumoNombre = detalle.insumoNombre,
        titulo = "${detalle.insumoNombre} · $cantidad · ${Dinero.formatear(compra.precioTotalCentavos)}",
        detalle = listOfNotNull(precios, compra.proveedor).joinToString(" · "),
    )
}
