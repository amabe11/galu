package com.galu.restaurante.feature.pedidos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PedidoExternoDao {
    @Insert
    suspend fun insertar(pedido: PedidoExternoEntity): Long

    @Update
    suspend fun actualizar(pedido: PedidoExternoEntity)

    @Delete
    suspend fun borrar(pedido: PedidoExternoEntity)

    @Query("SELECT * FROM pedidos_externos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): PedidoExternoEntity?

    @Query("SELECT * FROM pedidos_externos ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<PedidoExternoEntity>>
}
