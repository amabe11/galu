package com.galu.restaurante.feature.finanzas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Alto del área de las barras. */
private val ALTO_GRAFICO = 160.dp

/**
 * Gráfico de barras dibujado con Canvas: dos barras por grupo (ingresos y gastos), con la
 * etiqueta del grupo debajo y la leyenda arriba. Los grupos futuros quedan vacíos. Los montos
 * exactos están en la tabla de abajo; el gráfico es para comparar de un vistazo.
 */
@Composable
fun GraficoBarras(
    barras: List<BarraResumen>,
    etiquetaIngresos: String,
    etiquetaGastos: String,
    descripcion: String,
    modifier: Modifier = Modifier,
) {
    val colorIngresos = MaterialTheme.colorScheme.primary
    val colorGastos = MaterialTheme.colorScheme.tertiary
    val colorBase = MaterialTheme.colorScheme.outlineVariant
    val maximo = barras.maxOfOrNull { maxOf(it.ingresosCentavos, it.gastosCentavos) }?.takeIf { it > 0 } ?: 1L

    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Leyenda(colorIngresos, etiquetaIngresos)
            Leyenda(colorGastos, etiquetaGastos)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(ALTO_GRAFICO)
                .padding(top = 12.dp)
                .semantics { contentDescription = descripcion },
        ) {
            if (barras.isEmpty()) return@Canvas
            val anchoGrupo = size.width / barras.size
            // Cada grupo: margen, barra de ingresos, separación, barra de gastos, margen.
            val anchoBarra = (anchoGrupo * 0.32f).coerceAtMost(28.dp.toPx())
            val separacion = 2.dp.toPx()
            val radio = CornerRadius(3.dp.toPx())
            barras.forEachIndexed { indice, barra ->
                if (barra.esFuturo) return@forEachIndexed
                val centro = anchoGrupo * indice + anchoGrupo / 2
                listOf(
                    Triple(barra.ingresosCentavos, centro - separacion / 2 - anchoBarra, colorIngresos),
                    Triple(barra.gastosCentavos, centro + separacion / 2, colorGastos),
                ).forEach { (monto, izquierda, color) ->
                    val alto = size.height * monto / maximo
                    if (alto > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(izquierda, size.height - alto),
                            size = Size(anchoBarra, alto),
                            cornerRadius = radio,
                        )
                    }
                }
            }
            drawLine(colorBase, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            barras.forEach { barra ->
                Text(
                    text = barra.etiqueta,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (barra.esFuturo) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
        Text(texto, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
    }
}
