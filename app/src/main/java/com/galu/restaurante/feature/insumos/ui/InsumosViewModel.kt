package com.galu.restaurante.feature.insumos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.feature.insumos.data.InsumoConUltimaCompra
import com.galu.restaurante.feature.insumos.data.InsumosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Un insumo en el catálogo. [ultimaCompra] es «Bs 150,00/qq · Bs 3,26/kg · 05/12». */
data class FilaInsumo(
    val id: Long,
    val nombre: String,
    val categoria: String?,
    val ultimaCompra: String?,
    val activo: Boolean,
)

data class InsumosUiState(
    val cargando: Boolean = true,
    val hayInsumos: Boolean = false,
    val filas: List<FilaInsumo> = emptyList(),
    val busqueda: String = "",
    val buscando: Boolean = false,
    val mostrarInactivos: Boolean = false,
)

private data class FiltrosInsumos(val busqueda: String = "", val buscando: Boolean = false, val mostrarInactivos: Boolean = false)

/** Catálogo de insumos con su última compra. */
@HiltViewModel
class InsumosViewModel @Inject constructor(
    repository: InsumosRepository,
    private val clock: Clock,
) : ViewModel() {

    private val filtros = MutableStateFlow(FiltrosInsumos())

    val uiState: StateFlow<InsumosUiState> =
        combine(repository.observar(incluirInactivos = true), filtros) { insumos, filtros ->
            InsumosUiState(
                cargando = false,
                hayInsumos = insumos.isNotEmpty(),
                filas = filtrarInsumos(insumos, filtros.busqueda, filtros.mostrarInactivos)
                    .map { filaDe(it, LocalDate.now(clock)) },
                busqueda = filtros.busqueda,
                buscando = filtros.buscando,
                mostrarInactivos = filtros.mostrarInactivos,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsumosUiState())

    fun cambiarBusqueda(texto: String) = filtros.update { it.copy(busqueda = texto) }

    fun abrirBusqueda() = filtros.update { it.copy(buscando = true) }

    fun cerrarBusqueda() = filtros.update { it.copy(buscando = false, busqueda = "") }

    fun cambiarMostrarInactivos(mostrar: Boolean) = filtros.update { it.copy(mostrarInactivos = mostrar) }
}

/** Filtra por nombre o categoría (sin distinguir mayúsculas ni tildes) y por activos. */
internal fun filtrarInsumos(
    insumos: List<InsumoConUltimaCompra>,
    busqueda: String,
    mostrarInactivos: Boolean,
): List<InsumoConUltimaCompra> = insumos.filter { (insumo, _) ->
    (mostrarInactivos || insumo.activo) &&
        (Textos.contiene(insumo.nombre, busqueda) || Textos.contiene(insumo.categoria.orEmpty(), busqueda))
}

private fun filaDe(item: InsumoConUltimaCompra, hoy: LocalDate): FilaInsumo {
    val ultima = item.ultimaCompra
    return FilaInsumo(
        id = item.insumo.id,
        nombre = item.insumo.nombre,
        categoria = item.insumo.categoria,
        ultimaCompra = ultima?.let {
            "${Unidades.textoPrecios(it.precios, it.unidadAbreviatura)} · ${Fechas.formatoDiaMes(it.fecha, hoy)}"
        },
        activo = item.insumo.activo,
    )
}
