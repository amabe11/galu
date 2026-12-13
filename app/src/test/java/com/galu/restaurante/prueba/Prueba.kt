package com.galu.restaurante.prueba

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.galu.restaurante.core.data.db.AppDatabase
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Contexto de la app en Robolectric. */
fun contexto(): Context = ApplicationProvider.getApplicationContext()

/** Base de datos vacía en memoria (sin datos iniciales). */
fun baseEnMemoria(): AppDatabase =
    Room.inMemoryDatabaseBuilder(contexto(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** Reloj fijo: lunes 7 de diciembre de 2026, 12:00 en La Paz. */
val relojFijo: Clock = Clock.fixed(Instant.parse("2026-12-07T16:00:00Z"), ZoneId.of("America/La_Paz"))
