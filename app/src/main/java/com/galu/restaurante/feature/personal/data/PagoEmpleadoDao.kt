package com.galu.restaurante.feature.personal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PagoEmpleadoDao {
    @Insert
    suspend fun insertar(pago: PagoEmpleadoEntity): Long

    @Update
    suspend fun actualizar(pago: PagoEmpleadoEntity)

    @Delete
    suspend fun borrar(pago: PagoEmpleadoEntity)

    @Query("SELECT * FROM pagos_empleado WHERE id = :id")
    suspend fun obtenerPorId(id: Long): PagoEmpleadoEntity?

    @Query("SELECT * FROM pagos_empleado ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<PagoEmpleadoEntity>>
}
