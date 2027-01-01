package com.cuidado.gastos.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.RoomDatabase

/** Categorias y perfiles que se crean la primera vez que se abre la base. */
object SeedData {

    val categoriasPorDefecto: List<String> = listOf(
        "Medicinas",
        "Consulta médica",
        "Exámenes / laboratorio",
        "Alimentación",
        "Transporte",
        "Servicios (luz, agua, gas)",
        "Pañales / insumos",
        "Cuidado personal",
        "Otros"
    )

    val perfilesPorDefecto: List<String> = listOf("Papá", "Mamá", "Ambos")

    fun insertar(db: SupportSQLiteDatabase) {
        categoriasPorDefecto.forEachIndexed { index, nombre ->
            db.execSQL(
                "INSERT INTO categories (id, name, isDefault) VALUES (?, ?, 1)",
                arrayOf<Any>(index + 1L, nombre)
            )
        }
        perfilesPorDefecto.forEachIndexed { index, nombre ->
            db.execSQL(
                "INSERT INTO parents (id, name) VALUES (?, ?)",
                arrayOf<Any>(index + 1L, nombre)
            )
        }
    }

    val callback: RoomDatabase.Callback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            insertar(db)
        }
    }
}
