package com.galu.restaurante.navigation

import androidx.lifecycle.ViewModel
import com.galu.restaurante.core.di.AlcanceApp
import com.galu.restaurante.core.ui.AccionMensaje
import com.galu.restaurante.core.ui.Mensaje
import com.galu.restaurante.core.ui.Mensajes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** ViewModel de la pantalla principal: entrega los mensajes para el Snackbar global. */
@HiltViewModel
class AppViewModel @Inject constructor(
    mensajes: Mensajes,
    @param:AlcanceApp private val alcanceApp: CoroutineScope,
) : ViewModel() {
    val mensajes: Flow<Mensaje> = mensajes.flujo

    /** Ejecuta el botón del Snackbar (por ejemplo, «Deshacer») aunque se cierre la pantalla. */
    fun ejecutar(accion: AccionMensaje) {
        alcanceApp.launch { accion.alTocar() }
    }
}
