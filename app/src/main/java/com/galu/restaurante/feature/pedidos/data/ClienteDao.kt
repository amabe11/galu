package com.galu.restaurante.feature.pedidos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClienteDao {
    @Insert
    suspend fun insertar(cliente: ClienteEntity): Long

    @Update
    suspend fun actualizar(cliente: ClienteEntity)

    @Delete
    suspend fun borrar(cliente: ClienteEntity)

    @Query("SELECT * FROM clientes WHERE id = :id")
    suspend fun obtenerPorId(id: Long): ClienteEntity?

    @Query("SELECT * FROM clientes WHERE id = :id")
    fun observarPorId(id: Long): Flow<ClienteEntity?>

    /** Clientes por nombre; los inactivos solo si [incluirInactivos]. */
    @Query("SELECT * FROM clientes WHERE :incluirInactivos OR activo = 1 ORDER BY nombre COLLATE NOCASE, id")
    fun observar(incluirInactivos: Boolean): Flow<List<ClienteEntity>>

    /** Cliente con ese nombre, sin distinguir mayúsculas. */
    @Query("SELECT * FROM clientes WHERE nombre = :nombre COLLATE NOCASE LIMIT 1")
    suspend fun obtenerPorNombre(nombre: String): ClienteEntity?

    /** Si otro cliente (distinto de [excluirId]) ya tiene ese nombre, sin distinguir mayúsculas. */
    @Query("SELECT EXISTS(SELECT 1 FROM clientes WHERE nombre = :nombre COLLATE NOCASE AND id != :excluirId)")
    suspend fun existeNombre(nombre: String, excluirId: Long): Boolean

    @Query("SELECT COUNT(*) FROM pedidos_externos WHERE clienteId = :clienteId")
    suspend fun contarPedidos(clienteId: Long): Int

    /** Lo que debe el cliente: suma del total de sus pedidos que todavía no se cobraron. */
    @Query(
        "SELECT COALESCE(SUM(totalCentavos), 0) FROM pedidos_externos " +
            "WHERE clienteId = :clienteId AND montoCobradoCentavos IS NULL",
    )
    fun deudaDe(clienteId: Long): Flow<Long>

    /** Deuda de cada cliente que debe algo. */
    @Query(
        "SELECT clienteId, SUM(totalCentavos) AS totalCentavos FROM pedidos_externos " +
            "WHERE montoCobradoCentavos IS NULL GROUP BY clienteId",
    )
    fun deudasPorCliente(): Flow<List<DeudaCliente>>
}
