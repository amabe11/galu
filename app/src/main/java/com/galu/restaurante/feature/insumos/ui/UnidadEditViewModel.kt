package com.galu.restaurante.feature.insumos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.ResultadoGuardadoUnidad
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity
import com.galu.restaurante.feature.insumos.data.UnidadesRepository
import com.galu.restaurante.navigation.UnidadEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UnidadEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val abreviatura: String = "",
    val tipo: TipoUnidad = TipoUnidad.PESO,
    val factorTexto: String = "",
    val activo: Boolean = true,
    val predefinida: Boolean = false,
    @param:StringRes val errorNombre: Int? = null,
    @param:StringRes val errorAbreviatura: Int? = null,
    @param:StringRes val errorFactor: Int? = null,
    val guardando: Boolean = false,
    val dialogo: DialogoBorrado? = null,
    val terminado: Boolean = false,
) {
    /** El factor solo se pide si la unidad se puede convertir (el tipo no es OTRO). */
    val pideFactor: Boolean get() = tipo != TipoUnidad.OTRO

    /** «kg», «L» o «u»: va al lado del campo del factor. */
    val abreviaturaBase: String? get() = Unidades.abreviaturaBase(tipo)

    /** Nombre en minúsculas para la ayuda «¿Cuántos kg tiene 1 quintal?». Nulo si está vacío. */
    val nombreEnAyuda: String? get() = nombre.trim().lowercase().ifEmpty { null }
}

/** Crear o editar una unidad de medida. */
@HiltViewModel
class UnidadEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: UnidadesRepository,
    private val mensajes: Mensajes,
) : ViewModel() {

    private val unidadId: Long? = savedStateHandle.toRoute<UnidadEditRuta>().id

    private val _uiState = MutableStateFlow(UnidadEditUiState(esNuevo = unidadId == null))
    val uiState: StateFlow<UnidadEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val unidad = unidadId?.let { repository.obtener(it) }
            _uiState.update {
                if (unidad == null) {
                    it.copy(cargando = false)
                } else {
                    it.copy(
                        cargando = false,
                        nombre = unidad.nombre,
                        abreviatura = unidad.abreviatura,
                        tipo = unidad.tipo,
                        factorTexto = unidad.factorABase?.let(Unidades::formatearCantidad).orEmpty(),
                        activo = unidad.activo,
                        predefinida = unidad.predefinida,
                    )
                }
            }
        }
    }

    fun cambiarNombre(texto: String) = _uiState.update { it.copy(nombre = texto.take(MAXIMO_NOMBRE), errorNombre = null) }

    fun cambiarAbreviatura(texto: String) =
        _uiState.update { it.copy(abreviatura = texto.take(MAXIMO_ABREVIATURA), errorAbreviatura = null) }

    fun cambiarTipo(tipo: TipoUnidad) = _uiState.update { it.copy(tipo = tipo, errorFactor = null) }

    fun cambiarFactor(texto: String) = _uiState.update { it.copy(factorTexto = texto, errorFactor = null) }

    fun cambiarActivo(activo: Boolean) = _uiState.update { it.copy(activo = activo) }

    fun guardar() {
        val estado = _uiState.value
        if (estado.cargando || estado.guardando) return
        val factor = if (estado.pideFactor) Unidades.parsearCantidad(estado.factorTexto) else null
        val errorNombre = if (estado.nombre.isBlank()) R.string.unidad_error_nombre else null
        val errorAbreviatura = if (estado.abreviatura.isBlank()) R.string.unidad_error_abreviatura else null
        val errorFactor = if (estado.pideFactor && factor == null) R.string.unidad_error_factor else null
        if (errorNombre != null || errorAbreviatura != null || errorFactor != null) {
            _uiState.update { it.copy(errorNombre = errorNombre, errorAbreviatura = errorAbreviatura, errorFactor = errorFactor) }
            return
        }
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val unidad = UnidadMedidaEntity(
                id = unidadId ?: 0,
                nombre = estado.nombre,
                abreviatura = estado.abreviatura,
                tipo = estado.tipo,
                factorABase = factor,
                activo = estado.activo,
            )
            when (val resultado = repository.guardar(unidad)) {
                is ResultadoGuardadoUnidad.Guardada -> {
                    mensajes.mostrar(R.string.guardado)
                    _uiState.update { it.copy(guardando = false, terminado = true) }
                }
                is ResultadoGuardadoUnidad.Repetida -> _uiState.update {
                    it.copy(
                        guardando = false,
                        errorNombre = if (resultado.nombre) R.string.unidad_error_nombre_repetido else null,
                        errorAbreviatura = if (resultado.abreviatura) R.string.unidad_error_abreviatura_repetida else null,
                    )
                }
            }
        }
    }

    /** Las predefinidas no se borran: se explica y se ofrece desactivar sin preguntar dos veces. */
    fun pedirBorrar() = _uiState.update {
        it.copy(dialogo = if (it.predefinida) DialogoBorrado.PREDEFINIDA else DialogoBorrado.CONFIRMAR)
    }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    fun confirmarBorrar() {
        val id = unidadId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            when (repository.borrar(id)) {
                ResultadoBorrado.Borrado -> {
                    mensajes.mostrar(R.string.unidad_borrada, _uiState.value.nombre.trim())
                    _uiState.update { it.copy(terminado = true) }
                }
                ResultadoBorrado.Predefinida -> _uiState.update { it.copy(dialogo = DialogoBorrado.PREDEFINIDA) }
                ResultadoBorrado.TieneHistorial -> _uiState.update { it.copy(dialogo = DialogoBorrado.TIENE_HISTORIAL) }
            }
        }
    }

    fun desactivar() {
        val id = unidadId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            repository.desactivar(id)
            mensajes.mostrar(R.string.unidad_desactivada, _uiState.value.nombre.trim())
            _uiState.update { it.copy(terminado = true) }
        }
    }

    companion object {
        const val MAXIMO_NOMBRE = 40
        const val MAXIMO_ABREVIATURA = 10
    }
}
