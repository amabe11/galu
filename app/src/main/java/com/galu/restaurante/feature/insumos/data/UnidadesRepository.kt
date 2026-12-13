package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Resultado de guardar una unidad: el nombre y la abreviatura son únicos. */
sealed interface ResultadoGuardadoUnidad {
    data class Guardada(val id: Long) : ResultadoGuardadoUnidad

    data class Repetida(val nombre: Boolean, val abreviatura: Boolean) : ResultadoGuardadoUnidad
}

/** Unidades de medida de las compras (ESPECIFICACION §4.2, §4.4 y §6.1). */
@Singleton
class UnidadesRepository @Inject constructor(private val dao: UnidadMedidaDao) {

    fun observarActivas(): Flow<List<UnidadMedidaEntity>> = dao.observarActivas()

    fun observarTodas(): Flow<List<UnidadMedidaEntity>> = dao.observarTodas()

    suspend fun obtener(id: Long): UnidadMedidaEntity? = dao.obtenerPorId(id)

    /**
     * Inserta (id 0) o actualiza. Limpia los textos, quita el factor si el tipo es OTRO y
     * conserva la marca de predefinida que ya tenía.
     */
    suspend fun guardar(unidad: UnidadMedidaEntity): ResultadoGuardadoUnidad {
        val anterior = if (unidad.id != 0L) dao.obtenerPorId(unidad.id) else null
        val limpia = unidad.copy(
            nombre = unidad.nombre.trim(),
            abreviatura = unidad.abreviatura.trim(),
            factorABase = if (unidad.tipo == TipoUnidad.OTRO) null else unidad.factorABase,
            predefinida = anterior?.predefinida ?: false,
        )
        val repetida = dao.existeNombreOAbreviatura(limpia.nombre, limpia.abreviatura, limpia.id)
        if (repetida.nombre || repetida.abreviatura) {
            return ResultadoGuardadoUnidad.Repetida(repetida.nombre, repetida.abreviatura)
        }
        return if (limpia.id == 0L) {
            ResultadoGuardadoUnidad.Guardada(dao.insertar(limpia))
        } else {
            dao.actualizar(limpia)
            ResultadoGuardadoUnidad.Guardada(limpia.id)
        }
    }

    /** Borra la unidad, salvo que sea predefinida o que se use en compras. */
    suspend fun borrar(id: Long): ResultadoBorrado {
        val unidad = dao.obtenerPorId(id) ?: return ResultadoBorrado.Borrado
        if (unidad.predefinida) return ResultadoBorrado.Predefinida
        if (dao.contarUsos(id) > 0) return ResultadoBorrado.TieneHistorial
        dao.borrar(unidad)
        return ResultadoBorrado.Borrado
    }

    suspend fun desactivar(id: Long) {
        val unidad = dao.obtenerPorId(id) ?: return
        dao.actualizar(unidad.copy(activo = false))
    }
}
