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

    /** Platos ordenados por categoría y nombre; los inactivos solo si [incluirInactivos]. */
    @Query(
        "SELECT * FROM platos WHERE :incluirInactivos OR activo = 1 " +
            "ORDER BY categoria COLLATE NOCASE, nombre COLLATE NOCASE",
    )
    fun observar(incluirInactivos: Boolean): Flow<List<PlatoEntity>>

    @Query("SELECT * FROM platos WHERE id = :id")
    fun observarPorId(id: Long): Flow<PlatoEntity?>

    /** Platos cuyo nombre contiene [texto], sin distinguir mayúsculas. */
    @Query("SELECT * FROM platos WHERE nombre LIKE '%' || :texto || '%' ORDER BY nombre COLLATE NOCASE")
    suspend fun buscar(texto: String): List<PlatoEntity>

    /** Categorías usadas, sin repetir (sin distinguir mayúsculas). */
    @Query(
        "SELECT categoria FROM platos GROUP BY categoria COLLATE NOCASE " +
            "ORDER BY categoria COLLATE NOCASE",
    )
    fun categorias(): Flow<List<String>>

    /** Si otro plato (distinto de [excluirId]) ya tiene ese nombre, sin distinguir mayúsculas. */
    @Query("SELECT EXISTS(SELECT 1 FROM platos WHERE nombre = :nombre COLLATE NOCASE AND id != :excluirId)")
    suspend fun existeNombre(nombre: String, excluirId: Long): Boolean

    /** Cantidad de ítems de pedidos que usan el plato. */
    @Query("SELECT COUNT(*) FROM pedido_items WHERE platoId = :platoId")
    suspend fun contarUsosEnPedidos(platoId: Long): Int
}
