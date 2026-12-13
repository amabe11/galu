package com.galu.restaurante.feature.platos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.R
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.platos.data.CatalogoPlatosBolivianos
import com.galu.restaurante.feature.platos.data.PlatoCatalogo
import com.galu.restaurante.feature.platos.data.PlatoNuevo
import com.galu.restaurante.feature.platos.data.PlatosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Platos del catálogo de una categoría. */
data class GrupoCatalogo(val categoria: String, val platos: List<PlatoCatalogo>)

/** Paso 1: elegir platos. Paso 2: poner precios. */
enum class PasoPrimerUso { ELEGIR, PRECIOS }

data class OnboardingPlatosUiState(
    val cargando: Boolean = true,
    val paso: PasoPrimerUso = PasoPrimerUso.ELEGIR,
    /** Catálogo agrupado por categoría, sin los platos que ya existen. */
    val grupos: List<GrupoCatalogo> = emptyList(),
    /** Nombres elegidos. */
    val elegidos: Set<String> = emptySet(),
    /** Precio escrito para cada nombre elegido (vacío = «Sin precio»). */
    val precios: Map<String, String> = emptyMap(),
    val guardando: Boolean = false,
    val terminado: Boolean = false,
) {
    /** Platos elegidos, en el orden del catálogo. */
    val platosElegidos: List<PlatoCatalogo>
        get() = grupos.flatMap { it.platos }.filter { it.nombre in elegidos }

    /** Algún precio escrito no es válido. */
    val hayPreciosInvalidos: Boolean
        get() = elegidos.any { nombre -> precioInvalido(precios[nombre].orEmpty()) }
}

/** Un precio vacío vale (queda «Sin precio»); uno escrito tiene que poder leerse. */
internal fun precioInvalido(texto: String): Boolean = texto.isNotBlank() && Dinero.parsear(texto) == null

@HiltViewModel
class OnboardingPlatosViewModel @Inject constructor(
    private val catalogo: CatalogoPlatosBolivianos,
    private val repository: PlatosRepository,
    private val ajustes: AjustesRepository,
    private val mensajes: Mensajes,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingPlatosUiState())
    val uiState: StateFlow<OnboardingPlatosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val existentes = repository.observar(incluirInactivos = true).first().map { it.nombre }
            val grupos = catalogo.cargar()
                .filter { plato -> existentes.none { Textos.iguales(it, plato.nombre) } }
                .groupBy { it.categoria }
                .map { (categoria, platos) -> GrupoCatalogo(categoria, platos) }
            _uiState.update { it.copy(cargando = false, grupos = grupos) }
        }
    }

    fun alternar(nombre: String) = _uiState.update {
        it.copy(elegidos = if (nombre in it.elegidos) it.elegidos - nombre else it.elegidos + nombre)
    }

    /** Elige o quita todos los platos de una categoría. */
    fun elegirTodos(categoria: String, elegir: Boolean) = _uiState.update { estado ->
        val nombres = estado.grupos.firstOrNull { it.categoria == categoria }?.platos?.map { it.nombre }.orEmpty()
        estado.copy(elegidos = if (elegir) estado.elegidos + nombres else estado.elegidos - nombres.toSet())
    }

    fun irAPrecios() = _uiState.update {
        if (it.elegidos.isEmpty()) it else it.copy(paso = PasoPrimerUso.PRECIOS)
    }

    fun volverAElegir() = _uiState.update { it.copy(paso = PasoPrimerUso.ELEGIR) }

    fun cambiarPrecio(nombre: String, texto: String) = _uiState.update {
        it.copy(precios = it.precios + (nombre to texto))
    }

    /** Crea los platos elegidos (sin precio = 0) y marca el primer uso como hecho. */
    fun guardar() {
        val estado = _uiState.value
        if (estado.guardando || estado.elegidos.isEmpty() || estado.hayPreciosInvalidos) return
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val nuevos = estado.platosElegidos.map { plato ->
                PlatoNuevo(
                    nombre = plato.nombre,
                    categoria = plato.categoria,
                    precioCentavos = Dinero.parsear(estado.precios[plato.nombre].orEmpty()) ?: 0L,
                )
            }
            val creados = repository.crearDesdeCatalogo(nuevos)
            ajustes.guardarOnboardingPlatosHecho(true)
            mensajes.mostrarPlural(R.plurals.primer_uso_creados, creados)
            _uiState.update { it.copy(guardando = false, terminado = true) }
        }
    }

    /** No crea platos; solo marca el primer uso como hecho. */
    fun omitir() {
        viewModelScope.launch {
            ajustes.guardarOnboardingPlatosHecho(true)
            _uiState.update { it.copy(terminado = true) }
        }
    }
}
