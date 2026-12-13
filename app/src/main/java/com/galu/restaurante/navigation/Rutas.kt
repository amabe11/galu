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
data object AjustesRuta

/** Crear (id nulo) o editar un plato. */
@Serializable
data class PlatoEditRuta(val id: Long? = null)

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
