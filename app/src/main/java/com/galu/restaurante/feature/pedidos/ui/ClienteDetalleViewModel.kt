package com.galu.restaurante.feature.pedidos.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.ClientesRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.navigation.ClienteDetalleRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class ClienteDetalleUiState(
    val cargando: Boolean = true,
    val cliente: ClienteEntity? = null,
    val deudaCentavos: Long = 0,
    val pedidos: List<TarjetaPedido> = emptyList(),
    /** El cliente ya no existe (se borró): la pantalla se cierra. */
    val terminado: Boolean = false,
)

/** Datos de un cliente, lo que debe y sus pedidos, del más nuevo al más viejo. */
@HiltViewModel
class ClienteDetalleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    clientes: ClientesRepository,
    pedidos: PedidosRepository,
    empleados: EmpleadosRepository,
    clock: Clock,
) : ViewModel() {

    private val clienteId = savedStateHandle.toRoute<ClienteDetalleRuta>().id

    val uiState: StateFlow<ClienteDetalleUiState> = combine(
        clientes.observarPorId(clienteId),
        clientes.deudaDe(clienteId),
        pedidos.pedidosDeCliente(clienteId),
        empleados.observar(incluirInactivos = true),
    ) { cliente, deuda, lista, todos ->
        val nombres = todos.associate { it.id to it.nombre }
        val hoy = LocalDate.now(clock)
        ClienteDetalleUiState(
            cargando = false,
            cliente = cliente,
            deudaCentavos = deuda,
            pedidos = lista.map { tarjetaPedidoDe(it, nombres, hoy) },
            terminado = cliente == null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClienteDetalleUiState())
}
