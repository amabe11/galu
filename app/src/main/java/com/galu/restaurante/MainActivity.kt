package com.galu.restaurante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.galu.restaurante.core.ui.LocalClock
import com.galu.restaurante.core.ui.theme.GaluTheme
import com.galu.restaurante.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import java.time.Clock
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var clock: Clock

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalClock provides clock) {
                GaluTheme {
                    AppNavHost()
                }
            }
        }
    }
}
