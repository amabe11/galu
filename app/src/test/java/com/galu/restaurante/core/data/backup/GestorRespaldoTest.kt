package com.galu.restaurante.core.data.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.prueba.cierre
import com.galu.restaurante.prueba.escenarioDosDias
import com.galu.restaurante.prueba.relojEn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class GestorRespaldoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fecha = LocalDate.of(2026, 12, 7)
    private val reloj = relojEn(fecha)
    private lateinit var db: AppDatabase
    private lateinit var trabajo: Job
    private lateinit var ajustes: AjustesRepository
    private lateinit var gestor: GestorRespaldo

    @Before
    fun preparar() {
        db = abrirBase()
        trabajo = Job()
        ajustes = abrirAjustes(trabajo)
        gestor = GestorRespaldo(context, db, ajustes, ArchivosExportados(context), reloj)
    }

    @After
    fun cerrar() {
        trabajo.cancel()
        db.close()
    }

    @Test
    fun idaYVueltaRestauraBaseFotosYPreferenciasConOtraRuta() = runTest {
        db.escenarioDosDias()
        ajustes.guardarNombreRestaurante("Restaurante de prueba")
        val foto = File(context.filesDir, "fotos/plato_1_1.jpg")
        foto.parentFile?.mkdirs()
        foto.writeBytes(byteArrayOf(1, 2, 3))
        withContext(Dispatchers.IO) {
            db.openHelper.writableDatabase.execSQL(
                "UPDATE platos SET fotoRuta = ? WHERE id = 1",
                arrayOf("/data/user/10/com.galu.restaurante/files/fotos/${foto.name}"),
            )
        }
        val zip = File(context.cacheDir, "prueba.zip")
        val uri = Uri.fromFile(zip)
        gestor.crearRespaldo(uri)

        ZipFile(zip).use { archivo ->
            val nombres = archivo.entries().asSequence().map { it.name }.toSet()
            assertTrue(nombres.containsAll(setOf("galu.db", "respaldo.json", "fotos/${foto.name}", "datastore/ajustes.preferences_pb")))
        }
        assertEquals(reloj.millis(), ajustes.ultimoRespaldoMillis.first())
        val info = checkNotNull(gestor.leerInfo(uri))
        assertEquals(2L, info.conteos["platos"])
        assertEquals(2L, info.conteos["pedidos"])
        assertEquals(2L, info.conteos["cierres"])
        val copia = Files.createTempDirectory(context.noBackupFilesDir.toPath(), "prueba-").toFile()
        gestor.validarCopia(uri, info, copia)
        db.cierre(fecha.plusDays(3), 99)
        db.close()
        trabajo.cancelAndJoin()
        foto.delete()

        val instalador = RestauracionArchivos(context)
        instalador.preparar(copia)
        assertTrue(instalador.aplicarPendiente())

        db = abrirBase()
        assertEquals(150_000L, db.cierreDiarioDao().obtenerPorFecha(fecha)?.montoTotalCentavos)
        assertNull(db.cierreDiarioDao().obtenerPorFecha(fecha.plusDays(3)))
        val ruta = withContext(Dispatchers.IO) {
            db.openHelper.writableDatabase.query("SELECT fotoRuta FROM platos WHERE id = 1").use {
                check(it.moveToFirst())
                it.getString(0)
            }
        }
        assertEquals(foto.absolutePath, ruta)
        assertTrue(foto.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
        trabajo = Job()
        ajustes = abrirAjustes(trabajo)
        assertEquals("Restaurante de prueba", ajustes.nombreRestaurante.first())
        assertEquals(reloj.millis(), ajustes.ultimoRespaldoMillis.first())
    }

    @Test
    fun rechazaZipSinManifiestoOConAppDistinta() = runTest {
        val ajeno = """{"app":"otra","versionEsquema":1,"versionApp":"1.0","creado":"2026-12-07T12:00:00","conteos":{}}"""
        assertNull(gestor.leerInfo(zipDe("galu.db" to "contenido")))
        assertNull(gestor.leerInfo(zipDe("respaldo.json" to ajeno)))
    }

    @Test
    fun zipConRutaInvalidaOBaseDanadaConservaLosDatosActivos() = runTest {
        db.cierre(fecha, 150_000)
        val manifiesto = """{"app":"galu","versionEsquema":1,"versionApp":"1.0","creado":"2026-12-07T12:00:00","conteos":{}}"""
        val incompletos = listOf(
            zipDe("respaldo.json" to manifiesto, "galu.db" to "no es una base"),
            zipDe("respaldo.json" to manifiesto, "fotos/../externo" to "dato"),
        )
        for (archivo in incompletos) {
            val info = checkNotNull(gestor.leerInfo(archivo))
            val copia = Files.createTempDirectory(context.noBackupFilesDir.toPath(), "invalido-").toFile()
            try {
                assertTrue(runCatching { gestor.validarCopia(archivo, info, copia) }.isFailure)
                assertEquals(150_000L, db.cierreDiarioDao().obtenerPorFecha(fecha)?.montoTotalCentavos)
            } finally {
                copia.deleteRecursively()
            }
        }
    }

    @Test
    fun revierteUnaRestauracionInterrumpidaEntreLaBaseYLasFotos() {
        val raiz = File(context.noBackupFilesDir, "restauracion")
        val actual = context.getDatabasePath(AppDatabase.NOMBRE_ARCHIVO)
        val anterior = File(raiz, "anteriores/${actual.name}")
        val fotos = File(context.filesDir, "fotos")
        actual.parentFile?.mkdirs()
        actual.writeText("base nueva")
        anterior.parentFile?.mkdirs()
        anterior.writeText("base anterior")
        fotos.mkdirs()
        File(fotos, "plato_1_1.jpg").writeText("foto original")
        File(raiz, "pendiente").mkdirs()
        File(raiz, "aplicando").createNewFile()

        assertFalse(RestauracionArchivos(context).aplicarPendiente())
        assertEquals("base anterior", actual.readText())
        assertEquals("foto original", File(fotos, "plato_1_1.jpg").readText())
    }

    private fun abrirBase() = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NOMBRE_ARCHIVO)
        // El SQLite nativo de Windows bloquea el archivo SHM para las lecturas fuera de SQLite.
        .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
        .build()

    private fun abrirAjustes(trabajo: Job) = AjustesRepository(
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + trabajo),
            produceFile = { context.preferencesDataStoreFile("ajustes") }),
    )

    private fun zipDe(vararg entradas: Pair<String, String>): Uri {
        val archivo = File.createTempFile("prueba-", ".zip", context.cacheDir)
        ZipOutputStream(archivo.outputStream()).use { zip ->
            for ((nombre, texto) in entradas) {
                zip.putNextEntry(ZipEntry(nombre))
                zip.write(texto.encodeToByteArray())
                zip.closeEntry()
            }
        }
        return Uri.fromFile(archivo)
    }
}
