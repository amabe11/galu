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
