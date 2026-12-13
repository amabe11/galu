package com.galu.restaurante.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Today
import androidx.compose.ui.graphics.vector.ImageVector
import com.galu.restaurante.R

/** Los 5 destinos de la barra inferior, en orden. */
enum class Pestana(val ruta: Any, @param:StringRes val etiqueta: Int, val icono: ImageVector) {
    HOY(HoyRuta, R.string.pestana_hoy, Icons.Filled.Today),
    PEDIDOS(PedidosRuta, R.string.pestana_pedidos, Icons.Filled.DeliveryDining),
    FINANZAS(FinanzasRuta, R.string.pestana_finanzas, Icons.Filled.AccountBalanceWallet),
    PERSONAL(PersonalRuta, R.string.pestana_personal, Icons.Filled.Groups),
    PLATOS(PlatosRuta, R.string.pestana_platos, Icons.Filled.RestaurantMenu),
}
