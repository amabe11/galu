package com.galu.restaurante.feature.finanzas.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.domain.ResumenDia
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.feature.finanzas.data.CierreDiarioEntity
import com.galu.restaurante.feature.finanzas.data.CierresRepository
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.navigation.DiaDetalleRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Un registro del día: «Papa · 4 qq · Bs 600,00». [id] abre su formulario. */
data class RegistroDia(
    val id: Long,
    val titulo: String,
    val detalle: String?,
    val montoCentavos: Long?,
    /** Etiqueta traducible que se agrega al detalle (método de pago, categoría o tipo de pago). */
    @param:StringRes val etiqueta: Int? = null,
)

data class DiaDetalleUiState(
    val cargando: Boolean = true,
    val fecha: LocalDate,
    val titulo: String = "",
    val cierre: CierreDiarioEntity? = null,
    val pedidos: List<RegistroDia> = emptyList(),
    val compras: List<RegistroDia> = emptyList(),
    val pagos: List<RegistroDia> = emptyList(),
    val otros: List<RegistroDia> = emptyList(),
    val asistencias: List<RegistroDia> = emptyList(),
    val totales: ResumenDia? = null,
)

/** Todo lo de un día: cierre, pedidos cobrados, compras, pagos, otros gastos y asistencia. */
@HiltViewModel
class DiaDetalleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    cierres: CierresRepository,
    pedidos: PedidosRepository,
    compras: ComprasRepository,
    pagos: PagosRepository,
    otros: GastosOtrosRepository,
    asistencia: AsistenciaRepository,
    empleados: EmpleadosRepository,
    private val atajos: Atajos,
    private val clock: Clock,
) : ViewModel() {

    val fecha: LocalDate = LocalDate.ofEpochDay(savedStateHandle.toRoute<DiaDetalleRuta>().fecha)

    private val gastos = combine(
        compras.observarEntre(fecha, fecha),
        pagos.observarEntre(fecha, fecha),
        otros.observarEntre(fecha, fecha),
    ) { c, p, o -> Triple(c, p, o) }

    val uiState: StateFlow<DiaDetalleUiState> = combine(
        cierres.observarPorFecha(fecha),
        pedidos.observarCobradosEn(fecha),
        gastos,
        asistencia.observarPorFecha(fecha),
        empleados.observar(incluirInactivos = true),
    ) { cierre, cobrados, (listaCompras, listaPagos, listaOtros), asistencias, listaEmpleados ->
        val nombres = listaEmpleados.associate { it.id to it.nombre }
        val hoy = LocalDate.now(clock)
        DiaDetalleUiState(
            cargando = false,
            fecha = fecha,
            titulo = Fechas.formatoLargo(fecha, hoy),
            cierre = cierre,
            pedidos = cobrados.map { p ->
                RegistroDia(
                    id = p.pedido.id,
                    titulo = p.cliente.nombre,
                    detalle = p.pedido.cobradoPorId?.let(nombres::get),
                    montoCentavos = p.pedido.montoCobradoCentavos,
                    etiqueta = p.pedido.metodoPago?.etiqueta,
                )
            },
            compras = listaCompras.map { c ->
                RegistroDia(
                    id = c.compra.id,
                    titulo = c.insumoNombre,
                    detalle = "${Unidades.formatearCantidad(c.compra.cantidad)} ${c.unidadAbreviatura}",
                    montoCentavos = c.compra.precioTotalCentavos,
                )
            },
            pagos = listaPagos.map { p ->
                RegistroDia(
                    id = p.pago.id,
                    titulo = p.empleadoNombre,
                    detalle = null,
                    montoCentavos = p.pago.montoCentavos,
                    etiqueta = p.pago.tipo.etiqueta,
                )
            },
            otros = listaOtros.map { g ->
                RegistroDia(
                    id = g.id,
                    titulo = g.descripcion,
                    detalle = null,
                    montoCentavos = g.montoCentavos,
                    etiqueta = g.categoria.etiqueta,
                )
            },
            asistencias = asistencias.map { a ->
                val entrada = a.asistencia.horaEntrada
                val salida = a.asistencia.horaSalida
                RegistroDia(
                    id = a.asistencia.id,
                    titulo = a.empleadoNombre,
                    detalle = listOfNotNull(
                        entrada?.let(Horas::formatearHora),
                        salida?.let(Horas::formatearHora),
                    ).joinToString(" – ").ifEmpty { null },
                    montoCentavos = null,
                )
            },
            totales = ResumenDia(
                fecha = fecha,
                ingresosCentavos = cierre?.montoTotalCentavos,
                cobradoPedidosCentavos = cobrados.sumOf { it.pedido.montoCobradoCentavos ?: 0 },
                pedidosCobrados = cobrados.size,
                gastosInsumosCentavos = listaCompras.sumOf { it.compra.precioTotalCentavos },
                gastosSueldosCentavos = listaPagos.sumOf { it.pago.montoCentavos },
                gastosOtrosCentavos = listaOtros.sumOf { it.montoCentavos },
                esFuturo = fecha.isAfter(hoy),
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiaDetalleUiState(fecha = fecha))

    /** Prepara Personal › Asistencia en este día (la navegación la hace la pantalla). */
    fun abrirAsistencia() = atajos.abrirAsistencia(fecha)
}
