package com.galu.restaurante.feature.platos.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

@Serializable
data class WikipediaBusqueda(val pages: List<WikipediaPagina> = emptyList())

@Serializable
data class WikipediaPagina(
    val key: String,
    val title: String,
    val description: String? = null,
    val thumbnail: WikipediaMiniatura? = null,
)

@Serializable
data class WikipediaResumen(
    val type: String? = null,
    val title: String? = null,
    val description: String? = null,
    val extract: String? = null,
    val thumbnail: WikipediaMiniatura? = null,
)

@Serializable
data class WikipediaMiniatura(val url: String? = null, val source: String? = null)

interface WikipediaApi {
    @GET("w/rest.php/v1/search/page")
    suspend fun buscar(@Query("q") consulta: String, @Query("limit") limite: Int = 8): WikipediaBusqueda

    @GET("api/rest_v1/page/summary/{key}")
    suspend fun resumen(@Path("key") clave: String): WikipediaResumen

    @Streaming
    @GET
    suspend fun imagen(@Url url: HttpUrl): ResponseBody
}

internal val jsonWikipedia = Json { ignoreUnknownKeys = true }

internal fun wikipediaApi(cliente: OkHttpClient, base: HttpUrl): WikipediaApi = Retrofit.Builder()
    .baseUrl(base)
    .client(cliente)
    .addConverterFactory(jsonWikipedia.asConverterFactory("application/json".toMediaType()))
    .build()
    .create(WikipediaApi::class.java)
