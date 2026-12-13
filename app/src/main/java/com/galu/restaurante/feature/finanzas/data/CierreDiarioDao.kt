package com.galu.restaurante.feature.finanzas.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CierreDiarioDao {
    @Insert
    suspend fun insertar(cierre: CierreDiarioEntity): Long

    @Update
    suspend fun actualizar(cierre: CierreDiarioEntity)

    @Delete
    suspend fun borrar(cierre: CierreDiarioEntity)

    @Query("SELECT * FROM cierres_diarios WHERE id = :id")
    suspend fun obtenerPorId(id: Long): CierreDiarioEntity?

    @Query("SELECT * FROM cierres_diarios ORDER BY fecha DESC")
    fun observarTodos(): Flow<List<CierreDiarioEntity>>
}
