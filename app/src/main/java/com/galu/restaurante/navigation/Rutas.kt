package com.galu.restaurante.navigation

import kotlinx.serialization.Serializable

// Rutas type-safe de la app (ESPECIFICACION §3.2). Las de cada formulario se agregan en su fase.

@Serializable
data object HoyRuta

@Serializable
data object PedidosRuta

@Serializable
data object FinanzasRuta

@Serializable
data object PersonalRuta

@Serializable
data object PlatosRuta

@Serializable
data class AjustesRuta(val mostrarRespaldo: Boolean = false)

/** Cierre del día [fecha] (epochDay): si ya existe se edita. */
@Serializable
data class CierreDiaRuta(val fecha: Long)

/** Crear (id nulo) o editar un otro gasto. */
@Serializable
data class GastoOtroEditRuta(val id: Long? = null)

/** Todo lo de un día: cierre, pedidos cobrados, compras, pagos, otros gastos y asistencia. */
@Serializable
data class DiaDetalleRuta(val fecha: Long)

/** Crear (id nulo) o editar un plato. */
@Serializable
data class PlatoEditRuta(val id: Long? = null)

@Serializable
data class BuscarFotoRuta(val nombre: String, val platoId: Long?, val ofrecerDescripcion: Boolean)

/** Primer uso de Platos, abierto desde el menú ⋮ («Agregar desde catálogo boliviano»). */
@Serializable
data object OnboardingPlatosRuta

/**
 * Crear (id nulo) o editar una compra. Con [copiarDeId] («Repetir compra») se copian los datos
 * de esa compra con la fecha de hoy.
 */
@Serializable
data class CompraEditRuta(val id: Long? = null, val copiarDeId: Long? = null)

/** Catálogo de insumos. */
@Serializable
data object InsumosRuta

@Serializable
data class InsumoEditRuta(val id: Long? = null)

/** Historial de compras de un insumo. */
@Serializable
data class InsumoDetalleRuta(val id: Long)

/** Unidades de medida. */
@Serializable
data object UnidadesRuta

@Serializable
data class UnidadEditRuta(val id: Long? = null)

@Serializable
data class EmpleadoEditRuta(val id: Long? = null)

/** Resumen mensual de un empleado. */
@Serializable
data class EmpleadoDetalleRuta(val id: Long)

/**
 * Crear (id nulo) o editar un pago de sueldo. Desde el detalle del empleado llegan ya elegidos
 * el [empleadoId], el [periodo] («2026-12») y el monto sugerido (el saldo).
 */
@Serializable
data class PagoEditRuta(
    val id: Long? = null,
    val empleadoId: Long? = null,
    val periodo: String? = null,
    val montoCentavos: Long? = null,
)

/**
 * Crear (id nulo) o editar un pedido. Un pedido nuevo puede traer la [fecha] (epochDay) y el
 * empleado que lo llevó ([empleadoId]), cuando se crea desde los pedidos de un empleado.
 */
@Serializable
data class PedidoEditRuta(val id: Long? = null, val fecha: Long? = null, val empleadoId: Long? = null)

/** Pedidos que un empleado llevó, recogió o cobró un día (desde Personal). [fecha] en epochDay. */
@Serializable
data class PedidosEmpleadoRuta(val empleadoId: Long, val fecha: Long)

@Serializable
data object ClientesRuta

@Serializable
data class ClienteDetalleRuta(val id: Long)

@Serializable
data class ClienteEditRuta(val id: Long? = null)
