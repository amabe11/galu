package com.galu.restaurante.feature.personal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpleadoDao {
    @Insert
    suspend fun insertar(empleado: EmpleadoEntity): Long

    @Update
    suspend fun actualizar(empleado: EmpleadoEntity)

    @Delete
    suspend fun borrar(empleado: EmpleadoEntity)

    @Query("SELECT * FROM empleados WHERE id = :id")
    suspend fun obtenerPorId(id: Long): EmpleadoEntity?

    @Query("SELECT * FROM empleados ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<EmpleadoEntity>>
}
