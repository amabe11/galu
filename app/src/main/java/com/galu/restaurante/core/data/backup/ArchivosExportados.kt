package com.galu.restaurante.core.data.backup

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.galu.restaurante.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

class ArchivosExportados @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun guardar(destino: Uri, escribir: (OutputStream) -> Unit) {
        val salida = context.contentResolver.openOutputStream(destino, "wt")
            ?: throw IOException("No se pudo abrir el destino")
        salida.use(escribir)
    }

    fun compartir(nombre: String, escribir: (OutputStream) -> Unit): Uri {
        val carpeta = File(context.cacheDir, "exportes").apply { mkdirs() }
        carpeta.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - RETENCION }
            ?.forEach { it.deleteRecursively() }
        val temporal = java.nio.file.Files.createTempDirectory(carpeta.toPath(), "galu-").toFile()
        val archivo = File(temporal, nombre)
        return try {
            archivo.outputStream().use(escribir)
            FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", archivo)
        } catch (error: Exception) {
            temporal.deleteRecursively()
            throw error
        }
    }

    private companion object {
        const val RETENCION = 24 * 60 * 60 * 1000L
    }
}
