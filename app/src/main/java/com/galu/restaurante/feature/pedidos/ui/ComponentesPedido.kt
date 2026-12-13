package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.CalculadoraPedido
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.EstadoPedido
import com.galu.restaurante.core.ui.components.SelectorBuscable
import com.galu.restaurante.feature.pedidos.data.MetodoPago

/**
 * Tarjeta de un pedido: cliente, hora, «3 platos · Bs 62,00», estados, quién lo llevó, recogió
 * y cobró. Con [onEntregado], [onRecogido] y [onCobrado] muestra los botones rápidos que
 * correspondan a sus estados.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarjetaPedidoItem(
    tarjeta: TarjetaPedido,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEntregado: (() -> Unit)? = null,
    onRecogido: (() -> Unit)? = null,
    onCobrado: (() -> Unit)? = null,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tarjeta.cliente,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                val cuando = listOfNotNull(tarjeta.dia, tarjeta.hora).joinToString(" · ")
                if (cuando.isNotEmpty()) Text(cuando, style = MaterialTheme.typography.titleSmall)
            }
            tarjeta.direccion?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val platos = if (tarjeta.cantidadPlatos == 0) {
                stringResource(R.string.pedido_rapido)
            } else {
                pluralStringResource(R.plurals.pedido_platos, tarjeta.cantidadPlatos, tarjeta.cantidadPlatos)
            }
            Text(
                text = "$platos · ${Dinero.formatear(tarjeta.totalCentavos)}",
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                if (tarjeta.estados.isEmpty()) {
                    EtiquetaEstado(null)
                } else {
                    EstadoPedido.entries.filter { it in tarjeta.estados }.forEach { EtiquetaEstado(it) }
                }
            }
            val personas = listOfNotNull(
                tarjeta.llevo?.let { stringResource(R.string.pedido_llevo_nombre, it) },
                tarjeta.recogio?.let { stringResource(R.string.pedido_recogio_nombre, it) },
            ).joinToString(" · ")
            if (personas.isNotEmpty()) Text(personas, style = MaterialTheme.typography.bodyMedium)
            if (tarjeta.cobradoCentavos != null && tarjeta.metodo != null) {
                val monto = Dinero.formatear(tarjeta.cobradoCentavos)
                val metodo = stringResource(tarjeta.metodo.etiqueta)
                Text(
                    text = if (tarjeta.cobro != null) {
                        stringResource(R.string.pedido_cobrado_resumen_por, monto, metodo, tarjeta.cobro)
                    } else {
                        stringResource(R.string.pedido_cobrado_resumen, monto, metodo)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val botones = listOfNotNull(
                onEntregado?.takeIf { EstadoPedido.POR_ENTREGAR in tarjeta.estados }
                    ?.let { R.string.pedido_accion_entregado to it },
                onRecogido?.takeIf { EstadoPedido.VAJILLA_POR_RECOGER in tarjeta.estados }
                    ?.let { R.string.pedido_accion_recogido to it },
                onCobrado?.takeIf { EstadoPedido.POR_COBRAR in tarjeta.estados }
                    ?.let { R.string.pedido_accion_cobrado to it },
            )
            if (botones.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    botones.forEach { (texto, accion) ->
                        FilledTonalButton(onClick = accion) { Text(stringResource(texto)) }
                    }
                }
            }
        }
    }
}

/** Etiqueta de color de un estado; nulo = «Completo». */
@Composable
private fun EtiquetaEstado(estado: EstadoPedido?) {
    val colores = MaterialTheme.colorScheme
    val (texto, fondo, letra) = when (estado) {
        EstadoPedido.POR_ENTREGAR ->
            Triple(R.string.pedido_estado_por_entregar, colores.secondaryContainer, colores.onSecondaryContainer)
        EstadoPedido.VAJILLA_POR_RECOGER ->
            Triple(R.string.pedido_estado_vajilla, colores.tertiaryContainer, colores.onTertiaryContainer)
        EstadoPedido.POR_COBRAR ->
            Triple(R.string.pedido_estado_por_cobrar, colores.errorContainer, colores.onErrorContainer)
        null -> Triple(R.string.pedido_estado_completo, colores.primaryContainer, colores.onPrimaryContainer)
    }
    Surface(color = fondo, contentColor = letra, shape = MaterialTheme.shapes.small) {
        Text(
            text = stringResource(texto),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Efectivo, QR o Transferencia, como chips que pasan a otra línea si no entran. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorMetodo(metodo: MetodoPago, onElegir: (MetodoPago) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(stringResource(R.string.pedido_metodo), style = MaterialTheme.typography.titleSmall)
        // Chips y no botones segmentados: en un diálogo angosto «Transferencia» no entra en un tercio.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            MetodoPago.entries.forEach { opcion ->
                FilterChip(
                    selected = opcion == metodo,
                    onClick = { onElegir(opcion) },
                    label = { Text(stringResource(opcion.etiqueta), style = MaterialTheme.typography.titleSmall) },
                    leadingIcon = if (opcion == metodo) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                )
            }
        }
    }
}

/** Selector de un empleado (o «Sin indicar»), escribiendo para buscar. */
@Composable
fun SelectorEmpleado(
    opciones: List<OpcionEmpleado>,
    elegidoId: Long?,
    onElegir: (Long?) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
) {
    val sinIndicar = stringResource(R.string.sin_indicar)
    SelectorBuscable(
        opciones = opciones,
        seleccionado = opciones.find { it.id == elegidoId } ?: SIN_INDICAR,
        onSeleccionar = { onElegir(it.id) },
        textoDe = { if (it.id == null) sinIndicar else it.nombre },
        etiqueta = etiqueta,
        modifier = modifier.fillMaxWidth(),
    )
}

/** «Diferencia: Bs X» cuando lo cobrado no es igual al total (ESPECIFICACION §5.6). */
@Composable
fun TextoDiferencia(cobradoCentavos: Long?, totalCentavos: Long?, modifier: Modifier = Modifier) {
    if (cobradoCentavos == null || totalCentavos == null) return
    val diferencia = CalculadoraPedido.diferencia(cobradoCentavos, totalCentavos)
    if (diferencia == 0L) return
    Text(
        text = stringResource(R.string.pedido_diferencia, Dinero.formatear(diferencia)),
        style = MaterialTheme.typography.bodyMedium,
        color = if (diferencia < 0) MaterialTheme.colorScheme.error else Color.Unspecified,
        modifier = modifier,
    )
}
