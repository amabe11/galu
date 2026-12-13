package com.galu.restaurante.core.data

/** Resultado de intentar borrar un elemento que puede tener historial (ESPECIFICACION §4.4). */
sealed interface ResultadoBorrado {
    data object Borrado : ResultadoBorrado

    /** Tiene historial: no se borró y solo se puede desactivar. */
    data object TieneHistorial : ResultadoBorrado

    /** Es un dato predefinido (por ejemplo, una unidad de §6.1): no se borra, solo se desactiva. */
    data object Predefinida : ResultadoBorrado
}
