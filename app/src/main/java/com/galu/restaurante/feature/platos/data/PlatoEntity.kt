package com.galu.restaurante.feature.platos.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Plato del menú (ESPECIFICACION §4.2, tabla `platos`). */
@Entity(tableName = "platos", indices = [Index("nombre")])
data class PlatoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val categoria: String,
    val precioCentavos: Long,
    val descripcion: String? = null,
    val fotoRuta: String? = null,
    val activo: Boolean = true,
    val creadoEn: Long,
    val actualizadoEn: Long,
)
