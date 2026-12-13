package com.galu.restaurante.feature.personal.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.CalculadoraEmpleado
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.navigation.PagoEditRuta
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
import java.time.YearMonth
import javax.inject.Inject

data class PagoEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val empleados: List<EmpleadoEntity> = emptyList(),
    val empleado: EmpleadoEntity? = null,
    val fecha: LocalDate,
    val montoTexto: String = "",
    val tipo: TipoPago = TipoPago.SUELDO,
    val periodo: YearMonth,
    /** Último mes que se puede elegir: el siguiente al actual (para adelantar un pago). */
    val periodoMaximo: YearMonth,
    val nota: String = "",
    @param:StringRes val errorEmpleado: Int? = null,
    @param:StringRes val errorFecha: Int? = null,
    @param:StringRes val errorMonto: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/** Lo que el usuario va llenando; la lista de empleados viene de la base de datos. */
private data class FormularioPago(
    val cargando: Boolean = true,
    val empleadoId: Long? = null,
    /** Empleado elegido que no está entre los activos (un pago viejo de alguien desactivado). */
    val empleadoExtra: EmpleadoEntity? = null,
    val fecha: LocalDate,
    val montoTexto: String = "",
    val tipo: TipoPago = TipoPago.SUELDO,
    val periodo: YearMonth,
    /** El usuario eligió el mes: ya no se cambia solo al cambiar la fecha o el tipo. */
    val periodoElegido: Boolean = false,
    val nota: String = "",
    val errorEmpleado: Int? = null,
    val errorFecha: Int? = null,
    val errorMonto: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/** Crear o editar un pago de sueldo, adelanto, bono u otro (ESPECIFICACION §5.9). */
@HiltViewModel
class PagoEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pagos: PagosRepository,
    private val empleados: EmpleadosRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val ruta = savedStateHandle.toRoute<PagoEditRuta>()
    private val pagoId: Long? = ruta.id

    private val hoy: LocalDate get() = LocalDate.now(clock)

    private val formulario = MutableStateFlow(formularioInicial())

    val uiState: StateFlow<PagoEditUiState> = combine(
        formulario,
        empleados.observar(incluirInactivos = false),
    ) { form, activos ->
        val lista = if (form.empleadoExtra != null && activos.none { it.id == form.empleadoExtra.id }) {
            activos + form.empleadoExtra
        } else {
            activos
        }
        PagoEditUiState(
            cargando = form.cargando,
            esNuevo = pagoId == null,
            empleados = lista,
            empleado = lista.find { it.id == form.empleadoId },
            fecha = form.fecha,
            montoTexto = form.montoTexto,
            tipo = form.tipo,
            periodo = form.periodo,
            periodoMaximo = YearMonth.from(hoy).plusMonths(1),
            nota = form.nota,
            errorEmpleado = form.errorEmpleado,
            errorFecha = form.errorFecha,
            errorMonto = form.errorMonto,
            guardando = form.guardando,
            confirmarBorrado = form.confirmarBorrado,
            terminado = form.terminado,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PagoEditUiState(fecha = hoy, periodo = YearMonth.from(hoy), periodoMaximo = YearMonth.from(hoy).plusMonths(1)),
    )

    init {
        viewModelScope.launch {
            val pago = pagoId?.let { pagos.obtener(it) }
            val empleadoId = pago?.empleadoId ?: ruta.empleadoId
            val empleado = empleadoId?.let { empleados.obtener(it) }
            formulario.update { form ->
                if (pago == null) {
                    form.copy(cargando = false, empleadoExtra = empleado?.takeUnless { it.activo })
                } else {
                    form.copy(
                        cargando = false,
                        empleadoId = pago.empleadoId,
                        empleadoExtra = empleado?.takeUnless { it.activo },
                        fecha = pago.fecha,
                        montoTexto = Dinero.formatearSinSimbolo(pago.montoCentavos),
                        tipo = pago.tipo,
                        periodo = pago.periodo,
                        periodoElegido = true,
                        nota = pago.nota.orEmpty(),
                    )
                }
            }
        }
    }

    fun elegirEmpleado(empleado: EmpleadoEntity) = formulario.update { it.copy(empleadoId = empleado.id, errorEmpleado = null) }

    fun cambiarFecha(fecha: LocalDate) = formulario.update {
        it.copy(fecha = fecha, errorFecha = null).conPeriodoSugerido()
    }

    fun cambiarMonto(texto: String) = formulario.update { it.copy(montoTexto = texto, errorMonto = null) }

    fun elegirTipo(tipo: TipoPago) = formulario.update { it.copy(tipo = tipo).conPeriodoSugerido() }

    fun elegirPeriodo(periodo: YearMonth) = formulario.update { it.copy(periodo = periodo, periodoElegido = true) }

    fun cambiarNota(texto: String) = formulario.update { it.copy(nota = texto) }

    fun guardar() {
        val form = formulario.value
        if (form.cargando || form.guardando) return
        val monto = Dinero.parsear(form.montoTexto)?.takeIf { it > 0 }
        val conErrores = form.copy(
            errorEmpleado = if (form.empleadoId == null) R.string.pago_error_empleado else null,
            errorFecha = if (form.fecha.isAfter(hoy)) R.string.pago_error_fecha else null,
            errorMonto = if (monto == null) R.string.pago_error_monto else null,
        )
        if (conErrores.errorEmpleado != null || conErrores.errorFecha != null || conErrores.errorMonto != null) {
            formulario.value = conErrores
            return
        }
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            pagos.guardar(
                PagoEmpleadoEntity(
                    id = pagoId ?: 0,
                    empleadoId = form.empleadoId!!,
                    fecha = form.fecha,
                    montoCentavos = monto!!,
                    tipo = form.tipo,
                    periodo = form.periodo,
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
        val id = pagoId ?: return
        val nombre = uiState.value.empleado?.nombre.orEmpty()
        formulario.update { it.copy(confirmarBorrado = false) }
        viewModelScope.launch {
            borrarPagoConDeshacer(pagos, mensajes, id, nombre)
            formulario.update { it.copy(terminado = true) }
        }
    }

    /**
     * Pago nuevo: fecha de hoy; empleado, periodo y monto si llegan en la ruta (desde el detalle
     * del empleado). Si no llega el periodo, se sugiere según la fecha y el tipo.
     */
    private fun formularioInicial(): FormularioPago {
        val periodoRuta = ruta.periodo?.let(YearMonth::parse)
        val base = FormularioPago(
            empleadoId = ruta.empleadoId,
            fecha = hoy,
            montoTexto = ruta.montoCentavos?.takeIf { it > 0 }?.let(Dinero::formatearSinSimbolo).orEmpty(),
            periodo = periodoRuta ?: YearMonth.from(hoy),
            periodoElegido = periodoRuta != null,
        )
        return base.conPeriodoSugerido()
    }

    private fun FormularioPago.conPeriodoSugerido(): FormularioPago =
        if (periodoElegido) this else copy(periodo = CalculadoraEmpleado.periodoSugerido(fecha, tipo))
}
