package com.galu.restaurante.feature.platos.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.test.runTest
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FotosInternetRepositoryTest {
    @get:Rule
    val servidor = MockWebServer()

    private fun repositorio(cliente: OkHttpClient = clienteLocal()): FotosInternetRepository =
        FotosInternetRepository(contexto(), wikipediaApi(cliente, servidor.url("/")), AlmacenFotos(contexto(), relojFijo))

    private fun clienteLocal(): OkHttpClient = OkHttpClient.Builder().addInterceptor { cadena ->
        val solicitud = cadena.request()
        val url = solicitud.url
        val local = servidor.url(url.encodedPath).newBuilder().encodedQuery(url.encodedQuery).build()
        cadena.proceed(solicitud.newBuilder().url(local).build())
    }.build()

    @Test
    fun buscaFiltraYConservaLaClaveDelCatalogo() = runTest {
        servidor.enqueue(json("busqueda"))
        val r = repositorio().buscar("Sopa de maní", "Sopa_de_maní_(Bolivia)") as ResultadoWikipedia.Exito
        assertEquals(listOf("Sopa de maní (Bolivia)"), r.dato.map { it.titulo })
        assertEquals("https", r.dato.single().miniatura.scheme)
        assertEquals("thumb.wikimedia.org", r.dato.single().miniatura.host)
        val pedido = servidor.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("/w/rest.php/v1/search/page", pedido.requestUrl!!.encodedPath)
        assertEquals("Sopa de maní", pedido.requestUrl!!.queryParameter("q"))
        assertEquals("8", pedido.requestUrl!!.queryParameter("limit"))
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun pideElResumenSiLaClaveDelCatalogoNoApareceYLaColocaPrimero() = runTest {
        servidor.enqueue(MockResponse().setBody(
            """{"pages":[{"title":"Otro plato","key":"Otro","thumbnail":{"url":"//upload.wikimedia.org/otra.jpg"}}]}""",
        ))
        servidor.enqueue(json("resumen"))
        val r = repositorio().buscar("Sopa de maní", "Sopa_de_maní_(Bolivia)") as ResultadoWikipedia.Exito
        assertEquals(listOf("Sopa de maní (Bolivia)", "Otro plato"), r.dato.map { it.titulo })
        assertEquals(2, servidor.requestCount)
    }

    @Test
    fun descargaVersionGrandeYGuardaUnJpegLocal() = runTest {
        servidor.enqueue(json("resumen"))
        servidor.enqueue(imagen())
        val repo = repositorio()
        val r = repo.descargarFoto("Sopa_de_maní_(Bolivia)", 4) as ResultadoWikipedia.Exito
        val foto = File(r.dato.ruta)
        try {
            assertEquals("La sopa de maní es un plato boliviano.", r.dato.extracto)
            assertTrue(foto.isFile)
            assertEquals(1024, BitmapFactory.decodeFile(foto.path).width)
            assertTrue(servidor.takeRequest(2, TimeUnit.SECONDS)!!.path!!.contains("man%C3%AD"))
            assertEquals("/thumb/sopa.jpg/960px-sopa.jpg", servidor.takeRequest(2, TimeUnit.SECONDS)!!.path)
        } finally {
            repo.descartarFoto(r.dato.ruta)
        }
    }

    @Test
    fun siLaVersionGrandeDa404UsaLaMiniaturaOriginal() = runTest {
        servidor.enqueue(json("resumen"))
        servidor.enqueue(MockResponse().setResponseCode(404))
        servidor.enqueue(imagen())
        val repo = repositorio()
        val r = repo.descargarFoto("Sopa_de_maní_(Bolivia)") as ResultadoWikipedia.Exito
        try {
            assertTrue(File(r.dato.ruta).isFile)
            servidor.takeRequest(2, TimeUnit.SECONDS)
            assertEquals("/thumb/sopa.jpg/960px-sopa.jpg", servidor.takeRequest(2, TimeUnit.SECONDS)!!.path)
            assertEquals("/thumb/sopa.jpg/330px-sopa.jpg", servidor.takeRequest(2, TimeUnit.SECONDS)!!.path)
        } finally {
            repo.descartarFoto(r.dato.ruta)
        }
    }

    @Test
    fun distingueSinConexionSinResultadosYDesambiguacion() = runTest {
        val sinConexion = OkHttpClient.Builder().proxy(java.net.Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> = throw UnknownHostException(hostname)
            })
            .addInterceptor { cadena ->
                val solicitud = cadena.request()
                cadena.proceed(solicitud.newBuilder().url(solicitud.url.newBuilder().host("sin-conexion.invalid").build()).build())
            }.build()
        assertEquals(ResultadoWikipedia.SinInternet, repositorio(sinConexion).buscar("Silpancho"))
        servidor.enqueue(MockResponse().setBody(
            """{"pages":[{"key":"Triptolemo","title":"Triptólemo","thumbnail":{"url":"//thumb.wikimedia.org/grecia.jpg"}}]}""",
        ))
        assertEquals(ResultadoWikipedia.SinResultados, repositorio().buscar("Plato raro 123"))
        servidor.enqueue(json("desambiguacion"))
        assertEquals(ResultadoWikipedia.Desambiguacion, repositorio().descargarFoto("Sopa_de_maní"))
    }

    private fun json(nombre: String) = MockResponse().setHeader("Content-Type", "application/json")
        .setBody(ejemploWikipedia(nombre))

    private fun imagen(): MockResponse {
        val bitmap = Bitmap.createBitmap(1500, 800, Bitmap.Config.ARGB_8888)
        val bytes = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, bytes)
        bitmap.recycle()
        return MockResponse().setHeader("Content-Type", "image/jpeg").setBody(Buffer().write(bytes.toByteArray()))
    }
}
