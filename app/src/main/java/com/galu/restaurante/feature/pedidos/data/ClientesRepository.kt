package com.galu.restaurante.feature.pedidos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Clientes de los pedidos de afuera (ESPECIFICACION §4.2 y §4.4). */
@Singleton
class ClientesRepository @Inject constructor(private val dao: ClienteDao) {

    fun observar(incluirInactivos: Boolean): Flow<List<ClienteEntity>> = dao.observar(incluirInactivos)

    fun observarPorId(id: Long): Flow<ClienteEntity?> = dao.observarPorId(id)

    suspend fun obtener(id: Long): ClienteEntity? = dao.obtenerPorId(id)

    fun deudaDe(clienteId: Long): Flow<Long> = dao.deudaDe(clienteId)

    /** Deuda de cada cliente que debe algo, por id del cliente. */
    fun deudas(): Flow<Map<Long, Long>> =
        dao.deudasPorCliente().map { lista -> lista.associate { it.clienteId to it.totalCentavos } }

    /** Inserta (id 0) o actualiza, con los textos limpios. El nombre no se puede repetir. */
    suspend fun guardar(cliente: ClienteEntity): ResultadoGuardado {
        val limpio = cliente.copy(
            nombre = cliente.nombre.trim(),
            telefono = cliente.telefono.limpio(),
            direccion = cliente.direccion.limpio(),
            referencia = cliente.referencia.limpio(),
            nota = cliente.nota.limpio(),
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
     * Cliente nuevo escrito en el pedido, solo con el nombre. Si ya existe uno con ese nombre
     * (por ejemplo, desactivado), se usa ese y se vuelve a activar.
     */
    suspend fun crearRapido(nombre: String): ClienteEntity {
        val limpio = nombre.trim()
        val existente = dao.obtenerPorNombre(limpio)
        if (existente != null) {
            if (!existente.activo) dao.actualizar(existente.copy(activo = true))
            return existente.copy(activo = true)
        }
        val nuevo = ClienteEntity(nombre = limpio)
        return nuevo.copy(id = dao.insertar(nuevo))
    }

    /** Borra al cliente, salvo que tenga pedidos. */
    suspend fun borrar(id: Long): ResultadoBorrado {
        if (dao.contarPedidos(id) > 0) return ResultadoBorrado.TieneHistorial
        val cliente = dao.obtenerPorId(id) ?: return ResultadoBorrado.Borrado
        dao.borrar(cliente)
        return ResultadoBorrado.Borrado
    }

    suspend fun desactivar(id: Long) {
        val cliente = dao.obtenerPorId(id) ?: return
        dao.actualizar(cliente.copy(activo = false))
    }

    private fun String?.limpio(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
