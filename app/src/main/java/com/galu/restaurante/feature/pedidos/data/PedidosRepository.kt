package com.galu.restaurante.feature.pedidos.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.domain.CalculadoraPedido
import com.galu.restaurante.feature.platos.data.PlatoDao
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/** Cobro que se registra junto con el recojo de la vajilla («También se cobró»). */
data class CobroAlRecoger(val montoCentavos: Long, val metodo: MetodoPago)

/** Pedidos de afuera y sus platos (ESPECIFICACION §5.6, §5.7 y §5.8). */
@Singleton
class PedidosRepository @Inject constructor(
    private val db: AppDatabase,
    private val dao: PedidoDao,
    private val platoDao: PlatoDao,
    private val clock: Clock,
) {
    fun observarPorFecha(fecha: LocalDate): Flow<List<PedidoConDetalle>> = dao.observarPorFecha(fecha)

    fun observarPendientes(): Flow<List<PedidoConDetalle>> = dao.observarPendientes()

    fun observarDeEmpleadoEnFecha(empleadoId: Long, fecha: LocalDate): Flow<List<PedidoConDetalle>> =
        dao.observarDeEmpleadoEnFecha(empleadoId, fecha)

    fun contarPendientes(): Flow<PendientesPedidos> = dao.contarPendientes()

    fun observarCobradosEn(fecha: LocalDate): Flow<List<PedidoConDetalle>> = dao.observarCobradosEn(fecha)

    /** Suma y cantidad de lo cobrado en pedidos en [fecha] (referencia en el cierre del día). */
    fun cobradoEnFecha(fecha: LocalDate): Flow<TotalCobrado> = dao.cobradoEnFecha(fecha)

    /** Lo cobrado en pedidos día por día (solo como control: ya está dentro de cada cierre). */
    fun cobradoPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CobradoPorDia>> =
        dao.cobradoPorDiaEntre(desde, hasta)

    fun observarPorId(id: Long): Flow<PedidoConDetalle?> = dao.observarPorId(id)

    fun pedidosDeCliente(clienteId: Long): Flow<List<PedidoConDetalle>> = dao.pedidosDeCliente(clienteId)

    fun cobradoPorEmpleadoEnFecha(fecha: LocalDate): Flow<List<CobradoPorEmpleado>> =
        dao.cobradoPorEmpleadoEnFecha(fecha)

    fun llevadosPorEmpleadoEnFecha(fecha: LocalDate): Flow<List<LlevadosPorEmpleado>> =
        dao.llevadosPorEmpleadoEnFecha(fecha)

    fun cobradoDeEmpleadoEntre(empleadoId: Long, desde: LocalDate, hasta: LocalDate): Flow<List<CobradoPorDia>> =
        dao.cobradoDeEmpleadoEntre(empleadoId, desde, hasta)

    suspend fun obtener(id: Long): PedidoConDetalle? = dao.obtenerConDetalle(id)

    /** Quién llevó el último pedido entregado de ese día: la sugerencia de «Entregado». */
    suspend fun ultimoQueLlevo(fecha: LocalDate): Long? = dao.ultimoQueLlevo(fecha)

    /**
     * Inserta (id 0) o actualiza el pedido con sus ítems. El total se calcula con los ítems;
     * en un pedido rápido (sin ítems) se usa el `totalCentavos` que trae el pedido.
     * [preciosDePlatos] (platoId → precio) se guarda también como precio de esos platos
     * («Guardar también como precio del plato»). Devuelve el id.
     */
    suspend fun guardar(
        pedido: PedidoExternoEntity,
        items: List<PedidoItemEntity>,
        preciosDePlatos: Map<Long, Long> = emptyMap(),
    ): Long {
        val total = CalculadoraPedido.total(items, pedido.totalCentavos)
        require(total != null && total > 0) { "El total del pedido tiene que ser mayor que 0" }
        require(items.all { it.cantidad >= 1 && it.precioUnitarioCentavos > 0 }) { "Ítem inválido" }
        val limpio = normalizar(pedido.copy(totalCentavos = total))
        val itemsLimpios = items.map { it.copy(nombrePlato = it.nombrePlato.trim()) }
        val ahora = clock.millis()
        return db.withTransaction {
            val id = if (limpio.id == 0L) {
                dao.insertarConItems(limpio.copy(creadoEn = ahora, actualizadoEn = ahora), itemsLimpios)
            } else {
                val anterior = dao.obtenerPorId(limpio.id)
                dao.actualizarConItems(
                    limpio.copy(creadoEn = anterior?.creadoEn ?: ahora, actualizadoEn = ahora),
                    itemsLimpios,
                )
                limpio.id
            }
            preciosDePlatos.forEach { (platoId, precio) ->
                val plato = platoDao.obtenerPorId(platoId)
                if (plato != null && precio > 0) {
                    platoDao.actualizar(plato.copy(precioCentavos = precio, actualizadoEn = ahora))
                }
            }
            id
        }
    }

    /** Acción rápida «Entregado» (§5.6). */
    suspend fun marcarEntregado(id: Long, entregadoPorId: Long?, hora: LocalTime) = modificar(id) {
        it.copy(entregadoPorId = entregadoPorId, horaEntrega = hora)
    }

    /**
     * Acción rápida «Recogido» (§5.6). Con [cobro] («También se cobró»), cobró quien recogió y
     * la fecha de cobro es la del recojo.
     */
    suspend fun marcarRecogido(
        id: Long,
        recogidoPorId: Long?,
        fecha: LocalDate,
        hora: LocalTime,
        cobro: CobroAlRecoger? = null,
    ) = modificar(id) { pedido ->
        val recogido = pedido.copy(recogidoPorId = recogidoPorId, fechaRecojo = fecha, horaRecojo = hora)
        if (cobro == null) {
            recogido
        } else {
            recogido.copy(
                montoCobradoCentavos = cobro.montoCentavos,
                metodoPago = cobro.metodo,
                cobradoPorId = recogidoPorId,
                fechaCobro = fecha,
            )
        }
    }

    /** Acción rápida «Cobrado» (§5.6). */
    suspend fun registrarCobro(
        id: Long,
        montoCentavos: Long,
        metodo: MetodoPago,
        cobradoPorId: Long?,
        fecha: LocalDate,
    ) = modificar(id) {
        it.copy(montoCobradoCentavos = montoCentavos, metodoPago = metodo, cobradoPorId = cobradoPorId, fechaCobro = fecha)
    }

    /** Borra el pedido con sus ítems. Devuelve lo borrado, para «Deshacer». */
    suspend fun borrar(id: Long): PedidoConDetalle? {
        val detalle = dao.obtenerConDetalle(id) ?: return null
        dao.borrar(detalle.pedido)
        return detalle
    }

    /** «Deshacer»: vuelve a insertar el pedido y sus ítems con los mismos ids. */
    suspend fun restaurar(detalle: PedidoConDetalle): Boolean = try {
        dao.insertarConItems(detalle.pedido, detalle.items)
        true
    } catch (_: SQLiteConstraintException) {
        // Algo que usaba el pedido ya no existe (por ejemplo, se borró el cliente).
        false
    }

    private suspend fun modificar(id: Long, cambio: (PedidoExternoEntity) -> PedidoExternoEntity) {
        val pedido = dao.obtenerPorId(id) ?: return
        dao.actualizar(normalizar(cambio(pedido)).copy(actualizadoEn = clock.millis()))
    }

    /**
     * Deja el pedido coherente (§4.2): sin cobro no hay quién cobró, fecha ni método; sin
     * recojo no hay quién recogió ni hora; si no lleva vajilla no hay recojo.
     */
    private fun normalizar(pedido: PedidoExternoEntity): PedidoExternoEntity {
        var p = pedido.copy(
            direccionEntrega = pedido.direccionEntrega?.trim()?.takeIf { it.isNotEmpty() },
            nota = pedido.nota?.trim()?.takeIf { it.isNotEmpty() },
        )
        if (!p.llevaVajilla) p = p.copy(recogidoPorId = null, fechaRecojo = null, horaRecojo = null)
        if (p.fechaRecojo == null) p = p.copy(recogidoPorId = null, horaRecojo = null)
        if (p.montoCobradoCentavos == null) {
            p = p.copy(cobradoPorId = null, fechaCobro = null, metodoPago = null)
        } else {
            require(p.montoCobradoCentavos > 0 && p.fechaCobro != null && p.metodoPago != null) {
                "Un pedido cobrado necesita monto, fecha de cobro y método"
            }
        }
        return p
    }
}
