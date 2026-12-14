package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.R
import com.galu.restaurante.core.ui.Atajos
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Pestañas de arriba de Finanzas. */
enum class PestanaFinanzas(@param:StringRes val titulo: Int) {
    RESUMEN(R.string.finanzas_resumen),
    INGRESOS(R.string.finanzas_ingresos),
    GASTOS(R.string.finanzas_gastos),
}

/** Opciones del selector dentro de Gastos. */
enum class VistaGastos(@param:StringRes val titulo: Int) {
    INSUMOS(R.string.gastos_insumos),
    SUELDOS(R.string.gastos_sueldos),
    OTROS(R.string.gastos_otros),
}

/** Recuerda la pestaña de Finanzas y obedece a «Esta semana» desde Hoy (abre el Resumen). */
@HiltViewModel
class FinanzasViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    atajos: Atajos,
) : ViewModel() {

    val pestana: StateFlow<PestanaFinanzas> = savedStateHandle.getStateFlow(CLAVE_PESTANA, PestanaFinanzas.RESUMEN)
    val vistaGastos: StateFlow<VistaGastos> = savedStateHandle.getStateFlow(CLAVE_GASTOS, VistaGastos.INSUMOS)

    init {
        viewModelScope.launch {
            atajos.pestanaResumenPendiente.filter { it }.collect {
                elegir(PestanaFinanzas.RESUMEN)
                atajos.consumirPestanaResumen()
            }
        }
    }

    fun elegir(nueva: PestanaFinanzas) {
        savedStateHandle[CLAVE_PESTANA] = nueva
    }

    fun elegirGastos(nueva: VistaGastos) {
        savedStateHandle[CLAVE_GASTOS] = nueva
    }

    private companion object {
        const val CLAVE_PESTANA = "pestana"
        const val CLAVE_GASTOS = "gastos"
    }
}
