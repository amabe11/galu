package com.galu.restaurante.feature.hoy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.domain.ResumenDia
import com.galu.restaurante.core.domain.ResumenPeriodo
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.finanzas.data.ResumenRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.pedidos.data.PendientesPedidos
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Un empleado que vino hoy: «Juan Pérez · 08:00 – 16:00». */
data class PersonalHoy(val id: Long, val nombre: String, val horas: String?)

data class HoyUiState(
    val cargando: Boolean = true,
    val nombreRestaurante: String = "",
    val fecha: LocalDate,
    /** «Lunes 7 de diciembre». */
    val fechaTexto: String = "",
    val dia: ResumenDia? = null,
    val pendientes: PendientesPedidos = PendientesPedidos(0, 0, 0),
    val personal: List<PersonalHoy> = emptyList(),
    /** «lun 7 – dom 13 dic». */
    val semanaTexto: String = "",
    val semana: ResumenPeriodo? = null,
)

/** Pantalla de inicio: lo del día y de la semana, en vivo (ESPECIFICACION §3.3). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HoyViewModel @Inject constructor(
    ajustes: AjustesRepository,
    resumenes: ResumenRepository,
    pedidos: PedidosRepository,
    asistencia: AsistenciaRepository,
    private val atajos: Atajos,
    private val clock: Clock,
) : ViewModel() {

    /** «Hoy» se vuelve a leer cada vez que la pantalla empieza a observar (por ejemplo, al volver a la app otro día). */
    private val hoy = flow { emit(LocalDate.now(clock)) }

    val uiState: StateFlow<HoyUiState> = combine(hoy, ajustes.primerDiaSemana) { fecha, primerDia -> fecha to primerDia }
        .flatMapLatest { (fecha, primerDia) ->
            val inicioSemana = Fechas.inicioSemana(fecha, primerDia)
            val finSemana = inicioSemana.plusDays(6)
            combine(
                ajustes.nombreRestaurante,
                resumenes.resumen(fecha, fecha),
                pedidos.contarPendientes(),
                asistencia.observarPorFecha(fecha),
                resumenes.resumen(inicioSemana, finSemana),
            ) { nombre, delDia, pendientes, asistencias, semana ->
                HoyUiState(
                    cargando = false,
                    nombreRestaurante = nombre,
                    fecha = fecha,
                    fechaTexto = Fechas.formatoLargo(fecha, fecha),
                    dia = delDia.dias.single(),
                    pendientes = pendientes,
                    personal = asistencias.map { a ->
                        val horas = listOfNotNull(a.asistencia.horaEntrada, a.asistencia.horaSalida).map(Horas::formatearHora)
                        PersonalHoy(a.asistencia.id, a.empleadoNombre, horas.joinToString(" – ").ifEmpty { null })
                    },
                    semanaTexto = Fechas.formatoSemana(inicioSemana, finSemana),
                    semana = semana,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HoyUiState(fecha = LocalDate.now(clock)))

    /** Prepara la pestaña Pedidos con el filtro de [estado] (la navegación la hace la pantalla). */
    fun abrirPendientes(estado: EstadoPedido) = atajos.abrirPedidos(estado)

    /** Prepara Personal › Asistencia en el día de hoy. */
    fun abrirAsistencia() = atajos.abrirAsistencia(uiState.value.fecha)

    /** Prepara Finanzas › Resumen en la semana actual. */
    fun abrirResumenSemana() = atajos.abrirResumenSemana(uiState.value.fecha)
}
