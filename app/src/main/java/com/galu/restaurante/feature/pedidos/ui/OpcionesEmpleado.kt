package com.galu.restaurante.feature.pedidos.ui

import com.galu.restaurante.feature.personal.data.EmpleadoEntity

/** Opción de un selector de empleado. `id` nulo = «Sin indicar» (la pantalla pone el texto). */
data class OpcionEmpleado(val id: Long?, val nombre: String)

/** La opción «Sin indicar»: nadie, o alguien que no es empleado (por ejemplo, el dueño). */
val SIN_INDICAR = OpcionEmpleado(null, "")

/**
 * Opciones para elegir quién llevó, recogió o cobró (ESPECIFICACION §5.6): primero «Sin indicar»,
 * después los que tienen asistencia ese día y al final los demás activos. Si [elegidoExtra] no
 * está entre los activos (un empleado desactivado en un pedido viejo), se agrega al final.
 */
internal fun opcionesEmpleado(
    activos: List<EmpleadoEntity>,
    conAsistencia: Set<Long>,
    elegidoExtra: EmpleadoEntity? = null,
): List<OpcionEmpleado> {
    val (vinieron, otros) = activos.partition { it.id in conAsistencia }
    val extra = elegidoExtra?.takeIf { e -> activos.none { it.id == e.id } }
    return buildList {
        add(SIN_INDICAR)
        (vinieron + otros + listOfNotNull(extra)).forEach { add(OpcionEmpleado(it.id, it.nombre)) }
    }
}
