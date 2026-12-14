package com.galu.restaurante.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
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
import androidx.navigation.toRoute
import com.galu.restaurante.feature.ajustes.ui.AjustesScreen
import com.galu.restaurante.feature.finanzas.ui.CierreDiaScreen
import com.galu.restaurante.feature.finanzas.ui.DiaDetalleScreen
import com.galu.restaurante.feature.finanzas.ui.FinanzasScreen
import com.galu.restaurante.feature.finanzas.ui.GastoOtroEditScreen
import com.galu.restaurante.feature.hoy.ui.HoyScreen
import com.galu.restaurante.feature.insumos.ui.CompraEditScreen
import com.galu.restaurante.feature.insumos.ui.InsumoDetalleScreen
import com.galu.restaurante.feature.insumos.ui.InsumoEditScreen
import com.galu.restaurante.feature.insumos.ui.InsumosScreen
import com.galu.restaurante.feature.insumos.ui.UnidadEditScreen
import com.galu.restaurante.feature.insumos.ui.UnidadesScreen
import com.galu.restaurante.feature.pedidos.ui.ClienteDetalleScreen
import com.galu.restaurante.feature.pedidos.ui.ClienteEditScreen
import com.galu.restaurante.feature.pedidos.ui.ClientesScreen
import com.galu.restaurante.feature.pedidos.ui.PedidoEditScreen
import com.galu.restaurante.feature.pedidos.ui.PedidosScreen
import com.galu.restaurante.feature.personal.ui.EmpleadoDetalleScreen
import com.galu.restaurante.feature.personal.ui.EmpleadoEditScreen
import com.galu.restaurante.feature.personal.ui.PagoEditScreen
import com.galu.restaurante.feature.personal.ui.PersonalScreen
import com.galu.restaurante.feature.platos.ui.BuscarFotoScreen
import com.galu.restaurante.feature.platos.ui.OnboardingPlatosScreen
import com.galu.restaurante.feature.platos.ui.PlatoEditScreen
import com.galu.restaurante.feature.platos.ui.PlatoEditViewModel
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
            val accion = mensaje.accion
            if (accion == null) {
                snackbar.showSnackbar(texto)
            } else {
                val resultado = snackbar.showSnackbar(
                    message = texto,
                    actionLabel = recursos.getString(accion.etiqueta),
                    duration = SnackbarDuration.Long,
                )
                if (resultado == SnackbarResult.ActionPerformed) viewModel.ejecutar(accion)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        // Cada pantalla maneja sus propios márgenes del sistema; aquí solo se reserva la barra.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (enPestana) {
                val mostrarEtiquetas = LocalDensity.current.fontScale < 1.5f
                NavigationBar {
                    Pestana.entries.forEach { pestana ->
                        val etiqueta = stringResource(pestana.etiqueta)
                        NavigationBarItem(
                            selected = destino.esPestana(pestana),
                            onClick = { navController.irAPestana(pestana) },
                            modifier = Modifier.testTag("pestana_${pestana.name}"),
                            icon = { Icon(pestana.icono, contentDescription = if (mostrarEtiquetas) null else etiqueta) },
                            label = if (mostrarEtiquetas) ({ Text(etiqueta) }) else null,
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
            composable<HoyRuta> {
                HoyScreen(
                    onAbrirAjustes = { navController.navigate(AjustesRuta()) },
                    onAbrirRespaldo = { navController.navigate(AjustesRuta(mostrarRespaldo = true)) },
                    onAbrirCierre = { navController.navigate(CierreDiaRuta(it.toEpochDay())) },
                    onAbrirDia = { navController.navigate(DiaDetalleRuta(it.toEpochDay())) },
                    onIrAPedidos = { navController.irAPestana(Pestana.PEDIDOS) },
                    onIrAPersonal = { navController.irAPestana(Pestana.PERSONAL) },
                    onIrAFinanzas = { navController.irAPestana(Pestana.FINANZAS) },
                    onNuevoPedido = { navController.navigate(PedidoEditRuta(fecha = it.toEpochDay())) },
                    onNuevaCompra = { navController.navigate(CompraEditRuta()) },
                    onNuevoGasto = { navController.navigate(GastoOtroEditRuta()) },
                )
            }
            composable<PedidosRuta> {
                PedidosScreen(
                    onNuevoPedido = { fecha, empleadoId ->
                        navController.navigate(PedidoEditRuta(fecha = fecha?.toEpochDay(), empleadoId = empleadoId))
                    },
                    onEditarPedido = { navController.navigate(PedidoEditRuta(id = it)) },
                    onClientes = { navController.navigate(ClientesRuta) },
                )
            }
            composable<FinanzasRuta> {
                FinanzasScreen(
                    onAbrirDia = { navController.navigate(DiaDetalleRuta(it.toEpochDay())) },
                    onAbrirCierre = { navController.navigate(CierreDiaRuta(it.toEpochDay())) },
                    onNuevaCompra = { navController.navigate(CompraEditRuta()) },
                    onEditarCompra = { navController.navigate(CompraEditRuta(id = it)) },
                    onRepetirCompra = { navController.navigate(CompraEditRuta(copiarDeId = it)) },
                    onAbrirInsumos = { navController.navigate(InsumosRuta) },
                    onAbrirUnidades = { navController.navigate(UnidadesRuta) },
                    onNuevoPago = { navController.navigate(PagoEditRuta()) },
                    onEditarPago = { navController.navigate(PagoEditRuta(id = it)) },
                    onNuevoGasto = { navController.navigate(GastoOtroEditRuta()) },
                    onEditarGasto = { navController.navigate(GastoOtroEditRuta(id = it)) },
                )
            }
            composable<CierreDiaRuta> { entrada -> CierreDiaScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<GastoOtroEditRuta> { entrada -> GastoOtroEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<DiaDetalleRuta> { entrada ->
                DiaDetalleScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onAbrirCierre = { navController.navigate(CierreDiaRuta(it.toEpochDay())) },
                    onEditarPedido = { navController.navigate(PedidoEditRuta(id = it)) },
                    onEditarCompra = { navController.navigate(CompraEditRuta(id = it)) },
                    onEditarPago = { navController.navigate(PagoEditRuta(id = it)) },
                    onEditarGasto = { navController.navigate(GastoOtroEditRuta(id = it)) },
                    onIrAPersonal = { navController.irAPestana(Pestana.PERSONAL) },
                )
            }
            composable<PersonalRuta> {
                PersonalScreen(
                    onNuevoEmpleado = { navController.navigate(EmpleadoEditRuta()) },
                    onAbrirEmpleado = { navController.navigate(EmpleadoDetalleRuta(it)) },
                    onAbrirPedidos = { empleadoId, fecha ->
                        navController.navigate(PedidosEmpleadoRuta(empleadoId, fecha.toEpochDay()))
                    },
                )
            }
            composable<PlatosRuta> {
                PlatosScreen(
                    onNuevoPlato = { navController.navigate(PlatoEditRuta()) },
                    onEditarPlato = { navController.navigate(PlatoEditRuta(it)) },
                    onAgregarDesdeCatalogo = { navController.navigate(OnboardingPlatosRuta) },
                )
            }
            composable<PlatoEditRuta> { entrada ->
                PlatoEditScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onBuscarFoto = { nombre, descripcion ->
                        if (navController.currentBackStackEntry == entrada) {
                            navController.navigate(BuscarFotoRuta(nombre, entrada.toRoute<PlatoEditRuta>().id, descripcion))
                        }
                    },
                )
            }
            composable<BuscarFotoRuta> { entrada ->
                val editor = remember(entrada) { navController.getBackStackEntry<PlatoEditRuta>() }
                val modeloEditor: PlatoEditViewModel = hiltViewModel(editor)
                BuscarFotoScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onUsarFoto = modeloEditor::usarFotoInternet,
                )
            }
            composable<OnboardingPlatosRuta> { entrada ->
                OnboardingPlatosScreen(
                    onTerminado = { navController.volverDesde(entrada) },
                    onVolver = { navController.volverDesde(entrada) },
                )
            }
            composable<CompraEditRuta> { entrada -> CompraEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<InsumosRuta> { entrada ->
                InsumosScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onNuevoInsumo = { navController.navigate(InsumoEditRuta()) },
                    onAbrirInsumo = { navController.navigate(InsumoDetalleRuta(it)) },
                )
            }
            composable<InsumoDetalleRuta> { entrada ->
                val id = entrada.toRoute<InsumoDetalleRuta>().id
                InsumoDetalleScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onEditarInsumo = { navController.navigate(InsumoEditRuta(id)) },
                    onEditarCompra = { navController.navigate(CompraEditRuta(id = it)) },
                )
            }
            composable<InsumoEditRuta> { entrada -> InsumoEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<UnidadesRuta> { entrada ->
                UnidadesScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onNuevaUnidad = { navController.navigate(UnidadEditRuta()) },
                    onEditarUnidad = { navController.navigate(UnidadEditRuta(it)) },
                )
            }
            composable<UnidadEditRuta> { entrada -> UnidadEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<EmpleadoEditRuta> { entrada -> EmpleadoEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<EmpleadoDetalleRuta> { entrada ->
                val id = entrada.toRoute<EmpleadoDetalleRuta>().id
                EmpleadoDetalleScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onEditarEmpleado = { navController.navigate(EmpleadoEditRuta(id)) },
                    onRegistrarPago = { periodo, monto ->
                        navController.navigate(
                            PagoEditRuta(empleadoId = id, periodo = periodo.toString(), montoCentavos = monto),
                        )
                    },
                    onEditarPago = { navController.navigate(PagoEditRuta(id = it)) },
                    onAbrirPedidos = { fecha -> navController.navigate(PedidosEmpleadoRuta(id, fecha.toEpochDay())) },
                )
            }
            composable<PagoEditRuta> { entrada -> PagoEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<PedidosEmpleadoRuta> { entrada ->
                PedidosScreen(
                    onNuevoPedido = { fecha, empleadoId ->
                        navController.navigate(PedidoEditRuta(fecha = fecha?.toEpochDay(), empleadoId = empleadoId))
                    },
                    onEditarPedido = { navController.navigate(PedidoEditRuta(id = it)) },
                    onVolver = { navController.volverDesde(entrada) },
                )
            }
            composable<PedidoEditRuta> { entrada -> PedidoEditScreen(onVolver = { navController.volverDesde(entrada) }) }
            composable<ClientesRuta> { entrada ->
                ClientesScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onNuevoCliente = { navController.navigate(ClienteEditRuta()) },
                    onAbrirCliente = { navController.navigate(ClienteDetalleRuta(it)) },
                )
            }
            composable<ClienteDetalleRuta> { entrada ->
                val id = entrada.toRoute<ClienteDetalleRuta>().id
                ClienteDetalleScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onEditarCliente = { navController.navigate(ClienteEditRuta(id)) },
                    onEditarPedido = { navController.navigate(PedidoEditRuta(id = it)) },
                )
            }
            composable<ClienteEditRuta> { entrada ->
                ClienteEditScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    // Un cliente borrado ya no tiene detalle: se vuelve a la lista de clientes.
                    onBorrado = {
                        if (entrada.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            navController.popBackStack<ClientesRuta>(inclusive = false)
                        }
                    },
                )
            }
            composable<AjustesRuta> { entrada ->
                AjustesScreen(
                    onVolver = { navController.volverDesde(entrada) },
                    onAbrirUnidades = { navController.navigate(UnidadesRuta) },
                    onAbrirInsumos = { navController.navigate(InsumosRuta) },
                    mostrarRespaldo = entrada.toRoute<AjustesRuta>().mostrarRespaldo,
                )
            }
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
