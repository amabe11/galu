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

    @Query("SELECT * FROM insumos WHERE id = :id")
    fun observarPorId(id: Long): Flow<InsumoEntity?>

    /** Insumos (activos, o todos) con su compra más reciente, por nombre. */
    @Query(
        """
        SELECT i.*,
            c.fecha AS ultima_fecha,
            c.cantidad AS ultima_cantidad,
            c.precioTotalCentavos AS ultima_precioTotalCentavos,
            u.abreviatura AS ultima_unidadAbreviatura,
            u.tipo AS ultima_unidadTipo,
            u.factorABase AS ultima_unidadFactorABase
        FROM insumos i
        LEFT JOIN compras_insumo c ON c.id = (
            SELECT c2.id FROM compras_insumo c2 WHERE c2.insumoId = i.id
            ORDER BY c2.fecha DESC, c2.id DESC LIMIT 1
        )
        LEFT JOIN unidades_medida u ON u.id = c.unidadId
        WHERE :incluirInactivos OR i.activo = 1
        ORDER BY i.nombre COLLATE NOCASE
        """,
    )
    fun observar(incluirInactivos: Boolean): Flow<List<InsumoConUltimaCompra>>

    /** Insumos activos cuyo nombre contiene el texto (LIKE de SQLite: no ignora tildes). */
    @Query("SELECT * FROM insumos WHERE activo = 1 AND nombre LIKE '%' || :texto || '%' ORDER BY nombre COLLATE NOCASE")
    suspend fun buscar(texto: String): List<InsumoEntity>

    /** Insumo con ese nombre (sin distinguir mayúsculas), activo o no. */
    @Query("SELECT * FROM insumos WHERE nombre = :nombre COLLATE NOCASE LIMIT 1")
    suspend fun obtenerPorNombre(nombre: String): InsumoEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM insumos WHERE nombre = :nombre COLLATE NOCASE AND id != :excluirId)")
    suspend fun existeNombre(nombre: String, excluirId: Long): Boolean

    @Query("SELECT COUNT(*) FROM compras_insumo WHERE insumoId = :insumoId")
    suspend fun contarCompras(insumoId: Long): Int

    /** Categorías ya usadas, sin repetir. */
    @Query(
        "SELECT categoria FROM insumos WHERE categoria IS NOT NULL AND categoria != '' " +
            "GROUP BY categoria COLLATE NOCASE ORDER BY categoria COLLATE NOCASE",
    )
    fun categorias(): Flow<List<String>>
}
