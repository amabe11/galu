package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Un empleado en la lista: nombre, cargo y teléfono (con botón para llamar). */
data class FilaEmpleado(
    val id: Long,
    val nombre: String,
    val cargo: String?,
    val telefono: String?,
    val activo: Boolean,
)

data class EmpleadosUiState(
    val cargando: Boolean = true,
    val mostrarInactivos: Boolean = false,
    val filas: List<FilaEmpleado> = emptyList(),
)

/** Personal › Empleados. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EmpleadosViewModel @Inject constructor(repository: EmpleadosRepository) : ViewModel() {

    private val mostrarInactivos = MutableStateFlow(false)

    val uiState: StateFlow<EmpleadosUiState> = mostrarInactivos
        .flatMapLatest { mostrar ->
            repository.observar(incluirInactivos = mostrar).map { lista ->
                EmpleadosUiState(
                    cargando = false,
                    mostrarInactivos = mostrar,
                    filas = lista.map { FilaEmpleado(it.id, it.nombre, it.cargo, it.telefono, it.activo) },
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EmpleadosUiState())

    fun cambiarMostrarInactivos(mostrar: Boolean) {
        mostrarInactivos.value = mostrar
    }
}
