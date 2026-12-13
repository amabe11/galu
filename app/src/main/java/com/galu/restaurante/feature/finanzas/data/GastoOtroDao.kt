package com.galu.restaurante.feature.finanzas.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GastoOtroDao {
    @Insert
    suspend fun insertar(gasto: GastoOtroEntity): Long

    @Update
    suspend fun actualizar(gasto: GastoOtroEntity)

    @Delete
    suspend fun borrar(gasto: GastoOtroEntity)

    @Query("SELECT * FROM gastos_otros WHERE id = :id")
    suspend fun obtenerPorId(id: Long): GastoOtroEntity?

    @Query("SELECT * FROM gastos_otros ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<GastoOtroEntity>>
}
