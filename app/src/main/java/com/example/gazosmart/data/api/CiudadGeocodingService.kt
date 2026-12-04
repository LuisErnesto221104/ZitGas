package com.example.gazosmart.data.api

import com.example.gazosmart.CiudadSugerencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

object CiudadGeocodingService {

    private val ciudadesBaseMexico = listOf(
        CiudadSugerencia("Heroica Zitácuaro, Michoacán", 19.4361, -100.3574),
        CiudadSugerencia("Morelia, Michoacán", 19.7060, -101.1950),
        CiudadSugerencia("Ciudad Hidalgo, Michoacán", 19.6922, -100.5574),
        CiudadSugerencia("Tuxpan, Michoacán", 19.5675, -100.4636),
        CiudadSugerencia("Maravatío, Michoacán", 19.8919, -100.4419),
        CiudadSugerencia("Uruapan, Michoacán", 19.4208, -102.0628),
        CiudadSugerencia("Pátzcuaro, Michoacán", 19.5159, -101.6089),
        CiudadSugerencia("Zamora, Michoacán", 19.9855, -102.2839),
        CiudadSugerencia("Lázaro Cárdenas, Michoacán", 17.9583, -102.1931),
        CiudadSugerencia("Toluca de Lerdo, Estado de México", 19.2826, -99.6557),
        CiudadSugerencia("Valle de Bravo, Estado de México", 19.1951, -100.1316),
        CiudadSugerencia("Atlacomulco, Estado de México", 19.7997, -99.8739),
        CiudadSugerencia("Metepec, Estado de México", 19.2517, -99.6047),
        CiudadSugerencia("Ecatepec, Estado de México", 19.6019, -99.0506),
        CiudadSugerencia("Ciudad de México (Centro), CDMX", 19.4326, -99.1332),
        CiudadSugerencia("Coyoacán, CDMX", 19.3467, -99.1617),
        CiudadSugerencia("Santa Fe, CDMX", 19.3614, -99.2736),
        CiudadSugerencia("Guadalajara, Jalisco", 20.6597, -103.3496),
        CiudadSugerencia("Zapopan, Jalisco", 20.7214, -103.3918),
        CiudadSugerencia("Puerto Vallarta, Jalisco", 20.6534, -105.2253),
        CiudadSugerencia("Monterrey, Nuevo León", 25.6866, -100.3161),
        CiudadSugerencia("San Pedro Garza García, Nuevo León", 25.6572, -100.4027),
        CiudadSugerencia("Santiago de Querétaro, Querétaro", 20.5888, -100.3899),
        CiudadSugerencia("San Juan del Río, Querétaro", 20.3889, -99.9961),
        CiudadSugerencia("León, Guanajuato", 21.1250, -101.6860),
        CiudadSugerencia("Celaya, Guanajuato", 20.5235, -100.8157),
        CiudadSugerencia("Irapuato, Guanajuato", 20.6767, -101.3563),
        CiudadSugerencia("Acámbaro, Guanajuato", 20.0333, -100.7167),
        CiudadSugerencia("Puebla de Zaragoza, Puebla", 19.0414, -98.2063),
        CiudadSugerencia("Cuernavaca, Morelos", 18.9242, -99.2216),
        CiudadSugerencia("Pachuca de Soto, Hidalgo", 20.1011, -98.7591),
        CiudadSugerencia("Aguascalientes, Aguascalientes", 21.8853, -102.2916),
        CiudadSugerencia("San Luis Potosí, S.L.P.", 22.1565, -100.9855),
        CiudadSugerencia("Veracruz, Veracruz", 19.1738, -96.1342),
        CiudadSugerencia("Xalapa, Veracruz", 19.5438, -96.9102),
        CiudadSugerencia("Mérida, Yucatán", 20.9674, -89.5926),
        CiudadSugerencia("Cancún, Quintana Roo", 21.1619, -86.8515),
        CiudadSugerencia("Oaxaca de Juárez, Oaxaca", 17.0732, -96.7266),
        CiudadSugerencia("Acapulco, Guerrero", 16.8531, -99.8237),
        CiudadSugerencia("Tijuana, Baja California", 32.5149, -117.0382),
        CiudadSugerencia("Chihuahua, Chihuahua", 28.6353, -106.0889),
        CiudadSugerencia("Hermosillo, Sonora", 29.0729, -110.9559),
        CiudadSugerencia("Culiacán, Sinaloa", 24.8091, -107.3940)
    )

    private fun normalizar(texto: String): String {
        val norm = Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        return norm.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun filtrarLocales(consulta: String, limite: Int = 8): List<CiudadSugerencia> {
        val q = normalizar(consulta.trim())
        if (q.isEmpty()) return ciudadesBaseMexico.take(limite)
        return ciudadesBaseMexico
            .filter { normalizar(it.nombreMostrar).contains(q) }
            .take(limite)
    }

    suspend fun buscarCiudades(consulta: String): List<CiudadSugerencia> = withContext(Dispatchers.IO) {
        val locales = filtrarLocales(consulta, limite = 6)
        val limpia = consulta.trim()
        if (limpia.length < 3) return@withContext locales

        val remotas = runCatching {
            val encoded = URLEncoder.encode(limpia, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&countrycodes=mx&limit=6&addressdetails=1&q=$encoded"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 6_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("User-Agent", "ZitGas-Android/2.0 (contacto@zitgas.mx)")
            conn.setRequestProperty("Accept-Language", "es")
            try {
                if (conn.responseCode !in 200..299) return@runCatching emptyList()
                val jsonTexto = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(jsonTexto)
                val lista = mutableListOf<CiudadSugerencia>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val display = obj.optString("display_name", "")
                    val lat = obj.optString("lat", "").toDoubleOrNull()
                    val lon = obj.optString("lon", "").toDoubleOrNull()
                    if (display.isNotBlank() && lat != null && lon != null) {
                        val partes = display.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val resumen = partes.take(3).joinToString(", ")
                        lista.add(CiudadSugerencia(resumen, lat, lon))
                    }
                }
                lista
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())

        (locales + remotas)
            .distinctBy { "${(it.latitud * 100).toInt()}_${(it.longitud * 100).toInt()}" }
            .take(8)
    }
}
