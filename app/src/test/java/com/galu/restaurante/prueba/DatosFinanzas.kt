package com.galu.restaurante.prueba

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto
import com.galu.restaurante.feature.finanzas.data.CierreDiarioEntity
import com.galu.restaurante.feature.finanzas.data.CierresRepository
import com.galu.restaurante.feature.finanzas.data.GastoOtroEntity
import com.galu.restaurante.feature.finanzas.data.GastosOtrosRepository
import com.galu.restaurante.feature.finanzas.data.ResumenRepository
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.PagosRepository
import java.time.Clock
import java.time.LocalDate

/** [ResumenRepository] armado sobre esta base, con «hoy» según [reloj]. */
fun AppDatabase.resumenRepository(reloj: Clock) = ResumenRepository(
    CierresRepository(cierreDiarioDao(), reloj),
    ComprasRepository(compraInsumoDao(), reloj),
    PagosRepository(pagoEmpleadoDao()),
    GastosOtrosRepository(gastoOtroDao(), reloj),
    PedidosRepository(this, pedidoDao(), platoDao(), reloj),
    reloj,
)

suspend fun AppDatabase.cierre(fecha: LocalDate, montoCentavos: Long, nota: String? = null): Long =
    cierreDiarioDao().insertar(
        CierreDiarioEntity(fecha = fecha, montoTotalCentavos = montoCentavos, nota = nota, creadoEn = 0, actualizadoEn = 0),
    )

suspend fun AppDatabase.gastoOtro(
    fecha: LocalDate,
    montoCentavos: Long,
    descripcion: String = "Garrafa de gas",
    categoria: CategoriaGasto = CategoriaGasto.GAS,
): Long = gastoOtroDao().insertar(
    GastoOtroEntity(fecha = fecha, categoria = categoria, descripcion = descripcion, montoCentavos = montoCentavos),
)

/** Ids de lo que carga [escenarioDosDias]. */
data class Escenario(
    val juan: Long,
    val maria: Long,
    val pedro: Long,
    val ana: Long,
    val pedidoA: Long,
    val pedidoB: Long,
)

/**
 * Días 1 y 2 del escenario de la ESPECIFICACION §11 (lunes 7 y martes 8 de diciembre de 2026):
 * compras, otro gasto, asistencias, pedidos A y B y los dos cierres.
 */
suspend fun AppDatabase.escenarioDosDias(): Escenario {
    val dia1 = LocalDate.of(2026, 12, 7)
    val dia2 = dia1.plusDays(1)
    val qq = quintal()
    val arroba = unidad("Arroba", "@", TipoUnidad.PESO, 11.5, predefinida = true)
    val kg = kilo()
    compra(insumo("Papa"), qq, dia1, 4.0, 60_000)
    compra(insumo("Cebolla"), arroba, dia1, 1.0, 4_500)
    gastoOtro(dia1, 2_250)
    val juan = empleado("Juan Pérez")
    val maria = empleado("María Rojas")
    val pedro = empleado("Pedro Mamani")
    asistencia(juan, dia1, "08:00", "16:00")
    asistencia(maria, dia1, "07:30", "15:00")
    asistencia(pedro, dia1, "09:00", "14:00")
    val silpancho = plato("Silpancho", 2_500)
    val sopa = plato("Sopa de maní", 1_200)
    val pedidoA = pedido(
        cliente("Notaría López"), dia1, 6_200,
        items = listOf(item(silpancho, "Silpancho", 2_500, 2), item(sopa, "Sopa de maní", 1_200, 1)),
        entregadoPorId = juan, horaEntrega = "12:45", recogidoPorId = maria, fechaRecojo = dia1,
        cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = dia1, metodoPago = MetodoPago.EFECTIVO,
    )
    cierre(dia1, 150_000)

    asistencia(juan, dia2, "08:00")
    val ana = empleado("Ana")
    asistencia(ana, dia2, "10:00", "18:30")
    val pedidoB = pedido(
        cliente("Tienda Rosa"), dia1, 4_000,
        entregadoPorId = pedro, horaEntrega = "13:00", recogidoPorId = pedro, fechaRecojo = dia1,
        cobradoPorId = ana, montoCobradoCentavos = 4_000, fechaCobro = dia2, metodoPago = MetodoPago.QR,
    )
    compra(insumo("Pollo"), kg, dia2, 10.0, 23_000)
    cierre(dia2, 125_000)
    return Escenario(juan, maria, pedro, ana, pedidoA, pedidoB)
}
