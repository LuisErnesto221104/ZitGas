package com.example.gazosmart.data.api

import android.util.Xml
import com.example.gazosmart.ConfiguracionUbicacion
import com.example.gazosmart.Gasolinera
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object CreApiService {
    private const val URL_PLACES = "https://publicacionexterna.azurewebsites.net/publicaciones/places"
    private const val URL_PRICES = "https://publicacionexterna.azurewebsites.net/publicaciones/prices"

    private data class EstacionCreRaw(
        val placeId: Int,
        val nombre: String,
        val creId: String,
        val latitud: Double,
        val longitud: Double,
        val distanciaKm: Double
    )

    private data class PreciosCreRaw(
        var regular: Double? = null,
        var premium: Double? = null,
        var diesel: Double? = null
    )

    suspend fun obtenerTodasLasGasolinerasCre(
        configReferencia: ConfiguracionUbicacion
    ): List<Gasolinera> = obtenerGasolinerasCercanas(
        config = configReferencia.copy(radioKm = 10_000.0),
        maxResultados = Int.MAX_VALUE
    )

    suspend fun obtenerGasolinerasCercanas(
        config: ConfiguracionUbicacion,
        maxResultados: Int = Int.MAX_VALUE
    ): List<Gasolinera> = withContext(Dispatchers.IO) {
        val estacionesCercanas = descargarYParsearPlaces(config)
        if (estacionesCercanas.isEmpty()) return@withContext emptyList()

        val mapaEstaciones = estacionesCercanas.associateBy { it.placeId }
        val mapaPrecios = descargarYParsearPrices(mapaEstaciones.keys)

        estacionesCercanas
            .sortedBy { it.distanciaKm }
            .mapNotNull { est ->
                val precios = mapaPrecios[est.placeId]
                val regular = precios?.regular?.takeIf { it > 0.0 }
                val premium = precios?.premium?.takeIf { it > 0.0 }
                val diesel = precios?.diesel?.takeIf { it > 0.0 }
                if (regular == null && premium == null && diesel == null) {
                    return@mapNotNull null
                }

                val distanciaRedondeada = (est.distanciaKm * 10.0).roundToInt() / 10.0
                val coordTexto = String.format(
                    Locale.US,
                    "%.5f, %.5f",
                    est.latitud,
                    est.longitud
                )

                Gasolinera(
                    id = 0,
                    nombre = est.nombre.ifBlank { "Estación CRE #${est.placeId}" },
                    marca = extraerMarcaAproximada(est.nombre),
                    direccion = "Coords: $coordTexto • CRE: ${est.creId}",
                    municipio = config.nombreZona.ifBlank { "Zona personalizada" },
                    precioRegular = regular,
                    precioPremium = premium,
                    precioDiesel = diesel,
                    distanciaDesvioIdaKm = distanciaRedondeada,
                    activa = true,
                    esDatoSemilla = false,
                    placeIdCre = est.placeId,
                    creId = est.creId,
                    latitud = est.latitud,
                    longitud = est.longitud,
                    esDatoApi = true
                )
            }
            .take(maxResultados)
    }

    private fun abrirConexion(urlTexto: String): HttpURLConnection {
        val conexion = URL(urlTexto).openConnection() as HttpURLConnection
        conexion.requestMethod = "GET"
        conexion.connectTimeout = 15_000
        conexion.readTimeout = 30_000
        conexion.setRequestProperty("Accept", "application/xml, text/xml")
        conexion.setRequestProperty("User-Agent", "ZitGas-Android/1.0")
        return conexion
    }

    private fun descargarYParsearPlaces(config: ConfiguracionUbicacion): List<EstacionCreRaw> {
        val conexion = abrirConexion(URL_PLACES)
        try {
            val codigo = conexion.responseCode
            if (codigo !in 200..299) {
                throw IllegalStateException("Error HTTP $codigo al consultar estaciones CRE.")
            }
            return BufferedInputStream(conexion.inputStream).use { stream ->
                parsearPlacesXml(stream, config)
            }
        } finally {
            conexion.disconnect()
        }
    }

    private fun descargarYParsearPrices(placeIdsInteres: Set<Int>): Map<Int, PreciosCreRaw> {
        val conexion = abrirConexion(URL_PRICES)
        try {
            val codigo = conexion.responseCode
            if (codigo !in 200..299) {
                throw IllegalStateException("Error HTTP $codigo al consultar precios CRE.")
            }
            return BufferedInputStream(conexion.inputStream).use { stream ->
                parsearPricesXml(stream, placeIdsInteres)
            }
        } finally {
            conexion.disconnect()
        }
    }

    private fun parsearPlacesXml(
        inputStream: InputStream,
        config: ConfiguracionUbicacion
    ): List<EstacionCreRaw> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        val resultado = mutableListOf<EstacionCreRaw>()
        var placeId: Int? = null
        var nombre = ""
        var creId = ""
        var lon: Double? = null
        var lat: Double? = null
        var tagActual = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    tagActual = parser.name
                    if (tagActual == "place") {
                        placeId = parser.getAttributeValue(null, "place_id")?.toIntOrNull()
                        nombre = ""
                        creId = ""
                        lon = null
                        lat = null
                    }
                }

                XmlPullParser.TEXT -> {
                    val texto = parser.text?.trim().orEmpty()
                    if (texto.isNotEmpty()) {
                        when (tagActual) {
                            "name" -> nombre = texto
                            "cre_id" -> creId = texto
                            "x" -> lon = texto.toDoubleOrNull()
                            "y" -> lat = texto.toDoubleOrNull()
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name == "place") {
                        val idVal = placeId
                        val latVal = lat
                        val lonVal = lon
                        if (idVal != null && latVal != null && lonVal != null &&
                            latVal in -90.0..90.0 && lonVal in -180.0..180.0
                        ) {
                            val dist = calcularDistanciaKm(
                                config.latitud,
                                config.longitud,
                                latVal,
                                lonVal
                            )
                            if (dist <= config.radioKm) {
                                resultado.add(
                                    EstacionCreRaw(
                                        placeId = idVal,
                                        nombre = nombre,
                                        creId = creId,
                                        latitud = latVal,
                                        longitud = lonVal,
                                        distanciaKm = dist
                                    )
                                )
                            }
                        }
                        placeId = null
                    }
                    tagActual = ""
                }
            }
            eventType = parser.next()
        }
        return resultado
    }

    private fun parsearPricesXml(
        inputStream: InputStream,
        placeIdsInteres: Set<Int>
    ): Map<Int, PreciosCreRaw> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        val preciosPorLugar = HashMap<Int, PreciosCreRaw>(placeIdsInteres.size)
        var placeIdActual: Int? = null
        var tipoActual: String? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "place" -> {
                            val id = parser.getAttributeValue(null, "place_id")?.toIntOrNull()
                            placeIdActual = if (id != null && id in placeIdsInteres) id else null
                        }

                        "gas_price" -> {
                            if (placeIdActual != null) {
                                tipoActual = parser.getAttributeValue(null, "type")?.lowercase(Locale.US)
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    val id = placeIdActual
                    val tipo = tipoActual
                    if (id != null && tipo != null) {
                        val valor = parser.text?.trim()?.toDoubleOrNull()
                        if (valor != null && valor > 0.0) {
                            val entry = preciosPorLugar.getOrPut(id) { PreciosCreRaw() }
                            when (tipo) {
                                "regular" -> entry.regular = valor
                                "premium" -> entry.premium = valor
                                "diesel" -> entry.diesel = valor
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "gas_price" -> tipoActual = null
                        "place" -> {
                            placeIdActual = null
                            tipoActual = null
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return preciosPorLugar
    }

    fun calcularDistanciaKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val radioTierraKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return radioTierraKm * c
    }

    private fun extraerMarcaAproximada(nombre: String): String {
        val upper = nombre.uppercase(Locale.US)
        return when {
            "PEMEX" in upper -> "Pemex"
            "MOBIL" in upper -> "Mobil"
            "SHELL" in upper -> "Shell"
            "BP" in upper -> "BP"
            "G500" in upper -> "G500"
            "OXXO" in upper || "PETRO" in upper -> "OXXO Gas / Petro"
            "REPSOL" in upper -> "Repsol"
            "TOTAL" in upper -> "TotalEnergies"
            "VALERO" in upper -> "Valero"
            else -> "CRE Oficial"
        }
    }
}
