package com.galu.restaurante.feature.ajustes.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.BuildConfig
import com.galu.restaurante.R
import com.galu.restaurante.core.data.demo.DatosPrueba
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.di.AlcanceApp
import com.galu.restaurante.core.ui.Mensajes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

/** Diálogo abierto en Ajustes. */
sealed interface DialogoAjustes {
    data class Nombre(val texto: String, @param:StringRes val error: Int? = null) : DialogoAjustes
    data object PrimerDia : DialogoAjustes
    /** «Borrar todos los datos»: hay que escribir BORRAR para confirmar. */
    data class BorrarTodo(val texto: String = "") : DialogoAjustes {
        val confirmado: Boolean get() = texto.trim().equals(PALABRA_BORRAR, ignoreCase = true)
    }
}

/** Palabra que se escribe para confirmar «Borrar todos los datos». */
const val PALABRA_BORRAR = "BORRAR"

data class AjustesUiState(
    val nombreRestaurante: String = "",
    val primerDiaSemana: DayOfWeek = DayOfWeek.MONDAY,
    val version: String = BuildConfig.VERSION_NAME,
    /** Las herramientas de prueba solo existen en la versión debug. */
    val herramientasPrueba: Boolean = BuildConfig.DEBUG,
    val dialogo: DialogoAjustes? = null,
    val trabajando: Boolean = false,
)

/** Ajustes: nombre del restaurante, primer día de la semana y herramientas de prueba (debug). */
@HiltViewModel
class AjustesViewModel @Inject constructor(
    private val ajustes: AjustesRepository,
    private val datosPrueba: DatosPrueba,
    private val mensajes: Mensajes,
    @param:AlcanceApp private val alcanceApp: CoroutineScope,
) : ViewModel() {

    private val local = MutableStateFlow(AjustesUiState())

    val uiState: StateFlow<AjustesUiState> = combine(ajustes.nombreRestaurante, ajustes.primerDiaSemana, local) { nombre, dia, estado ->
        estado.copy(nombreRestaurante = nombre, primerDiaSemana = dia)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AjustesUiState())

    fun editarNombre() = local.update { it.copy(dialogo = DialogoAjustes.Nombre(uiState.value.nombreRestaurante)) }

    fun cambiarNombre(texto: String) = local.update { it.copy(dialogo = DialogoAjustes.Nombre(texto)) }

    fun guardarNombre() {
        val dialogo = local.value.dialogo as? DialogoAjustes.Nombre ?: return
        val nombre = dialogo.texto.trim()
        if (nombre.isEmpty()) {
            local.update { it.copy(dialogo = dialogo.copy(error = R.string.ajustes_error_nombre)) }
            return
        }
        local.update { it.copy(dialogo = null) }
        viewModelScope.launch { ajustes.guardarNombreRestaurante(nombre) }
    }

    fun editarPrimerDia() = local.update { it.copy(dialogo = DialogoAjustes.PrimerDia) }

    fun elegirPrimerDia(dia: DayOfWeek) {
        local.update { it.copy(dialogo = null) }
        viewModelScope.launch { ajustes.guardarPrimerDiaSemana(dia) }
    }

    fun cerrarDialogo() = local.update { it.copy(dialogo = null) }

    fun cargarDatosPrueba() {
        if (!BuildConfig.DEBUG || local.value.trabajando) return
        local.update { it.copy(trabajando = true) }
        // En el alcance de la app: termina aunque se cierre Ajustes.
        alcanceApp.launch {
            val cargados = datosPrueba.cargar()
            mensajes.mostrar(if (cargados) R.string.ajustes_datos_cargados else R.string.ajustes_datos_ya_cargados)
            local.update { it.copy(trabajando = false) }
        }
    }

    fun pedirBorrarTodo() {
        if (!BuildConfig.DEBUG) return
        local.update { it.copy(dialogo = DialogoAjustes.BorrarTodo()) }
    }

    fun cambiarConfirmacion(texto: String) = local.update { it.copy(dialogo = DialogoAjustes.BorrarTodo(texto)) }

    fun confirmarBorrarTodo() {
        val dialogo = local.value.dialogo as? DialogoAjustes.BorrarTodo ?: return
        if (!BuildConfig.DEBUG || !dialogo.confirmado || local.value.trabajando) return
        local.update { it.copy(dialogo = null, trabajando = true) }
        alcanceApp.launch {
            datosPrueba.borrarTodo()
            mensajes.mostrar(R.string.ajustes_datos_borrados)
            local.update { it.copy(trabajando = false) }
        }
    }
}
