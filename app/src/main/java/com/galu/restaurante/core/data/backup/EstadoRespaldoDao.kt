package com.galu.restaurante.core.data.backup

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EstadoRespaldoDao {
    @Query(
        "SELECT EXISTS(SELECT 1 FROM platos) OR EXISTS(SELECT 1 FROM clientes) " +
            "OR EXISTS(SELECT 1 FROM empleados) OR EXISTS(SELECT 1 FROM compras_insumo) " +
            "OR EXISTS(SELECT 1 FROM cierres_diarios) OR EXISTS(SELECT 1 FROM gastos_otros) " +
            "OR EXISTS(SELECT 1 FROM unidades_medida WHERE predefinida = 0) " +
            "OR EXISTS(SELECT 1 FROM insumos WHERE nombre NOT IN (:insumosIniciales))",
    )
    fun hayDatos(insumosIniciales: List<String>): Flow<Boolean>
}
