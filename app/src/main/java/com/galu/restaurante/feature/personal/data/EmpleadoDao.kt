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

    @Query("SELECT * FROM empleados WHERE id = :id")
    fun observarPorId(id: Long): Flow<EmpleadoEntity?>

    /** Empleados activos (o todos), por nombre. */
    @Query("SELECT * FROM empleados WHERE :incluirInactivos OR activo = 1 ORDER BY nombre COLLATE NOCASE, id")
    fun observar(incluirInactivos: Boolean): Flow<List<EmpleadoEntity>>

    /**
     * Cuántos registros mencionan al empleado: asistencias, pagos y pedidos que llevó, recogió
     * o cobró (ESPECIFICACION §4.4). Si es mayor que 0, no se puede borrar.
     */
    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM asistencias WHERE empleadoId = :empleadoId) +
            (SELECT COUNT(*) FROM pagos_empleado WHERE empleadoId = :empleadoId) +
            (SELECT COUNT(*) FROM pedidos_externos
                WHERE entregadoPorId = :empleadoId OR recogidoPorId = :empleadoId OR cobradoPorId = :empleadoId)
        """,
    )
    suspend fun contarHistorial(empleadoId: Long): Int

    /** Cargos ya usados, sin repetir. */
    @Query(
        "SELECT cargo FROM empleados WHERE cargo IS NOT NULL AND cargo != '' " +
            "GROUP BY cargo COLLATE NOCASE ORDER BY cargo COLLATE NOCASE",
    )
    fun cargos(): Flow<List<String>>
}
