package com.galu.restaurante.core.data.db

import androidx.room.TypeConverter
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.personal.data.TipoPago
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * Conversores de Room (ESPECIFICACION §4.1):
 * `LocalDate` ↔ epochDay, `LocalTime` ↔ minuto del día, `YearMonth` ↔ "2026-12" y enums ↔ nombre.
 */
class Converters {

    @TypeConverter
    fun fechaALong(fecha: LocalDate?): Long? = fecha?.toEpochDay()

    @TypeConverter
    fun longAFecha(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun horaAInt(hora: LocalTime?): Int? = hora?.let { it.hour * 60 + it.minute }

    @TypeConverter
    fun intAHora(minuto: Int?): LocalTime? = minuto?.let { LocalTime.of(it / 60, it % 60) }

    @TypeConverter
    fun mesATexto(mes: YearMonth?): String? = mes?.toString()

    @TypeConverter
    fun textoAMes(texto: String?): YearMonth? = texto?.let(YearMonth::parse)

    @TypeConverter
    fun tipoUnidadATexto(valor: TipoUnidad?): String? = valor?.name

    @TypeConverter
    fun textoATipoUnidad(texto: String?): TipoUnidad? = texto?.let(TipoUnidad::valueOf)

    @TypeConverter
    fun tipoPagoATexto(valor: TipoPago?): String? = valor?.name

    @TypeConverter
    fun textoATipoPago(texto: String?): TipoPago? = texto?.let(TipoPago::valueOf)

    @TypeConverter
    fun metodoPagoATexto(valor: MetodoPago?): String? = valor?.name

    @TypeConverter
    fun textoAMetodoPago(texto: String?): MetodoPago? = texto?.let(MetodoPago::valueOf)

    @TypeConverter
    fun categoriaGastoATexto(valor: CategoriaGasto?): String? = valor?.name

    @TypeConverter
    fun textoACategoriaGasto(texto: String?): CategoriaGasto? = texto?.let(CategoriaGasto::valueOf)
}
