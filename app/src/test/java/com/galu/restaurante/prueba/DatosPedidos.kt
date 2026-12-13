package com.galu.restaurante.prueba

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.MetodoPago
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import com.galu.restaurante.feature.platos.data.PlatoEntity
import java.time.LocalDate
import java.time.LocalTime

// Datos de prueba para platos, clientes y pedidos.

suspend fun AppDatabase.plato(nombre: String, precioCentavos: Long, categoria: String = "Platos"): Long =
    platoDao().insertar(
        PlatoEntity(nombre = nombre, categoria = categoria, precioCentavos = precioCentavos, creadoEn = 0, actualizadoEn = 0),
    )

suspend fun AppDatabase.cliente(nombre: String, activo: Boolean = true, direccion: String? = null): Long =
    clienteDao().insertar(ClienteEntity(nombre = nombre, activo = activo, direccion = direccion))

/** Ítem de pedido: plato, precio y cantidad (el pedido se asigna al insertar). */
fun item(platoId: Long, nombre: String, precioCentavos: Long, cantidad: Int) =
    PedidoItemEntity(pedidoId = 0, platoId = platoId, nombrePlato = nombre, precioUnitarioCentavos = precioCentavos, cantidad = cantidad)

/** Inserta un pedido directo en la base (sin pasar por el repositorio). Las horas van como «HH:mm». */
suspend fun AppDatabase.pedido(
    clienteId: Long,
    fecha: LocalDate,
    totalCentavos: Long,
    items: List<PedidoItemEntity> = emptyList(),
    llevaVajilla: Boolean = true,
    entregadoPorId: Long? = null,
    horaEntrega: String? = null,
    recogidoPorId: Long? = null,
    fechaRecojo: LocalDate? = null,
    cobradoPorId: Long? = null,
    montoCobradoCentavos: Long? = null,
    fechaCobro: LocalDate? = null,
    metodoPago: MetodoPago? = if (montoCobradoCentavos != null) MetodoPago.EFECTIVO else null,
): Long = pedidoDao().insertarConItems(
    PedidoExternoEntity(
        fecha = fecha,
        clienteId = clienteId,
        llevaVajilla = llevaVajilla,
        entregadoPorId = entregadoPorId,
        horaEntrega = horaEntrega?.let(LocalTime::parse),
        recogidoPorId = recogidoPorId,
        fechaRecojo = fechaRecojo,
        totalCentavos = totalCentavos,
        montoCobradoCentavos = montoCobradoCentavos,
        cobradoPorId = cobradoPorId,
        fechaCobro = fechaCobro,
        metodoPago = metodoPago,
        creadoEn = 0,
        actualizadoEn = 0,
    ),
    items,
)
