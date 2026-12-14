package com.galu.restaurante.feature.personal.data

import android.database.sqlite.SQLiteConstraintException
import com.galu.restaurante.core.data.TotalPorDia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** Pagos de sueldo, adelantos y bonos (ESPECIFICACION §4.2 y §5.9). */
@Singleton
class PagosRepository @Inject constructor(private val dao: PagoEmpleadoDao) {

    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<PagoDetalle>> = dao.observarEntre(desde, hasta)

    /** Pagos por día, según la fecha en que se pagaron (así cuentan como gasto en Finanzas). */
    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>> = dao.totalPorDiaEntre(desde, hasta)

    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long> = dao.totalEntre(desde, hasta)

    fun observarDeEmpleadoPorPeriodo(empleadoId: Long, periodo: YearMonth): Flow<List<PagoEmpleadoEntity>> =
        dao.observarDeEmpleadoPorPeriodo(empleadoId, periodo)

    suspend fun obtener(id: Long): PagoEmpleadoEntity? = dao.obtenerPorId(id)

    /** Inserta (id 0) o actualiza el pago, con la nota limpia. Devuelve el id. */
    suspend fun guardar(pago: PagoEmpleadoEntity): Long {
        val limpio = pago.copy(nota = pago.nota?.trim()?.takeIf { it.isNotEmpty() })
        return if (limpio.id == 0L) {
            dao.insertar(limpio)
        } else {
            dao.actualizar(limpio)
            limpio.id
        }
    }

    /** Borra el pago y lo devuelve, para poder deshacer. */
    suspend fun borrar(id: Long): PagoEmpleadoEntity? {
        val pago = dao.obtenerPorId(id) ?: return null
        dao.borrar(pago)
        return pago
    }

    /** «Deshacer»: vuelve a insertar el pago con el mismo id. `false` si ya no se puede. */
    suspend fun restaurar(pago: PagoEmpleadoEntity): Boolean = try {
        dao.insertar(pago)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }
}
