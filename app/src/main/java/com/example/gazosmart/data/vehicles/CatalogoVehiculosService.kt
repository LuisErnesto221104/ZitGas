package com.example.gazosmart.data.vehicles

import android.util.Xml
import com.example.gazosmart.TipoCombustible
import com.example.gazosmart.VehiculoUsuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

data class EspecificacionVehiculo(
    val marca: String,
    val modelo: String,
    val rendimientoCombinadoKmL: Double,
    val capacidadTanqueL: Double,
    val combustibleRecomendado: TipoCombustible
)

object CatalogoVehiculosService {

    val catalogoMexico: List<EspecificacionVehiculo> = listOf(
        // Nissan
        EspecificacionVehiculo("Nissan", "Versa", 16.5, 41.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Nissan", "March", 17.2, 41.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Nissan", "Sentra", 14.8, 47.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Nissan", "Kicks", 16.0, 41.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Nissan", "NP300 / Frontier", 10.8, 80.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Nissan", "NP300 Diésel", 12.6, 80.0, TipoCombustible.DIESEL),
        EspecificacionVehiculo("Nissan", "Tsuru", 14.5, 50.0, TipoCombustible.REGULAR),
        // Chevrolet
        EspecificacionVehiculo("Chevrolet", "Aveo", 16.9, 45.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Chevrolet", "Beat / Spark", 18.5, 35.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Chevrolet", "Onix", 17.4, 44.0, TipoCombustible.PREMIUM),
        EspecificacionVehiculo("Chevrolet", "Cavalier", 15.2, 44.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Chevrolet", "Tracker", 15.8, 44.0, TipoCombustible.PREMIUM),
        EspecificacionVehiculo("Chevrolet", "Silverado / Cheyenne", 8.2, 91.0, TipoCombustible.PREMIUM),
        // Volkswagen
        EspecificacionVehiculo("Volkswagen", "Vento", 16.1, 55.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Volkswagen", "Virtus", 16.8, 50.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Volkswagen", "Jetta", 14.6, 50.0, TipoCombustible.PREMIUM),
        EspecificacionVehiculo("Volkswagen", "Gol / Saveiro", 15.5, 55.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Volkswagen", "Taos / Tiguan", 13.4, 55.0, TipoCombustible.PREMIUM),
        // Toyota
        EspecificacionVehiculo("Toyota", "Corolla", 16.4, 50.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Toyota", "Corolla Híbrido", 24.5, 43.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Toyota", "Yaris", 17.6, 42.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Toyota", "Hilux Gasolina", 10.4, 80.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Toyota", "Hilux Diésel", 13.2, 80.0, TipoCombustible.DIESEL),
        EspecificacionVehiculo("Toyota", "RAV4", 14.2, 55.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Toyota", "Prius", 26.0, 43.0, TipoCombustible.REGULAR),
        // Kia & Hyundai
        EspecificacionVehiculo("Kia", "Rio / K3", 16.3, 45.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Kia", "Forte / K4", 15.1, 50.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Kia", "Seltos", 15.4, 50.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Hyundai", "Grand i10", 18.2, 37.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Hyundai", "Accent / HB20", 16.4, 45.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Hyundai", "Tucson", 13.6, 54.0, TipoCombustible.REGULAR),
        // Mazda & Honda
        EspecificacionVehiculo("Mazda", "Mazda 2", 17.5, 44.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Mazda", "Mazda 3", 14.4, 51.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Mazda", "CX-30 / CX-5", 13.5, 51.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Honda", "City", 17.1, 40.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Honda", "Civic", 15.6, 47.0, TipoCombustible.PREMIUM),
        EspecificacionVehiculo("Honda", "CR-V", 13.8, 53.0, TipoCombustible.PREMIUM),
        // Ford, Dodge, MG, Suzuki, Motos
        EspecificacionVehiculo("Ford", "Figo / Fiesta", 16.2, 42.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Ford", "Ranger", 10.9, 80.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Ford", "Lobo / F-150", 8.4, 98.0, TipoCombustible.PREMIUM),
        EspecificacionVehiculo("Dodge / RAM", "Attitude", 21.5, 42.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Dodge / RAM", "RAM 700", 15.3, 55.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("MG", "MG5", 15.4, 45.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Suzuki", "Swift", 19.2, 37.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Italika / Moto", "Motocicleta 125-150cc", 34.0, 12.0, TipoCombustible.REGULAR),
        EspecificacionVehiculo("Italika / Moto", "Motocicleta 200-250cc", 28.0, 14.0, TipoCombustible.REGULAR)
    )

    val marcasDisponibles: List<String> = catalogoMexico.map { it.marca }.distinct()

    fun modelosPorMarca(marca: String): List<EspecificacionVehiculo> {
        val m = normalizar(marca)
        return catalogoMexico.filter { normalizar(it.marca) == m }
    }

    fun buscarCoincidencias(texto: String): List<EspecificacionVehiculo> {
        val q = normalizar(texto.trim())
        if (q.isEmpty()) return catalogoMexico
        return catalogoMexico.filter {
            normalizar("${it.marca} ${it.modelo}").contains(q)
        }
    }

    /**
     * Investiga rendimiento combinado real en km/L buscando primero en catálogo local
     * y luego consultando la API pública EPA/FuelEconomy.gov (convirtiendo MPG -> km/L).
     */
    suspend fun investigarRendimientoVehiculo(
        marca: String,
        modelo: String,
        anio: Int
    ): Result<EspecificacionVehiculo> = withContext(Dispatchers.IO) {
        val qLocal = normalizar("$marca $modelo")
        val exactoLocal = catalogoMexico.firstOrNull {
            val cand = normalizar("${it.marca} ${it.modelo}")
            cand == qLocal || qLocal.contains(normalizar(it.modelo)) && normalizar(it.marca).contains(normalizar(marca))
        }
        if (exactoLocal != null) {
            return@withContext Result.success(exactoLocal)
        }

        // Consulta online a fueleconomy.gov XML API
        val desdeApi = runCatching {
            val makeEnc = URLEncoder.encode(marca.trim(), "UTF-8")
            val urlOpciones = "https://www.fueleconomy.gov/ws/rest/vehicle/menu/model?year=$anio&make=$makeEnc"
            val modelosApi = descargarValoresXml(urlOpciones, "value")
            val modNorm = normalizar(modelo)
            val modeloElegido = modelosApi.firstOrNull { normalizar(it).contains(modNorm) || modNorm.contains(normalizar(it)) }
                ?: return@runCatching null

            val modEnc = URLEncoder.encode(modeloElegido, "UTF-8")
            val urlId = "https://www.fueleconomy.gov/ws/rest/vehicle/menu/options?year=$anio&make=$makeEnc&model=$modEnc"
            val idVehiculo = descargarValoresXml(urlId, "value").firstOrNull() ?: return@runCatching null

            val urlDetalle = "https://www.fueleconomy.gov/ws/rest/vehicle/$idVehiculo"
            val combMpg = descargarValoresXml(urlDetalle, "comb08").firstOrNull()?.toDoubleOrNull()
                ?: return@runCatching null
            val fuelType = descargarValoresXml(urlDetalle, "fuelType1").firstOrNull().orEmpty()

            val kmL = ((combMpg * 0.425144) * 10.0).toInt() / 10.0
            val tipoComb = when {
                fuelType.contains("Diesel", ignoreCase = true) -> TipoCombustible.DIESEL
                fuelType.contains("Premium", ignoreCase = true) -> TipoCombustible.PREMIUM
                else -> TipoCombustible.REGULAR
            }
            EspecificacionVehiculo(
                marca = marca.trim(),
                modelo = modeloElegido,
                rendimientoCombinadoKmL = kmL.coerceIn(4.0, 45.0),
                capacidadTanqueL = 48.0,
                combustibleRecomendado = tipoComb
            )
        }.getOrNull()

        if (desdeApi != null) {
            Result.success(desdeApi)
        } else {
            Result.failure(
                IllegalArgumentException("No se encontró ese modelo exacto en línea; selecciona uno similar o ingresa los km/L manualmente.")
            )
        }
    }

    private fun descargarValoresXml(urlTexto: String, etiquetaObjetivo: String): List<String> {
        val conn = URL(urlTexto).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 6_000
        conn.readTimeout = 8_000
        conn.setRequestProperty("Accept", "application/xml")
        try {
            if (conn.responseCode !in 200..299) return emptyList()
            val lista = mutableListOf<String>()
            conn.inputStream.use { stream ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, null)
                var tag = ""
                var ev = parser.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    when (ev) {
                        XmlPullParser.START_TAG -> tag = parser.name
                        XmlPullParser.TEXT -> {
                            if (tag == etiquetaObjetivo) {
                                val t = parser.text?.trim().orEmpty()
                                if (t.isNotEmpty()) lista.add(t)
                            }
                        }
                        XmlPullParser.END_TAG -> tag = ""
                    }
                    ev = parser.next()
                }
            }
            return lista
        } finally {
            conn.disconnect()
        }
    }

    private fun normalizar(s: String): String {
        val norm = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return norm.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}
