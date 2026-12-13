package com.galu.restaurante.feature.insumos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InsumoDao {
    @Insert
    suspend fun insertar(insumo: InsumoEntity): Long

    @Update
    suspend fun actualizar(insumo: InsumoEntity)

    @Delete
    suspend fun borrar(insumo: InsumoEntity)

    @Query("SELECT * FROM insumos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): InsumoEntity?

    @Query("SELECT * FROM insumos ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<InsumoEntity>>
}
