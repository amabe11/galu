package com.galu.restaurante.feature.platos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.data.PlatosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Filtros que elige el usuario en la lista de platos. */
data class FiltrosPlatos(
    val busqueda: String = "",
    val categoria: String? = null,
    val soloSinPrecio: Boolean = false,
    val mostrarInactivos: Boolean = false,
)

data class PlatosUiState(
    val cargando: Boolean = true,
    /** No hay ningún plato y todavía no se hizo el primer uso. */
    val mostrarPrimerUso: Boolean = false,
    /** Hay al menos un plato (activo o no). */
    val hayPlatos: Boolean = false,
    val platos: List<PlatoEntity> = emptyList(),
    val categorias: List<String> = emptyList(),
    val cantidadSinPrecio: Int = 0,
    val filtros: FiltrosPlatos = FiltrosPlatos(),
    val buscando: Boolean = false,
)

@HiltViewModel
class PlatosViewModel @Inject constructor(
    repository: PlatosRepository,
    ajustes: AjustesRepository,
) : ViewModel() {

    private val filtros = MutableStateFlow(FiltrosPlatos())
    private val buscando = MutableStateFlow(false)

    val uiState: StateFlow<PlatosUiState> = combine(
        repository.observar(incluirInactivos = true),
        ajustes.onboardingPlatosHecho,
        filtros,
        buscando,
    ) { todos, primerUsoHecho, filtros, buscando ->
        val visibles = if (filtros.mostrarInactivos) todos else todos.filter { it.activo }
        PlatosUiState(
            cargando = false,
            mostrarPrimerUso = todos.isEmpty() && !primerUsoHecho,
            hayPlatos = todos.isNotEmpty(),
            platos = filtrarPlatos(visibles, filtros),
            categorias = categoriasDe(visibles),
            cantidadSinPrecio = visibles.count { it.precioCentavos == 0L },
            filtros = filtros,
            buscando = buscando,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlatosUiState())

    fun abrirBusqueda() {
        buscando.value = true
    }

    fun cerrarBusqueda() {
        buscando.value = false
        filtros.update { it.copy(busqueda = "") }
    }

    fun cambiarBusqueda(texto: String) = filtros.update { it.copy(busqueda = texto) }

    /** Elige una categoría; si ya estaba elegida (o es nula), muestra todas. */
    fun elegirCategoria(categoria: String?) = filtros.update {
        it.copy(categoria = if (categoria == null || it.categoria == categoria) null else categoria)
    }

    fun alternarSinPrecio() = filtros.update { it.copy(soloSinPrecio = !it.soloSinPrecio) }

    fun alternarInactivos() = filtros.update { it.copy(mostrarInactivos = !it.mostrarInactivos) }
}

/** Aplica la búsqueda (sin mayúsculas ni tildes), la categoría y el filtro «sin precio». */
internal fun filtrarPlatos(platos: List<PlatoEntity>, filtros: FiltrosPlatos): List<PlatoEntity> =
    platos.filter { plato ->
        (filtros.busqueda.isBlank() || Textos.contiene(plato.nombre, filtros.busqueda)) &&
            (filtros.categoria == null || Textos.iguales(plato.categoria, filtros.categoria)) &&
            (!filtros.soloSinPrecio || plato.precioCentavos == 0L)
    }

/** Categorías de los platos, sin repetir (sin distinguir mayúsculas ni tildes), ordenadas. */
internal fun categoriasDe(platos: List<PlatoEntity>): List<String> =
    platos.map { it.categoria }
        .distinctBy(Textos::normalizar)
        .sortedBy(Textos::normalizar)
