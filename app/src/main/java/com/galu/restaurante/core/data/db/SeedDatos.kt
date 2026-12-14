package com.galu.restaurante.core.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Datos iniciales (ESPECIFICACION §6.1 y §6.2). Se insertan una sola vez, cuando Room crea
 * la base de datos.
 */
object SeedDatos : RoomDatabase.Callback() {

    /** nombre, abreviatura, tipo y factor a la unidad base (kg, L o u). */
    private val UNIDADES: List<Array<Any?>> = listOf(
        arrayOf("Kilogramo", "kg", "PESO", 1.0),
        arrayOf("Gramo", "g", "PESO", 0.001),
        arrayOf("Libra", "lb", "PESO", 0.46),
        arrayOf("Arroba", "@", "PESO", 11.5),
        arrayOf("Quintal", "qq", "PESO", 46.0),
        arrayOf("Litro", "L", "VOLUMEN", 1.0),
        arrayOf("Mililitro", "ml", "VOLUMEN", 0.001),
        arrayOf("Unidad", "u", "CANTIDAD", 1.0),
        arrayOf("Docena", "doc", "CANTIDAD", 12.0),
        arrayOf("Maple (30 huevos)", "maple", "CANTIDAD", 30.0),
        arrayOf("Cajón", "cajón", "OTRO", null),
        arrayOf("Bolsa", "bolsa", "OTRO", null),
        arrayOf("Paquete", "paq", "OTRO", null),
        arrayOf("Caja", "caja", "OTRO", null),
        arrayOf("Malla", "malla", "OTRO", null),
        arrayOf("Atado", "atado", "OTRO", null),
        arrayOf("Garrafa", "garrafa", "OTRO", null),
        arrayOf("Botella", "bot", "OTRO", null),
        arrayOf("Lata", "lata", "OTRO", null),
        arrayOf("Bidón", "bidón", "OTRO", null),
    )

    /** Insumos por categoría: nombre y abreviatura de la unidad preferida. */
    private val INSUMOS: Map<String, List<Pair<String, String>>> = linkedMapOf(
        "Verduras y tubérculos" to listOf(
            "Papa" to "qq", "Chuño" to "@", "Tunta" to "@", "Yuca" to "@", "Cebolla" to "@",
            "Tomate" to "cajón", "Zanahoria" to "@", "Locoto" to "lb", "Ajo" to "lb",
            "Arveja" to "lb", "Haba" to "lb", "Choclo" to "u", "Lechuga" to "u",
            "Perejil" to "atado", "Hierbabuena" to "atado", "Plátano" to "u", "Limón" to "u",
        ),
        "Carnes" to listOf(
            "Carne de res" to "kg", "Carne molida" to "kg", "Carne de cerdo" to "kg",
            "Pollo" to "kg", "Charque" to "lb", "Chorizo" to "u", "Mondongo" to "kg",
            "Pescado" to "kg",
        ),
        "Abarrotes" to listOf(
            "Arroz" to "qq", "Fideo" to "@", "Harina" to "qq", "Azúcar" to "qq", "Sal" to "bolsa",
            "Aceite" to "L", "Maní" to "lb", "Mote" to "lb", "Quinua" to "lb", "Pan" to "u",
        ),
        "Lácteos y huevos" to listOf(
            "Huevo" to "maple", "Queso" to "kg", "Leche" to "L", "Mantequilla" to "u",
        ),
        "Condimentos" to listOf(
            "Ají colorado molido" to "lb", "Ají amarillo molido" to "lb", "Comino" to "bolsa",
            "Pimienta" to "bolsa", "Orégano" to "bolsa", "Palillo" to "bolsa",
            "Caldo en cubos" to "caja",
        ),
        "Bebidas" to listOf(
            "Gaseosa" to "bot", "Agua embotellada" to "bot", "Durazno deshidratado" to "lb",
            "Linaza" to "lb",
        ),
        "Otros" to listOf(
            "Servilletas" to "paq", "Bolsas plásticas" to "paq", "Detergente" to "bolsa",
        ),
    )

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        insertar(db)
    }

    val nombresInsumos: List<String> = INSUMOS.values.flatten().map { it.first }

    /** Inserta las unidades y los insumos predefinidos. También se usa al borrar todos los datos. */
    fun insertar(db: SupportSQLiteDatabase) {
        UNIDADES.forEach { unidad ->
            db.execSQL(
                "INSERT INTO unidades_medida (nombre, abreviatura, tipo, factorABase, predefinida, activo) " +
                    "VALUES (?, ?, ?, ?, 1, 1)",
                unidad,
            )
        }
        INSUMOS.forEach { (categoria, insumos) ->
            insumos.forEach { (nombre, abreviatura) ->
                db.execSQL(
                    "INSERT INTO insumos (nombre, categoria, unidadPreferidaId, activo) " +
                        "VALUES (?, ?, (SELECT id FROM unidades_medida WHERE abreviatura = ?), 1)",
                    arrayOf(nombre, categoria, abreviatura),
                )
            }
        }
    }
}
