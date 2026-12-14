package com.galu.restaurante.feature.finanzas.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Cierres del día: su monto son los ingresos del día (ESPECIFICACION §5.5). */
@Singleton
class CierresRepository @Inject constructor(
    private val dao: CierreDiarioDao,
    private val clock: Clock,
) {
    fun observarEntre(desde: LocalDate, hasta: LocalDate): Flow<List<CierreDiarioEntity>> = dao.observarEntre(desde, hasta)

    fun observarPorFecha(fecha: LocalDate): Flow<CierreDiarioEntity?> = dao.observarPorFecha(fecha)

    suspend fun obtenerPorFecha(fecha: LocalDate): CierreDiarioEntity? = dao.obtenerPorFecha(fecha)

    /**
     * Guarda el cierre de [fecha]. Con [id] se edita ese cierre (y puede cambiar de fecha, siempre
     * que el nuevo día no tenga otro); sin id, se guarda como el cierre de ese día.
     */
    suspend fun guardar(id: Long?, fecha: LocalDate, montoCentavos: Long, nota: String?): Long {
        require(montoCentavos >= 0) { "El cierre no puede ser negativo" }
        require(!fecha.isAfter(LocalDate.now(clock))) { "El cierre no puede tener fecha futura" }
        val ahora = clock.millis()
        val notaLimpia = nota?.trim()?.takeIf { it.isNotEmpty() }
        val anterior = id?.let { dao.obtenerPorId(it) }
        val otroDelDia = dao.obtenerPorFecha(fecha)
        return if (anterior != null && (otroDelDia == null || otroDelDia.id == anterior.id)) {
            dao.actualizar(anterior.copy(fecha = fecha, montoTotalCentavos = montoCentavos, nota = notaLimpia, actualizadoEn = ahora))
            anterior.id
        } else {
            dao.insertarOActualizar(
                CierreDiarioEntity(
                    fecha = fecha,
                    montoTotalCentavos = montoCentavos,
                    nota = notaLimpia,
                    creadoEn = ahora,
                    actualizadoEn = ahora,
                ),
            )
        }
    }

    /** Borra el cierre y lo devuelve, para poder deshacer. */
    suspend fun borrar(id: Long): CierreDiarioEntity? {
        val cierre = dao.obtenerPorId(id) ?: return null
        dao.borrar(cierre)
        return cierre
    }

    /**
     * «Deshacer»: vuelve a insertar el cierre con el mismo id. Devuelve `false` si mientras tanto
     * se registró otro cierre para ese día.
     */
    suspend fun restaurar(cierre: CierreDiarioEntity): Boolean = try {
        dao.insertar(cierre)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }
}
