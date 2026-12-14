package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.finanzas.data.CierreDiarioEntity
import com.galu.restaurante.feature.finanzas.data.CierresRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.navigation.CierreDiaRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class CierreDiaUiState(
    val cargando: Boolean = true,
    /** Ese día ya tenía un cierre: se está editando. */
    val editando: Boolean = false,
    val fecha: LocalDate,
    val montoTexto: String = "",
    val nota: String = "",
    /** «Pedidos cobrados este día: Bs X (n)», como referencia. */
    val cobradoPedidosCentavos: Long = 0,
    val pedidosCobrados: Int = 0,
    /** El monto es menor que lo cobrado en pedidos ese día. Solo avisa: no impide guardar. */
    val avisoMenorQuePedidos: Boolean = false,
    @param:StringRes val errorFecha: Int? = null,
    @param:StringRes val errorMonto: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

private data class FormularioCierre(
    val cargando: Boolean = true,
    /** Cierre que se edita; nulo si se registra uno nuevo. */
    val id: Long? = null,
    val fecha: LocalDate,
    val montoTexto: String = "",
    val nota: String = "",
    val errorFecha: Int? = null,
    val errorMonto: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/**
 * Cierre del día (ESPECIFICACION §3.2 y §5.5). Si el día ya tiene cierre, se edita; si se cambia
 * la fecha a un día que ya tiene cierre, se carga ese, así nunca hay dos para el mismo día.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CierreDiaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cierres: CierresRepository,
    pedidos: PedidosRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val fechaRuta = LocalDate.ofEpochDay(savedStateHandle.toRoute<CierreDiaRuta>().fecha)
    private val hoy: LocalDate get() = LocalDate.now(clock)

    /** Cierre con el que se abrió la pantalla (nulo si el día no tenía): es el que se mueve si cambia la fecha. */
    private var idOriginal: Long? = null

    private val formulario = MutableStateFlow(FormularioCierre(fecha = fechaRuta))

    val uiState: StateFlow<CierreDiaUiState> = combine(
        formulario,
        formulario.map { it.fecha }.distinctUntilChanged().flatMapLatest { pedidos.cobradoEnFecha(it) },
    ) { form, cobrado ->
        val monto = Dinero.parsear(form.montoTexto)
        CierreDiaUiState(
            cargando = form.cargando,
            editando = form.id != null,
            fecha = form.fecha,
            montoTexto = form.montoTexto,
            nota = form.nota,
            cobradoPedidosCentavos = cobrado.totalCentavos,
            pedidosCobrados = cobrado.cantidad,
            avisoMenorQuePedidos = avisoMenorQuePedidos(monto, cobrado.totalCentavos),
            errorFecha = form.errorFecha,
            errorMonto = form.errorMonto,
            guardando = form.guardando,
            confirmarBorrado = form.confirmarBorrado,
            terminado = form.terminado,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CierreDiaUiState(fecha = fechaRuta))

    init {
        viewModelScope.launch {
            val existente = cierres.obtenerPorFecha(fechaRuta)
            idOriginal = existente?.id
            formulario.update { cargarDe(it.copy(cargando = false), existente) }
        }
    }

    fun cambiarFecha(nueva: LocalDate) {
        formulario.update { it.copy(fecha = nueva, errorFecha = null) }
        viewModelScope.launch {
            val existente = cierres.obtenerPorFecha(nueva)
            formulario.update { form ->
                if (form.fecha != nueva) return@update form // ya eligió otra fecha
                when {
                    existente != null -> cargarDe(form, existente)
                    // El día no tiene cierre: si se abrió uno, se le cambia la fecha al guardar.
                    else -> form.copy(id = idOriginal)
                }
            }
        }
    }

    fun cambiarMonto(texto: String) = formulario.update { it.copy(montoTexto = texto, errorMonto = null) }

    fun cambiarNota(texto: String) = formulario.update { it.copy(nota = texto) }

    fun guardar() {
        val form = formulario.value
        if (form.cargando || form.guardando) return
        val monto = Dinero.parsear(form.montoTexto)?.takeIf { it >= 0 }
        val errorFecha = if (form.fecha.isAfter(hoy)) R.string.cierre_error_fecha else null
        val errorMonto = if (monto == null) R.string.cierre_error_monto else null
        if (errorFecha != null || errorMonto != null) {
            formulario.value = form.copy(errorFecha = errorFecha, errorMonto = errorMonto)
            return
        }
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            cierres.guardar(form.id, form.fecha, monto!!, form.nota)
            mensajes.mostrar(R.string.guardado)
            formulario.update { it.copy(guardando = false, terminado = true) }
        }
    }

    fun pedirBorrar() = formulario.update { it.copy(confirmarBorrado = true) }

    fun cancelarBorrado() = formulario.update { it.copy(confirmarBorrado = false) }

    fun confirmarBorrado() {
        val id = formulario.value.id ?: return
        formulario.update { it.copy(confirmarBorrado = false) }
        viewModelScope.launch {
            borrarCierreConDeshacer(cierres, mensajes, id)
            formulario.update { it.copy(terminado = true) }
        }
    }

    private fun cargarDe(form: FormularioCierre, cierre: CierreDiarioEntity?): FormularioCierre =
        if (cierre == null) {
            form
        } else {
            form.copy(
                id = cierre.id,
                montoTexto = Dinero.formatearSinSimbolo(cierre.montoTotalCentavos),
                nota = cierre.nota.orEmpty(),
                errorMonto = null,
            )
        }
}

/** Aviso de ESPECIFICACION §5.5: el cierre es menor que lo cobrado en pedidos ese día. */
internal fun avisoMenorQuePedidos(montoCentavos: Long?, cobradoPedidosCentavos: Long): Boolean =
    montoCentavos != null && montoCentavos < cobradoPedidosCentavos
