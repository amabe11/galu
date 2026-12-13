package com.galu.restaurante.feature.pedidos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.feature.pedidos.data.ClientesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Un cliente en la lista: teléfono o dirección, y lo que debe. */
data class FilaCliente(
    val id: Long,
    val nombre: String,
    val detalle: String?,
    val deudaCentavos: Long,
    val activo: Boolean,
)

data class ClientesUiState(
    val cargando: Boolean = true,
    val busqueda: String = "",
    val mostrarInactivos: Boolean = false,
    /** Si hay algún cliente (aunque la búsqueda no encuentre ninguno). */
    val hayClientes: Boolean = false,
    val filas: List<FilaCliente> = emptyList(),
)

/** Lista de clientes con búsqueda (sin distinguir mayúsculas ni tildes) y su deuda. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ClientesViewModel @Inject constructor(repository: ClientesRepository) : ViewModel() {

    private val busqueda = MutableStateFlow("")
    private val mostrarInactivos = MutableStateFlow(false)

    val uiState: StateFlow<ClientesUiState> = combine(
        mostrarInactivos.flatMapLatest { repository.observar(it) },
        repository.deudas(),
        busqueda,
        mostrarInactivos,
    ) { clientes, deudas, texto, inactivos ->
        ClientesUiState(
            cargando = false,
            busqueda = texto,
            mostrarInactivos = inactivos,
            hayClientes = clientes.isNotEmpty(),
            filas = clientes
                .filter { Textos.contiene(it.nombre, texto) }
                .map {
                    FilaCliente(
                        id = it.id,
                        nombre = it.nombre,
                        detalle = listOfNotNull(it.telefono, direccionDe(it.direccion, it.referencia))
                            .joinToString(" · ")
                            .ifEmpty { null },
                        deudaCentavos = deudas[it.id] ?: 0,
                        activo = it.activo,
                    )
                },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientesUiState())

    fun buscar(texto: String) {
        busqueda.value = texto
    }

    fun cambiarMostrarInactivos(valor: Boolean) {
        mostrarInactivos.value = valor
    }
}
