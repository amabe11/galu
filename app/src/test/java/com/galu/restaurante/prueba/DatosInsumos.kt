package com.galu.restaurante.prueba

import com.galu.restaurante.core.data.db.AppDatabase
import com.galu.restaurante.feature.insumos.data.CompraInsumoEntity
import com.galu.restaurante.feature.insumos.data.InsumoEntity
import com.galu.restaurante.feature.insumos.data.TipoUnidad
import com.galu.restaurante.feature.insumos.data.UnidadMedidaEntity
import java.time.LocalDate

// Datos de prueba para insumos, unidades y compras.

suspend fun AppDatabase.unidad(
    nombre: String,
    abreviatura: String,
    tipo: TipoUnidad,
    factor: Double?,
    predefinida: Boolean = false,
    activo: Boolean = true,
): Long = unidadMedidaDao().insertar(
    UnidadMedidaEntity(
        nombre = nombre,
        abreviatura = abreviatura,
        tipo = tipo,
        factorABase = factor,
        predefinida = predefinida,
        activo = activo,
    ),
)

suspend fun AppDatabase.quintal(): Long = unidad("Quintal", "qq", TipoUnidad.PESO, 46.0, predefinida = true)

suspend fun AppDatabase.kilo(): Long = unidad("Kilogramo", "kg", TipoUnidad.PESO, 1.0, predefinida = true)

suspend fun AppDatabase.cajon(): Long = unidad("Cajón", "cajón", TipoUnidad.OTRO, null, predefinida = true)

suspend fun AppDatabase.insumo(nombre: String, unidadPreferidaId: Long? = null, activo: Boolean = true): Long =
    insumoDao().insertar(InsumoEntity(nombre = nombre, unidadPreferidaId = unidadPreferidaId, activo = activo))

suspend fun AppDatabase.compra(
    insumoId: Long,
    unidadId: Long,
    fecha: LocalDate,
    cantidad: Double,
    precioCentavos: Long,
    proveedor: String? = null,
): Long = compraInsumoDao().insertar(
    CompraInsumoEntity(
        insumoId = insumoId,
        fecha = fecha,
        cantidad = cantidad,
        unidadId = unidadId,
        precioTotalCentavos = precioCentavos,
        proveedor = proveedor,
        creadoEn = 0,
        actualizadoEn = 0,
    ),
)
