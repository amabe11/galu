package com.galu.restaurante.feature.personal.data

import android.database.sqlite.SQLiteConstraintException
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.empleado
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class AsistenciaDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AsistenciaDao
    private val lunes = LocalDate.of(2026, 12, 7)
    private val martes = LocalDate.of(2026, 12, 8)

    @Before
    fun crear() {
        db = baseEnMemoria()
        dao = db.asistenciaDao()
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun noSePuedeRepetirElEmpleadoElMismoDia() = runTest {
        val juan = db.empleado("Juan Pérez")
        db.asistencia(juan, lunes, "08:00")

        val error = runCatching { dao.insertar(AsistenciaEntity(empleadoId = juan, fecha = lunes)) }.exceptionOrNull()
        assertTrue(error is SQLiteConstraintException)
        // Otro día sí se puede.
        db.asistencia(juan, martes, "08:00")
    }

    @Test
    fun observarPorFecha_soloEseDiaYOrdenadoPorLlegada() = runTest {
        val juan = db.empleado("Juan Pérez", cargo = "Mesero/a")
        val maria = db.empleado("María Rojas", cargo = "Cocinero/a")
        val pedro = db.empleado("Pedro Mamani")
        db.asistencia(juan, lunes, "08:00", "16:00")
        db.asistencia(maria, lunes, "07:30", "15:00")
        db.asistencia(pedro, martes, "09:00", "14:00")
        db.asistencia(juan, martes, "08:00")

        val delLunes = dao.observarPorFecha(lunes).first()
        assertEquals(listOf("María Rojas", "Juan Pérez"), delLunes.map { it.empleadoNombre })
        assertEquals("Cocinero/a", delLunes.first().empleadoCargo)

        val delMartes = dao.observarPorFecha(martes).first()
        assertEquals(listOf("Juan Pérez", "Pedro Mamani"), delMartes.map { it.empleadoNombre })
    }

    @Test
    fun observarPorFecha_sinHoraDeLlegadaVanAlFinal() = runTest {
        val ana = db.empleado("Ana")
        val beto = db.empleado("Beto")
        db.asistencia(ana, lunes)
        db.asistencia(beto, lunes, "10:00")

        assertEquals(listOf("Beto", "Ana"), dao.observarPorFecha(lunes).first().map { it.empleadoNombre })
    }

    @Test
    fun insertarNuevas_saltaLosQueYaTienenAsistencia() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.asistencia(juan, lunes, "08:00")

        val ids = dao.insertarNuevas(
            listOf(AsistenciaEntity(empleadoId = juan, fecha = lunes), AsistenciaEntity(empleadoId = maria, fecha = lunes)),
        )
        assertEquals(1, ids.count { it != -1L })
        // La de Juan no se tocó: sigue con su hora de llegada.
        assertEquals("08:00", dao.obtener(juan, lunes)?.horaEntrada.toString())
        assertEquals(2, dao.observarPorFecha(lunes).first().size)
    }

    @Test
    fun observarDeEmpleadoEntre_soloEseEmpleadoYEseRango() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.asistencia(juan, LocalDate.of(2026, 11, 30), "08:00", "16:00")
        db.asistencia(juan, lunes, "08:00", "16:00")
        db.asistencia(juan, martes, "08:00")
        db.asistencia(maria, lunes, "07:30", "15:00")

        val diciembre = dao.observarDeEmpleadoEntre(juan, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)).first()
        assertEquals(listOf(lunes, martes), diciembre.map { it.fecha })
    }
}
