package com.galu.restaurante.core.data.demo

import androidx.room.withTransaction
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.db.SeedDatos
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.feature.finanzas.data.CategoriaGasto
import com.galu.restaurante.feature.finanzas.data.CierreDiarioEntity
import com.galu.restaurante.feature.finanzas.data.GastoOtroEntity
import com.galu.restaurante.feature.insumos.data.CompraInsumoEntity
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.TipoPago
import com.galu.restaurante.feature.platos.data.PlatoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Herramientas de prueba de Ajustes, que solo se muestran en la versión debug (Fase 6 §9):
 * cargar 5 semanas de datos inventados y borrar todos los datos.
 */
@Singleton
class DatosPrueba @Inject constructor(
    private val db: AppDatabase,
    private val fotos: AlmacenFotos,
    private val ajustes: AjustesRepository,
    private val clock: Clock,
) {

    /**
     * Carga las 5 semanas que terminan hoy, siempre con los mismos datos (semilla fija). Devuelve
     * `false` sin tocar nada si ya estaban cargados. Los días que ya tienen cierre conservan el suyo.
     */
    suspend fun cargar(): Boolean = db.withTransaction {
        val empleadoDao = db.empleadoDao()
        if (empleadoDao.observar(incluirInactivos = true).first().any { it.nota == NOTA }) return@withTransaction false

        val hoy = LocalDate.now(clock)
        val ahora = clock.millis()
        val azar = Random(SEMILLA)

        val empleados = EMPLEADOS.map { (nombre, cargo, sueldo) ->
            val empleado = EmpleadoEntity(
                nombre = nombre,
                cargo = cargo,
                sueldoMensualCentavos = sueldo,
                fechaIngreso = hoy.minusYears(1),
                nota = NOTA,
            )
            empleado.copy(id = empleadoDao.insertar(empleado))
        }
        val repartidor = empleados.last()
        val clientes = CLIENTES.map { (nombre, telefono, direccion) ->
            val cliente = ClienteEntity(nombre = nombre, telefono = telefono, direccion = direccion, nota = NOTA)
            cliente.copy(id = db.clienteDao().insertar(cliente))
        }
        val platoDao = db.platoDao()
        val platos = platoDao.observarTodos().first().filter { it.activo }.ifEmpty {
            PLATOS.map { (nombre, categoria, precio) ->
                val plato = PlatoEntity(nombre = nombre, categoria = categoria, precioCentavos = precio, creadoEn = ahora, actualizadoEn = ahora)
                plato.copy(id = platoDao.insertar(plato))
            }
        }

        val desde = hoy.minusDays(DIAS - 1L)
        var fecha = desde
        while (!fecha.isAfter(hoy)) {
            cargarDia(fecha, hoy, ahora, azar, empleados, repartidor, clientes, platos)
            fecha = fecha.plusDays(1)
        }
        // Sueldos de cada mes que terminó dentro de las 5 semanas, pagados el último día.
        var mes = YearMonth.from(desde)
        while (!mes.atEndOfMonth().isAfter(hoy)) {
            empleados.forEach { empleado ->
                db.pagoEmpleadoDao().insertar(
                    PagoEmpleadoEntity(
                        empleadoId = empleado.id,
                        fecha = mes.atEndOfMonth(),
                        montoCentavos = empleado.sueldoMensualCentavos ?: 0,
                        tipo = TipoPago.SUELDO,
                        periodo = mes,
                    ),
                )
            }
            mes = mes.plusMonths(1)
        }
        true
    }

    /**
     * Borra todas las tablas y las fotos, y vuelve a cargar las unidades y los insumos predefinidos.
     * Se conservan el nombre del restaurante y el primer día de la semana; el primer uso de Platos
     * vuelve a aparecer.
     */
    suspend fun borrarTodo() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
            val sqlite = db.openHelper.writableDatabase
            sqlite.beginTransaction()
            try {
                SeedDatos.insertar(sqlite)
                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }
        }
        fotos.borrarTodas()
        ajustes.guardarOnboardingPlatosHecho(false)
    }

    private suspend fun cargarDia(
        fecha: LocalDate,
        hoy: LocalDate,
        ahora: Long,
        azar: Random,
        empleados: List<EmpleadoEntity>,
        repartidor: EmpleadoEntity,
        clientes: List<ClienteEntity>,
        platos: List<PlatoEntity>,
    ) {
        val esHoy = fecha == hoy
        // Los domingos no se abre: cierre de Bs 0 con la nota, como pide ESPECIFICACION §3.2.
        // Si hoy es domingo, se trata como día abierto para que Hoy tenga algo que mostrar.
        if (fecha.dayOfWeek == DayOfWeek.SUNDAY && !esHoy) {
            guardarCierre(fecha, 0, NO_SE_ABRIO, ahora)
            return
        }

        // Asistencia: casi todos vienen; hoy todavía no hay hora de salida.
        empleados.filter { azar.nextInt(10) < 9 }.forEach { empleado ->
            val entrada = LocalTime.of(7, 0).plusMinutes(15L * azar.nextInt(9))
            val salida = if (esHoy) null else LocalTime.of(14, 0).plusMinutes(15L * azar.nextInt(13))
            db.asistenciaDao().insertarNuevas(listOf(AsistenciaEntity(empleadoId = empleado.id, fecha = fecha, horaEntrada = entrada, horaSalida = salida)))
        }

        // Compras de insumos.
        COMPRAS.shuffled(azar).take(1 + azar.nextInt(3)).forEach { (nombre, cantidades, precioPorUnidad) ->
            val insumo = db.insumoDao().obtenerPorNombre(nombre) ?: return@forEach
            val unidadId = insumo.unidadPreferidaId ?: return@forEach
            val cantidad = cantidades.random(azar)
            db.compraInsumoDao().insertar(
                CompraInsumoEntity(
                    insumoId = insumo.id,
                    fecha = fecha,
                    cantidad = cantidad,
                    unidadId = unidadId,
                    precioTotalCentavos = redondear((precioPorUnidad * cantidad * (0.9 + azar.nextDouble() * 0.2)).toLong()),
                    proveedor = PROVEEDORES.random(azar),
                    creadoEn = ahora,
                    actualizadoEn = ahora,
                ),
            )
        }

        // Pedidos de afuera. Los de hoy y ayer pueden quedar pendientes.
        var cobradoEnPedidos = 0L
        repeat(azar.nextInt(4)) { indice ->
            val items = platos.shuffled(azar).take(1 + azar.nextInt(3)).map { plato ->
                PedidoItemEntity(pedidoId = 0, platoId = plato.id, nombrePlato = plato.nombre, precioUnitarioCentavos = plato.precioCentavos, cantidad = 1 + azar.nextInt(4))
            }
            val total = items.sumOf { it.precioUnitarioCentavos * it.cantidad }
            val reciente = !fecha.isBefore(hoy.minusDays(1))
            val entregado = !(esHoy && indice == 0)
            val llevaVajilla = azar.nextBoolean()
            val recogido = entregado && !(reciente && llevaVajilla && azar.nextBoolean())
            val cobrado = entregado && !(reciente && azar.nextBoolean())
            val cobrador = if (azar.nextBoolean()) repartidor else empleados.random(azar)
            if (cobrado) cobradoEnPedidos += total
            val hora = LocalTime.of(11, 0).plusMinutes(15L * azar.nextInt(12))
            db.pedidoDao().insertarConItems(
                PedidoExternoEntity(
                    fecha = fecha,
                    horaPedido = hora,
                    clienteId = clientes.random(azar).id,
                    llevaVajilla = llevaVajilla,
                    entregadoPorId = if (entregado) repartidor.id else null,
                    horaEntrega = if (entregado) hora.plusMinutes(30) else null,
                    recogidoPorId = if (llevaVajilla && recogido) repartidor.id else null,
                    fechaRecojo = if (llevaVajilla && recogido) fecha else null,
                    horaRecojo = if (llevaVajilla && recogido) hora.plusHours(2) else null,
                    totalCentavos = total,
                    montoCobradoCentavos = if (cobrado) total else null,
                    cobradoPorId = if (cobrado) cobrador.id else null,
                    fechaCobro = if (cobrado) fecha else null,
                    metodoPago = if (cobrado) MetodoPago.entries.random(azar) else null,
                    creadoEn = ahora,
                    actualizadoEn = ahora,
                ),
                items,
            )
        }

        // Otros gastos: gas cada 4 días aprox., y algún transporte o mantenimiento.
        if (fecha.dayOfMonth % 4 == 0) guardarGasto(fecha, CategoriaGasto.GAS, "Garrafa de gas", 2250)
        if (fecha.dayOfMonth == 10) guardarGasto(fecha, CategoriaGasto.SERVICIOS, "Luz", redondear(18000L + azar.nextInt(6000)))
        if (fecha.dayOfMonth == 12) guardarGasto(fecha, CategoriaGasto.SERVICIOS, "Agua", redondear(6000L + azar.nextInt(3000)))
        if (fecha.dayOfMonth == 5) guardarGasto(fecha, CategoriaGasto.ALQUILER, "Alquiler del local", 250000)
        if (azar.nextInt(8) == 0) guardarGasto(fecha, CategoriaGasto.TRANSPORTE, "Taxi al mercado", 1500)

        // Cierre del día (hoy queda sin cierre para poder registrarlo): Bs 800 a Bs 2.000.
        if (!esHoy) {
            val monto = maxOf(redondear(80000L + azar.nextLong(120001)), cobradoEnPedidos)
            guardarCierre(fecha, monto, null, ahora)
        }
    }

    private suspend fun guardarCierre(fecha: LocalDate, monto: Long, nota: String?, ahora: Long) {
        val dao = db.cierreDiarioDao()
        if (dao.obtenerPorFecha(fecha) == null) {
            dao.insertar(CierreDiarioEntity(fecha = fecha, montoTotalCentavos = monto, nota = nota, creadoEn = ahora, actualizadoEn = ahora))
        }
    }

    private suspend fun guardarGasto(fecha: LocalDate, categoria: CategoriaGasto, descripcion: String, monto: Long) {
        db.gastoOtroDao().insertar(GastoOtroEntity(fecha = fecha, categoria = categoria, descripcion = descripcion, montoCentavos = monto))
    }

    /** Redondea a 50 centavos, como se cobra en la práctica. */
    private fun redondear(centavos: Long): Long = (centavos + 25) / 50 * 50

    private companion object {
        const val SEMILLA = 2026
        const val DIAS = 35
        const val NOTA = "Dato de prueba"
        const val NO_SE_ABRIO = "No se abrió"

        val EMPLEADOS = listOf(
            Triple("Rosa Condori", "Cocinera", 300000L),
            Triple("Carlos Flores", "Ayudante de cocina", 240000L),
            Triple("Lucía Vargas", "Mesera", 250000L),
            Triple("Elena Gutiérrez", "Cajera", 260000L),
            Triple("Jorge Mamani", "Repartidor", 230000L),
        )

        val CLIENTES = listOf(
            Triple("Oficina de Tránsito", "71234567", "Av. Ayacucho 123"),
            Triple("Tienda Don Pepe", "72345678", "Calle Sucre 45"),
            Triple("Taller Rocha", "73456789", "Av. Blanco Galindo km 2"),
            Triple("Colegio San Andrés", "74567890", "Calle Bolívar 300"),
            Triple("Farmacia Central", "75678901", "Plaza principal"),
            Triple("Peluquería Estilo", "76789012", "Calle Jordán 77"),
        )

        val PLATOS = listOf(
            Triple("Almuerzo del día", "Almuerzos", 2000L),
            Triple("Sopa de maní", "Sopas", 1500L),
            Triple("Chairo", "Sopas", 1500L),
            Triple("Silpancho", "Platos", 2500L),
            Triple("Pique a lo macho", "Platos", 4000L),
            Triple("Majadito", "Platos", 2500L),
            Triple("Fricasé", "Platos", 3000L),
            Triple("Sajta de pollo", "Platos", 3000L),
            Triple("Ají de fideo", "Platos", 2000L),
            Triple("Mocochinchi", "Bebidas", 500L),
        )

        /** Insumo, cantidades posibles (en su unidad preferida) y precio aproximado por unidad en centavos. */
        val COMPRAS = listOf(
            Triple("Papa", listOf(1.0, 2.0), 15000.0),
            Triple("Cebolla", listOf(1.0, 2.0), 4500.0),
            Triple("Pollo", listOf(5.0, 10.0, 15.0), 2300.0),
            Triple("Carne de res", listOf(3.0, 5.0), 6000.0),
            Triple("Arroz", listOf(0.5, 1.0), 40000.0),
            Triple("Tomate", listOf(1.0), 12000.0),
            Triple("Aceite", listOf(5.0, 10.0), 1500.0),
            Triple("Huevo", listOf(1.0, 2.0), 3000.0),
            Triple("Locoto", listOf(2.0, 3.0), 800.0),
        )

        val PROVEEDORES = listOf("Mercado Rodríguez", "Mercado Campesino", "Doña Juana", null)
    }
}
