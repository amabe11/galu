package com.galu.restaurante.feature.pedidos.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cliente de los pedidos de afuera (ESPECIFICACION §4.2, tabla `clientes`). */
@Entity(tableName = "clientes")
data class ClienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String? = null,
    val direccion: String? = null,
    val referencia: String? = null,
    val activo: Boolean = true,
    val nota: String? = null,
)
