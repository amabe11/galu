package com.galu.restaurante.core.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.galu.restaurante.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Fotos de los platos (CLAUDE.md §7): se copian a `filesDir/fotos/`, con la orientación
 * corregida, el lado mayor en 1024 px o menos y en JPEG al 80 %.
 */
@Singleton
class AlmacenFotos @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val carpetaFotos: File get() = File(context.filesDir, CARPETA_FOTOS)
    private val carpetaCamara: File get() = File(context.cacheDir, CARPETA_CAMARA)

    /**
     * Copia la imagen de [uri] a `filesDir/fotos/plato_<id>_<timestamp>.jpg` y devuelve la ruta.
     * Si el plato todavía no tiene id, el nombre usa «nuevo» (ver [asignarAPlato]).
     */
    suspend fun guardarDesdeUri(uri: Uri, platoId: Long?): String = withContext(Dispatchers.IO) {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        abrir(uri).use { BitmapFactory.decodeStream(it, null, limites) }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) throw IOException("No es una imagen: $uri")

        val opciones = BitmapFactory.Options().apply {
            inSampleSize = calcularMuestreo(limites.outWidth, limites.outHeight, LADO_MAXIMO)
        }
        val original = abrir(uri).use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: throw IOException("No se pudo leer la imagen: $uri")
        val orientada = corregirOrientacion(original, leerExif(uri))
        val tamano = calcularTamano(orientada.width, orientada.height, LADO_MAXIMO)
        val final = if (tamano.ancho != orientada.width || tamano.alto != orientada.height) {
            Bitmap.createScaledBitmap(orientada, tamano.ancho, tamano.alto, true)
        } else {
            orientada
        }

        try {
            carpetaFotos.mkdirs()
            val archivo = generateSequence(clock.millis()) { it + 1 }
                .map { File(carpetaFotos, "plato_${platoId ?: NUEVO}_$it.jpg") }
                .first { it.createNewFile() }
            try {
                archivo.outputStream().use {
                    if (!final.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, it)) throw IOException("No se pudo guardar la foto")
                }
                archivo.absolutePath
            } catch (error: Exception) {
                archivo.delete()
                throw error
            }
        } finally {
            setOf(original, orientada, final).forEach(Bitmap::recycle)
        }
    }

    /** Renombra la foto de un plato recién creado para que lleve su id. Devuelve la ruta nueva. */
    suspend fun asignarAPlato(ruta: String, platoId: Long): String = withContext(Dispatchers.IO) {
        val archivo = File(ruta)
        val prefijo = "plato_${NUEVO}_"
        if (!esFotoPropia(archivo) || !archivo.name.startsWith(prefijo)) return@withContext ruta
        val destino = File(archivo.parentFile, "plato_${platoId}_" + archivo.name.removePrefix(prefijo))
        if (archivo.renameTo(destino)) destino.absolutePath else ruta
    }

    /** Borra una foto guardada por la app. Ignora rutas nulas o fuera de `filesDir/fotos/`. */
    suspend fun borrar(ruta: String?) {
        if (ruta == null) return
        withContext(Dispatchers.IO) {
            val archivo = File(ruta)
            if (esFotoPropia(archivo)) archivo.delete()
        }
    }

    /** Crea un archivo vacío en `cacheDir/camara/` y devuelve su `content://` para `TakePicture`. */
    suspend fun crearUriTemporal(): Uri = withContext(Dispatchers.IO) {
        carpetaCamara.mkdirs()
        val archivo = File.createTempFile("camara_", ".jpg", carpetaCamara)
        FileProvider.getUriForFile(context, AUTORIDAD, archivo)
    }

    /** Borra todas las fotos de los platos y los temporales de la cámara («Borrar todos los datos»). */
    suspend fun borrarTodas() {
        withContext(Dispatchers.IO) { carpetaFotos.listFiles()?.forEach(File::delete) }
        borrarTemporales()
    }

    /** Borra los archivos temporales de la cámara. */
    suspend fun borrarTemporales() {
        withContext(Dispatchers.IO) { carpetaCamara.listFiles()?.forEach(File::delete) }
    }

    private fun abrir(uri: Uri) =
        context.contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir: $uri")

    private fun leerExif(uri: Uri): ExifInterface? =
        runCatching { abrir(uri).use { ExifInterface(it) } }.getOrNull()

    private fun esFotoPropia(archivo: File): Boolean =
        archivo.canonicalFile.parentFile == carpetaFotos.canonicalFile

    /** Aplica la orientación EXIF: primero el espejo (si lo hay) y después la rotación. */
    private fun corregirOrientacion(bitmap: Bitmap, exif: ExifInterface?): Bitmap {
        if (exif == null) return bitmap
        val grados = exif.rotationDegrees
        val espejo = exif.isFlipped
        if (grados == 0 && !espejo) return bitmap
        val matriz = Matrix().apply {
            if (espejo) postScale(-1f, 1f)
            postRotate(grados.toFloat())
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
    }

    /** Ancho y alto de una imagen, en píxeles. */
    data class Tamano(val ancho: Int, val alto: Int)

    companion object {
        const val LADO_MAXIMO = 1024
        private const val CALIDAD_JPEG = 80
        private const val CARPETA_FOTOS = "fotos"
        private const val CARPETA_CAMARA = "camara"
        private const val NUEVO = "nuevo"
        private const val AUTORIDAD = BuildConfig.APPLICATION_ID + ".fileprovider"

        /**
         * Tamaño final para que el lado mayor no pase de [maximo], manteniendo la proporción.
         * Las imágenes más chicas quedan igual. Ejemplo: 3000×2000 → 1024×683.
         */
        fun calcularTamano(ancho: Int, alto: Int, maximo: Int): Tamano {
            val mayor = maxOf(ancho, alto)
            if (mayor <= maximo) return Tamano(ancho, alto)
            val escala = maximo.toDouble() / mayor
            return Tamano(
                ancho = (ancho * escala).roundToInt().coerceAtLeast(1),
                alto = (alto * escala).roundToInt().coerceAtLeast(1),
            )
        }

        /** Mayor potencia de 2 que deja el lado mayor en [maximo] o más, para leer menos píxeles. */
        fun calcularMuestreo(ancho: Int, alto: Int, maximo: Int): Int {
            val mayor = maxOf(ancho, alto)
            var muestreo = 1
            while (mayor / (muestreo * 2) >= maximo) muestreo *= 2
            return muestreo
        }
    }
}
