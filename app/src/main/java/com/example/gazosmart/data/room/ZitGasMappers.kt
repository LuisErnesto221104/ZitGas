package com.example.gazosmart.data.room

import com.example.gazosmart.EvaluacionServicio
import com.example.gazosmart.Gasolinera
import com.example.gazosmart.HistorialCalculo
import com.example.gazosmart.ReporteSaturacion
import com.example.gazosmart.TipoCombustible
import com.example.gazosmart.VehiculoUsuario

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

fun VehiculoUsuario.toEntity() = VehiculoEntity(
    id = id,
    marca = marca,
    modelo = modelo,
    anio = anio,
    rendimientoKmL = rendimientoKmL,
    capacidadTanqueL = capacidadTanqueLitros,
    combustiblePreferido = combustiblePreferido.name,
    litrosHabituales = litrosHabitualesCarga
)

fun VehiculoEntity.toDomain() = VehiculoUsuario(
    id = id,
    marca = marca,
    modelo = modelo,
    anio = anio,
    rendimientoKmL = rendimientoKmL,
    capacidadTanqueLitros = capacidadTanqueL,
    combustiblePreferido = runCatching { TipoCombustible.valueOf(combustiblePreferido) }
        .getOrDefault(TipoCombustible.REGULAR),
    litrosHabitualesCarga = litrosHabituales
)

fun HistorialCalculo.toEntity() = HistorialCalculoEntity(
    id = id,
    vehiculoId = vehiculoId,
    estacionId = estacionId,
    nombreEstacion = nombreEstacion,
    vehiculoDescripcion = vehiculoDescripcion,
    combustible = combustible.name,
    litros = litros,
    precioLitro = precioLitro,
    costoTotal = costoTotal,
    fechaHora = fechaHora
)

fun HistorialCalculoEntity.toDomain() = HistorialCalculo(
    id = id,
    vehiculoId = vehiculoId,
    estacionId = estacionId,
    nombreEstacion = nombreEstacion,
    vehiculoDescripcion = vehiculoDescripcion,
    combustible = runCatching { TipoCombustible.valueOf(combustible) }
        .getOrDefault(TipoCombustible.REGULAR),
    litros = litros,
    precioLitro = precioLitro,
    costoTotal = costoTotal,
    fechaHora = fechaHora
)
