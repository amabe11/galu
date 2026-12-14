package com.galu.restaurante

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import com.galu.restaurante.core.data.backup.ReinicioRespaldoActivity
import com.galu.restaurante.core.data.backup.RestauracionArchivos
import com.galu.restaurante.core.ui.LocalClock
import com.galu.restaurante.core.ui.theme.GaluTheme
import com.galu.restaurante.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var clock: Clock

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            val recuperacion = withContext(Dispatchers.IO) {
                runCatching { RestauracionArchivos(applicationContext).aplicarPendiente() }
            }
            if (recuperacion.isFailure) {
                Toast.makeText(this@MainActivity, R.string.respaldo_error_restaurar, Toast.LENGTH_LONG).show()
                finish()
                return@launch
            }
            if (intent.hasExtra(ReinicioRespaldoActivity.RESULTADO) || recuperacion.getOrDefault(false)) {
                val restaurado = intent.getBooleanExtra(ReinicioRespaldoActivity.RESULTADO, true)
                intent.removeExtra(ReinicioRespaldoActivity.RESULTADO)
                val mensaje = if (restaurado) R.string.respaldo_restaurado else R.string.respaldo_error_restaurar
                Toast.makeText(this@MainActivity, mensaje, Toast.LENGTH_LONG).show()
            }
            setContent {
                CompositionLocalProvider(LocalClock provides clock) {
                    GaluTheme {
                        AppNavHost()
                    }
                }
            }
        }
    }
}
