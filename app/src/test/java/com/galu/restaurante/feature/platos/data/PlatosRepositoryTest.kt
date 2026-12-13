package com.galu.restaurante.feature.platos.data

import com.galu.restaurante.core.data.ResultadoBorrado
import com.galu.restaurante.core.data.ResultadoGuardado
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.files.AlmacenFotos
import com.galu.restaurante.feature.pedidos.data.ClienteEntity
import com.galu.restaurante.feature.pedidos.data.PedidoExternoEntity
import com.galu.restaurante.feature.pedidos.data.PedidoItemEntity
import com.galu.restaurante.prueba.baseEnMemoria
import com.galu.restaurante.prueba.contexto
import com.galu.restaurante.prueba.relojFijo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class PlatosRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: PlatosRepository
    private val carpetaFotos = File(contexto().filesDir, "fotos")

    @Before
    fun crear() {
        db = baseEnMemoria()
        repo = PlatosRepository(db, db.platoDao(), AlmacenFotos(contexto(), relojFijo), relojFijo)
        carpetaFotos.mkdirs()
    }

    @After
    fun cerrar() {
        db.close()
        carpetaFotos.deleteRecursively()
    }

    private fun nuevo(nombre: String, foto: String? = null) =
        PlatoEntity(nombre = nombre, categoria = "Platos", precioCentavos = 2500, fotoRuta = foto, creadoEn = 0, actualizadoEn = 0)

    private suspend fun guardarNuevo(nombre: String, foto: String? = null): Long =
        (repo.guardar(nuevo(nombre, foto)) as ResultadoGuardado.Guardado).id

    private fun fotoFalsa(nombre: String): String =
        File(carpetaFotos, nombre).apply { writeText("jpg") }.absolutePath

    @Test
    fun guardar_ponFechasYLimpiaTextos() = runTest {
        val id = guardarNuevo("  Silpancho  ")
        val plato = db.platoDao().obtenerPorId(id)!!
        assertEquals("Silpancho", plato.nombre)
        assertEquals(relojFijo.millis(), plato.creadoEn)
        assertEquals(relojFijo.millis(), plato.actualizadoEn)
    }

    @Test
    fun guardar_nombreRepetidoDaError() = runTest {
        guardarNuevo("Silpancho")
        assertEquals(ResultadoGuardado.NombreRepetido, repo.guardar(nuevo("SILPANCHO ")))
        assertEquals(1, db.platoDao().observar(true).first().size)
    }

    @Test
    fun guardar_mismoPlatoConSuNombreNoEsRepetido() = runTest {
        val id = guardarNuevo("Silpancho")
        val plato = db.platoDao().obtenerPorId(id)!!
        assertTrue(repo.guardar(plato.copy(precioCentavos = 3000)) is ResultadoGuardado.Guardado)
        assertEquals(3000L, db.platoDao().obtenerPorId(id)!!.precioCentavos)
    }

    @Test
    fun borrar_platoConUsos_devuelveTieneHistorialYSigueExistiendo() = runTest {
        val id = guardarNuevo("Silpancho")
        val cliente = db.clienteDao().insertar(ClienteEntity(nombre = "Notaría López"))
        val pedido = db.pedidoExternoDao().insertar(
            PedidoExternoEntity(fecha = LocalDate.of(2026, 12, 7), clienteId = cliente, totalCentavos = 2500, creadoEn = 0, actualizadoEn = 0),
        )
        db.pedidoItemDao().insertar(
            PedidoItemEntity(pedidoId = pedido, platoId = id, nombrePlato = "Silpancho", precioUnitarioCentavos = 2500, cantidad = 1),
        )

        assertEquals(ResultadoBorrado.TieneHistorial, repo.borrar(id))
        assertNotNull(db.platoDao().obtenerPorId(id))

        repo.desactivar(id)
        assertFalse(db.platoDao().obtenerPorId(id)!!.activo)
        repo.activar(id)
        assertTrue(db.platoDao().obtenerPorId(id)!!.activo)
    }

    @Test
    fun borrar_platoSinUsos_loEliminaConSuFoto() = runTest {
        val foto = fotoFalsa("plato_1_1.jpg")
        val id = guardarNuevo("Chairo", foto)

        assertEquals(ResultadoBorrado.Borrado, repo.borrar(id))
        assertNull(db.platoDao().obtenerPorId(id))
        assertFalse(File(foto).exists())
    }

    @Test
    fun guardar_alCambiarLaFoto_borraElArchivoAnterior() = runTest {
        val anterior = fotoFalsa("plato_1_100.jpg")
        val id = guardarNuevo("Silpancho", anterior)
        val nueva = fotoFalsa("plato_1_200.jpg")

        repo.guardar(db.platoDao().obtenerPorId(id)!!.copy(fotoRuta = nueva))

        assertFalse(File(anterior).exists())
        assertTrue(File(nueva).exists())
        assertEquals(nueva, db.platoDao().obtenerPorId(id)!!.fotoRuta)
    }

    @Test
    fun guardar_alQuitarLaFoto_borraElArchivo() = runTest {
        val foto = fotoFalsa("plato_1_100.jpg")
        val id = guardarNuevo("Silpancho", foto)

        repo.guardar(db.platoDao().obtenerPorId(id)!!.copy(fotoRuta = null))

        assertFalse(File(foto).exists())
    }

    @Test
    fun guardar_platoNuevo_renombraLaFotoConSuId() = runTest {
        val foto = fotoFalsa("plato_nuevo_500.jpg")
        val id = guardarNuevo("Silpancho", foto)

        val ruta = db.platoDao().obtenerPorId(id)!!.fotoRuta!!
        assertEquals("plato_${id}_500.jpg", File(ruta).name)
        assertTrue(File(ruta).exists())
        assertFalse(File(foto).exists())
    }

    @Test
    fun crearDesdeCatalogo_saltaLosQueYaExisten() = runTest {
        guardarNuevo("Silpancho")
        val creados = repo.crearDesdeCatalogo(
            listOf(
                PlatoNuevo("silpancho", "Platos", 2500),
                PlatoNuevo("Chairo", "Sopas", 1200),
                PlatoNuevo("Salteña", "Desayunos y masitas", 0),
            ),
        )
        assertEquals(2, creados)
        assertEquals(3, db.platoDao().observar(true).first().size)
    }
}
