package com.galu.restaurante.feature.insumos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Catálogo de insumos (ESPECIFICACION §4.2, §4.4 y §6.2). */
@Singleton
class InsumosRepository @Inject constructor(private val dao: InsumoDao) {

    fun observar(incluirInactivos: Boolean): Flow<List<InsumoConUltimaCompra>> = dao.observar(incluirInactivos)

    fun observarPorId(id: Long): Flow<InsumoEntity?> = dao.observarPorId(id)

    suspend fun obtener(id: Long): InsumoEntity? = dao.obtenerPorId(id)

    fun categorias(): Flow<List<String>> = dao.categorias()

    /** Inserta (id 0) o actualiza, con los textos limpios y el nombre único. */
    suspend fun guardar(insumo: InsumoEntity): ResultadoGuardado {
        val limpio = insumo.copy(
            nombre = insumo.nombre.trim(),
            categoria = insumo.categoria?.trim()?.takeIf { it.isNotEmpty() },
            nota = insumo.nota?.trim()?.takeIf { it.isNotEmpty() },
        )
        if (dao.existeNombre(limpio.nombre, limpio.id)) return ResultadoGuardado.NombreRepetido
        return if (limpio.id == 0L) {
            ResultadoGuardado.Guardado(dao.insertar(limpio))
        } else {
            dao.actualizar(limpio)
            ResultadoGuardado.Guardado(limpio.id)
        }
    }

    /**
     * Para «Crear «X»» en el formulario de compra: crea el insumo con la categoría «Otros».
     * Si ya existe uno con ese nombre (por ejemplo, desactivado), lo activa y lo devuelve.
     */
    suspend fun obtenerOCrear(nombre: String): InsumoEntity {
        val limpio = nombre.trim()
        dao.obtenerPorNombre(limpio)?.let { existente ->
            if (existente.activo) return existente
            val activo = existente.copy(activo = true)
            dao.actualizar(activo)
            return activo
        }
        val nuevo = InsumoEntity(nombre = limpio, categoria = CATEGORIA_AL_VUELO)
        return nuevo.copy(id = dao.insertar(nuevo))
    }

    /** Borra el insumo, salvo que tenga compras. */
    suspend fun borrar(id: Long): ResultadoBorrado {
        if (dao.contarCompras(id) > 0) return ResultadoBorrado.TieneHistorial
        val insumo = dao.obtenerPorId(id) ?: return ResultadoBorrado.Borrado
        dao.borrar(insumo)
        return ResultadoBorrado.Borrado
    }

    suspend fun desactivar(id: Long) {
        val insumo = dao.obtenerPorId(id) ?: return
        dao.actualizar(insumo.copy(activo = false))
    }

    companion object {
        const val CATEGORIA_AL_VUELO = "Otros"

        /** Categorías sugeridas (ESPECIFICACION §4.2). */
        val CATEGORIAS_SUGERIDAS = listOf(
            "Verduras y tubérculos", "Carnes", "Abarrotes", "Lácteos y huevos", "Condimentos", "Bebidas", "Otros",
        )
    }
}
