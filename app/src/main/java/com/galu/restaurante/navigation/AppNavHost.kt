package com.galu.restaurante.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.galu.restaurante.feature.ajustes.ui.AjustesScreen
import com.galu.restaurante.feature.finanzas.ui.FinanzasScreen
import com.galu.restaurante.feature.hoy.ui.HoyScreen
import com.galu.restaurante.feature.pedidos.ui.PedidosScreen
import com.galu.restaurante.feature.personal.ui.PersonalScreen
import com.galu.restaurante.feature.platos.ui.PlatosScreen

/** Barra inferior con las 5 pestañas y el grafo de navegación de la app. */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val entradaActual by navController.currentBackStackEntryAsState()
    val destino = entradaActual?.destination
    val enPestana = Pestana.entries.any { destino.esPestana(it) }

    Scaffold(
        // Cada pantalla maneja sus propios márgenes del sistema; aquí solo se reserva la barra.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (enPestana) {
                NavigationBar {
                    Pestana.entries.forEach { pestana ->
                        NavigationBarItem(
                            selected = destino.esPestana(pestana),
                            onClick = { navController.irAPestana(pestana) },
                            icon = { Icon(pestana.icono, contentDescription = null) },
                            label = { Text(stringResource(pestana.etiqueta)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HoyRuta,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable<HoyRuta> { HoyScreen(onAbrirAjustes = { navController.navigate(AjustesRuta) }) }
            composable<PedidosRuta> { PedidosScreen() }
            composable<FinanzasRuta> { FinanzasScreen() }
            composable<PersonalRuta> { PersonalScreen() }
            composable<PlatosRuta> { PlatosScreen() }
            composable<AjustesRuta> { AjustesScreen(onVolver = { navController.popBackStack() }) }
        }
    }
}

private fun NavDestination?.esPestana(pestana: Pestana): Boolean =
    this?.hierarchy?.any { it.hasRoute(pestana.ruta::class) } == true

/** Cambia de pestaña guardando el estado de la anterior y recuperando el de la nueva. */
private fun NavHostController.irAPestana(pestana: Pestana) {
    navigate(pestana.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
