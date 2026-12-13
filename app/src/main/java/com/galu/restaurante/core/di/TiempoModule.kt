package com.galu.restaurante.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/** Provee el reloj de la app. Toda la lógica obtiene «hoy» y «ahora» de aquí. */
@Module
@InstallIn(SingletonComponent::class)
object TiempoModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
