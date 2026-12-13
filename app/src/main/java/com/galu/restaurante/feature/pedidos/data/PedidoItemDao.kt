package com.galu.restaurante.feature.pedidos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PedidoItemDao {
    @Insert
    suspend fun insertar(item: PedidoItemEntity): Long

    @Update
    suspend fun actualizar(item: PedidoItemEntity)

    @Delete
    suspend fun borrar(item: PedidoItemEntity)

    @Query("SELECT * FROM pedido_items WHERE id = :id")
    suspend fun obtenerPorId(id: Long): PedidoItemEntity?

    @Query("SELECT * FROM pedido_items ORDER BY pedidoId, id")
    fun observarTodos(): Flow<List<PedidoItemEntity>>
}
