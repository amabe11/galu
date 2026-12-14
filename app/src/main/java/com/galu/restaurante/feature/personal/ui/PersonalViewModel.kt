package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.ui.Atajos
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Sub-pestañas de Personal. */
enum class PestanaPersonal { ASISTENCIA, EMPLEADOS }

/** Recuerda la sub-pestaña de Personal y obedece a «Asistencia» desde Hoy o el detalle de un día. */
@HiltViewModel
class PersonalViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    atajos: Atajos,
) : ViewModel() {

    val pestana: StateFlow<PestanaPersonal> = savedStateHandle.getStateFlow(CLAVE_PESTANA, PestanaPersonal.ASISTENCIA)

    init {
        viewModelScope.launch {
            atajos.pestanaAsistenciaPendiente.filter { it }.collect {
                elegir(PestanaPersonal.ASISTENCIA)
                atajos.consumirPestanaAsistencia()
            }
        }
    }

    fun elegir(nueva: PestanaPersonal) {
        savedStateHandle[CLAVE_PESTANA] = nueva
    }

    private companion object {
        const val CLAVE_PESTANA = "pestana"
    }
}
