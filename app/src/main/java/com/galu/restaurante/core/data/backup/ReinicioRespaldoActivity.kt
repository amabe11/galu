package com.galu.restaurante.core.data.backup

import android.content.Intent
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.galu.restaurante.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Vive en otro proceso para reemplazar los archivos con Room y DataStore cerrados. */
class ReinicioRespaldoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val anterior = intent.getIntExtra(PROCESO_ANTERIOR, 0)
        if (anterior > 0 && anterior != Process.myPid()) Process.killProcess(anterior)
        lifecycleScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                runCatching { RestauracionArchivos(applicationContext).aplicarPendiente() }
            }
            startActivity(Intent(this@ReinicioRespaldoActivity, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(RESULTADO, resultado.getOrDefault(false))
            })
            finish()
        }
    }

    companion object {
        const val PROCESO_ANTERIOR = "galu.proceso_anterior"
        const val RESULTADO = "galu.resultado_restauracion"
    }
}
