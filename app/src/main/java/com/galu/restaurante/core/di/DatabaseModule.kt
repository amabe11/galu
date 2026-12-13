package com.galu.restaurante.core.di

import android.content.Context
import androidx.room.Room
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.db.SeedDatos
import com.galu.restaurante.feature.finanzas.data.CierreDiarioDao
import com.galu.restaurante.feature.finanzas.data.GastoOtroDao
import com.galu.restaurante.feature.insumos.data.CompraInsumoDao
import com.galu.restaurante.feature.insumos.data.InsumoDao
import com.galu.restaurante.feature.insumos.data.UnidadMedidaDao
import com.galu.restaurante.feature.pedidos.data.ClienteDao
import com.galu.restaurante.feature.pedidos.data.PedidoExternoDao
import com.galu.restaurante.feature.pedidos.data.PedidoItemDao
import com.galu.restaurante.feature.personal.data.AsistenciaDao
import com.galu.restaurante.feature.personal.data.EmpleadoDao
import com.galu.restaurante.feature.personal.data.PagoEmpleadoDao
import com.galu.restaurante.feature.platos.data.PlatoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NOMBRE_ARCHIVO)
            .addCallback(SeedDatos)
            // Permitido solo hasta la Fase 9 (CLAUDE.md §6): todavía no hay datos reales.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun providePlatoDao(db: AppDatabase): PlatoDao = db.platoDao()
    @Provides fun provideUnidadMedidaDao(db: AppDatabase): UnidadMedidaDao = db.unidadMedidaDao()
    @Provides fun provideInsumoDao(db: AppDatabase): InsumoDao = db.insumoDao()
    @Provides fun provideCompraInsumoDao(db: AppDatabase): CompraInsumoDao = db.compraInsumoDao()
    @Provides fun provideEmpleadoDao(db: AppDatabase): EmpleadoDao = db.empleadoDao()
    @Provides fun provideAsistenciaDao(db: AppDatabase): AsistenciaDao = db.asistenciaDao()
    @Provides fun providePagoEmpleadoDao(db: AppDatabase): PagoEmpleadoDao = db.pagoEmpleadoDao()
    @Provides fun provideClienteDao(db: AppDatabase): ClienteDao = db.clienteDao()
    @Provides fun providePedidoExternoDao(db: AppDatabase): PedidoExternoDao = db.pedidoExternoDao()
    @Provides fun providePedidoItemDao(db: AppDatabase): PedidoItemDao = db.pedidoItemDao()
    @Provides fun provideCierreDiarioDao(db: AppDatabase): CierreDiarioDao = db.cierreDiarioDao()
    @Provides fun provideGastoOtroDao(db: AppDatabase): GastoOtroDao = db.gastoOtroDao()
}
