package com.example.gazosmart.data.room

import com.example.gazosmart.EvaluacionServicio
import com.example.gazosmart.Gasolinera
import com.example.gazosmart.ReporteSaturacion

fun Gasolinera.toEntity() = GasolineraEntity(
    id = id,
    nombre = nombre,
    marca = marca,
    direccion = direccion,
    municipio = municipio,
    precioRegular = precioRegular,
    precioPremium = precioPremium,
    precioDiesel = precioDiesel,
    distanciaDesvioIdaKm = distanciaDesvioIdaKm,
    activa = activa,
    esDatoSemilla = esDatoSemilla,
    placeIdCre = placeIdCre,
    creId = creId,
    latitud = latitud,
    longitud = longitud,
    esDatoApi = esDatoApi
)

fun GasolineraEntity.toDomain() = Gasolinera(
    id = id,
    nombre = nombre,
    marca = marca,
    direccion = direccion,
    municipio = municipio,
    precioRegular = precioRegular,
    precioPremium = precioPremium,
    precioDiesel = precioDiesel,
    distanciaDesvioIdaKm = distanciaDesvioIdaKm,
    activa = activa,
    esDatoSemilla = esDatoSemilla,
    placeIdCre = placeIdCre,
    creId = creId,
    latitud = latitud,
    longitud = longitud,
    esDatoApi = esDatoApi
)

fun EvaluacionServicio.toEntity() = EvaluacionServicioEntity(
    id = id,
    gasolineraId = gasolineraId,
    atencion = atencion,
    limpieza = limpieza,
    rapidez = rapidez,
    comentario = comentario,
    fecha = fecha,
    esDatoSemilla = esDatoSemilla
)

fun EvaluacionServicioEntity.toDomain() = EvaluacionServicio(
    id = id,
    gasolineraId = gasolineraId,
    atencion = atencion,
    limpieza = limpieza,
    rapidez = rapidez,
    comentario = comentario,
    fecha = fecha,
    esDatoSemilla = esDatoSemilla
)

fun ReporteSaturacion.toEntity() = ReporteSaturacionEntity(
    id = id,
    gasolineraId = gasolineraId,
    vehiculosEnEspera = vehiculosEnEspera,
    esperaMinutos = esperaMinutos,
    fechaHora = fechaHora,
    esDatoSemilla = esDatoSemilla
)

fun ReporteSaturacionEntity.toDomain() = ReporteSaturacion(
    id = id,
    gasolineraId = gasolineraId,
    vehiculosEnEspera = vehiculosEnEspera,
    esperaMinutos = esperaMinutos,
    fechaHora = fechaHora,
    esDatoSemilla = esDatoSemilla
)
