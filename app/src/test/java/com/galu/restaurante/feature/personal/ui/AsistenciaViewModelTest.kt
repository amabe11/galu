package com.galu.restaurante.feature.personal.ui

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.ui.Atajos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.pedidos.data.PedidosRepository
import com.galu.restaurante.feature.personal.data.AsistenciaDetalle
import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.AsistenciaRepository
import com.galu.restaurante.feature.personal.data.EmpleadosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.asistencia
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.cliente
import com.galu.restaurante.prueba.empleado
import com.galu.restaurante.prueba.pedido
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class AsistenciaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var mensajes: Mensajes
    private val atajos = Atajos()

    /** El reloj de prueba marca el lunes 7 de diciembre de 2026 a las 12:00. */
    private val hoy = LocalDate.of(2026, 12, 7)
    private val mediodia = LocalTime.of(12, 0)

    @Before
    fun crear() {
        db = baseEnMemoria()
        mensajes = Mensajes()
    }

    @After
    fun cerrar() = db.close()

    private suspend fun viewModel(): AsistenciaViewModel {
        val vm = AsistenciaViewModel(
            AsistenciaRepository(db.asistenciaDao()),
            EmpleadosRepository(db.empleadoDao()),
            PedidosRepository(db, db.pedidoDao(), db.platoDao(), relojFijo),
            atajos,
            mensajes,
            relojFijo,
        )
        vm.uiState.first { !it.cargando }
        return vm
    }

    /** Criterio de aceptación de la Fase 5: María cobró el pedido A y Juan lo llevó. */
    @Test
    fun tarjetas_muestranLoCobradoYLlevadoEnPedidos() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        db.asistencia(juan, hoy, "08:00", "16:00")
        db.asistencia(maria, hoy, "07:30", "15:00")
        val notaria = db.cliente("Notaría López")
        db.pedido(
            notaria, hoy, 6_200,
            entregadoPorId = juan, horaEntrega = "12:45",
            recogidoPorId = maria, fechaRecojo = hoy,
            cobradoPorId = maria, montoCobradoCentavos = 6_200, fechaCobro = hoy,
        )
        // Un pedido de ayer cobrado hoy por Juan no cuenta como «llevado» hoy, pero sí como cobrado.
        db.pedido(notaria, hoy.minusDays(1), 4_000, cobradoPorId = juan, montoCobradoCentavos = 4_000, fechaCobro = hoy)

        val tarjetas = viewModel().uiState.value.tarjetas.associateBy { it.empleadoNombre }
        assertEquals(PedidosDelDia(cobradoCentavos = 6_200, cobrados = 1, llevados = 0), tarjetas["María"]!!.pedidos)
        assertEquals(PedidosDelDia(cobradoCentavos = 4_000, cobrados = 1, llevados = 1), tarjetas["Juan"]!!.pedidos)
        assertEquals(juan, tarjetas["Juan"]!!.empleadoId)
    }

    @Test
    fun candidatos_soloActivosQueTodaviaNoVinieron() = runTest {
        val juan = db.empleado("Juan")
        db.empleado("María")
        db.empleado("Beto", activo = false)
        db.asistencia(juan, hoy, "08:00")

        val vm = viewModel()
        assertEquals(listOf("María"), vm.uiState.value.candidatos.map { it.nombre })
    }

    @Test
    fun agregarHoy_conLaHoraActual() = runTest {
        val juan = db.empleado("Juan")
        val maria = db.empleado("María")
        val vm = viewModel()

        vm.abrirHoja()
        vm.alternarSeleccion(juan)
        vm.alternarSeleccion(maria)
        vm.alternarSeleccion(maria) // la desmarca
        vm.agregarSeleccion()

        val estado = vm.uiState.first { it.tarjetas.isNotEmpty() }
        assertEquals(listOf("Juan"), estado.tarjetas.map { it.empleadoNombre })
        assertEquals(mediodia, estado.tarjetas.single().entrada)
        assertEquals(AvisoHoras.TRABAJANDO, estado.tarjetas.single().aviso)
        assertEquals(false, estado.hojaAbierta)
    }

    @Test
    fun agregarOtroDia_sinHoraDeLlegada() = runTest {
        val juan = db.empleado("Juan")
        val vm = viewModel()
        val ayer = hoy.minusDays(1)

        vm.cambiarFecha(ayer)
        vm.uiState.first { it.fecha == ayer && !it.cargando }
        vm.abrirHoja()
        vm.alternarSeleccion(juan)
        vm.agregarSeleccion()

        val tarjeta = vm.uiState.first { it.tarjetas.isNotEmpty() }.tarjetas.single()
        assertNull(tarjeta.entrada)
        assertEquals(AvisoHoras.FALTA_HORA, tarjeta.aviso)
        assertTrue(db.asistenciaDao().observarPorFecha(hoy).first().isEmpty())
    }

    @Test
    fun nuevoEmpleado_seCreaYSeAgregaAlDia() = runTest {
        val vm = viewModel()
        vm.crearYAgregar("  Rosa Quispe ")

        val tarjeta = vm.uiState.first { it.tarjetas.isNotEmpty() }.tarjetas.single()
        assertEquals("Rosa Quispe", tarjeta.empleadoNombre)
        assertEquals(mediodia, tarjeta.entrada)
        assertEquals(listOf("Rosa Quispe"), db.empleadoDao().observar(false).first().map { it.nombre })
    }

    @Test
    fun ahora_marcaLaSalidaYCalculaLaDuracion() = runTest {
        val juan = db.empleado("Juan")
        val id = db.asistencia(juan, hoy, "08:00")
        val vm = viewModel()

        vm.salidaAhora(id)
        val tarjeta = vm.uiState.first { it.tarjetas.single().salida != null }.tarjetas.single()
        assertEquals(mediodia, tarjeta.salida)
        assertEquals("4 h", tarjeta.duracion)
        assertNull(tarjeta.aviso)
    }

    @Test
    fun borrarYDeshacer() = runTest {
        val juan = db.empleado("Juan")
        db.asistencia(juan, hoy, "08:00", "16:00")
        val vm = viewModel()

        vm.pedirBorrar(vm.uiState.value.tarjetas.single())
        vm.confirmarBorrado()
        vm.uiState.first { it.tarjetas.isEmpty() }

        val mensaje = mensajes.flujo.first()
        mensaje.accion!!.alTocar()
        assertEquals(listOf("Juan"), vm.uiState.first { it.tarjetas.isNotEmpty() }.tarjetas.map { it.empleadoNombre })
    }

    @Test
    fun tarjeta_turnoQuePasaLaMedianoche() {
        val detalle = AsistenciaDetalle(
            AsistenciaEntity(id = 1, empleadoId = 1, fecha = hoy, horaEntrada = LocalTime.of(18, 0), horaSalida = LocalTime.of(1, 30)),
            empleadoNombre = "Pedro",
            empleadoCargo = null,
        )
        val tarjeta = tarjetaDe(detalle, esHoy = false)
        assertEquals("7 h 30 min", tarjeta.duracion)
        assertNull(tarjeta.aviso)
    }

    @Test
    fun avisos() {
        val ocho = LocalTime.of(8, 0)
        assertEquals(AvisoHoras.TRABAJANDO, avisoHoras(ocho, null, esHoy = true))
        assertNull(avisoHoras(null, null, esHoy = true))
        assertEquals(AvisoHoras.FALTA_HORA, avisoHoras(null, ocho, esHoy = true))
        assertEquals(AvisoHoras.FALTA_HORA, avisoHoras(ocho, null, esHoy = false))
        assertNull(avisoHoras(ocho, LocalTime.of(16, 0), esHoy = false))
    }

    /** Desde el detalle de un día, «Asistencia» abre Personal › Asistencia en esa fecha. */
    @Test
    fun atajo_cambiaLaFecha() = runTest {
        val vm = viewModel()
        val viernes = hoy.minusDays(3)
        atajos.abrirAsistencia(viernes)
        vm.uiState.first { it.fecha == viernes && !it.cargando }
        assertNull(atajos.fechaAsistenciaPendiente.value)
    }
}
