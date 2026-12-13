package com.galu.restaurante.prueba

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.personal.data.AsistenciaEntity
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import com.galu.restaurante.feature.personal.data.PagoEmpleadoEntity
import com.galu.restaurante.feature.personal.data.TipoPago
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

// Datos de prueba para empleados, asistencias y pagos.

suspend fun AppDatabase.empleado(
    nombre: String,
    cargo: String? = null,
    sueldoCentavos: Long? = null,
    activo: Boolean = true,
): Long = empleadoDao().insertar(
    EmpleadoEntity(nombre = nombre, cargo = cargo, sueldoMensualCentavos = sueldoCentavos, activo = activo),
)

suspend fun AppDatabase.asistencia(
    empleadoId: Long,
    fecha: LocalDate,
    entrada: String? = null,
    salida: String? = null,
): Long = asistenciaDao().insertar(
    AsistenciaEntity(
        empleadoId = empleadoId,
        fecha = fecha,
        horaEntrada = entrada?.let(LocalTime::parse),
        horaSalida = salida?.let(LocalTime::parse),
    ),
)

suspend fun AppDatabase.pago(
    empleadoId: Long,
    fecha: LocalDate,
    montoCentavos: Long,
    tipo: TipoPago = TipoPago.SUELDO,
    periodo: YearMonth = YearMonth.from(fecha),
): Long = pagoEmpleadoDao().insertar(
    PagoEmpleadoEntity(empleadoId = empleadoId, fecha = fecha, montoCentavos = montoCentavos, tipo = tipo, periodo = periodo),
)
