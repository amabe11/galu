package com.galu.restaurante.feature.insumos.ui

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.galu.restaurante.R
import com.galu.restaurante.core.domain.Dinero
import com.galu.restaurante.core.domain.Fechas
import com.galu.restaurante.core.domain.Unidades
import com.galu.restaurante.core.ui.Mensajes
import com.galu.restaurante.feature.insumos.data.CompraDetalle
import com.galu.restaurante.feature.insumos.data.CompraInsumoEntity
import com.galu.restaurante.feature.insumos.data.ComprasRepository
import com.galu.restaurante.feature.insumos.data.InsumoEntity
import com.galu.restaurante.feature.insumos.data.InsumosRepository
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity
import com.galu.restaurante.feature.insumos.data.UnidadesRepository
import com.galu.restaurante.navigation.CompraEditRuta
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** «Última compra: 4 qq a Bs 560,00 el 05/12». */
data class AyudaUltimaCompra(val cantidad: String, val precio: String, val fecha: String)

data class CompraEditUiState(
    val cargando: Boolean = true,
    val esNuevo: Boolean = true,
    val fecha: LocalDate,
    val insumos: List<InsumoEntity> = emptyList(),
    val insumo: InsumoEntity? = null,
    val unidades: List<UnidadMedidaEntity> = emptyList(),
    val unidad: UnidadMedidaEntity? = null,
    val cantidadTexto: String = "",
    val precioTexto: String = "",
    val proveedor: String = "",
    val nota: String = "",
    val proveedores: List<String> = emptyList(),
    /** Cálculo en vivo: «Bs 150,00/qq · Bs 3,26/kg». Nulo si faltan datos. */
    val calculo: String? = null,
    val ultimaCompra: AyudaUltimaCompra? = null,
    @param:StringRes val errorFecha: Int? = null,
    @param:StringRes val errorInsumo: Int? = null,
    @param:StringRes val errorCantidad: Int? = null,
    @param:StringRes val errorUnidad: Int? = null,
    @param:StringRes val errorPrecio: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    /** La pantalla tiene que cerrarse (se guardó o se borró). */
    val terminado: Boolean = false,
)

/** Lo que el usuario va llenando; la lista de opciones y los cálculos se derivan de aquí. */
private data class Formulario(
    val cargando: Boolean = true,
    val fecha: LocalDate,
    val insumoId: Long? = null,
    val unidadId: Long? = null,
    val cantidadTexto: String = "",
    val precioTexto: String = "",
    val proveedor: String = "",
    val nota: String = "",
    val ultima: CompraDetalle? = null,
    /** Insumo o unidad elegidos que no están en las listas de activos (inactivos o recién creados). */
    val insumoExtra: InsumoEntity? = null,
    val unidadExtra: UnidadMedidaEntity? = null,
    val errorFecha: Int? = null,
    val errorInsumo: Int? = null,
    val errorCantidad: Int? = null,
    val errorUnidad: Int? = null,
    val errorPrecio: Int? = null,
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    val terminado: Boolean = false,
)

