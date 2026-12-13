package com.galu.restaurante.feature.insumos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CompraInsumoDao {
    @Insert
    suspend fun insertar(compra: CompraInsumoEntity): Long

    @Update
    suspend fun actualizar(compra: CompraInsumoEntity)

    @Delete
    suspend fun borrar(compra: CompraInsumoEntity)

    @Query("SELECT * FROM compras_insumo WHERE id = :id")
    suspend fun obtenerPorId(id: Long): CompraInsumoEntity?

    @Query("SELECT * FROM compras_insumo ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<CompraInsumoEntity>>
}
