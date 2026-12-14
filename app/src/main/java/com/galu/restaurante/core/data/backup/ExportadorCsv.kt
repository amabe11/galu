package com.galu.restaurante.core.data.backup

import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.ResumenPeriodo
import java.math.BigDecimal

/** Formato numérico para hojas de cálculo en español, sin agrupadores de miles. */
object ExportadorCsv {
    val columnasResumen = listOf(
        "Fecha", "Ingresos", "Pedidos cobrados", "Insumos", "Sueldos", "Otros gastos",
        "Gastos totales", "Neto", "Tiene cierre",
    )

    fun resumen(resumen: ResumenPeriodo): String {
        val dias = resumen.dias.asSequence().map { dia ->
            listOf(
                Fechas.formatoCorto(dia.fecha), dinero(dia.ingresosCentavos), dinero(dia.cobradoPedidosCentavos),
                dinero(dia.gastosInsumosCentavos), dinero(dia.gastosSueldosCentavos), dinero(dia.gastosOtrosCentavos),
                dinero(dia.gastosTotalCentavos), dinero(dia.netoCentavos), if (dia.tieneCierre) "Sí" else "No",
            )
        }
        val total = listOf(
            "TOTAL", dinero(resumen.ingresosCentavos), dinero(resumen.cobradoPedidosCentavos),
            dinero(resumen.gastosInsumosCentavos), dinero(resumen.gastosSueldosCentavos),
            dinero(resumen.gastosOtrosCentavos), dinero(resumen.gastosTotalCentavos), dinero(resumen.netoCentavos), "",
        )
        return documento(columnasResumen, dias + sequenceOf(total))
    }

    fun documento(columnas: List<String>, filas: Sequence<List<String>>): String = buildString {
        append('\uFEFF')
        for (fila in sequenceOf(columnas) + filas) {
            append(fila.joinToString(";") { escapar(it) })
            append("\r\n")
        }
    }

    fun dinero(centavos: Long?): String =
        centavos?.let { BigDecimal.valueOf(it, 2).toPlainString().replace('.', ',') }.orEmpty()

    // El texto escrito por el usuario debe abrirse como texto, aunque Excel lo interprete como fórmula.
    fun texto(valor: String?): String {
        val texto = valor.orEmpty()
        return if (texto.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$texto" else texto
    }

    private fun escapar(valor: String): String =
        if (valor.any { it == ';' || it == '"' || it == '\r' || it == '\n' }) {
            "\"${valor.replace("\"", "\"\"")}\""
        } else {
            valor
        }
}
