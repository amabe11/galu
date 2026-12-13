package com.galu.restaurante.feature.personal.data

import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pago
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class EmpleadoYPagoDaoTest {

    private lateinit var db: AppDatabase
    private val diciembre = YearMonth.of(2026, 12)
    private val noviembre = YearMonth.of(2026, 11)

    @Before
    fun crear() {
        db = baseEnMemoria()
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun observar_conYSinInactivos() = runTest {
        db.empleado("Pedro")
        db.empleado("ana")
        db.empleado("Beto", activo = false)

        assertEquals(listOf("ana", "Pedro"), db.empleadoDao().observar(false).first().map { it.nombre })
        assertEquals(listOf("ana", "Beto", "Pedro"), db.empleadoDao().observar(true).first().map { it.nombre })
    }

    @Test
    fun contarHistorial_sumaAsistenciasPagosYPedidos() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val nuevo = db.empleado("Nuevo")
        db.asistencia(juan, diciembre.atDay(7), "08:00", "16:00")
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)
        val cliente = db.clienteDao().insertar(ClienteEntity(nombre = "Notaría López"))
        // María no tiene asistencias ni pagos, pero cobró un pedido.
        db.pedidoExternoDao().insertar(
            PedidoExternoEntity(
                fecha = diciembre.atDay(7),
                clienteId = cliente,
                entregadoPorId = juan,
                cobradoPorId = maria,
                totalCentavos = 6_200,
                creadoEn = 0,
                actualizadoEn = 0,
            ),
        )

        assertEquals(3, db.empleadoDao().contarHistorial(juan))
        assertEquals(1, db.empleadoDao().contarHistorial(maria))
        assertEquals(0, db.empleadoDao().contarHistorial(nuevo))
    }

    @Test
    fun pagos_observarEntreEsPorFechaDePago() = runTest {
        val juan = db.empleado("Juan")
        // Sueldo de noviembre pagado el 5 de diciembre: sale en la lista de diciembre.
        db.pago(juan, diciembre.atDay(5), 200_000, TipoPago.SUELDO, periodo = noviembre)
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)
        db.pago(juan, noviembre.atDay(20), 30_000, TipoPago.ADELANTO)

        val dao = db.pagoEmpleadoDao()
        val lista = dao.observarEntre(diciembre.atDay(1), diciembre.atEndOfMonth()).first()
        assertEquals(listOf(diciembre.atDay(15), diciembre.atDay(5)), lista.map { it.pago.fecha })
        assertEquals("Juan", lista.first().empleadoNombre)
        assertEquals(250_000L, dao.totalEntre(diciembre.atDay(1), diciembre.atEndOfMonth()).first())
        assertEquals(0L, dao.totalEntre(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)).first())
    }

    @Test
    fun pagos_observarDeEmpleadoPorPeriodoEsPorPeriodo() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.pago(juan, diciembre.atDay(5), 200_000, TipoPago.SUELDO, periodo = noviembre)
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)
        db.pago(juan, diciembre.atDay(30), 200_000, TipoPago.SUELDO)
        db.pago(maria, diciembre.atDay(30), 180_000, TipoPago.SUELDO)

        val dao = db.pagoEmpleadoDao()
        assertEquals(listOf(50_000L, 200_000L), dao.observarDeEmpleadoPorPeriodo(juan, diciembre).first().map { it.montoCentavos })
        assertEquals(listOf(200_000L), dao.observarDeEmpleadoPorPeriodo(juan, noviembre).first().map { it.montoCentavos })
    }

    @Test
    fun pagos_totalPorDiaEntre() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.pago(juan, diciembre.atDay(30), 200_000)
        db.pago(maria, diciembre.atDay(30), 180_000)
        db.pago(juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)

        assertEquals(
            listOf(TotalPorDia(diciembre.atDay(15), 50_000), TotalPorDia(diciembre.atDay(30), 380_000)),
            db.pagoEmpleadoDao().totalPorDiaEntre(diciembre.atDay(1), diciembre.atEndOfMonth()).first(),
        )
    }
}
