package com.galu.restaurante.feature.platos.data

import android.net.Uri
import androidx.room.withTransaction
import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** Plato nuevo que se crea desde el catálogo. Precio 0 = «Sin precio». */
data class PlatoNuevo(val nombre: String, val categoria: String, val precioCentavos: Long)

/** Platos del menú, con sus fotos (ESPECIFICACION §4.2 y §4.4). */
@Singleton
class PlatosRepository @Inject constructor(
    private val db: AppDatabase,
    private val dao: PlatoDao,
    private val almacenFotos: AlmacenFotos,
    private val clock: Clock,
) {
    fun observar(incluirInactivos: Boolean): Flow<List<PlatoEntity>> = dao.observar(incluirInactivos)

    fun observarPorId(id: Long): Flow<PlatoEntity?> = dao.observarPorId(id)

    fun categorias(): Flow<List<String>> = dao.categorias()

    suspend fun buscar(texto: String): List<PlatoEntity> = dao.buscar(texto.trim())

    /**
     * Inserta (id 0) o actualiza el plato. Limpia los textos, pone las fechas y revisa que el
     * nombre no se repita. Si la foto cambió, borra el archivo de la foto anterior.
     */
    suspend fun guardar(plato: PlatoEntity): ResultadoGuardado {
        val limpio = plato.copy(
            nombre = plato.nombre.trim(),
            categoria = plato.categoria.trim(),
            descripcion = plato.descripcion?.trim()?.takeIf { it.isNotEmpty() },
        )
        if (dao.existeNombre(limpio.nombre, limpio.id)) return ResultadoGuardado.NombreRepetido
        val ahora = clock.millis()

        if (limpio.id == 0L) {
            val id = dao.insertar(limpio.copy(creadoEn = ahora, actualizadoEn = ahora))
            limpio.fotoRuta?.let { ruta ->
                val rutaFinal = almacenFotos.asignarAPlato(ruta, id)
                if (rutaFinal != ruta) {
                    dao.actualizar(limpio.copy(id = id, fotoRuta = rutaFinal, creadoEn = ahora, actualizadoEn = ahora))
                }
            }
            return ResultadoGuardado.Guardado(id)
        }

        val anterior = dao.obtenerPorId(limpio.id)
        dao.actualizar(limpio.copy(creadoEn = anterior?.creadoEn ?: ahora, actualizadoEn = ahora))
        if (anterior?.fotoRuta != null && anterior.fotoRuta != limpio.fotoRuta) {
            almacenFotos.borrar(anterior.fotoRuta)
        }
        return ResultadoGuardado.Guardado(limpio.id)
    }

    /** Procesa y copia una foto elegida. No toca la base: la foto se asigna al guardar. */
    suspend fun cambiarFoto(uri: Uri, platoId: Long?): String = almacenFotos.guardarDesdeUri(uri, platoId)

    /** Borra una foto que se procesó pero no se llegó a guardar. */
    suspend fun descartarFoto(ruta: String) = almacenFotos.borrar(ruta)

    /** `content://` temporal para que la cámara guarde la foto. */
    fun crearUriCamara(): Uri = almacenFotos.crearUriTemporal()

    suspend fun borrarTemporalesCamara() = almacenFotos.borrarTemporales()

    /** Borra el plato y su foto, salvo que esté en algún pedido. */
    suspend fun borrar(id: Long): ResultadoBorrado {
        if (dao.contarUsosEnPedidos(id) > 0) return ResultadoBorrado.TieneHistorial
        val plato = dao.obtenerPorId(id) ?: return ResultadoBorrado.Borrado
        dao.borrar(plato)
        almacenFotos.borrar(plato.fotoRuta)
        return ResultadoBorrado.Borrado
    }

    suspend fun desactivar(id: Long) = cambiarActivo(id, activo = false)

    suspend fun activar(id: Long) = cambiarActivo(id, activo = true)

    private suspend fun cambiarActivo(id: Long, activo: Boolean) {
        val plato = dao.obtenerPorId(id) ?: return
        dao.actualizar(plato.copy(activo = activo, actualizadoEn = clock.millis()))
    }

    /**
     * Crea los platos elegidos en el primer uso, en una sola transacción. Salta los nombres que
     * ya existen. Devuelve cuántos se crearon.
     */
    suspend fun crearDesdeCatalogo(platos: List<PlatoNuevo>): Int = db.withTransaction {
        val ahora = clock.millis()
        platos.count { nuevo ->
            val nombre = nuevo.nombre.trim()
            if (dao.existeNombre(nombre, excluirId = 0)) {
                false
            } else {
                dao.insertar(
                    PlatoEntity(
                        nombre = nombre,
                        categoria = nuevo.categoria.trim(),
                        precioCentavos = nuevo.precioCentavos,
                        creadoEn = ahora,
                        actualizadoEn = ahora,
                    ),
                )
                true
            }
        }
    }
}
