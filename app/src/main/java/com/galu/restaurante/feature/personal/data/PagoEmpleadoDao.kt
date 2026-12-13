package com.galu.restaurante.feature.personal.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.galu.restaurante.core.data.TotalPorDia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

@Dao
interface PagoEmpleadoDao {
    /** Inserta el pago. Si trae un id distinto de 0 se usa ese id (para «Deshacer»). */
    @Insert
    suspend fun insertar(pago: PagoEmpleadoEntity): Long

    @Update
    suspend fun actualizar(pago: PagoEmpleadoEntity)

    @Delete
    suspend fun borrar(pago: PagoEmpleadoEntity)

    @Query("SELECT * FROM pagos_empleado WHERE id = :id")
    suspend fun obtenerPorId(id: Long): PagoEmpleadoEntity?

    /** Pagos hechos entre dos fechas (incluidas), con el nombre del empleado; del más nuevo al más viejo. */
    @Query(
        "SELECT p.*, e.nombre AS empleadoNombre FROM pagos_empleado p " +
            "JOIN empleados e ON e.id = p.empleadoId " +
            "WHERE p.fecha BETWEEN :desde AND :hasta ORDER BY p.fecha DESC, p.id DESC",
    )
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<PagoDetalle>>

    /** Pagos que corresponden a un mes (por periodo, no por fecha de pago), del más viejo al más nuevo. */
    @Query("SELECT * FROM pagos_empleado WHERE empleadoId = :empleadoId AND periodo = :periodo ORDER BY fecha, id")
    fun observarDeEmpleadoPorPeriodo(empleadoId: Long, periodo: YearMonth): Flow<List<PagoEmpleadoEntity>>

    @Query(
        "SELECT fecha, SUM(montoCentavos) AS totalCentavos FROM pagos_empleado " +
            "WHERE fecha BETWEEN :desde AND :hasta GROUP BY fecha ORDER BY fecha",
    )
    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>>

    @Query("SELECT COALESCE(SUM(montoCentavos), 0) FROM pagos_empleado WHERE fecha BETWEEN :desde AND :hasta")
    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long>
}
