package com.galu.restaurante.feature.ajustes.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.R
import com.galu.restaurante.core.data.backup.ArchivosExportados
import com.galu.restaurante.core.data.backup.ExportacionesRepository
import com.galu.restaurante.core.data.backup.GestorRespaldo
import com.galu.restaurante.core.data.backup.InfoRespaldo
import com.galu.restaurante.core.data.backup.SolicitudCsv
import com.galu.restaurante.core.data.backup.TipoExportacion
import com.galu.restaurante.core.data.prefs.AjustesRepository
import com.galu.restaurante.core.di.AlcanceApp
import com.galu.restaurante.core.domain.ModoPeriodo
import com.galu.restaurante.core.domain.Periodo
import com.galu.restaurante.core.ui.Mensajes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class ConfirmacionRespaldo(val origen: Uri, val info: InfoRespaldo)
data class ArchivoCompartido(val uri: Uri, val mime: String)
data class RespaldoUiState(
    @param:StringRes val progreso: Int? = null,
    val confirmarRestauracion: ConfirmacionRespaldo? = null,
    val elegirCsv: Boolean = false,
    val csv: SolicitudCsv? = null,
)

@HiltViewModel
class RespaldoViewModel @Inject constructor(
    ajustes: AjustesRepository,
    private val gestor: GestorRespaldo,
    private val exportaciones: ExportacionesRepository,
    private val archivos: ArchivosExportados,
    private val mensajes: Mensajes,
    @param:AlcanceApp private val alcance: CoroutineScope,
) : ViewModel() {
    private val estado = MutableStateFlow(RespaldoUiState())
    val uiState = estado.asStateFlow()
    val ultimoRespaldo = ajustes.ultimoRespaldoMillis.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val primerDiaSemana = ajustes.primerDiaSemana.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayOfWeek.MONDAY)
    private val paraCompartir = Channel<ArchivoCompartido>(Channel.BUFFERED)
    val compartir = paraCompartir.receiveAsFlow()

    fun nombreRespaldo() = gestor.nombreRespaldo()

    fun guardarRespaldo(destino: Uri) = ejecutar(R.string.respaldo_creando, R.string.respaldo_error_crear) {
        gestor.crearRespaldo(destino)
        mensajes.mostrar(R.string.respaldo_guardado)
    }

    fun compartirRespaldo() = ejecutar(R.string.respaldo_creando, R.string.respaldo_error_crear) {
        paraCompartir.send(ArchivoCompartido(gestor.crearRespaldoParaCompartir(), "application/zip"))
    }

    fun elegirOriginal(origen: Uri) = ejecutar(R.string.respaldo_leyendo, R.string.respaldo_invalido) {
        val info = gestor.leerInfo(origen) ?: throw IllegalArgumentException("Respaldo inválido")
        estado.update { it.copy(confirmarRestauracion = ConfirmacionRespaldo(origen, info)) }
    }

    fun cancelarRestauracion() = estado.update { it.copy(confirmarRestauracion = null) }

    fun confirmarRestauracion() {
        val respaldo = estado.value.confirmarRestauracion ?: return
        cancelarRestauracion()
        ejecutar(R.string.respaldo_restaurando, R.string.respaldo_error_restaurar, reinicia = true) {
            gestor.restaurar(respaldo.origen, respaldo.info)
        }
    }

    fun elegirCsv() = estado.update { it.copy(elegirCsv = true) }
    fun cerrarElegirCsv() = estado.update { it.copy(elegirCsv = false) }
    fun prepararCsv(solicitud: SolicitudCsv) = estado.update { it.copy(elegirCsv = false, csv = solicitud) }
    fun prepararResumen(fecha: LocalDate, modo: ModoPeriodo, primerDia: DayOfWeek) {
        val inicio = Periodo.inicio(fecha, modo, primerDia)
        val fin = if (modo == ModoPeriodo.MES) YearMonth.from(inicio).atEndOfMonth() else inicio.plusDays(6)
        prepararCsv(SolicitudCsv(TipoExportacion.RESUMEN, inicio, fin))
    }
    fun cerrarCsv() = estado.update { it.copy(csv = null) }

    fun guardarCsv(destino: Uri?) {
        val solicitud = estado.value.csv ?: return
        if (destino == null) return
        cerrarCsv()
        ejecutar(R.string.csv_preparando, R.string.csv_error) {
            val bytes = exportaciones.generar(solicitud).encodeToByteArray()
            withContext(Dispatchers.IO) { archivos.guardar(destino) { it.write(bytes) } }
            mensajes.mostrar(R.string.csv_guardado)
        }
    }

    fun compartirCsv() {
        val solicitud = estado.value.csv ?: return
        cerrarCsv()
        ejecutar(R.string.csv_preparando, R.string.csv_error) {
            val bytes = exportaciones.generar(solicitud).encodeToByteArray()
            val uri = withContext(Dispatchers.IO) { archivos.compartir(solicitud.nombreArchivo) { it.write(bytes) } }
            paraCompartir.send(ArchivoCompartido(uri, "text/csv"))
        }
    }

    private fun ejecutar(
        @StringRes progreso: Int,
        @StringRes error: Int,
        reinicia: Boolean = false,
        tarea: suspend () -> Unit,
    ) {
        if (estado.value.progreso != null) return
        estado.update { it.copy(progreso = progreso) }
        alcance.launch {
            var completado = false
            try {
                tarea()
                completado = true
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                mensajes.mostrar(error)
            } finally {
                if (!reinicia || !completado) estado.update { it.copy(progreso = null) }
            }
        }
    }
}
