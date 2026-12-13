package com.galu.restaurante.feature.platos.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.platos.data.PlatosRepository
import com.galu.restaurante.prueba.MainDispatcherRule
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Fotos de punta a punta: procesar una imagen real, guardarla o descartarla. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlatoEditFotosTest {

    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var repo: PlatosRepository
    private val carpetaFotos = File(contexto().filesDir, "fotos")

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo)
    }

    @After
    fun cerrar() {
        db.close()
        carpetaFotos.deleteRecursively()
    }

    /** Imagen de prueba de 2000×1000 en el caché. */
    private fun imagenDePrueba(): Uri {
        val archivo = File(contexto().cacheDir, "prueba.jpg")
        val bitmap = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        archivo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return Uri.fromFile(archivo)
    }

    private fun fotosGuardadas(): List<File> = carpetaFotos.listFiles()?.toList().orEmpty()

    /** Crea el ViewModel dentro de un ViewModelStore para poder cerrarlo como lo hace Android. */
    private fun crearViewModel(store: ViewModelStore): PlatoEditViewModel {
        val factory = viewModelFactory {
            initializer {
                PlatoEditViewModel(SavedStateHandle(), repo, Mensajes(), CoroutineScope(Dispatchers.IO))
            }
        }
        return ViewModelProvider.create(store, factory)[PlatoEditViewModel::class]
    }

    @Test
    fun fotoElegida_seAchicaA1024YSeGuardaAlGuardarElPlato() = runTest {
        val vm = crearViewModel(ViewModelStore())
        vm.uiState.first { !it.cargando }

        vm.fotoElegida(imagenDePrueba())
        val ruta = vm.uiState.first { it.fotoRuta != null }.fotoRuta!!
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        File(ruta).inputStream().use { BitmapFactory.decodeStream(it, null, opciones) }
        assertEquals(1024, opciones.outWidth)
        assertEquals(512, opciones.outHeight)

        vm.cambiarNombre("Silpancho")
        vm.cambiarCategoria("Platos")
        vm.cambiarPrecio("25")
        vm.guardar()
        vm.uiState.first { it.terminado }

        val plato = db.platoDao().observar(true).first().single()
        assertNotNull(plato.fotoRuta)
        assertEquals("plato_${plato.id}_${relojFijo.millis()}.jpg", File(plato.fotoRuta!!).name)
        assertEquals(listOf(File(plato.fotoRuta!!).name), fotosGuardadas().map { it.name })
    }

    @Test
    fun salirSinGuardar_borraLaFotoNueva() = runTest {
        val store = ViewModelStore()
        val vm = crearViewModel(store)
        vm.uiState.first { !it.cargando }
        vm.fotoElegida(imagenDePrueba())
        val ruta = vm.uiState.first { it.fotoRuta != null }.fotoRuta!!
        assertTrue(File(ruta).exists())

        store.clear() // Android cierra la pantalla sin guardar.

        esperarHasta { !File(ruta).exists() }
        assertFalse(File(ruta).exists())
        assertTrue(db.platoDao().observar(true).first().isEmpty())
    }

    /** Espera (en tiempo real) a que se cumpla la condición; el borrado corre en otro hilo. */
    private fun esperarHasta(condicion: () -> Boolean) = runBlocking {
        withTimeout(5_000) { while (!condicion()) delay(20) }
    }
}
