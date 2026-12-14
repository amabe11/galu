package com.galu.restaurante.feature.finanzas.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.galu.restaurante.core.data.TotalPorDia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface GastoOtroDao {
    /** Con el id de un gasto borrado, lo vuelve a insertar (lo usa «Deshacer»). */
    @Insert
    suspend fun insertar(gasto: GastoOtroEntity): Long

    @Update
    suspend fun actualizar(gasto: GastoOtroEntity)

    @Delete
    suspend fun borrar(gasto: GastoOtroEntity)

    @Query("SELECT * FROM gastos_otros WHERE id = :id")
    suspend fun obtenerPorId(id: Long): GastoOtroEntity?

    /** Del más nuevo al más viejo. */
    @Query("SELECT * FROM gastos_otros WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha DESC, id DESC")
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<GastoOtroEntity>>

    @Query(
        "SELECT fecha, SUM(montoCentavos) AS totalCentavos FROM gastos_otros " +
            "WHERE fecha BETWEEN :desde AND :hasta GROUP BY fecha ORDER BY fecha",
    )
    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>>

    @Query("SELECT COALESCE(SUM(montoCentavos), 0) FROM gastos_otros WHERE fecha BETWEEN :desde AND :hasta")
    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long>

    /** Descripciones usadas antes, sin repetir, de la usada más recientemente a la más vieja. */
    @Query(
        "SELECT descripcion FROM gastos_otros GROUP BY descripcion COLLATE NOCASE " +
            "ORDER BY MAX(fecha) DESC, MAX(id) DESC",
    )
    fun descripciones(): Flow<List<String>>
}
