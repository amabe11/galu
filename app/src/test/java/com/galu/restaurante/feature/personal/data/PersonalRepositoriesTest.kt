package com.galu.restaurante.feature.personal.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.empleado
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class PersonalRepositoriesTest {

    private lateinit var db: AppDatabase
    private lateinit var empleados: EmpleadosRepository
    private lateinit var asistencia: AsistenciaRepository
    private lateinit var pagos: PagosRepository
    private val lunes = LocalDate.of(2026, 12, 7)

    @Before
    fun crear() {
        db = baseEnMemoria()
        empleados = EmpleadosRepository(db.empleadoDao())
        asistencia = AsistenciaRepository(db.asistenciaDao())
        pagos = PagosRepository(db.pagoEmpleadoDao())
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun guardar_limpiaLosTextos() = runTest {
        val id = empleados.guardar(
            EmpleadoEntity(nombre = "  Juan Pérez ", telefono = " 70012345 ", cargo = "  ", nota = ""),
        )
        val guardado = empleados.obtener(id)!!
        assertEquals("Juan Pérez", guardado.nombre)
        assertEquals("70012345", guardado.telefono)
        assertNull(guardado.cargo)
        assertNull(guardado.nota)
    }

    @Test
    fun borrar_conHistorialSoloDesactiva() = runTest {
        val juan = db.empleado("Juan")
        db.asistencia(juan, lunes, "08:00")
        val sinHistorial = db.empleado("Nuevo")

        assertEquals(ResultadoBorrado.TieneHistorial, empleados.borrar(juan))
        assertTrue(empleados.obtener(juan)!!.activo)
        empleados.desactivar(juan)
        assertFalse(empleados.obtener(juan)!!.activo)

        assertEquals(ResultadoBorrado.Borrado, empleados.borrar(sinHistorial))
        assertNull(empleados.obtener(sinHistorial))
    }

    @Test
    fun cargos_sugeridosMasLosUsadosSinRepetir() = runTest {
        db.empleado("Juan", cargo = "mesero/a")
        db.empleado("Rosa", cargo = "Lavaplatos")
        val cargos = empleados.cargos().first()
        assertEquals(EmpleadosRepository.CARGOS_SUGERIDOS + "Lavaplatos", cargos)
    }

    @Test
    fun crearRapido_quedaActivoConElNombre() = runTest {
        val nuevo = empleados.crearRapido("  Rosa ")
        assertEquals("Rosa", empleados.obtener(nuevo.id)!!.nombre)
        assertTrue(nuevo.activo)
    }

    @Test
    fun agregar_noRepiteAlQueYaVinoYPoneLaHora() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.asistencia(juan, lunes, "08:00")

        val agregados = asistencia.agregar(listOf(juan, maria, maria), lunes, LocalTime.of(12, 0))
        assertEquals(1, agregados)
        val delDia = asistencia.observarPorFecha(lunes).first().associate { it.empleadoNombre to it.asistencia.horaEntrada }
        assertEquals(mapOf("Juan" to LocalTime.of(8, 0), "María" to LocalTime.of(12, 0)), delDia)
    }

    @Test
    fun cambiarHorasYNota() = runTest {
        val juan = db.empleado("Juan")
        val id = db.asistencia(juan, lunes, "08:00")
        asistencia.cambiarSalida(id, LocalTime.of(16, 0))
        asistencia.cambiarEntrada(id, LocalTime.of(7, 45))
        asistencia.cambiarNota(id, "  Llegó con permiso ")

        val guardada = db.asistenciaDao().obtenerPorId(id)!!
        assertEquals(LocalTime.of(7, 45), guardada.horaEntrada)
        assertEquals(LocalTime.of(16, 0), guardada.horaSalida)
        assertEquals("Llegó con permiso", guardada.nota)

        asistencia.cambiarNota(id, "   ")
        assertNull(db.asistenciaDao().obtenerPorId(id)!!.nota)
    }

    @Test
    fun asistencia_borrarYRestaurarConElMismoId() = runTest {
        val juan = db.empleado("Juan")
        val id = db.asistencia(juan, lunes, "08:00", "16:00")

        val borrada = asistencia.borrar(id)!!
        assertTrue(asistencia.observarPorFecha(lunes).first().isEmpty())
        assertTrue(asistencia.restaurar(borrada))
        assertEquals(borrada, db.asistenciaDao().obtenerPorId(id))
    }

    @Test
    fun asistencia_noSeRestauraSiElEmpleadoYaSeVolvioAAgregar() = runTest {
        val juan = db.empleado("Juan")
        val id = db.asistencia(juan, lunes, "08:00")
        val borrada = asistencia.borrar(id)!!
        asistencia.agregar(listOf(juan), lunes, LocalTime.of(9, 0))

        assertFalse(asistencia.restaurar(borrada))
        assertEquals(1, asistencia.observarPorFecha(lunes).first().size)
    }

    @Test
    fun pago_guardarBorrarYRestaurar() = runTest {
        val juan = db.empleado("Juan")
        val id = pagos.guardar(
            PagoEmpleadoEntity(
                empleadoId = juan,
                fecha = lunes,
                montoCentavos = 50_000,
                tipo = TipoPago.ADELANTO,
                periodo = YearMonth.of(2026, 12),
                nota = "   ",
            ),
        )
        assertNull(pagos.obtener(id)!!.nota)

        val borrado = pagos.borrar(id)!!
        assertNull(pagos.obtener(id))
        assertTrue(pagos.restaurar(borrado))
        assertEquals(borrado, pagos.obtener(id))
        // Un pago que ya no existe no se puede borrar.
        assertNull(pagos.borrar(999))
    }
}
