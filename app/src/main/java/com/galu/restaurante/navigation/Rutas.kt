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
