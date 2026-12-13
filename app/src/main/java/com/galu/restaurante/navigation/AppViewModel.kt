package com.galu.restaurante.navigation

import androidx.lifecycle.ViewModel
import com.galu.restaurante.core.ui.Mensaje
import com.galu.restaurante.core.ui.Mensajes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** ViewModel de la pantalla principal: entrega los mensajes para el Snackbar global. */
@HiltViewModel
class AppViewModel @Inject constructor(mensajes: Mensajes) : ViewModel() {
    val mensajes: Flow<Mensaje> = mensajes.flujo
}
