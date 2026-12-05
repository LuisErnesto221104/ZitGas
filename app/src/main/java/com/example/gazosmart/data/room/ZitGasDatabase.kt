package com.example.gazosmart.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        GasolineraEntity::class,
        EvaluacionServicioEntity::class,
        ReporteSaturacionEntity::class,
        VehiculoEntity::class,
        HistorialCalculoEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ZitGasDatabase : RoomDatabase() {
    abstract fun gasolineraDao(): GasolineraDao
    abstract fun evaluacionServicioDao(): EvaluacionServicioDao
    abstract fun reporteSaturacionDao(): ReporteSaturacionDao
    abstract fun vehiculoDao(): VehiculoDao
    abstract fun historialCalculoDao(): HistorialCalculoDao
}
