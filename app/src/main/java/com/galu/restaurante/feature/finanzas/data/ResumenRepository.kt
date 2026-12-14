package com.galu.restaurante.feature.finanzas.data

import com.galu.restaurante.core.domain.CalculadoraResumen
import com.galu.restaurante.core.domain.ResumenPeriodo
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.PagosRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Junta cierres, compras, pagos, otros gastos y lo cobrado en pedidos para armar el resumen de un
 * periodo con `CalculadoraResumen` (ESPECIFICACION §5.11). Se actualiza solo cuando cambia
 * cualquiera de esos registros.
 */
@Singleton
class ResumenRepository @Inject constructor(
    private val cierres: CierresRepository,
    private val compras: ComprasRepository,
    private val pagos: PagosRepository,
    private val otros: GastosOtrosRepository,
    private val pedidos: PedidosRepository,
    private val clock: Clock,
) {
    /** Resumen de [desde] a [hasta], los dos incluidos. */
    fun resumen(desde: LocalDate, hasta: LocalDate): Flow<ResumenPeriodo> = combine(
        cierres.observarEntre(desde, hasta),
        compras.totalPorDiaEntre(desde, hasta),
        pagos.totalPorDiaEntre(desde, hasta),
        otros.totalPorDiaEntre(desde, hasta),
        pedidos.cobradoPorDiaEntre(desde, hasta),
    ) { cierresDelPeriodo, insumos, sueldos, otrosGastos, cobrados ->
        CalculadoraResumen.resumen(
            desde = desde,
            hasta = hasta,
            hoy = LocalDate.now(clock),
            cierres = cierresDelPeriodo.associate { it.fecha to it.montoTotalCentavos },
            insumos = insumos,
            sueldos = sueldos,
            otros = otrosGastos,
            cobrados = cobrados,
        )
    }
}
