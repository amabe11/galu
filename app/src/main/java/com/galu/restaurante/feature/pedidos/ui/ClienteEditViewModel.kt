package com.galu.restaurante.feature.pedidos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.ClientesRepository
import com.galu.restaurante.navigation.ClienteEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Diálogos al borrar un cliente. */
enum class DialogoCliente { CONFIRMAR, TIENE_PEDIDOS }

data class ClienteEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val referencia: String = "",
    val nota: String = "",
    val activo: Boolean = true,
    @param:StringRes val errorNombre: Int? = null,
    val guardando: Boolean = false,
    val dialogo: DialogoCliente? = null,
    val terminado: Boolean = false,
    /** El cliente se borró (no solo se guardó o desactivó). */
    val borrado: Boolean = false,
)

/** Crear o editar un cliente. El nombre no se puede repetir; solo se borra si no tiene pedidos. */
@HiltViewModel
class ClienteEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ClientesRepository,
    private val mensajes: Mensajes,
) : ViewModel() {

    private val clienteId: Long? = savedStateHandle.toRoute<ClienteEditRuta>().id

    private val _uiState = MutableStateFlow(ClienteEditUiState(esNuevo = clienteId == null))
    val uiState: StateFlow<ClienteEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cliente = clienteId?.let { repository.obtener(it) }
            _uiState.update {
                it.copy(
                    cargando = false,
                    nombre = cliente?.nombre.orEmpty(),
                    telefono = cliente?.telefono.orEmpty(),
                    direccion = cliente?.direccion.orEmpty(),
                    referencia = cliente?.referencia.orEmpty(),
                    nota = cliente?.nota.orEmpty(),
                    activo = cliente?.activo ?: true,
                )
            }
        }
    }

    fun cambiarNombre(texto: String) = _uiState.update { it.copy(nombre = texto.take(MAXIMO_NOMBRE), errorNombre = null) }

    fun cambiarTelefono(texto: String) = _uiState.update { it.copy(telefono = texto) }

    fun cambiarDireccion(texto: String) = _uiState.update { it.copy(direccion = texto) }

    fun cambiarReferencia(texto: String) = _uiState.update { it.copy(referencia = texto) }

    fun cambiarNota(texto: String) = _uiState.update { it.copy(nota = texto) }

    fun cambiarActivo(activo: Boolean) = _uiState.update { it.copy(activo = activo) }

    fun guardar() {
        val estado = _uiState.value
        if (estado.cargando || estado.guardando) return
        if (estado.nombre.isBlank()) {
            _uiState.update { it.copy(errorNombre = R.string.cliente_error_nombre) }
            return
        }
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val resultado = repository.guardar(
                ClienteEntity(
                    id = clienteId ?: 0,
                    nombre = estado.nombre,
                    telefono = estado.telefono,
                    direccion = estado.direccion,
                    referencia = estado.referencia,
                    activo = estado.activo,
                    nota = estado.nota,
                ),
            )
            when (resultado) {
                is ResultadoGuardado.Guardado -> {
                    mensajes.mostrar(R.string.guardado)
                    _uiState.update { it.copy(guardando = false, terminado = true) }
                }
                ResultadoGuardado.NombreRepetido ->
                    _uiState.update { it.copy(guardando = false, errorNombre = R.string.cliente_error_repetido) }
            }
        }
    }

    fun pedirBorrar() = _uiState.update { it.copy(dialogo = DialogoCliente.CONFIRMAR) }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    fun confirmarBorrar() {
        val id = clienteId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            when (repository.borrar(id)) {
                ResultadoBorrado.Borrado -> {
                    mensajes.mostrar(R.string.cliente_borrado, _uiState.value.nombre.trim())
                    _uiState.update { it.copy(terminado = true, borrado = true) }
                }
                ResultadoBorrado.TieneHistorial, ResultadoBorrado.Predefinida ->
                    _uiState.update { it.copy(dialogo = DialogoCliente.TIENE_PEDIDOS) }
            }
        }
    }

    fun desactivar() {
        val id = clienteId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            repository.desactivar(id)
            mensajes.mostrar(R.string.cliente_desactivado, _uiState.value.nombre.trim())
            _uiState.update { it.copy(terminado = true) }
        }
    }

    companion object {
        const val MAXIMO_NOMBRE = 60
    }
}
