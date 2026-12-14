package com.galu.restaurante.core.data.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Process
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.galu.restaurante.BuildConfig
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.prefs.AjustesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.time.Clock
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.Callable
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class InfoRespaldo(
    val app: String,
    val versionEsquema: Int,
    val versionApp: String,
    val creado: String,
    val conteos: Map<String, Long>,
)

@Singleton
class GestorRespaldo @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val ajustes: AjustesRepository,
    private val archivos: ArchivosExportados,
    private val clock: Clock,
) {
    private val operaciones = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    private var bloqueoReinicio: RandomAccessFile? = null

    fun nombreRespaldo(): String = "galu-respaldo-${LocalDate.now(clock)}.zip"

    suspend fun crearRespaldo(destino: Uri) = respaldar { escribir -> archivos.guardar(destino, escribir) }

    suspend fun crearRespaldoParaCompartir(): Uri =
        respaldar { escribir -> archivos.compartir(nombreRespaldo(), escribir) }

    private suspend fun <T> respaldar(entregar: ((OutputStream) -> Unit) -> T): T =
        withContext(Dispatchers.IO) {
            operaciones.withLock {
                val momento = clock.instant()
                val copia = Files.createTempDirectory(context.cacheDir.toPath(), "respaldo-").toFile()
                try {
                    val sqlite = db.openHelper.writableDatabase
                    sqlite.query("PRAGMA wal_checkpoint(FULL)").use {
                        if (!it.moveToFirst() || it.getInt(0) != 0) throw IOException("La base de datos está ocupada")
                    }
                    val conteos = db.runInTransaction(Callable {
                        val conteosActuales = contar(sqlite)
                        val base = File(checkNotNull(sqlite.path))
                        for (nombre in ARCHIVOS_BD) {
                            File(base.parentFile, nombre).takeIf(File::isFile)?.copyTo(File(copia, nombre))
                        }
                        copiarFotos(sqlite, copia)
                        conteosActuales
                    })
                    val preferencias = File(context.filesDir, "datastore/$PREFERENCIAS")
                    val preferenciasCopia = File(copia, "datastore/$PREFERENCIAS")
                    if (preferencias.isFile) preferencias.copyTo(preferenciasCopia)
                    conPreferencias(preferenciasCopia) { AjustesRepository(it).guardarUltimoRespaldoMillis(momento.toEpochMilli()) }
                    val info = InfoRespaldo(
                        "galu",
                        AppDatabase.VERSION_ESQUEMA,
                        BuildConfig.VERSION_NAME,
                        LocalDateTime.ofInstant(momento, clock.zone).toString(),
                        conteos,
                    )
                    File(copia, MANIFIESTO).writeText(json.encodeToString(info))
                    val resultado = entregar { salida -> escribirZip(copia, salida) }
                    ajustes.guardarUltimoRespaldoMillis(momento.toEpochMilli())
                    resultado
                } finally {
                    copia.deleteRecursively()
                }
            }
        }

    suspend fun leerInfo(origen: Uri): InfoRespaldo? = withContext(Dispatchers.IO) {
        try {
            abrirZip(origen).use { zip ->
                var total = 0L
                repeat(MAX_ENTRADAS) {
                    val entrada = zip.nextEntry ?: return@use null
                    validarNombre(entrada)
                    if (entrada.name == MANIFIESTO) {
                        val bytes = ByteArrayOutputStream()
                        leerEntrada(zip, bytes, MAX_MANIFIESTO.toLong())
                        return@use leerManifiesto(bytes.toByteArray())
                    }
                    total += leerEntrada(zip, null, MAX_TOTAL - total)
                }
                null
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: DateTimeException) {
            null
        }
    }

    suspend fun restaurar(origen: Uri, confirmado: InfoRespaldo) = withContext(Dispatchers.IO) {
        operaciones.withLock {
            val restauracion = RestauracionArchivos(context)
            val copia = Files.createTempDirectory(context.noBackupFilesDir.toPath(), "restaurar-").toFile()
            try {
                validarCopia(origen, confirmado, copia)
                withContext(NonCancellable) {
                    val bloqueo = restauracion.bloquear()
                    try {
                        restauracion.preparar(copia)
                        try {
                            db.close()
                            withContext(Dispatchers.Main) {
                                context.startActivity(Intent(context, ReinicioRespaldoActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    putExtra(ReinicioRespaldoActivity.PROCESO_ANTERIOR, Process.myPid())
                                })
                            }
                        } catch (error: Exception) {
                            restauracion.cancelarPreparacion()
                            throw error
                        }
                        // Android libera el bloqueo cuando la actividad de reinicio termina este proceso.
                        bloqueoReinicio = bloqueo
                    } catch (error: Exception) {
                        bloqueo.close()
                        throw error
                    }
                }
            } finally {
                copia.deleteRecursively()
            }
        }
    }

    internal suspend fun validarCopia(origen: Uri, confirmado: InfoRespaldo, copia: File): Unit =
        withContext(Dispatchers.IO) {
            extraer(origen, copia)
            val manifiesto = File(copia, MANIFIESTO)
            require(manifiesto.isFile && leerManifiesto(manifiesto.readBytes()) == confirmado)
            validarBase(copia, confirmado)
            val preferencias = File(copia, "datastore/$PREFERENCIAS")
            if (preferencias.isFile) conPreferencias(preferencias) { it.data.first() }
        }

    private fun abrirZip(uri: Uri): ZipInputStream = ZipInputStream(
        context.contentResolver.openInputStream(uri)?.buffered()
            ?: throw IOException("No se pudo abrir el respaldo"),
    )

    private fun leerManifiesto(bytes: ByteArray): InfoRespaldo {
        require(bytes.size <= MAX_MANIFIESTO)
        return json.decodeFromString<InfoRespaldo>(bytes.decodeToString()).also { info ->
            require(info.app == "galu" && info.versionEsquema in 1..AppDatabase.VERSION_ESQUEMA)
            require(info.conteos.values.all { it >= 0 })
            LocalDateTime.parse(info.creado)
        }
    }

    private fun copiarFotos(sqlite: SupportSQLiteDatabase, copia: File) {
        sqlite.query("SELECT DISTINCT fotoRuta FROM platos WHERE fotoRuta IS NOT NULL").use { filas ->
            while (filas.moveToNext()) {
                val nombre = nombreFoto(filas.getString(0))
                File(context.filesDir, "fotos/$nombre").copyTo(File(copia, "fotos/$nombre"))
            }
        }
    }

    private fun validarBase(copia: File, info: InfoRespaldo) {
        val base = File(copia, AppDatabase.NOMBRE_ARCHIVO)
        require(base.isFile && base.length() > 0)
        File(copia, "${AppDatabase.NOMBRE_ARCHIVO}-shm").delete()
        // Abrir primero sin el manejador de corrupción de Room, que puede recrear una base dañada.
        SQLiteDatabase.openDatabase(base.absolutePath, null, SQLiteDatabase.OPEN_READONLY) { }.use { sqlite ->
            require(sqlite.version == info.versionEsquema)
            sqlite.rawQuery("PRAGMA quick_check", null).use { require(it.moveToFirst() && it.getString(0) == "ok") }
        }
        val prueba = Room.databaseBuilder(context, AppDatabase::class.java, base.absolutePath).build()
        try {
            val sqlite = prueba.openHelper.writableDatabase
            sqlite.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) }
            val conteos = contar(sqlite)
            require(info.conteos.all { (clave, cantidad) -> conteos[clave]?.let { it == cantidad } ?: true })
            val fotos = mutableListOf<Pair<Long, String>>()
            sqlite.query("SELECT id, fotoRuta FROM platos WHERE fotoRuta IS NOT NULL").use { filas ->
                while (filas.moveToNext()) fotos += filas.getLong(0) to nombreFoto(filas.getString(1))
            }
            sqlite.beginTransaction()
            try {
                for ((id, nombre) in fotos) {
                    require(File(copia, "fotos/$nombre").isFile)
                    val destino = File(context.filesDir, "fotos/$nombre")
                    sqlite.execSQL("UPDATE platos SET fotoRuta = ? WHERE id = ?", arrayOf(destino.absolutePath, id))
                }
                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }
        } finally {
            prueba.close()
        }
    }

    private suspend fun conPreferencias(
        archivo: File,
        usar: suspend (DataStore<Preferences>) -> Unit,
    ) {
        val trabajo = Job()
        try {
            val preferencias = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + trabajo),
                produceFile = { archivo },
            )
            usar(preferencias)
        } finally {
            withContext(NonCancellable) { trabajo.cancelAndJoin() }
        }
    }

    private fun extraer(origen: Uri, copia: File) {
        val vistos = mutableSetOf<String>()
        var total = 0L
        abrirZip(origen).use { zip ->
            while (true) {
                val entrada = zip.nextEntry ?: break
                validarNombre(entrada)
                require(vistos.add(entrada.name) && vistos.size <= MAX_ENTRADAS)
                if (entrada.isDirectory) {
                    leerEntrada(zip, null, 0)
                    continue
                }
                val archivo = File(copia, entrada.name)
                archivo.parentFile?.mkdirs()
                val maximo = if (entrada.name == MANIFIESTO) minOf(MAX_MANIFIESTO.toLong(), MAX_TOTAL - total) else MAX_TOTAL - total
                total += archivo.outputStream().use { leerEntrada(zip, it, maximo) }
            }
        }
    }

    private fun leerEntrada(zip: ZipInputStream, salida: OutputStream?, maximo: Long): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val leidos = zip.read(buffer)
            if (leidos == -1) return total
            total += leidos
            require(total <= maximo)
            salida?.write(buffer, 0, leidos)
        }
    }

    private fun validarNombre(entrada: ZipEntry) {
        val nombre = entrada.name
        val foto = nombre.removePrefix("fotos/")
        val permitido = nombre in ARCHIVOS_BD || nombre == MANIFIESTO || nombre == "datastore/$PREFERENCIAS" ||
            nombre == "fotos/" || nombre == "datastore/" ||
            nombre != foto && FOTO.matches(foto)
        require(permitido)
    }

    private fun nombreFoto(ruta: String): String =
        ruta.substringAfterLast('/').also { require(FOTO.matches(it)) }

    private fun escribirZip(copia: File, salida: OutputStream) {
        ZipOutputStream(salida.buffered()).use { zip ->
            val manifiesto = File(copia, MANIFIESTO)
            for (archivo in sequenceOf(manifiesto) + copia.walkTopDown().filter { it != copia && it != manifiesto }) {
                val relativo = archivo.relativeTo(copia).invariantSeparatorsPath
                zip.putNextEntry(ZipEntry(if (archivo.isDirectory) "$relativo/" else relativo))
                if (archivo.isFile) archivo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private companion object {
        const val MANIFIESTO = "respaldo.json"
        const val PREFERENCIAS = "ajustes.preferences_pb"
        const val MAX_MANIFIESTO = 64 * 1024
        const val MAX_ENTRADAS = 50_000
        const val MAX_TOTAL = 8L * 1024 * 1024 * 1024
        val ARCHIVOS_BD = listOf(
            AppDatabase.NOMBRE_ARCHIVO,
            "${AppDatabase.NOMBRE_ARCHIVO}-wal",
            "${AppDatabase.NOMBRE_ARCHIVO}-shm",
        )
        val FOTO = Regex("[A-Za-z0-9_-]+\\.jpg")
        val TABLAS = mapOf(
            "platos" to "platos",
            "pedidos" to "pedidos_externos",
            "clientes" to "clientes",
            "empleados" to "empleados",
            "asistencias" to "asistencias",
            "pagos" to "pagos_empleado",
            "compras" to "compras_insumo",
            "cierres" to "cierres_diarios",
            "otrosGastos" to "gastos_otros",
            "insumos" to "insumos",
        )

        fun contar(sqlite: SupportSQLiteDatabase): Map<String, Long> = TABLAS.mapValues { (_, tabla) ->
            sqlite.query("SELECT COUNT(*) FROM $tabla").use { it.moveToFirst(); it.getLong(0) }
        }
    }
}
