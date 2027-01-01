package com.cuidado.gastos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ExpenseEntity::class, CategoryEntity::class, ParentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun parentDao(): ParentDao

    companion object {
        const val NOMBRE_ARCHIVO = "gastos.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                NOMBRE_ARCHIVO
            )
                // Sin WAL: el archivo .db queda autocontenido y es facil de respaldar.
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .addCallback(SeedData.callback)
                .build()
    }
}
