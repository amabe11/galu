package com.galu.restaurante.feature.finanzas.data

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.escenarioDosDias
import com.galu.restaurante.prueba.pago
import com.galu.restaurante.prueba.relojEn
import com.galu.restaurante.prueba.resumenRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** El escenario de la ESPECIFICACION §11 guardado en la base da los valores esperados. */
@RunWith(RobolectricTestRunner::class)
class ResumenRepositoryTest {

    private lateinit var db: AppDatabase
    private val dia1 = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun semanaDelEscenario() = runTest {
        db.escenarioDosDias()
        val repo = db.resumenRepository(relojEn(LocalDate.of(2026, 12, 13)))

        val semana = repo.resumen(dia1, Fechas.finSemana(dia1, DayOfWeek.MONDAY)).first()
        val (lunes, martes) = semana.dias
        assertEquals(150_000L, lunes.ingresosCentavos)
        assertEquals(6_200L, lunes.cobradoPedidosCentavos)
        assertEquals(66_750L, lunes.gastosTotalCentavos)
        assertEquals(83_250L, lunes.netoCentavos)
        assertEquals(125_000L, martes.ingresosCentavos)
        assertEquals(4_000L, martes.cobradoPedidosCentavos)
        assertEquals(23_000L, martes.gastosTotalCentavos)
        assertEquals(102_000L, martes.netoCentavos)
        assertEquals(275_000L, semana.ingresosCentavos)
        assertEquals(89_750L, semana.gastosTotalCentavos)
        assertEquals(185_250L, semana.netoCentavos)
        assertEquals(10_200L, semana.cobradoPedidosCentavos)
        assertEquals(5, semana.diasSinCierre)
    }

    @Test
    fun mes_losSueldosSegunLaFechaDePago() = runTest {
        val escenario = db.escenarioDosDias()
        val diciembre = YearMonth.of(2026, 12)
        db.pago(escenario.juan, diciembre.atDay(15), 50_000, TipoPago.ADELANTO)
        db.pago(escenario.juan, diciembre.atEndOfMonth(), 200_000, TipoPago.SUELDO)
        // Un sueldo de diciembre pagado en enero no es gasto de diciembre.
        db.pago(escenario.maria, LocalDate.of(2027, 1, 3), 180_000, TipoPago.SUELDO, periodo = diciembre)

        val repo = db.resumenRepository(relojEn(LocalDate.of(2027, 1, 5)))
        val mes = repo.resumen(diciembre.atDay(1), diciembre.atEndOfMonth()).first()
        assertEquals(250_000L, mes.gastosSueldosCentavos)
        assertEquals(87_500L, mes.gastosInsumosCentavos)
        assertEquals(2_250L, mes.gastosOtrosCentavos)
    }
}
