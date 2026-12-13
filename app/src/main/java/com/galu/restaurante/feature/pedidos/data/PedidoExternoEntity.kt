package com.galu.restaurante.feature.pedidos.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.galu.restaurante.feature.personal.data.EmpleadoEntity
import java.time.LocalDate
import java.time.LocalTime

/** Pedido que se lleva fuera del local (ESPECIFICACION §4.2, tabla `pedidos_externos`). */
@Entity(
    tableName = "pedidos_externos",
    foreignKeys = [
        ForeignKey(
            entity = ClienteEntity::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["entregadoPorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["recogidoPorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["cobradoPorId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("fecha"),
        Index("fechaCobro"),
        Index("clienteId"),
        Index("entregadoPorId"),
        Index("recogidoPorId"),
        Index("cobradoPorId"),
    ],
)
data class PedidoExternoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: LocalDate,
    val horaPedido: LocalTime? = null,
    val clienteId: Long,
    /** Si está vacía se usa la dirección del cliente. */
    val direccionEntrega: String? = null,
    val llevaVajilla: Boolean = true,
    val entregadoPorId: Long? = null,
    /** Nula = por entregar. */
    val horaEntrega: LocalTime? = null,
    val recogidoPorId: Long? = null,
    /** Nula = vajilla por recoger (si lleva vajilla). */
    val fechaRecojo: LocalDate? = null,
    val horaRecojo: LocalTime? = null,
    val totalCentavos: Long,
    /** Nulo = por cobrar. */
    val montoCobradoCentavos: Long? = null,
    val cobradoPorId: Long? = null,
    val fechaCobro: LocalDate? = null,
    val metodoPago: MetodoPago? = null,
    val nota: String? = null,
    val creadoEn: Long,
    val actualizadoEn: Long,
)
