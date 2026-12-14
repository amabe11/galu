package com.galu.restaurante.feature.personal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface AsistenciaDao {
    /**
     * Inserta la asistencia. Si trae un id distinto de 0 se usa ese id (para «Deshacer»).
     * Falla si el empleado ya tiene asistencia ese día (índice único).
     */
    @Insert
    suspend fun insertar(asistencia: AsistenciaEntity): Long

    /** Inserta varias de una vez; las de empleados que ya tienen asistencia ese día se saltan. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarNuevas(asistencias: List<AsistenciaEntity>): List<Long>

    @Update
    suspend fun actualizar(asistencia: AsistenciaEntity)

    @Delete
    suspend fun borrar(asistencia: AsistenciaEntity)

    @Query("SELECT * FROM asistencias WHERE id = :id")
    suspend fun obtenerPorId(id: Long): AsistenciaEntity?

    @Query("SELECT * FROM asistencias WHERE empleadoId = :empleadoId AND fecha = :fecha")
    suspend fun obtener(empleadoId: Long, fecha: LocalDate): AsistenciaEntity?

    /** Asistencias de un día con el nombre y el cargo; primero por hora de llegada, las que no tienen al final. */
    @Query(
        "SELECT a.*, e.nombre AS empleadoNombre, e.cargo AS empleadoCargo FROM asistencias a " +
            "JOIN empleados e ON e.id = a.empleadoId WHERE a.fecha = :fecha " +
            "ORDER BY a.horaEntrada IS NULL, a.horaEntrada, e.nombre COLLATE NOCASE, a.id",
    )
    fun observarPorFecha(fecha: LocalDate): Flow<List<AsistenciaDetalle>>

    @Query(
        "SELECT a.*, e.nombre AS empleadoNombre, e.cargo AS empleadoCargo FROM asistencias a " +
            "JOIN empleados e ON e.id = a.empleadoId WHERE a.fecha BETWEEN :desde AND :hasta " +
            "ORDER BY a.fecha, a.horaEntrada IS NULL, a.horaEntrada, e.nombre COLLATE NOCASE, a.id",
    )
    suspend fun listarEntre(desde: LocalDate, hasta: LocalDate): List<AsistenciaDetalle>

    /** Asistencias de un empleado entre dos fechas (incluidas), de la más vieja a la más nueva. */
    @Query("SELECT * FROM asistencias WHERE empleadoId = :empleadoId AND fecha BETWEEN :desde AND :hasta ORDER BY fecha")
    fun observarDeEmpleadoEntre(empleadoId: Long, desde: LocalDate, hasta: LocalDate): Flow<List<AsistenciaEntity>>
}
