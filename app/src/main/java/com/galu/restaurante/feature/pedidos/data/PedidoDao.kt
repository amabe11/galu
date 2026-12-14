package com.galu.restaurante.feature.pedidos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Pedidos de afuera con sus platos (ESPECIFICACION §4.2, §5.6 y §5.8). */
@Dao
abstract class PedidoDao {
    /** Inserta el pedido. Si trae un id distinto de 0 se usa ese id (para «Deshacer»). */
    @Insert
    protected abstract suspend fun insertar(pedido: PedidoExternoEntity): Long

    @Update
    abstract suspend fun actualizar(pedido: PedidoExternoEntity)

    /** Borra el pedido; sus ítems se borran en cascada. */
    @Delete
    abstract suspend fun borrar(pedido: PedidoExternoEntity)

    @Insert
    protected abstract suspend fun insertarItems(items: List<PedidoItemEntity>)

    @Query("DELETE FROM pedido_items WHERE pedidoId = :pedidoId")
    protected abstract suspend fun borrarItems(pedidoId: Long)

    /** Inserta el pedido y sus ítems. Los ítems conservan su id si lo traen (para «Deshacer»). */
    @Transaction
    open suspend fun insertarConItems(pedido: PedidoExternoEntity, items: List<PedidoItemEntity>): Long {
        val id = insertar(pedido)
        insertarItems(items.map { it.copy(pedidoId = id) })
        return id
    }

    /** Actualiza el pedido y reemplaza todos sus ítems por [items]. */
    @Transaction
    open suspend fun actualizarConItems(pedido: PedidoExternoEntity, items: List<PedidoItemEntity>) {
        actualizar(pedido)
        borrarItems(pedido.id)
        insertarItems(items.map { it.copy(id = 0, pedidoId = pedido.id) })
    }

