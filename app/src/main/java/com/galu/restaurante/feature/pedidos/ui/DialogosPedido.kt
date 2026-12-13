package com.galu.restaurante.feature.pedidos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.ui.components.CampoDinero
import com.galu.restaurante.core.ui.components.CampoFecha
import com.galu.restaurante.core.ui.components.CampoHora
import com.galu.restaurante.core.ui.components.FilaCasilla
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import java.time.LocalDate
import java.time.LocalTime

/** Diálogo de «Entregado», «Recogido» o «Cobrado» (ESPECIFICACION §5.6). */
@Composable
fun DialogoAccionPedido(
    dialogo: DialogoPedido,
    opciones: List<OpcionEmpleado>,
    onEmpleado: (Long?) -> Unit,
    onHora: (LocalTime) -> Unit,
    onFecha: (LocalDate) -> Unit,
    onTambienCobrado: (Boolean) -> Unit,
    onMonto: (String) -> Unit,
    onMetodo: (MetodoPago) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val titulo = when (dialogo) {
        is DialogoPedido.Entregado -> R.string.pedido_dialogo_entregado
        is DialogoPedido.Recogido -> R.string.pedido_dialogo_recogido
        is DialogoPedido.Cobrado -> R.string.pedido_dialogo_cobrado
    }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(titulo)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                when (dialogo) {
                    is DialogoPedido.Entregado -> {
                        SelectorEmpleado(opciones, dialogo.empleadoId, onEmpleado, stringResource(R.string.pedido_llevo))
                        CampoHora(dialogo.hora, onHora, stringResource(R.string.pedido_hora_entrega))
                    }
                    is DialogoPedido.Recogido -> {
                        SelectorEmpleado(opciones, dialogo.empleadoId, onEmpleado, stringResource(R.string.pedido_recogio))
                        CampoFecha(
                            fecha = dialogo.fecha,
                            onFechaChange = onFecha,
                            etiqueta = stringResource(R.string.pedido_fecha_recojo),
                            error = dialogo.errorFecha?.let { stringResource(it) },
                        )
                        CampoHora(dialogo.hora, onHora, stringResource(R.string.pedido_hora_recojo))
                        FilaCasilla(
                            texto = stringResource(R.string.pedido_tambien_cobrado),
                            marcada = dialogo.tambienCobrado,
                            onCambio = onTambienCobrado,
                        )
                        if (dialogo.tambienCobrado) {
                            CamposCobro(
                                montoTexto = dialogo.montoTexto,
                                totalCentavos = dialogo.totalCentavos,
                                errorMonto = dialogo.errorMonto,
                                metodo = dialogo.metodo,
                                onMonto = onMonto,
                                onMetodo = onMetodo,
                            )
                        }
                    }
                    is DialogoPedido.Cobrado -> {
                        CamposCobro(
                            montoTexto = dialogo.montoTexto,
                            totalCentavos = dialogo.totalCentavos,
                            errorMonto = dialogo.errorMonto,
                            metodo = dialogo.metodo,
                            onMonto = onMonto,
                            onMetodo = onMetodo,
                        )
                        SelectorEmpleado(opciones, dialogo.empleadoId, onEmpleado, stringResource(R.string.pedido_cobro_quien))
                        CampoFecha(
                            fecha = dialogo.fecha,
                            onFechaChange = onFecha,
                            etiqueta = stringResource(R.string.pedido_fecha_cobro),
                            error = dialogo.errorFecha?.let { stringResource(it) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(stringResource(R.string.guardar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Monto cobrado (con la diferencia si no es igual al total) y método de pago. */
@Composable
fun CamposCobro(
    montoTexto: String,
    totalCentavos: Long?,
    errorMonto: Int?,
    metodo: MetodoPago,
    onMonto: (String) -> Unit,
    onMetodo: (MetodoPago) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CampoDinero(
            texto = montoTexto,
            onCambio = { texto, _ -> onMonto(texto) },
            etiqueta = stringResource(R.string.pedido_monto_cobrado),
            error = errorMonto?.let { stringResource(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        TextoDiferencia(Dinero.parsear(montoTexto), totalCentavos)
        SelectorMetodo(metodo, onMetodo)
    }
}
