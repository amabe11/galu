package com.galu.restaurante.feature.insumos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.InsumoEntity
import com.galu.restaurante.feature.insumos.data.InsumosRepository
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity
import com.galu.restaurante.feature.insumos.data.UnidadesRepository
import com.galu.restaurante.navigation.InsumoEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Diálogos de la edición de insumos y unidades. */
enum class DialogoBorrado { CONFIRMAR, TIENE_HISTORIAL, PREDEFINIDA }

data class InsumoEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val categoria: String = "",
    val unidadPreferida: UnidadMedidaEntity? = null,
    val nota: String = "",
    val activo: Boolean = true,
    val unidades: List<UnidadMedidaEntity> = emptyList(),
    val categoriasSugeridas: List<String> = emptyList(),
    @param:StringRes val errorNombre: Int? = null,
    val guardando: Boolean = false,
    val dialogo: DialogoBorrado? = null,
    val terminado: Boolean = false,
)

/** Crear o editar un insumo del catálogo. */
@HiltViewModel
class InsumoEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: InsumosRepository,
    private val unidades: UnidadesRepository,
    private val mensajes: Mensajes,
) : ViewModel() {

    private val insumoId: Long? = savedStateHandle.toRoute<InsumoEditRuta>().id

    private val _uiState = MutableStateFlow(InsumoEditUiState(esNuevo = insumoId == null))
    val uiState: StateFlow<InsumoEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val usadas = repository.categorias().first()
            val sugeridas = (InsumosRepository.CATEGORIAS_SUGERIDAS + usadas).distinctBy(Textos::normalizar)
            val activas = unidades.observarActivas().first()
            val insumo = insumoId?.let { repository.obtener(it) }
            val preferida = insumo?.unidadPreferidaId?.let { unidades.obtener(it) }
            val lista = if (preferida != null && activas.none { it.id == preferida.id }) activas + preferida else activas
            _uiState.update {
                it.copy(
                    cargando = false,
                    nombre = insumo?.nombre.orEmpty(),
                    categoria = insumo?.categoria.orEmpty(),
                    unidadPreferida = preferida,
                    nota = insumo?.nota.orEmpty(),
                    activo = insumo?.activo ?: true,
                    unidades = lista,
                    categoriasSugeridas = sugeridas,
                )
            }
        }
    }

    fun cambiarNombre(texto: String) = _uiState.update { it.copy(nombre = texto.take(MAXIMO_NOMBRE), errorNombre = null) }

    fun cambiarCategoria(texto: String) = _uiState.update { it.copy(categoria = texto) }

    /** Nula = sin unidad preferida. */
    fun elegirUnidad(unidad: UnidadMedidaEntity?) = _uiState.update { it.copy(unidadPreferida = unidad) }

    fun cambiarNota(texto: String) = _uiState.update { it.copy(nota = texto) }

    fun cambiarActivo(activo: Boolean) = _uiState.update { it.copy(activo = activo) }

    fun guardar() {
        val estado = _uiState.value
        if (estado.cargando || estado.guardando) return
        if (estado.nombre.isBlank()) {
            _uiState.update { it.copy(errorNombre = R.string.insumo_error_nombre) }
            return
        }
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val insumo = InsumoEntity(
                id = insumoId ?: 0,
                nombre = estado.nombre,
                categoria = estado.categoria,
                unidadPreferidaId = estado.unidadPreferida?.id,
                activo = estado.activo,
                nota = estado.nota,
            )
            when (repository.guardar(insumo)) {
                is ResultadoGuardado.Guardado -> {
                    mensajes.mostrar(R.string.guardado)
                    _uiState.update { it.copy(guardando = false, terminado = true) }
                }
                ResultadoGuardado.NombreRepetido -> _uiState.update {
                    it.copy(guardando = false, errorNombre = R.string.insumo_error_nombre_repetido)
                }
            }
        }
    }

    fun pedirBorrar() = _uiState.update { it.copy(dialogo = DialogoBorrado.CONFIRMAR) }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    fun confirmarBorrar() {
        val id = insumoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            when (repository.borrar(id)) {
                ResultadoBorrado.Borrado -> {
                    mensajes.mostrar(R.string.insumo_borrado, _uiState.value.nombre.trim())
                    _uiState.update { it.copy(terminado = true) }
                }
                ResultadoBorrado.TieneHistorial, ResultadoBorrado.Predefinida ->
                    _uiState.update { it.copy(dialogo = DialogoBorrado.TIENE_HISTORIAL) }
            }
        }
    }

    fun desactivar() {
        val id = insumoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            repository.desactivar(id)
            mensajes.mostrar(R.string.insumo_desactivado, _uiState.value.nombre.trim())
            _uiState.update { it.copy(terminado = true) }
        }
    }

    companion object {
        const val MAXIMO_NOMBRE = 60
    }
}
