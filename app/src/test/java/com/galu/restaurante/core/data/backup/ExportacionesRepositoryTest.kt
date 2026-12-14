package com.galu.restaurante.core.data.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.escenarioDosDias
import com.galu.restaurante.prueba.relojEn
import com.galu.restaurante.prueba.resumenRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ExportacionesRepositoryTest {
    @Test
    fun exportaUnTipoPorArchivoYLosTotalesDelPedidoUnaSolaVez() = runTest {
        val db = baseEnMemoria()
        try {
            val lunes = LocalDate.of(2026, 12, 7)
            val martes = lunes.plusDays(1)
            db.escenarioDosDias()
            val repo = ExportacionesRepository(ApplicationProvider.getApplicationContext<Context>(), db, db.resumenRepository(relojEn(martes)))
            val filas = repo.generar(SolicitudCsv(TipoExportacion.PEDIDOS, lunes, lunes)).trimEnd().lines()
            assertEquals(4, filas.size)
            val (item1, item2, rapido) = filas.drop(1).map { it.split(';') }
            assertEquals(listOf("Silpancho", "2", "25,00", "50,00", "62,00", "62,00"), item1.subList(5, 11))
            assertEquals(listOf("Sopa de maní", "1", "12,00", "12,00", "", ""), item2.subList(5, 11))
            assertEquals(listOf("", "", "", "", "40,00", "40,00"), rapido.subList(5, 11))
            assertEquals(1, repo.generar(SolicitudCsv(TipoExportacion.PEDIDOS, martes, martes)).trimEnd().lines().size)

            val filasPorTipo = mapOf(
                TipoExportacion.CIERRES to 3,
                TipoExportacion.COMPRAS to 4,
                TipoExportacion.PAGOS to 1,
                TipoExportacion.GASTOS to 2,
                TipoExportacion.ASISTENCIAS to 6,
            )
            for ((tipo, cantidad) in filasPorTipo) {
                assertEquals(cantidad, repo.generar(SolicitudCsv(tipo, lunes, martes)).trimEnd().lines().size)
            }
        } finally {
            db.close()
        }
    }
}
