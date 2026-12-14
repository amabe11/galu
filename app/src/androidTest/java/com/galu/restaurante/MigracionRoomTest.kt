package com.galu.restaurante

import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.di.DatabaseModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigracionRoomTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacion.targetContext

    @get:Rule
    val helper = MigrationTestHelper(instrumentacion, AppDatabase::class.java)

    @After
    fun borrarBaseDePrueba() {
        contexto.deleteDatabase(NOMBRE)
    }

    @Test
    fun abreLaBaseDelEsquemaInicialYConservaElPlato() = runBlocking {
        withContext(Dispatchers.IO) {
            crearBaseInicial()
            val db = DatabaseModule.crearBase(contexto, NOMBRE)
            try {
                assertEquals("Silpancho de prueba", db.platoDao().obtenerPorId(1)?.nombre)
                assertEquals(AppDatabase.VERSION_ESQUEMA, db.openHelper.writableDatabase.version)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun unaVersionDesconocidaNoBorraLaBase() {
        crearBaseInicial(versionSimulada = AppDatabase.VERSION_ESQUEMA + 1)
        val db = DatabaseModule.crearBase(contexto, NOMBRE)
        try {
            assertThrows(IllegalStateException::class.java) { db.openHelper.writableDatabase }
        } finally {
            db.close()
        }
        SQLiteDatabase.openDatabase(contexto.getDatabasePath(NOMBRE).path, null, SQLiteDatabase.OPEN_READONLY).use { sqlite ->
            sqlite.rawQuery("SELECT nombre FROM platos WHERE id = 1", null).use { fila ->
                check(fila.moveToFirst())
                assertEquals("Silpancho de prueba", fila.getString(0))
            }
        }
    }

    private fun crearBaseInicial(versionSimulada: Int = 1) {
        helper.createDatabase(NOMBRE, 1).use { sqlite ->
            sqlite.execSQL(
                "INSERT INTO platos (id, nombre, categoria, precioCentavos, activo, creadoEn, actualizadoEn) " +
                    "VALUES (1, 'Silpancho de prueba', 'Almuerzos', 2500, 1, 0, 0)",
            )
            sqlite.version = versionSimulada
        }
    }

    private companion object {
        const val NOMBRE = "migracion-galu-prueba.db"
    }
}
