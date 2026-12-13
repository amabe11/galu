package com.galu.restaurante.feature.insumos.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.galu.restaurante.core.data.TotalPorDia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CompraInsumoDao {
    /** Inserta la compra. Si trae un id distinto de 0 se usa ese id (para «Deshacer»). */
    @Insert
    suspend fun insertar(compra: CompraInsumoEntity): Long

    @Update
    suspend fun actualizar(compra: CompraInsumoEntity)

    @Delete
    suspend fun borrar(compra: CompraInsumoEntity)

    @Query("SELECT * FROM compras_insumo WHERE id = :id")
    suspend fun obtenerPorId(id: Long): CompraInsumoEntity?

    /** Compras entre dos fechas (incluidas), de la más nueva a la más vieja. */
    @Query("$SELECT_DETALLE WHERE c.fecha BETWEEN :desde AND :hasta ORDER BY c.fecha DESC, c.id DESC")
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CompraDetalle>>

    @Query(
        "SELECT fecha, SUM(precioTotalCentavos) AS totalCentavos FROM compras_insumo " +
            "WHERE fecha BETWEEN :desde AND :hasta GROUP BY fecha ORDER BY fecha",
    )
    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>>

    @Query("SELECT COALESCE(SUM(precioTotalCentavos), 0) FROM compras_insumo WHERE fecha BETWEEN :desde AND :hasta")
    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long>

    /** Compra más reciente del insumo, sin contar la compra [excluirId] (la que se está editando). */
    @Query("$SELECT_DETALLE WHERE c.insumoId = :insumoId AND c.id != :excluirId ORDER BY c.fecha DESC, c.id DESC LIMIT 1")
    suspend fun ultimaCompraDe(insumoId: Long, excluirId: Long = 0): CompraDetalle?

    /** Todas las compras del insumo, de la más nueva a la más vieja. */
    @Query("$SELECT_DETALLE WHERE c.insumoId = :insumoId ORDER BY c.fecha DESC, c.id DESC")
    fun historialDe(insumoId: Long): Flow<List<CompraDetalle>>

    /** Proveedores usados alguna vez, sin vacíos. */
    @Query(
        "SELECT DISTINCT proveedor FROM compras_insumo WHERE proveedor IS NOT NULL AND proveedor != '' " +
            "ORDER BY proveedor COLLATE NOCASE",
    )
    fun proveedores(): Flow<List<String>>

    private companion object {
        const val SELECT_DETALLE = "SELECT c.*, i.nombre AS insumoNombre, u.nombre AS unidadNombre, " +
            "u.abreviatura AS unidadAbreviatura, u.tipo AS unidadTipo, u.factorABase AS unidadFactorABase " +
            "FROM compras_insumo c " +
            "JOIN insumos i ON i.id = c.insumoId " +
            "JOIN unidades_medida u ON u.id = c.unidadId"
    }
}
