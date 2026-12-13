package com.galu.restaurante.feature.personal.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.navigation.EmpleadoEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Diálogos al borrar un empleado. */
enum class DialogoEmpleado { CONFIRMAR, TIENE_HISTORIAL }

data class EmpleadoEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val telefono: String = "",
    val cargo: String = "",
    val sueldoTexto: String = "",
    val fechaIngreso: LocalDate? = null,
    val nota: String = "",
    val activo: Boolean = true,
    val cargosSugeridos: List<String> = emptyList(),
    @param:StringRes val errorNombre: Int? = null,
    @param:StringRes val errorSueldo: Int? = null,
    val guardando: Boolean = false,
    val dialogo: DialogoEmpleado? = null,
    val terminado: Boolean = false,
)

/** Crear o editar un empleado. */
@HiltViewModel
class EmpleadoEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EmpleadosRepository,
    private val mensajes: Mensajes,
) : ViewModel() {

    private val empleadoId: Long? = savedStateHandle.toRoute<EmpleadoEditRuta>().id

    private val _uiState = MutableStateFlow(EmpleadoEditUiState(esNuevo = empleadoId == null))
    val uiState: StateFlow<EmpleadoEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cargos = repository.cargos().first()
            val empleado = empleadoId?.let { repository.obtener(it) }
            _uiState.update {
                it.copy(
                    cargando = false,
                    nombre = empleado?.nombre.orEmpty(),
                    telefono = empleado?.telefono.orEmpty(),
                    cargo = empleado?.cargo.orEmpty(),
                    sueldoTexto = empleado?.sueldoMensualCentavos?.let(Dinero::formatearSinSimbolo).orEmpty(),
                    fechaIngreso = empleado?.fechaIngreso,
                    nota = empleado?.nota.orEmpty(),
                    activo = empleado?.activo ?: true,
                    cargosSugeridos = cargos,
                )
            }
        }
    }

    fun cambiarNombre(texto: String) = _uiState.update { it.copy(nombre = texto.take(MAXIMO_NOMBRE), errorNombre = null) }

    fun cambiarTelefono(texto: String) = _uiState.update { it.copy(telefono = texto) }

    fun cambiarCargo(texto: String) = _uiState.update { it.copy(cargo = texto) }

    fun cambiarSueldo(texto: String) = _uiState.update { it.copy(sueldoTexto = texto, errorSueldo = null) }

    fun cambiarFechaIngreso(fecha: LocalDate?) = _uiState.update { it.copy(fechaIngreso = fecha) }

    fun cambiarNota(texto: String) = _uiState.update { it.copy(nota = texto) }

    fun cambiarActivo(activo: Boolean) = _uiState.update { it.copy(activo = activo) }

    fun guardar() {
        val estado = _uiState.value
        if (estado.cargando || estado.guardando) return
        // El sueldo es opcional: vacío no tiene sueldo de referencia; escrito tiene que ser mayor que 0.
        val sueldo = if (estado.sueldoTexto.isBlank()) null else Dinero.parsear(estado.sueldoTexto)?.takeIf { it > 0 }
        val errorNombre = if (estado.nombre.isBlank()) R.string.empleado_error_nombre else null
        val errorSueldo = if (estado.sueldoTexto.isNotBlank() && sueldo == null) R.string.empleado_error_sueldo else null
        if (errorNombre != null || errorSueldo != null) {
            _uiState.update { it.copy(errorNombre = errorNombre, errorSueldo = errorSueldo) }
            return
        }
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            repository.guardar(
                EmpleadoEntity(
                    id = empleadoId ?: 0,
                    nombre = estado.nombre,
                    telefono = estado.telefono,
                    cargo = estado.cargo,
                    sueldoMensualCentavos = sueldo,
                    fechaIngreso = estado.fechaIngreso,
                    activo = estado.activo,
                    nota = estado.nota,
                ),
            )
            mensajes.mostrar(R.string.guardado)
            _uiState.update { it.copy(guardando = false, terminado = true) }
        }
    }

    fun pedirBorrar() = _uiState.update { it.copy(dialogo = DialogoEmpleado.CONFIRMAR) }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    fun confirmarBorrar() {
        val id = empleadoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            when (repository.borrar(id)) {
                ResultadoBorrado.Borrado -> {
                    mensajes.mostrar(R.string.empleado_borrado, _uiState.value.nombre.trim())
                    _uiState.update { it.copy(terminado = true) }
                }
                ResultadoBorrado.TieneHistorial, ResultadoBorrado.Predefinida ->
                    _uiState.update { it.copy(dialogo = DialogoEmpleado.TIENE_HISTORIAL) }
            }
        }
    }

    fun desactivar() {
        val id = empleadoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            repository.desactivar(id)
            mensajes.mostrar(R.string.empleado_desactivado, _uiState.value.nombre.trim())
            _uiState.update { it.copy(terminado = true) }
        }
    }

    companion object {
        const val MAXIMO_NOMBRE = 60
    }
}
