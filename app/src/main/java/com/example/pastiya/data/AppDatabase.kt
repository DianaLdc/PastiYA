package com.example.pastiya.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Medicamento::class,
        RegistroToma::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicamentoDao(): MedicamentoDao

    companion object {

        @Volatile
        private var instancia: AppDatabase? = null

        // Migración de la versión 2 a la versión 3.
        // Crea la tabla de tomas sin eliminar los medicamentos existentes.
        private val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registros_tomas` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `medicamentoId` INTEGER NOT NULL,
                        `medicamentoNombre` TEXT NOT NULL,
                        `fecha` TEXT NOT NULL,
                        `horaProgramada` TEXT NOT NULL,
                        `estado` TEXT NOT NULL,
                        `horaConfirmacion` TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        // Migración de la versión 3 a la versión 4.
        // Agrega el estilo de aviso; los medicamentos existentes quedan con ALARMA.
        private val MIGRATION_3_4 = object : Migration(3, 4) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `medicamentos` ADD COLUMN `estiloAviso` TEXT NOT NULL DEFAULT 'ALARMA'"
                )
            }
        }

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {

                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pastiya.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instancia = it }
            }
    }
}