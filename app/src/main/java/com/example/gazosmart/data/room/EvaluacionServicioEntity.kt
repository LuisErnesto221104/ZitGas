package com.example.gazosmart.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "evaluaciones_servicio",
    foreignKeys = [
        ForeignKey(
            entity = GasolineraEntity::class,
            parentColumns = ["id"],
            childColumns = ["gasolinera_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["gasolinera_id"])]
)
data class EvaluacionServicioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "gasolinera_id")
    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String,
    val fecha: String,
    @ColumnInfo(name = "es_dato_semilla")
    val esDatoSemilla: Boolean
)
