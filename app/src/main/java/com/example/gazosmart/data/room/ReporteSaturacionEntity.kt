package com.example.gazosmart.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reportes_saturacion",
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
data class ReporteSaturacionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "gasolinera_id")
    val gasolineraId: Int,
    @ColumnInfo(name = "vehiculos_en_espera")
    val vehiculosEnEspera: Int,
    @ColumnInfo(name = "espera_minutos")
    val esperaMinutos: Int,
    @ColumnInfo(name = "fecha_hora")
    val fechaHora: String,
    @ColumnInfo(name = "es_dato_semilla")
    val esDatoSemilla: Boolean
)
