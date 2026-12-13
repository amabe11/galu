package com.galu.restaurante.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Alcance de corrutinas que vive mientras vive la app. Sirve para trabajos cortos que deben
 * terminar aunque se cierre la pantalla que los pidió (por ejemplo, borrar una foto que no se usó).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlcanceApp

@Module
@InstallIn(SingletonComponent::class)
object AlcanceAppModule {
    @Provides
    @Singleton
    @AlcanceApp
    fun provideAlcanceApp(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
