package com.galu.restaurante.feature.insumos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Qué datos de una unidad ya usa otra unidad. */
data class UnidadRepetida(val nombre: Boolean, val abreviatura: Boolean)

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

    /** Unidades activas, por tipo y de menor a mayor. */
    @Query("SELECT * FROM unidades_medida WHERE activo = 1 $ORDEN")
    fun observarActivas(): Flow<List<UnidadMedidaEntity>>

    @Query("SELECT * FROM unidades_medida $ORDEN")
    fun observarTodas(): Flow<List<UnidadMedidaEntity>>

    /** Cuántas compras usan la unidad. */
    @Query("SELECT COUNT(*) FROM compras_insumo WHERE unidadId = :unidadId")
    suspend fun contarUsos(unidadId: Long): Int

    /** Si otra unidad ya tiene ese nombre o esa abreviatura (sin distinguir mayúsculas). */
    @Query(
        "SELECT " +
            "EXISTS(SELECT 1 FROM unidades_medida WHERE id != :excluirId AND nombre = :nombre COLLATE NOCASE) AS nombre, " +
            "EXISTS(SELECT 1 FROM unidades_medida WHERE id != :excluirId AND abreviatura = :abreviatura COLLATE NOCASE) AS abreviatura",
    )
    suspend fun existeNombreOAbreviatura(nombre: String, abreviatura: String, excluirId: Long): UnidadRepetida

    private companion object {
        const val ORDEN = "ORDER BY CASE tipo WHEN 'PESO' THEN 0 WHEN 'VOLUMEN' THEN 1 WHEN 'CANTIDAD' THEN 2 ELSE 3 END, " +
            "factorABase, nombre COLLATE NOCASE"
    }
}
