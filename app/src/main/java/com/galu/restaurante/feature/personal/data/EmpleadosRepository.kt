package com.galu.restaurante.feature.personal.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.domain.Textos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Empleados del restaurante (ESPECIFICACION §4.2 y §4.4). */
@Singleton
class EmpleadosRepository @Inject constructor(private val dao: EmpleadoDao) {

    fun observar(incluirInactivos: Boolean): Flow<List<EmpleadoEntity>> = dao.observar(incluirInactivos)

    fun observarPorId(id: Long): Flow<EmpleadoEntity?> = dao.observarPorId(id)

    suspend fun obtener(id: Long): EmpleadoEntity? = dao.obtenerPorId(id)

    /** Cargos sugeridos (§4.2) más los que ya se usaron, sin repetir. */
    fun cargos(): Flow<List<String>> =
        dao.cargos().map { usados -> (CARGOS_SUGERIDOS + usados).distinctBy(Textos::normalizar) }

    /** Inserta (id 0) o actualiza, con los textos limpios. Devuelve el id. */
    suspend fun guardar(empleado: EmpleadoEntity): Long {
        val limpio = empleado.copy(
            nombre = empleado.nombre.trim(),
            telefono = empleado.telefono.limpio(),
            cargo = empleado.cargo.limpio(),
            nota = empleado.nota.limpio(),
        )
        return if (limpio.id == 0L) {
            dao.insertar(limpio)
        } else {
            dao.actualizar(limpio)
            limpio.id
        }
    }

    /** «Nuevo empleado» desde «¿Quién vino?»: lo crea activo, solo con el nombre. */
    suspend fun crearRapido(nombre: String): EmpleadoEntity {
        val nuevo = EmpleadoEntity(nombre = nombre.trim())
        return nuevo.copy(id = dao.insertar(nuevo))
    }

    /** Borra al empleado, salvo que tenga asistencias, pagos o pedidos. */
    suspend fun borrar(id: Long): ResultadoBorrado {
        if (dao.contarHistorial(id) > 0) return ResultadoBorrado.TieneHistorial
        val empleado = dao.obtenerPorId(id) ?: return ResultadoBorrado.Borrado
        dao.borrar(empleado)
        return ResultadoBorrado.Borrado
    }

    suspend fun desactivar(id: Long) {
        val empleado = dao.obtenerPorId(id) ?: return
        dao.actualizar(empleado.copy(activo = false))
    }

    private fun String?.limpio(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        /** Cargos sugeridos (ESPECIFICACION §4.2). */
        val CARGOS_SUGERIDOS = listOf("Mesero/a", "Cocinero/a", "Ayudante de cocina", "Repartidor/a", "Cajero/a", "Otro")
    }
}
