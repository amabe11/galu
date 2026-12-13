package com.galu.restaurante.core.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.Clock

/**
 * Reloj inyectado, disponible para los componentes de interfaz (por ejemplo, el botón «Ahora»).
 * MainActivity lo provee con el `Clock` de Hilt.
 */
val LocalClock = staticCompositionLocalOf<Clock> { error("LocalClock no fue provisto") }
