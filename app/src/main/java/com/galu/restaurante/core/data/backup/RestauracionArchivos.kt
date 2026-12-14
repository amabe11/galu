package com.galu.restaurante.core.data.backup

import android.content.Context
import com.galu.restaurante.core.data.db.AppDatabase
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal class RestauracionArchivos(private val context: Context) {
    private val raiz = File(context.noBackupFilesDir, "restauracion").apply { mkdirs() }
    private val pendiente = File(raiz, "pendiente")
    private val anteriores = File(raiz, "anteriores")
    private val sinOriginal = File(raiz, "sin-original")
    private val aplicando = File(raiz, "aplicando")
    private val aplicado = File(raiz, "aplicado")

    fun preparar(copia: File) {
        check(!pendiente.exists())
        mover(copia, pendiente)
    }

    fun cancelarPreparacion() {
        check(pendiente.deleteRecursively())
    }

    fun bloquear(): RandomAccessFile {
        val archivo = RandomAccessFile(File(raiz, "bloqueo"), "rw")
        try {
            archivo.channel.lock()
            return archivo
        } catch (error: Exception) {
            archivo.close()
            throw error
        }
    }

    fun aplicarPendiente(): Boolean = bloquear().use {
        if (!pendiente.exists() && !aplicando.exists() && !aplicado.exists()) return false
        val destinos = listOf(
            AppDatabase.NOMBRE_ARCHIVO to context.getDatabasePath(AppDatabase.NOMBRE_ARCHIVO),
            "${AppDatabase.NOMBRE_ARCHIVO}-wal" to context.getDatabasePath("${AppDatabase.NOMBRE_ARCHIVO}-wal"),
            "${AppDatabase.NOMBRE_ARCHIVO}-shm" to context.getDatabasePath("${AppDatabase.NOMBRE_ARCHIVO}-shm"),
            "fotos" to File(context.filesDir, "fotos"),
            "datastore" to File(context.filesDir, "datastore"),
        )
        if (aplicado.exists()) {
            limpiar()
            return true
        }
        if (aplicando.exists()) {
            reponer(destinos)
            return false
        }
        check(anteriores.deleteRecursively() && sinOriginal.deleteRecursively())
        try {
            marcar(aplicando)
            destinos.forEach { (nombre, destino) ->
                if (destino.exists()) {
                    mover(destino, File(anteriores, nombre))
                } else {
                    marcar(File(sinOriginal, nombre))
                }
                val origen = File(pendiente, nombre)
                if (origen.exists()) mover(origen, destino)
            }
            marcar(aplicado)
        } catch (error: Exception) {
            if (aplicando.exists()) reponer(destinos) else limpiar()
            throw error
        }
        limpiar()
        true
    }

    private fun reponer(destinos: List<Pair<String, File>>) {
        destinos.forEach { (nombre, destino) ->
            val original = File(anteriores, nombre)
            if (original.exists() || File(sinOriginal, nombre).exists()) {
                if (!destino.deleteRecursively()) throw IOException("No se pudo reponer ${destino.name}")
                if (original.exists()) mover(original, destino)
            }
        }
        limpiar()
    }

    private fun limpiar() {
        // El marcador de éxito se conserva hasta que ya no quede nada que revertir.
        check(pendiente.deleteRecursively())
        check(aplicando.delete() || !aplicando.exists())
        check(anteriores.deleteRecursively())
        check(sinOriginal.deleteRecursively())
        check(aplicado.delete() || !aplicado.exists())
    }

    private fun marcar(archivo: File) {
        archivo.parentFile?.mkdirs()
        archivo.outputStream().use { it.fd.sync() }
    }

    private fun mover(origen: File, destino: File) {
        destino.parentFile?.mkdirs()
        Files.move(origen.toPath(), destino.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }
}
