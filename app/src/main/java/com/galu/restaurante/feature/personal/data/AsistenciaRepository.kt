package com.galu.restaurante.feature.personal.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/** Asistencia diaria de los empleados (ESPECIFICACION §4.2, §5.3 y §5.12). */
@Singleton
class AsistenciaRepository @Inject constructor(private val dao: AsistenciaDao) {

    fun observarPorFecha(fecha: LocalDate): Flow<List<AsistenciaDetalle>> = dao.observarPorFecha(fecha)

    fun observarDeEmpleadoEntre(empleadoId: Long, desde: LocalDate, hasta: LocalDate): Flow<List<AsistenciaEntity>> =
        dao.observarDeEmpleadoEntre(empleadoId, desde, hasta)

    /**
     * «¿Quién vino?»: agrega a los empleados ese día con la [horaEntrada] dada (o sin hora).
     * Los que ya tienen asistencia ese día no se repiten. Devuelve cuántos se agregaron.
     */
    suspend fun agregar(empleadoIds: List<Long>, fecha: LocalDate, horaEntrada: LocalTime?): Int {
        if (empleadoIds.isEmpty()) return 0
        val nuevas = empleadoIds.distinct().map { AsistenciaEntity(empleadoId = it, fecha = fecha, horaEntrada = horaEntrada) }
        return dao.insertarNuevas(nuevas).count { it != -1L }
    }

    suspend fun cambiarEntrada(id: Long, hora: LocalTime?) = modificar(id) { it.copy(horaEntrada = hora) }

    suspend fun cambiarSalida(id: Long, hora: LocalTime?) = modificar(id) { it.copy(horaSalida = hora) }

    suspend fun cambiarNota(id: Long, nota: String) =
        modificar(id) { it.copy(nota = nota.trim().takeIf(String::isNotEmpty)) }

    /** Borra la asistencia y la devuelve, para poder deshacer. */
    suspend fun borrar(id: Long): AsistenciaEntity? {
        val asistencia = dao.obtenerPorId(id) ?: return null
        dao.borrar(asistencia)
        return asistencia
    }

    /**
     * «Deshacer»: vuelve a insertar la asistencia con el mismo id. Devuelve `false` si ya no se
     * puede (por ejemplo, si mientras tanto se volvió a agregar al empleado ese día).
     */
    suspend fun restaurar(asistencia: AsistenciaEntity): Boolean = try {
        dao.insertar(asistencia)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }

    private suspend fun modificar(id: Long, cambio: (AsistenciaEntity) -> AsistenciaEntity) {
        val asistencia = dao.obtenerPorId(id) ?: return
        dao.actualizar(cambio(asistencia))
    }
}
