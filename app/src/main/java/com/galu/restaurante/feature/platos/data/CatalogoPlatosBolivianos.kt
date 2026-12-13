package com.galu.restaurante.feature.platos.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Plato sugerido del catálogo boliviano. [wiki] es la clave del artículo en es.wikipedia. */
@Serializable
data class PlatoCatalogo(
    val nombre: String,
    val categoria: String,
    val wiki: String? = null,
)

/**
 * Lee el catálogo de platos bolivianos de `assets/platos_bolivianos.json` (ESPECIFICACION §6.3).
 * No se guarda en la base de datos: solo sirve de sugerencia en el primer uso de Platos.
 */
@Singleton
class CatalogoPlatosBolivianos @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun cargar(): List<PlatoCatalogo> = withContext(Dispatchers.IO) {
        val texto = context.assets.open(ARCHIVO).bufferedReader().use { it.readText() }
        Json.decodeFromString<List<PlatoCatalogo>>(texto)
    }

    private companion object {
        const val ARCHIVO = "platos_bolivianos.json"
    }
}
