package com.example.gazosmart.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gasolineras")
data class GasolineraEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val marca: String,
    val direccion: String,
    val municipio: String,
    @ColumnInfo(name = "precio_regular")
    val precioRegular: Double?,
    @ColumnInfo(name = "precio_premium")
    val precioPremium: Double?,
    @ColumnInfo(name = "precio_diesel")
    val precioDiesel: Double?,
    @ColumnInfo(name = "distancia_desvio_ida_km")
    val distanciaDesvioIdaKm: Double,
    val activa: Boolean,
    @ColumnInfo(name = "es_dato_semilla")
    val esDatoSemilla: Boolean,
    @ColumnInfo(name = "place_id_cre")
    val placeIdCre: Int?,
    @ColumnInfo(name = "cre_id")
    val creId: String,
    val latitud: Double?,
    val longitud: Double?,
    @ColumnInfo(name = "es_dato_api")
    val esDatoApi: Boolean
)
