package com.galu.restaurante.feature.insumos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.feature.insumos.data.UnidadesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Una unidad en la lista: «Quintal (qq)», su tipo y la equivalencia «1 qq = 46 kg» (si tiene). */
data class FilaUnidad(
    val id: Long,
    val titulo: String,
    @param:StringRes val tipo: Int,
    val equivalencia: String?,
    val activo: Boolean,
)

data class UnidadesUiState(
    val cargando: Boolean = true,
    val filas: List<FilaUnidad> = emptyList(),
    val mostrarInactivos: Boolean = false,
)

/** Lista de unidades de medida. */
@HiltViewModel
class UnidadesViewModel @Inject constructor(repository: UnidadesRepository) : ViewModel() {

    private val mostrarInactivos = MutableStateFlow(false)

    val uiState: StateFlow<UnidadesUiState> =
        combine(repository.observarTodas(), mostrarInactivos) { unidades, inactivos ->
            UnidadesUiState(
                cargando = false,
                filas = unidades.filter { inactivos || it.activo }.map {
                    FilaUnidad(
                        id = it.id,
                        titulo = "${it.nombre} (${it.abreviatura})",
                        tipo = it.tipo.etiqueta,
                        equivalencia = Unidades.textoEquivalencia(it.abreviatura, it.tipo, it.factorABase),
                        activo = it.activo,
                    )
                },
                mostrarInactivos = inactivos,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UnidadesUiState())

    fun cambiarMostrarInactivos(mostrar: Boolean) {
        mostrarInactivos.value = mostrar
    }
}
