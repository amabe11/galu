package com.galu.restaurante.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

/** Ajustes de la app guardados con DataStore (ESPECIFICACION §7). */
@Singleton
class AjustesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val preferencias: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val nombreRestaurante: Flow<String> =
        leer { it[Claves.NOMBRE_RESTAURANTE] ?: NOMBRE_RESTAURANTE_POR_DEFECTO }

    val primerDiaSemana: Flow<DayOfWeek> = leer { prefs ->
        prefs[Claves.PRIMER_DIA_SEMANA]
            ?.let { nombre -> DayOfWeek.entries.firstOrNull { it.name == nombre } }
            ?: DayOfWeek.MONDAY
    }

    val onboardingPlatosHecho: Flow<Boolean> = leer { it[Claves.ONBOARDING_PLATOS_HECHO] ?: false }

    /** 0 = nunca se hizo un respaldo. */
    val ultimoRespaldoMillis: Flow<Long> = leer { it[Claves.ULTIMO_RESPALDO_MILLIS] ?: 0L }

    suspend fun guardarNombreRestaurante(nombre: String) {
        dataStore.edit { it[Claves.NOMBRE_RESTAURANTE] = nombre.trim() }
    }

    suspend fun guardarPrimerDiaSemana(dia: DayOfWeek) {
        dataStore.edit { it[Claves.PRIMER_DIA_SEMANA] = dia.name }
    }

    suspend fun guardarOnboardingPlatosHecho(hecho: Boolean) {
        dataStore.edit { it[Claves.ONBOARDING_PLATOS_HECHO] = hecho }
    }

    suspend fun guardarUltimoRespaldoMillis(millis: Long) {
        dataStore.edit { it[Claves.ULTIMO_RESPALDO_MILLIS] = millis }
    }

    private fun <T> leer(transformar: (Preferences) -> T): Flow<T> =
        preferencias.map(transformar).distinctUntilChanged()

    private object Claves {
        val NOMBRE_RESTAURANTE = stringPreferencesKey("nombre_restaurante")
        val PRIMER_DIA_SEMANA = stringPreferencesKey("primer_dia_semana")
        val ONBOARDING_PLATOS_HECHO = booleanPreferencesKey("onboarding_platos_hecho")
        val ULTIMO_RESPALDO_MILLIS = longPreferencesKey("ultimo_respaldo_millis")
    }

    companion object {
        const val NOMBRE_RESTAURANTE_POR_DEFECTO = "Mi restaurante"
    }
}
