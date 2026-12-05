package com.example.gazosmart.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehiculos")
data class VehiculoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val marca: String,
    val modelo: String,
    val anio: Int,
    @ColumnInfo(name = "rendimiento_km_l")
    val rendimientoKmL: Double,
    @ColumnInfo(name = "capacidad_tanque_l")
    val capacidadTanqueL: Double,
    @ColumnInfo(name = "combustible_preferido")
    val combustiblePreferido: String,
    @ColumnInfo(name = "litros_habituales")
    val litrosHabituales: Double
)
