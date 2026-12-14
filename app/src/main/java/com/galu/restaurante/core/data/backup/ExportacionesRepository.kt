package com.galu.restaurante.core.data.backup

import android.content.Context
import com.galu.restaurante.R
import com.galu.restaurante.core.data.backup.ExportadorCsv.dinero
import com.galu.restaurante.core.data.backup.ExportadorCsv.texto
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Horas
import com.galu.restaurante.core.domain.ResumenPeriodo
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.feature.finanzas.data.ResumenRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

enum class TipoExportacion(val nombreArchivo: String, val etiqueta: Int) {
    RESUMEN("resumen", R.string.csv_resumen),
    CIERRES("cierres", R.string.csv_cierres),
    COMPRAS("compras", R.string.csv_compras),
    PAGOS("pagos", R.string.csv_pagos),
    GASTOS("otros-gastos", R.string.csv_gastos),
    PEDIDOS("pedidos", R.string.csv_pedidos),
    ASISTENCIAS("asistencias", R.string.csv_asistencias),
}

data class SolicitudCsv(
    val tipo: TipoExportacion,
    val desde: LocalDate,
    val hasta: LocalDate,
    val resumenVisible: ResumenPeriodo? = null,
) {
    val nombreArchivo: String get() = "galu-${tipo.nombreArchivo}-$desde-$hasta.csv"
}

class ExportacionesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val resumenes: ResumenRepository,
) {
    suspend fun generar(solicitud: SolicitudCsv): String = withContext(Dispatchers.IO) {
        val (tipo, desde, hasta, visible) = solicitud
        require(!desde.isAfter(hasta))
        when (tipo) {
            TipoExportacion.RESUMEN -> ExportadorCsv.resumen(visible ?: resumenes.resumen(desde, hasta).first())
            TipoExportacion.CIERRES -> documento("Fecha;Ingresos;Nota", db.cierreDiarioDao().observarEntre(desde, hasta).first()) {
                listOf(fecha(it.fecha), dinero(it.montoTotalCentavos), texto(it.nota))
            }
            TipoExportacion.COMPRAS -> documento(
                "Fecha;Insumo;Cantidad;Unidad;Total;Proveedor;Nota",
                db.compraInsumoDao().observarEntre(desde, hasta).first(),
            ) {
                val compra = it.compra
                listOf(
                    fecha(compra.fecha), texto(it.insumoNombre), Unidades.formatearCantidad(compra.cantidad),
                    texto(it.unidadAbreviatura), dinero(compra.precioTotalCentavos), texto(compra.proveedor), texto(compra.nota),
                )
            }
            TipoExportacion.PAGOS -> documento(
                "Fecha;Empleado;Tipo;Periodo;Monto;Nota", db.pagoEmpleadoDao().observarEntre(desde, hasta).first(),
            ) {
                val pago = it.pago
                listOf(fecha(pago.fecha), texto(it.empleadoNombre), context.getString(pago.tipo.etiqueta), pago.periodo.toString(),
                    dinero(pago.montoCentavos), texto(pago.nota))
            }
            TipoExportacion.GASTOS -> documento(
                "Fecha;Categoría;Descripción;Monto;Nota", db.gastoOtroDao().observarEntre(desde, hasta).first(),
            ) {
                listOf(fecha(it.fecha), context.getString(it.categoria.etiqueta), texto(it.descripcion), dinero(it.montoCentavos), texto(it.nota))
            }
            TipoExportacion.PEDIDOS -> pedidos(desde, hasta)
            TipoExportacion.ASISTENCIAS -> documento(
                "Fecha;Empleado;Cargo;Entrada;Salida;Nota", db.asistenciaDao().listarEntre(desde, hasta),
            ) {
                val asistencia = it.asistencia
                listOf(fecha(asistencia.fecha), texto(it.empleadoNombre), texto(it.empleadoCargo),
                    hora(asistencia.horaEntrada), hora(asistencia.horaSalida), texto(asistencia.nota))
            }
        }
    }

    private suspend fun pedidos(desde: LocalDate, hasta: LocalDate): String {
        val filas = db.pedidoDao().listarEntre(desde, hasta).asSequence().flatMap { detalle ->
            val pedido = detalle.pedido
            val items = detalle.items.sortedBy { it.id }.ifEmpty { listOf(null) }
            items.asSequence().mapIndexed { indice, item ->
                val primero = indice == 0
                listOf(
                    pedido.id.toString(), fecha(pedido.fecha), hora(pedido.horaPedido), texto(detalle.cliente.nombre),
                    texto(pedido.direccionEntrega ?: detalle.cliente.direccion), texto(item?.nombrePlato),
                    item?.cantidad?.toString().orEmpty(), dinero(item?.precioUnitarioCentavos),
                    dinero(item?.let { it.precioUnitarioCentavos * it.cantidad }),
                    dinero(pedido.totalCentavos.takeIf { primero }), dinero(pedido.montoCobradoCentavos.takeIf { primero }),
                    fecha(pedido.fechaCobro), pedido.metodoPago?.let { context.getString(it.etiqueta) }.orEmpty(),
                    hora(pedido.horaEntrega), fecha(pedido.fechaRecojo), texto(pedido.nota),
                )
            }
        }
        val columnas = "Pedido;Fecha;Hora;Cliente;Dirección;Plato;Cantidad;Precio unitario;Subtotal;" +
            "Total pedido;Cobrado;Fecha de cobro;Método de pago;Hora de entrega;Fecha de recojo;Nota"
        return ExportadorCsv.documento(columnas.split(';'), filas)
    }

    private fun fecha(fecha: LocalDate?): String = fecha?.let(Fechas::formatoCorto).orEmpty()
    private fun hora(hora: LocalTime?): String = hora?.let(Horas::formatearHora).orEmpty()

    private fun <T> documento(columnas: String, filas: List<T>, transformar: (T) -> List<String>): String =
        ExportadorCsv.documento(columnas.split(';'), filas.asSequence().map(transformar))
}
