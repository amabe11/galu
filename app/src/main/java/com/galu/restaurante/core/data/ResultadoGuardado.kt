package com.galu.restaurante.core.data

/** Resultado de guardar un elemento con nombre único. */
sealed interface ResultadoGuardado {
    data class Guardado(val id: Long) : ResultadoGuardado

    /** Ya existe otro con el mismo nombre: no se guardó. */
    data object NombreRepetido : ResultadoGuardado
}
