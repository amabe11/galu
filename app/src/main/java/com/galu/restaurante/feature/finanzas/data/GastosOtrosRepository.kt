package com.galu.restaurante.feature.finanzas.data

import android.database.sqlite.SQLiteConstraintException
import com.galu.restaurante.core.data.TotalPorDia
import com.galu.restaurante.core.domain.Textos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Otros gastos: gas, servicios, alquiler, etc. (ESPECIFICACION §4.2 y §5.10). */
@Singleton
class GastosOtrosRepository @Inject constructor(
    private val dao: GastoOtroDao,
    private val clock: Clock,
) {
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<GastoOtroEntity>> = dao.observarEntre(desde, hasta)

    fun totalPorDiaEntre(desde: LocalDate, hasta: LocalDate): Flow<List<TotalPorDia>> = dao.totalPorDiaEntre(desde, hasta)

    fun totalEntre(desde: LocalDate, hasta: LocalDate): Flow<Long> = dao.totalEntre(desde, hasta)

    /** Descripciones usadas antes, sin repetir aunque cambien mayúsculas o tildes. */
    fun descripciones(): Flow<List<String>> = dao.descripciones().map { lista -> lista.distinctBy(Textos::normalizar) }

    suspend fun obtener(id: Long): GastoOtroEntity? = dao.obtenerPorId(id)

    /** Inserta (id 0) o actualiza el gasto, con los textos limpios. */
    suspend fun guardar(gasto: GastoOtroEntity): Long {
        val limpio = gasto.copy(
            descripcion = gasto.descripcion.trim(),
            nota = gasto.nota?.trim()?.takeIf { it.isNotEmpty() },
        )
        require(limpio.descripcion.isNotEmpty()) { "La descripción es obligatoria" }
        require(limpio.montoCentavos > 0) { "El monto tiene que ser mayor que 0" }
        require(!limpio.fecha.isAfter(LocalDate.now(clock))) { "El gasto no puede tener fecha futura" }
        return if (limpio.id == 0L) {
            dao.insertar(limpio)
        } else {
            dao.actualizar(limpio)
            limpio.id
        }
    }

    /** Borra el gasto y lo devuelve, para poder deshacer. */
    suspend fun borrar(id: Long): GastoOtroEntity? {
        val gasto = dao.obtenerPorId(id) ?: return null
        dao.borrar(gasto)
        return gasto
    }

    /** «Deshacer»: vuelve a insertar el gasto con el mismo id. */
    suspend fun restaurar(gasto: GastoOtroEntity): Boolean = try {
        dao.insertar(gasto)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }
}
