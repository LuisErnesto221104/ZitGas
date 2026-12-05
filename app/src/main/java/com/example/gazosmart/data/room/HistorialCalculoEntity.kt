package com.example.gazosmart.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "historial_calculos",
    foreignKeys = [
        ForeignKey(
            entity = VehiculoEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehiculo_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GasolineraEntity::class,
            parentColumns = ["id"],
            childColumns = ["estacion_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehiculo_id"]),
        Index(value = ["estacion_id"])
    ]
)
data class HistorialCalculoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "vehiculo_id")
    val vehiculoId: Int,
    @ColumnInfo(name = "estacion_id")
    val estacionId: Int,
    @ColumnInfo(name = "nombre_estacion")
    val nombreEstacion: String,
    @ColumnInfo(name = "vehiculo_descripcion")
    val vehiculoDescripcion: String,
    val combustible: String,
    val litros: Double,
    @ColumnInfo(name = "precio_litro")
    val precioLitro: Double,
    @ColumnInfo(name = "costo_total")
    val costoTotal: Double,
    @ColumnInfo(name = "fecha_hora")
    val fechaHora: String
)
