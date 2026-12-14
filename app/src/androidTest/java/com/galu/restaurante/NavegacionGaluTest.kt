package com.galu.restaurante

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.galu.restaurante.navigation.Pestana
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavegacionGaluTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun recorreLasCincoPestanasYVuelveAHoy() {
        compose.waitUntil(15_000) { runCatching { compose.onNodeWithTag("pestana_HOY").fetchSemanticsNode() }.isSuccess }
        for (pestana in Pestana.entries + Pestana.HOY) {
            val boton = compose.onNodeWithTag("pestana_${pestana.name}")
            boton.performClick()
            boton.assertIsSelected()
        }
    }
}
