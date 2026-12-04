package com.example.gazosmart.data.api

import com.example.gazosmart.PasoRutaNavegacion
import com.example.gazosmart.RutaConduccion
import com.example.gazosmart.data.sensors.SensoresDispositivoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

object OsrmRoutingService {

    const val UMBRAL_DESVIACION_RERUTA_METROS = 100.0

    suspend fun calcularRutaConduccion(
        latOrigen: Double,
        lonOrigen: Double,
        latDestino: Double,
        lonDestino: Double,
        nombreDestino: String
    ): RutaConduccion = withContext(Dispatchers.IO) {
        val rutaOnline = runCatching {
            val url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=full&geometries=geojson&steps=true",
                lonOrigen, latOrigen, lonDestino, latDestino
            )
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 7_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "ZitGas-Android/2.0")
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                parsearRespuestaOsrm(raw, nombreDestino)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        rutaOnline ?: crearRutaDirectaFallback(latOrigen, lonOrigen, latDestino, lonDestino, nombreDestino)
    }

    private fun parsearRespuestaOsrm(jsonRaw: String, nombreDestino: String): RutaConduccion? {
        val root = JSONObject(jsonRaw)
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null
        val route = routes.getJSONObject(0)

        val distMetros = route.optDouble("distance", 0.0)
        val durSegundos = route.optDouble("duration", 0.0)

        val geometry = route.optJSONObject("geometry")
        val coords = geometry?.optJSONArray("coordinates")
        val puntos = mutableListOf<Pair<Double, Double>>()
        if (coords != null) {
            for (i in 0 until coords.length()) {
                val par = coords.getJSONArray(i)
                val lon = par.getDouble(0)
                val lat = par.getDouble(1)
                puntos.add(lat to lon)
            }
        }

        val pasos = mutableListOf<PasoRutaNavegacion>()
        val legs = route.optJSONArray("legs")
        if (legs != null && legs.length() > 0) {
            val steps = legs.getJSONObject(0).optJSONArray("steps")
            if (steps != null) {
                for (i in 0 until steps.length()) {
                    val st = steps.getJSONObject(i)
                    val stepDist = st.optDouble("distance", 0.0)
                    val calle = st.optString("name", "").trim()
                    val maneuver = st.optJSONObject("maneuver")
                    val tipo = maneuver?.optString("type", "") ?: ""
                    val mod = maneuver?.optString("modifier", "") ?: ""
                    val locArr = maneuver?.optJSONArray("location")
                    val lonPaso = locArr?.optDouble(0) ?: puntos.lastOrNull()?.second ?: 0.0
                    val latPaso = locArr?.optDouble(1) ?: puntos.lastOrNull()?.first ?: 0.0

                    val texto = traducirManiobraEspanol(tipo, mod, calle, stepDist, nombreDestino)
                    if (texto.isNotBlank()) {
                        pasos.add(
                            PasoRutaNavegacion(
                                instruccion = texto,
                                distanciaMetros = stepDist,
                                latitud = latPaso,
                                longitud = lonPaso
                            )
                        )
                    }
                }
            }
        }

        if (puntos.isEmpty()) return null
        return RutaConduccion(
            puntosPolilinea = puntos,
            distanciaTotalKm = (distMetros / 1000.0).coerceAtLeast(0.05),
            duracionMinutos = max(1, (durSegundos / 60.0).roundToInt()),
            pasos = pasos
        )
    }

    private fun traducirManiobraEspanol(
        tipo: String,
        modificador: String,
        calle: String,
        distanciaMetros: Double,
        nombreDestino: String
    ): String {
        val enCalle = if (calle.isNotBlank()) " por $calle" else ""
        val haciaCalle = if (calle.isNotBlank()) " hacia $calle" else ""
        val distTxt = if (distanciaMetros >= 1000) {
            String.format(Locale.US, " durante %.1f kilómetros", distanciaMetros / 1000.0)
        } else if (distanciaMetros >= 25) {
            " durante ${distanciaMetros.roundToInt()} metros"
        } else ""

        val giro = when (modificador) {
            "left" -> "Gira a la izquierda"
            "slight left" -> "Mantente ligeramente a la izquierda"
            "sharp left" -> "Gira cerrado a la izquierda"
            "right" -> "Gira a la derecha"
            "slight right" -> "Mantente ligeramente a la derecha"
            "sharp right" -> "Gira cerrado a la derecha"
            "uturn" -> "Da vuelta en U"
            else -> "Continúa derecho"
        }

        return when (tipo) {
            "depart" -> "Inicia el recorrido$enCalle$distTxt"
            "arrive" -> "Has llegado a $nombreDestino"
            "roundabout", "rotary" -> "Entra a la glorieta y toma la salida$haciaCalle$distTxt"
            "merge" -> "Incorpórate$haciaCalle$distTxt"
            "fork" -> "$giro en la bifurcación$haciaCalle$distTxt"
            "turn", "end of road", "new name", "continue" -> "$giro$haciaCalle$distTxt"
            else -> "$giro$enCalle$distTxt"
        }
    }

    private fun crearRutaDirectaFallback(
        latOrigen: Double,
        lonOrigen: Double,
        latDestino: Double,
        lonDestino: Double,
        nombreDestino: String
    ): RutaConduccion {
        val distKm = CreApiService.calcularDistanciaKm(latOrigen, lonOrigen, latDestino, lonDestino)
        val rumbo = SensoresDispositivoHelper.calcularRumboGrados(latOrigen, lonOrigen, latDestino, lonDestino)
        val cardinal = SensoresDispositivoHelper.direccionCardinal(rumbo)
        val minEst = max(1, ((distKm / 35.0) * 60.0).roundToInt())
        val metros = (distKm * 1000.0).roundToInt()

        return RutaConduccion(
            puntosPolilinea = listOf(latOrigen to lonOrigen, latDestino to lonDestino),
            distanciaTotalKm = distKm,
            duracionMinutos = minEst,
            pasos = listOf(
                PasoRutaNavegacion(
                    instruccion = "Dirígete hacia el $cardinal durante $metros metros rumbo a $nombreDestino",
                    distanciaMetros = distKm * 1000.0,
                    latitud = latOrigen,
                    longitud = lonOrigen
                ),
                PasoRutaNavegacion(
                    instruccion = "Has llegado a $nombreDestino",
                    distanciaMetros = 0.0,
                    latitud = latDestino,
                    longitud = lonDestino
                )
            )
        )
    }

    /**
     * Calcula la distancia perpendicular mínima (en metros) desde la ubicación actual del conductor
     * hacia cualquiera de los tramos de la polilínea activa de navegación.
     */
    fun calcularDesviacionRutaMetros(
        latUsuario: Double,
        lonUsuario: Double,
        puntosPolilinea: List<Pair<Double, Double>>
    ): Double {
        if (puntosPolilinea.isEmpty()) return 0.0
        if (puntosPolilinea.size == 1) {
            val unico = puntosPolilinea.first()
            return CreApiService.calcularDistanciaKm(latUsuario, lonUsuario, unico.first, unico.second) * 1000.0
        }

        var distanciaMinimaM = Double.MAX_VALUE
        for (i in 0 until puntosPolilinea.lastIndex) {
            val a = puntosPolilinea[i]
            val b = puntosPolilinea[i + 1]
            val distTramo = distanciaPuntoASegmentoMetros(
                latP = latUsuario,
                lonP = lonUsuario,
                latA = a.first,
                lonA = a.second,
                latB = b.first,
                lonB = b.second
            )
            if (distTramo < distanciaMinimaM) {
                distanciaMinimaM = distTramo
            }
        }
        return distanciaMinimaM
    }

    private fun distanciaPuntoASegmentoMetros(
        latP: Double,
        lonP: Double,
        latA: Double,
        lonA: Double,
        latB: Double,
        lonB: Double
    ): Double {
        val metrosPorGradoLat = 111_320.0
        val metrosPorGradoLon = 111_320.0 * cos(Math.toRadians(latP)).coerceAtLeast(0.1)

        // Coordenadas locales en metros tomando A como origen (0, 0)
        val px = (lonP - lonA) * metrosPorGradoLon
        val py = (latP - latA) * metrosPorGradoLat
        val bx = (lonB - lonA) * metrosPorGradoLon
        val by = (latB - latA) * metrosPorGradoLat

        val segLenSq = bx * bx + by * by
        if (segLenSq <= 1e-6) {
            return hypot(px, py)
        }

        val t = ((px * bx + py * by) / segLenSq).coerceIn(0.0, 1.0)
        val proyX = t * bx
        val proyY = t * by
        return hypot(px - proyX, py - proyY)
    }
}