    @Query("SELECT * FROM pedidos_externos WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Long): PedidoExternoEntity?

    @Transaction
    @Query("SELECT * FROM pedidos_externos WHERE id = :id")
    abstract suspend fun obtenerConDetalle(id: Long): PedidoConDetalle?

    @Transaction
    @Query("SELECT * FROM pedidos_externos WHERE id = :id")
    abstract fun observarPorId(id: Long): Flow<PedidoConDetalle?>

    /** Pedidos de un día, por hora (los que no tienen hora al final). */
    @Transaction
    @Query(
        "SELECT * FROM pedidos_externos WHERE fecha = :fecha " +
            "ORDER BY horaPedido IS NULL, horaPedido, id",
    )
    abstract fun observarPorFecha(fecha: LocalDate): Flow<List<PedidoConDetalle>>

    @Transaction
    @Query(
        "SELECT * FROM pedidos_externos WHERE fecha BETWEEN :desde AND :hasta " +
            "ORDER BY fecha, horaPedido IS NULL, horaPedido, id",
    )
    abstract suspend fun listarEntre(desde: LocalDate, hasta: LocalDate): List<PedidoConDetalle>

    /** Pedidos de cualquier fecha por entregar, con vajilla por recoger o por cobrar (§5.6). */
    @Transaction
    @Query(
        "SELECT * FROM pedidos_externos WHERE horaEntrega IS NULL " +
            "OR (llevaVajilla = 1 AND fechaRecojo IS NULL) OR montoCobradoCentavos IS NULL " +
            "ORDER BY fecha, horaPedido IS NULL, horaPedido, id",
    )
    abstract fun observarPendientes(): Flow<List<PedidoConDetalle>>

    /** Cuántos pedidos hay en cada estado pendiente, de cualquier fecha (tarjeta de Hoy). */
    @Query(
        "SELECT COUNT(CASE WHEN horaEntrega IS NULL THEN 1 END) AS porEntregar, " +
            "COUNT(CASE WHEN llevaVajilla = 1 AND fechaRecojo IS NULL THEN 1 END) AS vajillaPorRecoger, " +
            "COUNT(CASE WHEN montoCobradoCentavos IS NULL THEN 1 END) AS porCobrar FROM pedidos_externos",
    )
    abstract fun contarPendientes(): Flow<PendientesPedidos>

    /** Pedidos cobrados en [fecha] (según la fecha de cobro), para el detalle del día. */
    @Transaction
    @Query(
        "SELECT * FROM pedidos_externos WHERE montoCobradoCentavos IS NOT NULL AND fechaCobro = :fecha " +
            "ORDER BY fecha, horaPedido IS NULL, horaPedido, id",
    )
    abstract fun observarCobradosEn(fecha: LocalDate): Flow<List<PedidoConDetalle>>

    /** Pedidos en los que el empleado llevó (ese día), recogió la vajilla o cobró en [fecha]. */
    @Transaction
    @Query(
        "SELECT * FROM pedidos_externos WHERE (entregadoPorId = :empleadoId AND fecha = :fecha) " +
            "OR (recogidoPorId = :empleadoId AND fechaRecojo = :fecha) " +
            "OR (cobradoPorId = :empleadoId AND fechaCobro = :fecha) " +
            "ORDER BY fecha, horaPedido IS NULL, horaPedido, id",
    )
    abstract fun observarDeEmpleadoEnFecha(empleadoId: Long, fecha: LocalDate): Flow<List<PedidoConDetalle>>

    /** Pedidos de un cliente, del más nuevo al más viejo. */
    @Transaction
    @Query("SELECT * FROM pedidos_externos WHERE clienteId = :clienteId ORDER BY fecha DESC, horaPedido DESC, id DESC")
    abstract fun pedidosDeCliente(clienteId: Long): Flow<List<PedidoConDetalle>>

    /** Lo que cobró cada empleado en un día, según la fecha de cobro (§5.8). */
    @Query(
        "SELECT cobradoPorId AS empleadoId, SUM(montoCobradoCentavos) AS totalCentavos, COUNT(*) AS cantidad " +
            "FROM pedidos_externos WHERE fechaCobro = :fecha AND cobradoPorId IS NOT NULL " +
            "AND montoCobradoCentavos IS NOT NULL GROUP BY cobradoPorId",
    )
    abstract fun cobradoPorEmpleadoEnFecha(fecha: LocalDate): Flow<List<CobradoPorEmpleado>>

    /** Cuántos pedidos de ese día llevó cada empleado (§5.8). */
    @Query(
        "SELECT entregadoPorId AS empleadoId, COUNT(*) AS cantidad FROM pedidos_externos " +
            "WHERE fecha = :fecha AND entregadoPorId IS NOT NULL GROUP BY entregadoPorId",
    )
    abstract fun llevadosPorEmpleadoEnFecha(fecha: LocalDate): Flow<List<LlevadosPorEmpleado>>

    /** Lo que cobró un empleado entre dos fechas (incluidas), día por día. */
    @Query(
        "SELECT fechaCobro AS fecha, SUM(montoCobradoCentavos) AS totalCentavos, COUNT(*) AS cantidad " +
            "FROM pedidos_externos WHERE cobradoPorId = :empleadoId AND montoCobradoCentavos IS NOT NULL " +
            "AND fechaCobro BETWEEN :desde AND :hasta GROUP BY fechaCobro ORDER BY fechaCobro",
    )
    abstract fun cobradoDeEmpleadoEntre(empleadoId: Long, desde: LocalDate, hasta: LocalDate): Flow<List<CobradoPorDia>>

    /** Lo cobrado en pedidos un día, según la fecha de cobro (§5.5). */
    @Query(
        "SELECT COALESCE(SUM(montoCobradoCentavos), 0) AS totalCentavos, COUNT(*) AS cantidad " +
            "FROM pedidos_externos WHERE fechaCobro = :fecha AND montoCobradoCentavos IS NOT NULL",
    )
    abstract fun cobradoEnFecha(fecha: LocalDate): Flow<TotalCobrado>

    /** Lo cobrado en pedidos día por día, según la fecha de cobro. */
    @Query(
        "SELECT fechaCobro AS fecha, SUM(montoCobradoCentavos) AS totalCentavos, COUNT(*) AS cantidad " +
            "FROM pedidos_externos WHERE montoCobradoCentavos IS NOT NULL " +
            "AND fechaCobro BETWEEN :desde AND :hasta GROUP BY fechaCobro ORDER BY fechaCobro",
    )
    abstract fun cobradoPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CobradoPorDia>>

    /** Empleado que llevó el último pedido entregado de ese día (para la acción «Entregado»). */
    @Query(
        "SELECT entregadoPorId FROM pedidos_externos WHERE fecha = :fecha AND entregadoPorId IS NOT NULL " +
            "AND horaEntrega IS NOT NULL ORDER BY horaEntrega DESC, actualizadoEn DESC LIMIT 1",
    )
    abstract suspend fun ultimoQueLlevo(fecha: LocalDate): Long?
}
