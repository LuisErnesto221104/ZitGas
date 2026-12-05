package com.example.gazosmart.data.room

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object ZitGasDatabaseProvider {
    @Volatile
    private var instancia: ZitGasDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `vehiculos` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `marca` TEXT NOT NULL,
                    `modelo` TEXT NOT NULL,
                    `anio` INTEGER NOT NULL,
                    `rendimiento_km_l` REAL NOT NULL,
                    `capacidad_tanque_l` REAL NOT NULL,
                    `combustible_preferido` TEXT NOT NULL,
                    `litros_habituales` REAL NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `historial_calculos` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `vehiculo_id` INTEGER NOT NULL,
                    `estacion_id` INTEGER NOT NULL,
                    `nombre_estacion` TEXT NOT NULL,
                    `vehiculo_descripcion` TEXT NOT NULL,
                    `combustible` TEXT NOT NULL,
                    `litros` REAL NOT NULL,
                    `precio_litro` REAL NOT NULL,
                    `costo_total` REAL NOT NULL,
                    `fecha_hora` TEXT NOT NULL,
                    FOREIGN KEY(`vehiculo_id`) REFERENCES `vehiculos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`estacion_id`) REFERENCES `gasolineras`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_historial_calculos_vehiculo_id` ON `historial_calculos` (`vehiculo_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_historial_calculos_estacion_id` ON `historial_calculos` (`estacion_id`)")
        }
    }

    fun obtener(context: Context): ZitGasDatabase {
        return instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                ZitGasDatabase::class.java,
                "zitgas_room.db"
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigrationOnDowngrade(true)
                .build()
                .also { instancia = it }
        }
    }
}
