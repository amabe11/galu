package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto
import com.galu.restaurante.feature.finanzas.data.GastoOtroEntity
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository
import com.galu.restaurante.navigation.GastoOtroEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class GastoOtroEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val fecha: LocalDate,
    val categoria: CategoriaGasto = CategoriaGasto.OTRO,
    val descripcion: String = "",
    val montoTexto: String = "",
    val nota: String = "",
    val descripciones: List<String> = emptyList(),
    @param:StringRes val errorFecha: Int? = null,
    @param:StringRes val errorDescripcion: Int? = null,
    @param:StringRes val errorMonto: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/** Crear o editar un otro gasto: fecha, categoría, descripción, monto y nota. */
@HiltViewModel
class GastoOtroEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gastos: GastosOtrosRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val gastoId: Long? = savedStateHandle.toRoute<GastoOtroEditRuta>().id
    private val hoy: LocalDate get() = LocalDate.now(clock)

    private val formulario = MutableStateFlow(GastoOtroEditUiState(cargando = gastoId != null, esNuevo = gastoId == null, fecha = hoy))

    val uiState: StateFlow<GastoOtroEditUiState> = combine(formulario, gastos.descripciones()) { form, descripciones ->
        form.copy(descripciones = descripciones)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), formulario.value)

    init {
        if (gastoId != null) {
            viewModelScope.launch {
                val gasto = gastos.obtener(gastoId)
                formulario.update {
                    if (gasto == null) {
                        it.copy(cargando = false, terminado = true)
                    } else {
                        it.copy(
                            cargando = false,
                            fecha = gasto.fecha,
                            categoria = gasto.categoria,
                            descripcion = gasto.descripcion,
                            montoTexto = Dinero.formatearSinSimbolo(gasto.montoCentavos),
                            nota = gasto.nota.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun cambiarFecha(fecha: LocalDate) = formulario.update { it.copy(fecha = fecha, errorFecha = null) }

    fun elegirCategoria(categoria: CategoriaGasto) = formulario.update { it.copy(categoria = categoria) }

    fun cambiarDescripcion(texto: String) = formulario.update { it.copy(descripcion = texto, errorDescripcion = null) }

    fun cambiarMonto(texto: String) = formulario.update { it.copy(montoTexto = texto, errorMonto = null) }

    fun cambiarNota(texto: String) = formulario.update { it.copy(nota = texto) }

    fun guardar() {
        val form = formulario.value
        if (form.cargando || form.guardando) return
        val monto = Dinero.parsear(form.montoTexto)?.takeIf { it > 0 }
        val conErrores = form.copy(
            errorFecha = if (form.fecha.isAfter(hoy)) R.string.gasto_error_fecha else null,
            errorDescripcion = if (form.descripcion.isBlank()) R.string.gasto_error_descripcion else null,
            errorMonto = if (monto == null) R.string.gasto_error_monto else null,
        )
        if (listOf(conErrores.errorFecha, conErrores.errorDescripcion, conErrores.errorMonto).any { it != null }) {
            formulario.value = conErrores
            return
        }
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            gastos.guardar(
                GastoOtroEntity(
                    id = gastoId ?: 0,
                    fecha = form.fecha,
                    categoria = form.categoria,
                    descripcion = form.descripcion,
                    montoCentavos = monto!!,
                    nota = form.nota,
                ),
            )
            mensajes.mostrar(R.string.guardado)
            formulario.update { it.copy(guardando = false, terminado = true) }
        }
    }

    fun pedirBorrar() = formulario.update { it.copy(confirmarBorrado = true) }

    fun cancelarBorrado() = formulario.update { it.copy(confirmarBorrado = false) }

    fun confirmarBorrado() {
        val id = gastoId ?: return
        formulario.update { it.copy(confirmarBorrado = false) }
        viewModelScope.launch {
            borrarGastoConDeshacer(gastos, mensajes, id)
            formulario.update { it.copy(terminado = true) }
        }
    }
}
