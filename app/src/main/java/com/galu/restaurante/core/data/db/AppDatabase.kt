package com.galu.restaurante.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.galu.restaurante.core.data.backup.EstadoRespaldoDao
import com.galu.restaurante.feature.finanzas.data.CierreDiarioDao
import com.galu.restaurante.feature.finanzas.data.CierreDiarioEntity
import com.galu.restaurante.feature.finanzas.data.GastoOtroDao
import com.galu.restaurante.feature.finanzas.data.GastoOtroEntity
import com.galu.restaurante.feature.insumos.data.CompraInsumoDao
import com.galu.restaurante.feature.insumos.data.CompraInsumoEntity
import com.galu.restaurante.feature.insumos.data.InsumoDao
import com.galu.restaurante.feature.insumos.data.InsumoEntity
import com.galu.restaurante.feature.insumos.data.UnidadMedidaDao
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity
import com.galu.restaurante.feature.pedidos.data.ClienteDao
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.PedidoDao
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import com.galu.restaurante.feature.personal.data.AsistenciaDao
import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.EmpleadoDao
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.PagoEmpleadoDao
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.platos.data.PlatoDao
import com.galu.restaurante.feature.platos.data.PlatoEntity

/** Base de datos local de la app (ESPECIFICACION §4). */
@Database(
    entities = [
        PlatoEntity::class,
        UnidadMedidaEntity::class,
        InsumoEntity::class,
        CompraInsumoEntity::class,
        EmpleadoEntity::class,
        AsistenciaEntity::class,
        PagoEmpleadoEntity::class,
        ClienteEntity::class,
        PedidoExternoEntity::class,
        PedidoItemEntity::class,
        CierreDiarioEntity::class,
        GastoOtroEntity::class,
    ],
    version = AppDatabase.VERSION_ESQUEMA,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun platoDao(): PlatoDao
    abstract fun unidadMedidaDao(): UnidadMedidaDao
    abstract fun insumoDao(): InsumoDao
    abstract fun compraInsumoDao(): CompraInsumoDao
    abstract fun empleadoDao(): EmpleadoDao
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun pagoEmpleadoDao(): PagoEmpleadoDao
    abstract fun clienteDao(): ClienteDao
    abstract fun pedidoDao(): PedidoDao
    abstract fun cierreDiarioDao(): CierreDiarioDao
    abstract fun gastoOtroDao(): GastoOtroDao
    abstract fun estadoRespaldoDao(): EstadoRespaldoDao

    companion object {
        const val VERSION_ESQUEMA = 1
        const val NOMBRE_ARCHIVO = "galu.db"
    }
}
