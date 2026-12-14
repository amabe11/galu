package com.galu.restaurante.feature.hoy.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.galu.restaurante.R
import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.core.data.db.SeedDatos
import com.galu.restaurante.core.data.prefs.AjustesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** null oculta el recordatorio. Cero indica que todavía no hay respaldo. */
internal fun diasSinRespaldo(hayDatos: Boolean, ultimoRespaldo: Long, ahora: Instant): Long? {
    if (!hayDatos) return null
    if (ultimoRespaldo == 0L) return 0
    val edad = Duration.between(Instant.ofEpochMilli(ultimoRespaldo), ahora)
    return edad.toDays().takeIf { edad > Duration.ofDays(7) }
}

@HiltViewModel
class RecordatorioRespaldoViewModel @Inject constructor(
    db: AppDatabase,
    ajustes: AjustesRepository,
    clock: Clock,
) : ViewModel() {
    private val tiempo = flow {
        while (true) {
            emit(clock.instant())
            delay(60_000)
        }
    }
    val diasSinRespaldo = combine(
        db.estadoRespaldoDao().hayDatos(SeedDatos.nombresInsumos),
        ajustes.ultimoRespaldoMillis,
        tiempo,
        ::diasSinRespaldo,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun RecordatorioRespaldo(onRespaldar: () -> Unit, viewModel: RecordatorioRespaldoViewModel = hiltViewModel()) {
    val dias by viewModel.diasSinRespaldo.collectAsStateWithLifecycle()
    val sinRespaldo = dias ?: return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(if (sinRespaldo == 0L) stringResource(R.string.respaldo_recordatorio_nunca)
                else stringResource(R.string.respaldo_recordatorio_dias, sinRespaldo))
            TextButton(onClick = onRespaldar) { Text(stringResource(R.string.respaldo_ahora)) }
        }
    }
}
