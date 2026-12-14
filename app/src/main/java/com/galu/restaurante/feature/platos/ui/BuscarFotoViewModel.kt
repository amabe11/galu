package com.galu.restaurante.feature.platos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.di.AlcanceApp
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.feature.platos.data.CatalogoPlatosBolivianos
import com.galu.restaurante.feature.platos.data.FotoSugerida
import com.galu.restaurante.feature.platos.data.FotosInternetRepository
import com.galu.restaurante.feature.platos.data.ResultadoWikipedia
import com.galu.restaurante.navigation.BuscarFotoRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VistaPreviaFoto(val sugerencia: FotoSugerida, val ruta: String, val descripcion: String?)

data class BuscarFotoUiState(
    val consulta: String,
    val consultaEjecutada: String = "",
    val resultados: List<FotoSugerida> = emptyList(),
    val buscando: Boolean = false,
    val descargando: Boolean = false,
    val previa: VistaPreviaFoto? = null,
    val incluirDescripcion: Boolean = false,
    @param:StringRes val error: Int? = null,
)

@HiltViewModel
class BuscarFotoViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    private val repositorio: FotosInternetRepository,
    private val catalogo: CatalogoPlatosBolivianos,
    @param:AlcanceApp private val alcanceApp: CoroutineScope,
) : ViewModel() {
    private val ruta = guardado.toRoute<BuscarFotoRuta>()
    private val estado = MutableStateFlow(BuscarFotoUiState(guardado[CONSULTA] ?: ruta.nombre))
    val uiState = estado.asStateFlow()
    private var operacion: Job? = null

    init {
        buscar()
    }

    fun cambiarConsulta(texto: String) {
        val consulta = texto.take(120)
        guardado[CONSULTA] = consulta
        estado.update { it.copy(consulta = consulta) }
    }

    fun buscar() {
        val consulta = estado.value.consulta.trim()
        if (consulta.isEmpty()) return
        operacion?.cancel()
        descartarPrevia()
        estado.update {
            it.copy(consultaEjecutada = consulta, resultados = emptyList(), buscando = true, descargando = false, error = null)
        }
        operacion = viewModelScope.launch {
            val clave = try {
                val nombre = Textos.normalizar(consulta)
                catalogo.cargar().firstOrNull { Textos.normalizar(it.nombre) == nombre }?.wiki
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                null
            }
            when (val respuesta = repositorio.buscar(consulta, clave)) {
                is ResultadoWikipedia.Exito -> estado.update { it.copy(buscando = false, resultados = respuesta.dato) }
                else -> mostrarError(respuesta)
            }
        }
    }

    fun elegir(sugerencia: FotoSugerida) {
        if (estado.value.descargando || estado.value.buscando) return
        descartarPrevia()
        estado.update { it.copy(descargando = true, error = null) }
        operacion = viewModelScope.launch {
            when (val respuesta = repositorio.descargarFoto(sugerencia.clave, ruta.platoId)) {
                is ResultadoWikipedia.Exito -> {
                    val (archivo, extracto) = respuesta.dato
                    val descripcion = if (ruta.ofrecerDescripcion) extracto?.take(300)?.trimEnd() else null
                    estado.update { it.copy(descargando = false, previa = VistaPreviaFoto(sugerencia, archivo, descripcion)) }
                }
                else -> mostrarError(respuesta)
            }
        }
    }

    fun elegirDescripcion(valor: Boolean) = estado.update { it.copy(incluirDescripcion = valor) }

    fun entregarFoto(aceptar: (String, String?) -> Boolean): Boolean {
        val actual = estado.value
        val previa = actual.previa ?: return false
        val descripcion = previa.descripcion.takeIf { actual.incluirDescripcion }
        if (!aceptar(previa.ruta, descripcion)) return false
        estado.update { it.copy(previa = null, incluirDescripcion = false) }
        return true
    }

    fun descartarPrevia() {
        val previa = estado.value.previa ?: return
        estado.update { it.copy(previa = null, incluirDescripcion = false) }
        alcanceApp.launch { repositorio.descartarFoto(previa.ruta) }
    }

    private fun mostrarError(resultado: ResultadoWikipedia<*>) {
        val mensaje = when (resultado) {
            ResultadoWikipedia.SinInternet -> R.string.foto_internet_sin_conexion
            ResultadoWikipedia.SinResultados -> R.string.foto_internet_sin_resultados
            ResultadoWikipedia.Desambiguacion -> R.string.foto_internet_desambiguacion
            else -> R.string.foto_internet_error
        }
        estado.update { it.copy(buscando = false, descargando = false, error = mensaje) }
    }

    override fun onCleared() {
        descartarPrevia()
        super.onCleared()
    }

    private companion object {
        const val CONSULTA = "consultaWikipedia"
    }
}