/** Crear, editar o repetir una compra de insumo. */
@HiltViewModel
class CompraEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val compras: ComprasRepository,
    private val insumos: InsumosRepository,
    private val unidades: UnidadesRepository,
    private val mensajes: Mensajes,
    private val clock: Clock,
) : ViewModel() {

    private val ruta = savedStateHandle.toRoute<CompraEditRuta>()
    private val compraId: Long? = ruta.id
    private var creadoEn: Long = 0

    private val hoy: LocalDate get() = LocalDate.now(clock)

    private val formulario = MutableStateFlow(Formulario(fecha = hoy))

    val uiState: StateFlow<CompraEditUiState> = combine(
        formulario,
        insumos.observar(incluirInactivos = false).map { lista -> lista.map { it.insumo } },
        unidades.observarActivas(),
        compras.proveedores(),
    ) { form, insumosActivos, unidadesActivas, proveedores ->
        val listaInsumos = conExtra(insumosActivos, form.insumoExtra) { it.id }
        val listaUnidades = conExtra(unidadesActivas, form.unidadExtra) { it.id }
        val unidad = listaUnidades.find { it.id == form.unidadId }
        CompraEditUiState(
            cargando = form.cargando,
            esNuevo = compraId == null,
            fecha = form.fecha,
            insumos = listaInsumos,
            insumo = listaInsumos.find { it.id == form.insumoId },
            unidades = listaUnidades,
            unidad = unidad,
            cantidadTexto = form.cantidadTexto,
            precioTexto = form.precioTexto,
            proveedor = form.proveedor,
            nota = form.nota,
            proveedores = proveedores,
            calculo = calculo(form.cantidadTexto, form.precioTexto, unidad),
            ultimaCompra = form.ultima?.let(::ayudaDe),
            errorFecha = form.errorFecha,
            errorInsumo = form.errorInsumo,
            errorCantidad = form.errorCantidad,
            errorUnidad = form.errorUnidad,
            errorPrecio = form.errorPrecio,
            guardando = form.guardando,
            confirmarBorrado = form.confirmarBorrado,
            terminado = form.terminado,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompraEditUiState(fecha = hoy))

    init {
        viewModelScope.launch {
            // Al editar se carga la compra; al «Repetir compra» se copia todo con la fecha de hoy.
            val origen = (compraId ?: ruta.copiarDeId)?.let { compras.obtener(it) }
            if (origen == null) {
                formulario.update { it.copy(cargando = false) }
                return@launch
            }
            if (compraId != null) creadoEn = origen.creadoEn
            val insumo = insumos.obtener(origen.insumoId)
            val unidad = unidades.obtener(origen.unidadId)
            val ultima = compras.ultimaCompraDe(origen.insumoId, excluirId = compraId ?: 0)
            formulario.update {
                it.copy(
                    cargando = false,
                    fecha = if (compraId != null) origen.fecha else hoy,
                    insumoId = origen.insumoId,
                    unidadId = origen.unidadId,
                    cantidadTexto = Unidades.formatearCantidad(origen.cantidad),
                    precioTexto = Dinero.formatearSinSimbolo(origen.precioTotalCentavos),
                    proveedor = origen.proveedor.orEmpty(),
                    nota = origen.nota.orEmpty(),
                    ultima = ultima,
                    insumoExtra = insumo?.takeUnless { i -> i.activo },
                    unidadExtra = unidad?.takeUnless { u -> u.activo },
                )
            }
        }
    }

    fun cambiarFecha(fecha: LocalDate) = formulario.update { it.copy(fecha = fecha, errorFecha = null) }

    /** Al elegir el insumo se rellena la unidad de su última compra o, si no tiene, su unidad preferida. */
    fun elegirInsumo(insumo: InsumoEntity) {
        formulario.update { it.copy(insumoId = insumo.id, errorInsumo = null) }
        viewModelScope.launch { rellenarDesdeInsumo(insumo) }
    }

    /** «Crear «X»»: crea el insumo con la categoría «Otros» (o reactiva uno con ese nombre). */
    fun crearInsumo(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            val insumo = insumos.obtenerOCrear(nombre)
            formulario.update { it.copy(insumoId = insumo.id, insumoExtra = insumo, errorInsumo = null) }
            rellenarDesdeInsumo(insumo)
        }
    }

    fun elegirUnidad(unidad: UnidadMedidaEntity) = formulario.update { it.copy(unidadId = unidad.id, errorUnidad = null) }

    fun cambiarCantidad(texto: String) = formulario.update { it.copy(cantidadTexto = texto, errorCantidad = null) }

    fun cambiarPrecio(texto: String) = formulario.update { it.copy(precioTexto = texto, errorPrecio = null) }

    fun cambiarProveedor(texto: String) = formulario.update { it.copy(proveedor = texto) }

    fun cambiarNota(texto: String) = formulario.update { it.copy(nota = texto) }

    /** «Usar los mismos datos»: copia cantidad, unidad, precio y proveedor de la última compra. */
    fun usarMismosDatos() {
        val ultima = formulario.value.ultima ?: return
        val compra = ultima.compra
        viewModelScope.launch {
            val unidad = unidades.obtener(compra.unidadId)
            formulario.update {
                it.copy(
                    unidadId = compra.unidadId,
                    unidadExtra = unidad?.takeUnless { u -> u.activo } ?: it.unidadExtra,
                    cantidadTexto = Unidades.formatearCantidad(compra.cantidad),
                    precioTexto = Dinero.formatearSinSimbolo(compra.precioTotalCentavos),
                    proveedor = compra.proveedor ?: it.proveedor,
                    errorCantidad = null,
                    errorUnidad = null,
                    errorPrecio = null,
                )
            }
        }
    }

    fun guardar() {
        val form = formulario.value
        if (form.cargando || form.guardando) return
        val cantidad = Unidades.parsearCantidad(form.cantidadTexto)
        val precio = Dinero.parsear(form.precioTexto)?.takeIf { it > 0 }
        val errores = form.copy(
            errorFecha = if (form.fecha.isAfter(hoy)) R.string.compra_error_fecha else null,
            errorInsumo = if (form.insumoId == null) R.string.compra_error_insumo else null,
            errorCantidad = if (cantidad == null) R.string.compra_error_cantidad else null,
            errorUnidad = if (form.unidadId == null) R.string.compra_error_unidad else null,
            errorPrecio = if (precio == null) R.string.compra_error_precio else null,
        )
        val hayErrores = listOf(
            errores.errorFecha, errores.errorInsumo, errores.errorCantidad, errores.errorUnidad, errores.errorPrecio,
        ).any { it != null }
        if (hayErrores) {
            formulario.value = errores
            return
        }
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            compras.guardar(
                CompraInsumoEntity(
                    id = compraId ?: 0,
                    insumoId = form.insumoId!!,
                    fecha = form.fecha,
                    cantidad = cantidad!!,
                    unidadId = form.unidadId!!,
                    precioTotalCentavos = precio!!,
                    proveedor = form.proveedor,
                    nota = form.nota,
                    creadoEn = creadoEn,
                    actualizadoEn = 0,
                ),
            )
            mensajes.mostrar(R.string.guardado)
            formulario.update { it.copy(guardando = false, terminado = true) }
        }
    }

    fun pedirBorrar() = formulario.update { it.copy(confirmarBorrado = true) }

    fun cancelarBorrado() = formulario.update { it.copy(confirmarBorrado = false) }

    fun confirmarBorrado() {
        val id = compraId ?: return
        val nombre = uiState.value.insumo?.nombre.orEmpty()
        formulario.update { it.copy(confirmarBorrado = false) }
        viewModelScope.launch {
            borrarCompraConDeshacer(compras, mensajes, id, nombre)
            formulario.update { it.copy(terminado = true) }
        }
    }

    private suspend fun rellenarDesdeInsumo(insumo: InsumoEntity) {
        val ultima = compras.ultimaCompraDe(insumo.id, excluirId = compraId ?: 0)
        val activas = unidades.observarActivas().first()
        val sugerida = listOfNotNull(ultima?.compra?.unidadId, insumo.unidadPreferidaId)
            .firstOrNull { id -> activas.any { it.id == id } }
        formulario.update {
            if (it.insumoId != insumo.id) return@update it // ya eligió otro insumo
            it.copy(
                ultima = ultima,
                unidadId = sugerida ?: it.unidadId,
                errorUnidad = if (sugerida != null) null else it.errorUnidad,
            )
        }
    }

    private fun ayudaDe(ultima: CompraDetalle) = AyudaUltimaCompra(
        cantidad = "${Unidades.formatearCantidad(ultima.compra.cantidad)} ${ultima.unidadAbreviatura}",
        precio = Dinero.formatear(ultima.compra.precioTotalCentavos),
        fecha = Fechas.formatoDiaMes(ultima.compra.fecha, hoy),
    )
}

/** Cálculo en vivo del precio por unidad y por unidad base. */
internal fun calculo(cantidadTexto: String, precioTexto: String, unidad: UnidadMedidaEntity?): String? {
    unidad ?: return null
    val cantidad = Unidades.parsearCantidad(cantidadTexto) ?: return null
    val precio = Dinero.parsear(precioTexto)?.takeIf { it > 0 } ?: return null
    return Unidades.textoPrecios(Unidades.precios(precio, cantidad, unidad.tipo, unidad.factorABase), unidad.abreviatura)
}

/** Agrega [extra] a la lista si no está (por ejemplo, un insumo inactivo de una compra vieja). */
private fun <T> conExtra(lista: List<T>, extra: T?, id: (T) -> Long): List<T> =
    if (extra == null || lista.any { id(it) == id(extra) }) lista else lista + extra
