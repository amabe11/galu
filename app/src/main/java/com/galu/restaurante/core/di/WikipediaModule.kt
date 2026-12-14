package com.galu.restaurante.core.di

import com.galu.restaurante.feature.platos.data.WikipediaApi
import com.galu.restaurante.feature.platos.data.dominiosFotosWikipedia
import com.galu.restaurante.feature.platos.data.wikipediaApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WikipediaModule {

    @Provides
    @Singleton
    fun clienteWikipedia(): OkHttpClient = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .addNetworkInterceptor { cadena ->
            val solicitud = cadena.request()
            if (!solicitud.url.isHttps || solicitud.url.host !in DOMINIOS) {
                throw IOException("Destino fuera de Wikimedia")
            }
            cadena.proceed(solicitud.newBuilder().header("User-Agent", AGENTE).build())
        }
        .build()

    @Provides
    @Singleton
    fun apiWikipedia(cliente: OkHttpClient): WikipediaApi = wikipediaApi(cliente, "https://es.wikipedia.org/".toHttpUrl())

    private val DOMINIOS = dominiosFotosWikipedia + "es.wikipedia.org"
    internal const val AGENTE = "GaluRestaurante/1.0 (app Android de uso interno)"
}
