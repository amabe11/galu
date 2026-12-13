package com.galu.restaurante.feature.personal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {
    @Insert
    suspend fun insertar(asistencia: AsistenciaEntity): Long

    @Update
    suspend fun actualizar(asistencia: AsistenciaEntity)

    @Delete
    suspend fun borrar(asistencia: AsistenciaEntity)

    @Query("SELECT * FROM asistencias WHERE id = :id")
    suspend fun obtenerPorId(id: Long): AsistenciaEntity?

    @Query("SELECT * FROM asistencias ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<AsistenciaEntity>>
}
