package com.galu.restaurante.feature.platos.data

import android.content.Context
import android.net.Uri
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.domain.Textos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.net.SocketException
import java.net.UnknownHostException
import javax.inject.Inject

sealed interface ResultadoWikipedia<out T> {
    data class Exito<T>(val dato: T) : ResultadoWikipedia<T>
    data object SinInternet : ResultadoWikipedia<Nothing>
    data object SinResultados : ResultadoWikipedia<Nothing>
    data object Desambiguacion : ResultadoWikipedia<Nothing>
    data object ErrorDesconocido : ResultadoWikipedia<Nothing>
}

data class FotoSugerida(val clave: String, val titulo: String, val descripcion: String?, val miniatura: HttpUrl)

data class FotoDescargada(val ruta: String, val extracto: String?)

class FotosInternetRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val api: WikipediaApi,
    private val almacenFotos: AlmacenFotos,
) {
    suspend fun buscar(nombrePlato: String, wikiKey: String? = null): ResultadoWikipedia<List<FotoSugerida>> = resultado {
        val consulta = nombrePlato.trim()
        if (consulta.isEmpty()) return@resultado ResultadoWikipedia.SinResultados

        val fotos = api.buscar(consulta).pages.mapNotNull { pagina ->
            val miniatura = urlMiniatura(pagina.thumbnail?.url)
            if (miniatura == null || esDesambiguacion(pagina.description)) null
            else FotoSugerida(pagina.key, pagina.title, pagina.description, miniatura)
        }.distinctBy { normalizarClave(it.clave) }

        val clave = wikiKey?.takeIf { it.isNotBlank() }
        val destacada = clave?.let { preferida ->
            fotos.firstOrNull { normalizarClave(it.clave) == normalizarClave(preferida) }
                ?: buscarSugerenciaCatalogo(preferida, hayResultados = fotos.isNotEmpty())
        }
        val resultados = if (destacada == null) fotos else {
            listOf(destacada) + fotos.filterNot { normalizarClave(it.clave) == normalizarClave(destacada.clave) }
        }
        // Wikipedia también devuelve coincidencias aproximadas sin relación con el nombre del plato.
        if (destacada == null && resultados.none { coincideConNombre(consulta, it.titulo) }) {
            ResultadoWikipedia.SinResultados
        } else {
            ResultadoWikipedia.Exito(resultados)
        }
    }

    suspend fun descargarFoto(clave: String, platoId: Long? = null): ResultadoWikipedia<FotoDescargada> = resultado {
        val resumen = api.resumen(clave)
        if (resumen.type == "disambiguation") return@resultado ResultadoWikipedia.Desambiguacion
        val miniatura = urlMiniatura(resumen.thumbnail?.source) ?: return@resultado ResultadoWikipedia.SinResultados
        val alta = miniaturaGrande(miniatura)
        val ruta = if (alta == miniatura) procesarImagen(miniatura, platoId) else {
            try {
                procesarImagen(alta, platoId)
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                procesarImagen(miniatura, platoId)
            }
        }
        ResultadoWikipedia.Exito(FotoDescargada(ruta, resumen.extract?.trim()?.takeIf(String::isNotEmpty)))
    }

    suspend fun descartarFoto(ruta: String) = almacenFotos.borrar(ruta)

    private suspend fun buscarSugerenciaCatalogo(clave: String, hayResultados: Boolean): FotoSugerida? {
        val resumen = try {
            api.resumen(clave)
        } catch (cancelado: CancellationException) {
            throw cancelado
        } catch (error: Exception) {
            // Si falla la sugerencia del catálogo, siguen disponibles los resultados de la búsqueda.
            if (!hayResultados && !(error is HttpException && error.code() == 404)) throw error
            return null
        }
        if (resumen.type == "disambiguation" || esDesambiguacion(resumen.description)) return null
        val miniatura = urlMiniatura(resumen.thumbnail?.source) ?: return null
        return FotoSugerida(clave, resumen.title ?: clave.replace('_', ' '), resumen.description, miniatura)
    }

    private suspend fun procesarImagen(url: HttpUrl, platoId: Long?): String {
        var ruta: String? = null
        try {
            return withContext(Dispatchers.IO) {
                val temporal = File.createTempFile("wikipedia-", ".img", context.cacheDir)
                try {
                    api.imagen(url).use { cuerpo ->
                        val tipo = cuerpo.contentType()
                        if (tipo != null && tipo.type != "image") throw IOException("Formato de imagen inválido")
                        if (cuerpo.contentLength() > MAX_BYTES) throw IOException("Imagen demasiado grande")
                        temporal.outputStream().buffered().use { salida ->
                            val entrada = cuerpo.byteStream()
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var total = 0L
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val leidos = entrada.read(buffer)
                                if (leidos == -1) break
                                total += leidos
                                if (total > MAX_BYTES) throw IOException("Imagen demasiado grande")
                                salida.write(buffer, 0, leidos)
                            }
                        }
                    }
                    // Conserva la ruta hasta devolverla para poder borrarla si se cancela la pantalla.
                    withContext(NonCancellable) {
                        almacenFotos.guardarDesdeUri(Uri.fromFile(temporal), platoId).also { ruta = it }
                    }
                } finally {
                    temporal.delete()
                }
            }
        } catch (cancelado: CancellationException) {
            withContext(NonCancellable) { almacenFotos.borrar(ruta) }
            throw cancelado
        }
    }

    private suspend fun <T> resultado(operacion: suspend () -> ResultadoWikipedia<T>): ResultadoWikipedia<T> =
        try {
            operacion()
        } catch (cancelado: CancellationException) {
            throw cancelado
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            when (error) {
                is UnknownHostException, is SocketException -> ResultadoWikipedia.SinInternet
                is HttpException -> if (error.code() == 404) ResultadoWikipedia.SinResultados else ResultadoWikipedia.ErrorDesconocido
                else -> ResultadoWikipedia.ErrorDesconocido
            }
        }

    private companion object {
        const val MAX_BYTES = 12L * 1024 * 1024
    }
}

private fun esDesambiguacion(descripcion: String?): Boolean =
    descripcion?.let(Textos::normalizar)?.contains("desambiguacion") == true

private fun normalizarClave(clave: String): String = clave.replace(' ', '_').lowercase()

private fun coincideConNombre(consulta: String, titulo: String): Boolean {
    val tituloNormalizado = Textos.normalizar(titulo)
    val palabras = Textos.normalizar(consulta).split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
    return if (palabras.isEmpty()) Textos.contiene(titulo, consulta) else palabras.all(tituloNormalizado::contains)
}

internal val dominiosFotosWikipedia = setOf("thumb.wikimedia.org", "upload.wikimedia.org")

internal fun urlMiniatura(valor: String?): HttpUrl? {
    val ruta = valor?.trim() ?: return null
    val url = if (ruta.startsWith("//")) "https:$ruta" else ruta
    return url.toHttpUrlOrNull()?.takeIf { it.isHttps && it.host in dominiosFotosWikipedia }
}

internal fun miniaturaGrande(url: HttpUrl): HttpUrl {
    val ruta = url.encodedPath
    val grande = ruta.replace("/330px-", "/960px-")
    return if (grande == ruta) url else url.newBuilder().encodedPath(grande).build()
}
