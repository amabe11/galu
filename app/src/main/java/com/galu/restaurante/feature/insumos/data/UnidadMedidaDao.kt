package com.galu.restaurante.feature.insumos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UnidadMedidaDao {
    @Insert
    suspend fun insertar(unidad: UnidadMedidaEntity): Long

    @Update
    suspend fun actualizar(unidad: UnidadMedidaEntity)

    @Delete
    suspend fun borrar(unidad: UnidadMedidaEntity)

    @Query("SELECT * FROM unidades_medida WHERE id = :id")
    suspend fun obtenerPorId(id: Long): UnidadMedidaEntity?

    @Query("SELECT * FROM unidades_medida ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<UnidadMedidaEntity>>
}
