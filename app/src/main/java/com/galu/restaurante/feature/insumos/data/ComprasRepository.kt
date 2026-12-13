package com.galu.restaurante.feature.insumos.data

import android.database.sqlite.SQLiteConstraintException
import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.domain.Textos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Compras de insumos (ESPECIFICACION §4.2 y §5.4). Los precios se calculan con `Unidades`. */
@Singleton
class ComprasRepository @Inject constructor(
    private val dao: CompraInsumoDao,
    private val clock: Clock,
) {
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CompraDetalle>> = dao.observarEntre(desde, hasta)

    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>> = dao.totalPorDiaEntre(desde, hasta)

    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long> = dao.totalEntre(desde, hasta)

    fun historialDe(insumoId: Long): Flow<List<CompraDetalle>> = dao.historialDe(insumoId)

    suspend fun ultimaCompraDe(insumoId: Long, excluirId: Long = 0): CompraDetalle? = dao.ultimaCompraDe(insumoId, excluirId)

    /** Proveedores usados antes, sin repetir aunque cambien mayúsculas o tildes. */
    fun proveedores(): Flow<List<String>> = dao.proveedores().map { lista -> lista.distinctBy(Textos::normalizar) }

    suspend fun obtener(id: Long): CompraInsumoEntity? = dao.obtenerPorId(id)

    /** Inserta (id 0) o actualiza la compra, con los textos limpios y las fechas de registro. */
    suspend fun guardar(compra: CompraInsumoEntity): Long {
        val ahora = clock.millis()
        val limpia = compra.copy(
            proveedor = compra.proveedor?.trim()?.takeIf { it.isNotEmpty() },
            nota = compra.nota?.trim()?.takeIf { it.isNotEmpty() },
            actualizadoEn = ahora,
        )
        return if (limpia.id == 0L) {
            dao.insertar(limpia.copy(creadoEn = ahora))
        } else {
            val anterior = dao.obtenerPorId(limpia.id)
            dao.actualizar(limpia.copy(creadoEn = anterior?.creadoEn ?: ahora))
            limpia.id
        }
    }

    /** Borra la compra y la devuelve, para poder deshacer. */
    suspend fun borrar(id: Long): CompraInsumoEntity? {
        val compra = dao.obtenerPorId(id) ?: return null
        dao.borrar(compra)
        return compra
    }

    /**
     * «Deshacer»: vuelve a insertar la compra borrada con el mismo id. Devuelve `false` si ya no
     * se puede (por ejemplo, si mientras tanto se borró su insumo).
     */
    suspend fun restaurar(compra: CompraInsumoEntity): Boolean = try {
        dao.insertar(compra)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }
}
