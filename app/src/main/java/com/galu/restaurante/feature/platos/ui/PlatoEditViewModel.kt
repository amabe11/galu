package com.galu.restaurante.feature.platos.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.di.AlcanceApp
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Textos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.platos.data.PlatoEntity
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.navigation.PlatoEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Diálogos de la pantalla de edición. */
enum class DialogoPlato { CONFIRMAR_BORRADO, TIENE_HISTORIAL }

data class PlatoEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val nombre: String = "",
    val categoria: String = "",
    val precioTexto: String = "",
    val descripcion: String = "",
    val activo: Boolean = true,
    val fotoRuta: String? = null,
    val procesandoFoto: Boolean = false,
    val categoriasSugeridas: List<String> = emptyList(),
    @param:StringRes val errorNombre: Int? = null,
    @param:StringRes val errorCategoria: Int? = null,
    @param:StringRes val errorPrecio: Int? = null,
    @param:StringRes val aviso: Int? = null,
    val guardando: Boolean = false,
    val dialogo: DialogoPlato? = null,
    /** La pantalla tiene que cerrarse (se guardó, se borró o se desactivó). */
    val terminado: Boolean = false,
)

@HiltViewModel
class PlatoEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PlatosRepository,
    private val mensajes: Mensajes,
    @param:AlcanceApp private val alcanceApp: CoroutineScope,
) : ViewModel() {

    private val platoId: Long? = savedStateHandle.toRoute<PlatoEditRuta>().id
    private var original: PlatoEntity? = null

    /** Foto procesada en esta edición que todavía no se guardó. */
    private var fotoPendiente: String? = null
    private var uriCamara: Uri? = null

    private val _uiState = MutableStateFlow(PlatoEditUiState(esNuevo = platoId == null))
    val uiState: StateFlow<PlatoEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val usadas = repository.categorias().first()
            val sugeridas = (usadas + CATEGORIAS_SUGERIDAS).distinctBy(Textos::normalizar)
            val plato = platoId?.let { repository.observarPorId(it).first() }
            original = plato
            _uiState.update { estado ->
                if (plato == null) {
                    estado.copy(cargando = false, categoriasSugeridas = sugeridas)
                } else {
                    estado.copy(
                        cargando = false,
                        nombre = plato.nombre,
                        categoria = plato.categoria,
                        precioTexto = if (plato.precioCentavos > 0) Dinero.formatearSinSimbolo(plato.precioCentavos) else "",
                        descripcion = plato.descripcion.orEmpty(),
                        activo = plato.activo,
                        fotoRuta = plato.fotoRuta,
                        categoriasSugeridas = sugeridas,
                    )
                }
            }
        }
    }

    fun cambiarNombre(texto: String) =
        _uiState.update { it.copy(nombre = texto.take(MAXIMO_NOMBRE), errorNombre = null) }

    fun cambiarCategoria(texto: String) = _uiState.update { it.copy(categoria = texto, errorCategoria = null) }

    fun cambiarPrecio(texto: String) = _uiState.update { it.copy(precioTexto = texto, errorPrecio = null) }

    fun cambiarDescripcion(texto: String) = _uiState.update { it.copy(descripcion = texto) }

    fun cambiarActivo(activo: Boolean) = _uiState.update { it.copy(activo = activo) }

    fun cerrarAviso() = _uiState.update { it.copy(aviso = null) }

    /** Foto elegida de la galería. */
    fun fotoElegida(uri: Uri) = procesarFoto(uri)

    /** Prepara el archivo donde la cámara va a guardar la foto. */
    suspend fun prepararCamara(): Uri = repository.crearUriCamara().also { uriCamara = it }

    /** La cámara terminó: si sacó la foto, se procesa; siempre se borra el archivo temporal. */
    fun fotoDeCamara(exito: Boolean) {
        val uri = uriCamara
        uriCamara = null
        viewModelScope.launch {
            if (exito && uri != null) procesarFotoAhora(uri)
            repository.borrarTemporalesCamara()
        }
    }

    fun camaraNoDisponible() {
        uriCamara = null
        _uiState.update { it.copy(aviso = R.string.plato_sin_camara) }
    }

    fun errorFoto() = _uiState.update { it.copy(aviso = R.string.plato_error_foto) }

    fun quitarFoto() {
        descartarPendiente()
        _uiState.update { it.copy(fotoRuta = null) }
    }

    fun guardar() {
        val estado = _uiState.value
        if (estado.guardando || estado.cargando || estado.procesandoFoto) return
        val nombre = estado.nombre.trim()
        val categoria = estado.categoria.trim()
        val precio = Dinero.parsear(estado.precioTexto)
        val errorNombre = if (nombre.isEmpty()) R.string.plato_error_nombre else null
        val errorCategoria = if (categoria.isEmpty()) R.string.plato_error_categoria else null
        val errorPrecio = if (precio == null || precio <= 0) R.string.plato_error_precio else null
        if (errorNombre != null || errorCategoria != null || errorPrecio != null) {
            _uiState.update {
                it.copy(errorNombre = errorNombre, errorCategoria = errorCategoria, errorPrecio = errorPrecio)
            }
            return
        }

        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val plato = (original ?: PlatoEntity(nombre = "", categoria = "", precioCentavos = 0, creadoEn = 0, actualizadoEn = 0))
                .copy(
                    nombre = nombre,
                    categoria = categoria,
                    precioCentavos = precio!!,
                    descripcion = estado.descripcion,
                    fotoRuta = estado.fotoRuta,
                    activo = estado.activo,
                )
            when (repository.guardar(plato)) {
                is ResultadoGuardado.Guardado -> {
                    fotoPendiente = null
                    mensajes.mostrar(R.string.guardado)
                    _uiState.update { it.copy(guardando = false, terminado = true) }
                }
                ResultadoGuardado.NombreRepetido -> _uiState.update {
                    it.copy(guardando = false, errorNombre = R.string.plato_error_nombre_repetido)
                }
            }
        }
    }

    fun pedirBorrar() = _uiState.update { it.copy(dialogo = DialogoPlato.CONFIRMAR_BORRADO) }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    fun confirmarBorrar() {
        val id = platoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            when (repository.borrar(id)) {
                ResultadoBorrado.Borrado -> {
                    mensajes.mostrar(R.string.plato_borrado, original?.nombre.orEmpty())
                    _uiState.update { it.copy(terminado = true) }
                }
                ResultadoBorrado.TieneHistorial, ResultadoBorrado.Predefinida ->
                    _uiState.update { it.copy(dialogo = DialogoPlato.TIENE_HISTORIAL) }
            }
        }
    }

    fun desactivar() {
        val id = platoId ?: return
        _uiState.update { it.copy(dialogo = null) }
        viewModelScope.launch {
            repository.desactivar(id)
            mensajes.mostrar(R.string.plato_desactivado, original?.nombre.orEmpty())
            _uiState.update { it.copy(terminado = true) }
        }
    }

    private fun procesarFoto(uri: Uri) {
        viewModelScope.launch { procesarFotoAhora(uri) }
    }

    private suspend fun procesarFotoAhora(uri: Uri) {
        _uiState.update { it.copy(procesandoFoto = true) }
        val ruta = runCatching { repository.cambiarFoto(uri, platoId) }.getOrNull()
        if (ruta == null) {
            _uiState.update { it.copy(procesandoFoto = false, aviso = R.string.plato_error_foto) }
            return
        }
        adoptarFoto(ruta, null)
    }

    /** La búsqueda transfiere la foto procesada al borrador. Se confirma solo al guardar el plato. */
    fun usarFotoInternet(ruta: String, descripcion: String?): Boolean {
        val estado = _uiState.value
        if (estado.cargando || estado.guardando || estado.procesandoFoto || estado.terminado) return false
        adoptarFoto(ruta, descripcion)
        return true
    }

    private fun adoptarFoto(ruta: String, descripcion: String?) {
        if (fotoPendiente != ruta) descartarPendiente()
        fotoPendiente = ruta
        _uiState.update {
            it.copy(
                procesandoFoto = false,
                fotoRuta = ruta,
                descripcion = if (it.descripcion.isBlank() && descripcion != null) descripcion else it.descripcion,
            )
        }
    }

    /** Borra la foto nueva que no se llegó a guardar (la original se borra recién al guardar). */
    private fun descartarPendiente() {
        val ruta = fotoPendiente ?: return
        fotoPendiente = null
        alcanceApp.launch { repository.descartarFoto(ruta) }
    }

    override fun onCleared() {
        // Si se sale sin guardar, la foto nueva no se usa.
        descartarPendiente()
        super.onCleared()
    }

    companion object {
        const val MAXIMO_NOMBRE = 60

        /** Categorías sugeridas para los platos (ESPECIFICACION §6.3). */
        val CATEGORIAS_SUGERIDAS = listOf(
            "Almuerzos", "Sopas", "Platos", "Desayunos y masitas", "Antojitos", "Bebidas", "Postres",
        )
    }
}
