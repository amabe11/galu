package com.galu.restaurante.core.ui

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mensaje corto para el Snackbar, como texto de `strings.xml` con sus argumentos.
 * Si [cantidad] no es nula, [texto] es un `plurals`.
 */
data class Mensaje(
    val texto: Int,
    val argumentos: List<Any> = emptyList(),
    val cantidad: Int? = null,
)

/**
 * Canal único de mensajes para el Snackbar de la app. Los ViewModel publican aquí y la
 * pantalla principal los muestra, así el mensaje se ve aunque la pantalla que lo pidió se cierre.
 */
@Singleton
class Mensajes @Inject constructor() {
    private val canal = Channel<Mensaje>(Channel.BUFFERED)

    val flujo: Flow<Mensaje> = canal.receiveAsFlow()

    fun mostrar(@StringRes texto: Int, vararg argumentos: Any) {
        canal.trySend(Mensaje(texto, argumentos.toList()))
    }

    /** Mensaje con plural según [cantidad]; [cantidad] también es el primer argumento. */
    fun mostrarPlural(@PluralsRes texto: Int, cantidad: Int) {
        canal.trySend(Mensaje(texto, listOf(cantidad), cantidad))
    }
}
