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
        RegistroToma::class,
        Medicion::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicamentoDao(): MedicamentoDao

    abstract fun medicionDao(): MedicionDao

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

        // Migración de la versión 5 a la 6.
        // Antes del índice, elimina duplicados de una misma dosis conservando
        // TOMADA sobre OMITIDA y OMITIDA sobre PENDIENTE.
        private val MIGRATION_5_6 = object : Migration(5, 6) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM `registros_tomas`
                    WHERE `id` NOT IN (
                        SELECT `registroElegido`.`id`
                        FROM `registros_tomas` AS `registroElegido`
                        WHERE `registroElegido`.`id` = (
                            SELECT `candidato`.`id`
                            FROM `registros_tomas` AS `candidato`
                            WHERE `candidato`.`medicamentoId` = `registroElegido`.`medicamentoId`
                              AND `candidato`.`fecha` = `registroElegido`.`fecha`
                              AND `candidato`.`horaProgramada` = `registroElegido`.`horaProgramada`
                            ORDER BY
                                CASE `candidato`.`estado`
                                    WHEN 'TOMADA' THEN 0
                                    WHEN 'OMITIDA' THEN 1
                                    ELSE 2
                                END,
                                `candidato`.`id` ASC
                            LIMIT 1
                        )
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    `index_registros_tomas_medicamentoId_fecha_horaProgramada`
                    ON `registros_tomas` (`medicamentoId`, `fecha`, `horaProgramada`)
                    """.trimIndent()
                )
            }
        }

        // Migración de la versión 6 a la 7.
        // Conserva el historial y agrega el estado necesario para una sola
        // posposición antes de cerrar la toma como omitida.
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `registros_tomas` ADD COLUMN `pospuestas` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `registros_tomas` ADD COLUMN `fechaLimiteOmitirMillis` INTEGER"
                )
            }
        }

        // Migración de la versión 7 a la 8.
        // Agrega la tabla de mediciones (glucosa, presión, pulso y peso)
        // sin borrar los medicamentos ni el historial.
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mediciones` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tipo` TEXT NOT NULL,
                        `valor` REAL NOT NULL,
                        `valor2` REAL,
                        `fecha` TEXT NOT NULL,
                        `hora` TEXT NOT NULL,
                        `momento` INTEGER NOT NULL
                    )
                    """.trimIndent()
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
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instancia = it }
            }
    }
}