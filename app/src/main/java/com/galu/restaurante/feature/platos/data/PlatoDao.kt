package com.galu.restaurante.feature.platos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlatoDao {
    @Insert
    suspend fun insertar(plato: PlatoEntity): Long

    @Update
    suspend fun actualizar(plato: PlatoEntity)

    @Delete
    suspend fun borrar(plato: PlatoEntity)

    @Query("SELECT * FROM platos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): PlatoEntity?

    @Query("SELECT * FROM platos ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<PlatoEntity>>
}
