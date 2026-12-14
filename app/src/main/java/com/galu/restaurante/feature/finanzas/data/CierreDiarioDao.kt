package com.galu.restaurante.feature.finanzas.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Cierres del día. La fecha es única: hay a lo sumo un cierre por día. */
@Dao
abstract class CierreDiarioDao {
    /** Falla si ya hay un cierre en esa fecha o con ese id (lo usa «Deshacer»). */
    @Insert
    abstract suspend fun insertar(cierre: CierreDiarioEntity): Long

    @Update
    abstract suspend fun actualizar(cierre: CierreDiarioEntity)

    @Delete
    abstract suspend fun borrar(cierre: CierreDiarioEntity)

    @Query("SELECT * FROM cierres_diarios WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Long): CierreDiarioEntity?

    @Query("SELECT * FROM cierres_diarios WHERE fecha = :fecha")
    abstract suspend fun obtenerPorFecha(fecha: LocalDate): CierreDiarioEntity?

    @Query("SELECT * FROM cierres_diarios WHERE fecha = :fecha")
    abstract fun observarPorFecha(fecha: LocalDate): Flow<CierreDiarioEntity?>

    @Query("SELECT * FROM cierres_diarios WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha")
    abstract fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CierreDiarioEntity>>

    /**
     * Guarda el cierre de su fecha: si ese día ya tiene uno, lo actualiza (conserva su id y
     * `creadoEn`); si no, lo inserta. Devuelve el id.
     */
    @Transaction
    open suspend fun insertarOActualizar(cierre: CierreDiarioEntity): Long {
        val existente = obtenerPorFecha(cierre.fecha)
        return if (existente == null) {
            insertar(cierre.copy(id = 0))
        } else {
            actualizar(cierre.copy(id = existente.id, creadoEn = existente.creadoEn))
            existente.id
        }
    }
}
