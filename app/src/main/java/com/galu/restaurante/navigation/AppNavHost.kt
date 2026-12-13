package com.galu.restaurante.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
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
import com.galu.restaurante.feature.platos.ui.OnboardingPlatosScreen
import com.galu.restaurante.feature.platos.ui.PlatoEditScreen
import com.galu.restaurante.feature.platos.ui.PlatosScreen

/** Barra inferior con las 5 pestañas y el grafo de navegación de la app. */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    viewModel: AppViewModel = hiltViewModel(),
) {
    val entradaActual by navController.currentBackStackEntryAsState()
    val destino = entradaActual?.destination
    val enPestana = Pestana.entries.any { destino.esPestana(it) }

    // Snackbar global: los mensajes se ven aunque la pantalla que los pidió ya se haya cerrado.
    val snackbar = remember { SnackbarHostState() }
    val recursos = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.mensajes.collect { mensaje ->
            val argumentos = mensaje.argumentos.toTypedArray()
            val texto = if (mensaje.cantidad != null) {
                recursos.getQuantityString(mensaje.texto, mensaje.cantidad, *argumentos)
            } else {
                recursos.getString(mensaje.texto, *argumentos)
            }
            snackbar.showSnackbar(texto)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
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
            composable<PlatosRuta> {
                PlatosScreen(
                    onNuevoPlato = { navController.navigate(PlatoEditRuta()) },
                    onEditarPlato = { navController.navigate(PlatoEditRuta(it)) },
                    onAgregarDesdeCatalogo = { navController.navigate(OnboardingPlatosRuta) },
                )
            }
            composable<PlatoEditRuta> { entrada -> PlatoEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<OnboardingPlatosRuta> { entrada ->
                OnboardingPlatosScreen(
                    onTerminado = { navController.volverDesde(entrada) },
                    onVolver = { navController.volverDesde(entrada) },
                )
            }
            composable<AjustesRuta> { entrada -> AjustesScreen(onVolver = { navController.volverDesde(entrada) }) }
        }
    }
}

private fun NavDestination?.esPestana(pestana: Pestana): Boolean =
    this?.hierarchy?.any { it.hasRoute(pestana.ruta::class) } == true

/**
 * Vuelve atrás solo si [entrada] es la pantalla visible. Evita que un doble toque en «atrás»
 * (o un «terminado» repetido) saque también la pestaña de abajo.
 */
private fun NavHostController.volverDesde(entrada: NavBackStackEntry) {
    if (entrada.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) popBackStack()
}

/** Cambia de pestaña guardando el estado de la anterior y recuperando el de la nueva. */
private fun NavHostController.irAPestana(pestana: Pestana) {
    navigate(pestana.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
