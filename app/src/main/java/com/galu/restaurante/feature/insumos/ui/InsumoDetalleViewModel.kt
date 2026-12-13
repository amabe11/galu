package com.galu.restaurante.feature.insumos.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.feature.insumos.data.CompraDetalle
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.insumos.data.InsumosRepository
import com.galu.restaurante.navigation.InsumoDetalleRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Una compra del historial: «12/12 · 4 qq · Bs 600,00», el precio por unidad base
 * («Bs 3,26/kg») y la variación frente a la compra anterior (nula si no hay con qué comparar).
 */
data class FilaHistorial(
    val compraId: Long,
    val resumen: String,
    val precio: String,
    val variacion: Int?,
)

data class InsumoDetalleUiState(
    val cargando: Boolean = true,
    val nombre: String = "",
    val categoria: String? = null,
    val activo: Boolean = true,
    val filas: List<FilaHistorial> = emptyList(),
    /** El insumo ya no existe (se borró): la pantalla se cierra. */
    val terminado: Boolean = false,
)

/** Historial de compras de un insumo, con la variación de precio. */
@HiltViewModel
class InsumoDetalleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    insumos: InsumosRepository,
    compras: ComprasRepository,
    private val clock: Clock,
) : ViewModel() {

    private val insumoId = savedStateHandle.toRoute<InsumoDetalleRuta>().id

    val uiState: StateFlow<InsumoDetalleUiState> =
        combine(insumos.observarPorId(insumoId), compras.historialDe(insumoId)) { insumo, historial ->
            if (insumo == null) {
                InsumoDetalleUiState(cargando = false, terminado = true)
            } else {
                InsumoDetalleUiState(
                    cargando = false,
                    nombre = insumo.nombre,
                    categoria = insumo.categoria,
                    activo = insumo.activo,
                    filas = armarHistorial(historial, LocalDate.now(clock)),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsumoDetalleUiState())
}

/** Arma las filas del historial (de la compra más nueva a la más vieja) comparando cada una con la anterior. */
internal fun armarHistorial(historial: List<CompraDetalle>, hoy: LocalDate): List<FilaHistorial> =
    historial.mapIndexed { indice, detalle ->
        val compra = detalle.compra
        val precios = detalle.precios
        val precio = if (precios.porBaseCentavos != null && precios.abreviaturaBase != null) {
            "${Dinero.formatear(precios.porBaseCentavos)}/${precios.abreviaturaBase}"
        } else {
            "${Dinero.formatear(precios.porUnidadCentavos)}/${detalle.unidadAbreviatura}"
        }
        val anterior = historial.getOrNull(indice + 1)
        FilaHistorial(
            compraId = compra.id,
            resumen = "${Fechas.formatoDiaMes(compra.fecha, hoy)} · " +
                "${Unidades.formatearCantidad(compra.cantidad)} ${detalle.unidadAbreviatura} · " +
                Dinero.formatear(compra.precioTotalCentavos),
            precio = precio,
            variacion = anterior?.let { Unidades.variacionPorcentaje(detalle.comparable, it.comparable) },
        )
    }
