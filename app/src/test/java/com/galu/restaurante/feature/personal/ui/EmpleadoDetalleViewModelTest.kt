package com.galu.restaurante.feature.personal.ui

import androidx.lifecycle.SavedStateHandle
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.feature.personal.data.PagosRepository
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pago
import com.galu.restaurante.prueba.pedido
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class EmpleadoDetalleViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private val diciembre = YearMonth.of(2026, 12)

    @Before
    fun crear() {
        db = baseEnMemoria()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(id: Long): EmpleadoDetalleViewModel {
        val vm = EmpleadoDetalleViewModel(
            SavedStateHandle(mapOf("id" to id)),
            EmpleadosRepository(db.empleadoDao()),
            AsistenciaRepository(db.asistenciaDao()),
            PagosRepository(db.pagoEmpleadoDao()),
            PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo),
            relojFijo,
        )
        vm.uiState.first { !it.cargando || it.terminado }
        return vm
    }

    /** Criterio de aceptación: sueldo de Bs 2.500, adelanto de Bs 500 el 15 y sueldo de Bs 2.000 el 30. */
    @Test
    fun cobradoEnPedidos_delMesPorFechaDeCobro() = runTest {
        val maria = db.empleado("María")
        val cliente = db.cliente("Tienda Rosa")
        db.pedido(cliente, diciembre.atDay(7), 6_200, cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = diciembre.atDay(7))
        db.pedido(cliente, diciembre.atDay(7), 4_000, cobradoPorId = maria, montoCobradoCentavos = 4_000, fechaCobro = diciembre.atDay(8))
        db.pedido(cliente, diciembre.atDay(8), 1_500, cobradoPorId = maria, montoCobradoCentavos = 1_500, fechaCobro = diciembre.atDay(8))
        // Cobrado en noviembre: no es de este mes.
        db.pedido(cliente, diciembre.atDay(1).minusDays(1), 900, cobradoPorId = maria, montoCobradoCentavos = 900, fechaCobro = diciembre.atDay(1).minusDays(1))

        val estado = viewModel(maria).uiState.value
        assertEquals(11_700L, estado.resumen!!.cobradoEnPedidosCentavos)
        assertEquals(
            listOf(FilaCobroDia(diciembre.atDay(7), "Lun 7", 6_200, 1), FilaCobroDia(diciembre.atDay(8), "Mar 8", 5_500, 2)),
            estado.cobros,
        )
    }

    @Test
    fun juan_pagadoCompletoConSusDiasTrabajados() = runTest {
        val juan = db.empleado("Juan Pérez", cargo = "Mesero/a", sueldoCentavos = 250_000)
        db.asistencia(juan, diciembre.atDay(7), "08:00", "16:00")
        db.asistencia(juan, diciembre.atDay(8), "08:00")
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)
        db.pago(juan, diciembre.atDay(30), 200_000, TipoPago.SUELDO)

        val estado = viewModel(juan).uiState.value
        val resumen = estado.resumen!!
        assertEquals(2, resumen.diasTrabajados)
        assertEquals("8 h", estado.horasTexto)
        assertEquals(250_000L, resumen.pagosCentavos)
        assertEquals(0L, resumen.saldoCentavos)
        assertTrue(resumen.pagadoCompleto)
        assertNull(estado.montoSugeridoCentavos)
        assertEquals(listOf("Lun 7", "Mar 8"), estado.dias.map { it.dia })
        assertEquals("08:00 – --:--", estado.dias[1].horas)
        assertEquals(listOf("15/12", "30/12"), estado.pagos.map { it.fecha })
    }

    @Test
    fun conSaldo_sugiereElMontoQueFalta() = runTest {
        val juan = db.empleado("Juan", sueldoCentavos = 250_000)
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)

        assertEquals(200_000L, viewModel(juan).uiState.value.montoSugeridoCentavos)
    }

    @Test
    fun cambiarMes_muestraLosPagosPorPeriodo() = runTest {
        val juan = db.empleado("Juan", sueldoCentavos = 250_000)
        // Sueldo de noviembre pagado el 5 de diciembre.
        db.pago(juan, diciembre.atDay(5), 250_000, TipoPago.SUELDO, periodo = YearMonth.of(2026, 11))
        val vm = viewModel(juan)
        assertEquals(0L, vm.uiState.value.resumen!!.pagosCentavos)

        vm.cambiarMes(LocalDate.of(2026, 11, 1))
        val noviembre = vm.uiState.first { it.mes.monthValue == 11 }
        assertEquals(250_000L, noviembre.resumen!!.pagosCentavos)
        assertTrue(noviembre.resumen!!.pagadoCompleto)
    }

    @Test
    fun siSeBorraElEmpleado_terminado() = runTest {
        val juan = db.empleado("Juan")
        val vm = viewModel(juan)
        db.empleadoDao().borrar(db.empleadoDao().obtenerPorId(juan)!!)
        assertTrue(vm.uiState.first { it.terminado }.terminado)
    }
}
