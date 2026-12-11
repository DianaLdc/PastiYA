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
    version = 5,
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


        // Migración de la versión 4 a la versión 5.
        // Agrega los minutos de posponer; los medicamentos existentes quedan en 10.
        private val MIGRATION_4_5 = object : Migration(4, 5) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `medicamentos` ADD COLUMN `minutosPosponer` INTEGER NOT NULL DEFAULT 10"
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
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instancia = it }
            }
    }
}