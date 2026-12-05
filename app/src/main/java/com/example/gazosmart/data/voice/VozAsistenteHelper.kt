package com.example.gazosmart.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.gazosmart.CalculosEngine
import com.example.gazosmart.GasolineraRepository
import com.example.gazosmart.Pantalla
import com.example.gazosmart.TipoCombustible
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

object VozAsistenteHelper {

    private var tts: TextToSpeech? = null
    private var ttsListo = false
    private var speechRecognizer: SpeechRecognizer? = null

    var escuchando by mutableStateOf(false)
        private set

    var ultimoMensajeVoz by mutableStateOf<String?>(null)
        private set

    fun inicializar(context: Context) {
        if (tts != null) return
        val appCtx = context.applicationContext
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val resMx = tts?.setLanguage(Locale("es", "MX"))
                if (resMx == TextToSpeech.LANG_MISSING_DATA || resMx == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale("es", "ES"))
                }
                ttsListo = true
            }
        }
    }

    fun tienePermisoMicrofono(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hablar(texto: String, forzar: Boolean = false) {
        ultimoMensajeVoz = texto
        if (!forzar && !GasolineraRepository.respuestasPorVozActivas) return
        if (ttsListo) {
            tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "zitgas_tts_${System.currentTimeMillis()}")
        }
    }

    fun detenerHabla() {
        tts?.stop()
    }

    fun escucharConsulta(
        context: Context,
        onResultado: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!tienePermisoMicrofono(context)) {
            onError("Permiso de micrófono no concedido.")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Reconocimiento de voz directo no disponible en este emulador. Usa el cuadro de consulta rápida.")
            return
        }

        detenerHabla()
        detenerEscucha()

        val sr = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        speechRecognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { escuchando = true }
            override fun onBeginningOfSpeech() { escuchando = true }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() { escuchando = false }
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                escuchando = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No alcancé a escuchar la consulta. Intenta de nuevo."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se detectó voz en el micrófono."
                    else -> "No se pudo capturar audio en este dispositivo; puedes escribir o tocar una consulta rápida."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                escuchando = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val texto = matches?.firstOrNull()?.trim().orEmpty()
                if (texto.isNotEmpty()) {
                    onResultado(texto)
                } else {
                    onError("No se entendió la consulta.")
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        sr.startListening(intent)
    }

    fun detenerEscucha() {
        escuchando = false
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    /**
     * Interpreta cualquier consulta en lenguaje natural, calcula con el vehículo del usuario,
     * responde por voz y opcionalmente inicia navegación.
     */
    fun procesarConsulta(
        consultaOriginal: String,
        onNavegar: (Pantalla) -> Unit
    ): String {
        val q = normalizar(consultaOriginal)
        val vehiculo = GasolineraRepository.vehiculoUsuario
        val cercanas = GasolineraRepository.obtenerGasolinerasCercanas(maxMostrar = 50)
            .filter { it.activa }

        if (cercanas.isEmpty()) {
            val msg = "Aún se están descargando las gasolineras cercanas. Intenta en unos segundos."
            hablar(msg, forzar = true)
            return msg
        }

        val combDetectado = when {
            "premium" in q || "roja" in q -> TipoCombustible.PREMIUM
            "diesel" in q -> TipoCombustible.DIESEL
            "regular" in q || "magna" in q || "verde" in q -> TipoCombustible.REGULAR
            else -> vehiculo.combustiblePreferido
        }

        val quiereConducir = "llevame" in q || "conducir" in q || "navegar" in q || "ruta" in q || "ir a" in q || "guiame" in q

        // 1. Consulta sobre el vehículo
        if ("mi auto" in q || "mi vehiculo" in q || "cuanto gasta" in q || "rendimiento" in q) {
            val msg = "Tu vehículo registrado es un ${vehiculo.marca} ${vehiculo.modelo} ${vehiculo.anio}, con rendimiento de ${String.format(Locale.US, "%.1f", vehiculo.rendimientoKmL)} kilómetros por litro usando gasolina ${vehiculo.combustiblePreferido.etiqueta}."
            hablar(msg, forzar = true)
            return msg
        }

        // 2. Gasolinera más cercana
        if ("cercana" in q || "mas cerca" in q || ("cerca" in q && "barata" !in q && "mejor" !in q && "conviene" !in q)) {
            val masCercana = cercanas.first()
            val distTxt = formatearDistVoz(masCercana.distanciaDesvioIdaKm)
            val precio = masCercana.precioPorCombustible(combDetectado)
            val precioTxt = if (precio != null) "con ${combDetectado.etiqueta} a ${String.format(Locale.US, "%.2f", precio)} pesos por litro" else ""
            val respuesta = if (quiereConducir) {
                onNavegar(Pantalla.Mapa(masCercana.id, iniciarGuiado = true))
                "Iniciando conducción hacia la gasolinera más cercana: ${masCercana.nombre}, a $distTxt $precioTxt."
            } else {
                "La gasolinera más cercana es ${masCercana.nombre}, a solo $distTxt $precioTxt."
            }
            hablar(respuesta, forzar = true)
            return respuesta
        }

        // 3. Gasolinera más barata por precio por litro
        if ("barata" in q || "economica" in q || "menor precio" in q) {
            val conPrecio = cercanas.filter { it.precioPorCombustible(combDetectado) != null }
            val ganadora = conPrecio.minByOrNull { it.precioPorCombustible(combDetectado)!! }
            if (ganadora == null) {
                val msg = "No encontré estaciones cercanas con precio reportado de ${combDetectado.etiqueta}."
                hablar(msg, forzar = true)
                return msg
            }
            val p = ganadora.precioPorCombustible(combDetectado)!!
            val distTxt = formatearDistVoz(ganadora.distanciaDesvioIdaKm)
            val respuesta = if (quiereConducir) {
                onNavegar(Pantalla.Mapa(ganadora.id, iniciarGuiado = true))
                "Iniciando ruta hacia la más barata: ${ganadora.nombre}, con ${combDetectado.etiqueta} a ${String.format(Locale.US, "%.2f", p)} pesos, ubicada a $distTxt."
            } else {
                "La estación más barata de ${combDetectado.etiqueta} cerca de ti es ${ganadora.nombre}, a ${String.format(Locale.US, "%.2f", p)} pesos el litro y a $distTxt de distancia."
            }
            hablar(respuesta, forzar = true)
            return respuesta
        }

        // 4. ¿Cuál es mejor / cuál conviene más? (Planteamiento central: Precio vs Distancia + Consumo del Auto)
        val ranking = CalculosEngine.compararDesvios(
            gasolineras = cercanas,
            combustible = combDetectado,
            litros = vehiculo.litrosHabitualesCarga,
            rendimientoKmL = vehiculo.rendimientoKmL
        )
        if (ranking.isEmpty()) {
            val msg = "No hay estaciones cercanas con ${combDetectado.etiqueta} para calcular cuál conviene más."
            hablar(msg, forzar = true)
            return msg
        }

        val mejor = ranking.first()
        GasolineraRepository.registrarCalculoEnHistorial(
            estacion = mejor.gasolinera,
            combustible = combDetectado,
            litros = vehiculo.litrosHabitualesCarga,
            precioLitro = mejor.precioLitro,
            costoTotal = mejor.costoTotalEstimado
        )
        val masCercana = cercanas.firstOrNull { it.precioPorCombustible(combDetectado) != null }
        val distTxt = formatearDistVoz(mejor.gasolinera.distanciaDesvioIdaKm)

        val comparacionExtra = if (masCercana != null && masCercana.id != mejor.gasolinera.id) {
            val evalCercana = ranking.firstOrNull { it.gasolinera.id == masCercana.id }
            if (evalCercana != null) {
                val ahorro = abs(evalCercana.costoTotalEstimado - mejor.costoTotalEstimado)
                "Aunque ${masCercana.nombre} está más cerca, en ${mejor.gasolinera.nombre} ahorras ${String.format(Locale.US, "%.2f", ahorro)} pesos netos ya descontando la gasolina del recorrido en tu ${vehiculo.marca} ${vehiculo.modelo}."
            } else ""
        } else {
            "Además de tener excelente precio, está muy cerca, por lo que casi no gastas combustible en desviarte con tu ${vehiculo.marca} ${vehiculo.modelo}."
        }

        val respuesta = if (quiereConducir) {
            onNavegar(Pantalla.Mapa(mejor.gasolinera.id, iniciarGuiado = true))
            "Te llevo a la mejor opción: ${mejor.gasolinera.nombre}, a $distTxt. Por ${vehiculo.litrosHabitualesCarga.toInt()} litros pagarás un costo total real de ${String.format(Locale.US, "%.2f", mejor.costoTotalEstimado)} pesos. $comparacionExtra"
        } else {
            "Para tu ${vehiculo.marca} ${vehiculo.modelo}, la que más te conviene es ${mejor.gasolinera.nombre}, a $distTxt, con ${combDetectado.etiqueta} en ${String.format(Locale.US, "%.2f", mejor.precioLitro)} pesos. Cargar ${vehiculo.litrosHabitualesCarga.toInt()} litros más el desvío ida y vuelta te cuesta ${String.format(Locale.US, "%.2f", mejor.costoTotalEstimado)} pesos en total. $comparacionExtra"
        }
        hablar(respuesta, forzar = true)
        return respuesta
    }

    fun explicarEstacionPorVoz(estacionId: Int) {
        val est = GasolineraRepository.obtenerGasolineraPorId(estacionId) ?: return
        val veh = GasolineraRepository.vehiculoUsuario
        val comb = veh.combustiblePreferido
        val precio = est.precioPorCombustible(comb)
        val distTxt = formatearDistVoz(est.distanciaDesvioIdaKm)

        if (precio == null) {
            hablar("${est.nombre} está a $distTxt, pero no reporta precio de ${comb.etiqueta}.", forzar = true)
            return
        }
        val carga = CalculosEngine.calcularCostoCarga(veh.litrosHabitualesCarga, precio)
        val idaVuelta = CalculosEngine.calcularDistanciaExtraTotal(est.distanciaDesvioIdaKm)
        val litrosViaje = CalculosEngine.calcularLitrosConsumidosDesvio(idaVuelta, veh.rendimientoKmL)
        val costoViaje = CalculosEngine.calcularCostoExtraDesvio(litrosViaje, precio)
        val total = carga + costoViaje

        hablar(
            "${est.nombre} se encuentra a $distTxt. El litro de ${comb.etiqueta} cuesta ${String.format(Locale.US, "%.2f", precio)} pesos. Para tu ${veh.marca} ${veh.modelo}, cargar ${veh.litrosHabitualesCarga.toInt()} litros son ${String.format(Locale.US, "%.2f", carga)} pesos, más ${String.format(Locale.US, "%.2f", costoViaje)} pesos del recorrido ida y vuelta, dando un total real de ${String.format(Locale.US, "%.2f", total)} pesos.",
            forzar = true
        )
    }

    private fun formatearDistVoz(km: Double): String {
        return if (km < 1.0) {
            "${(km * 1000).toInt()} metros"
        } else {
            String.format(Locale.US, "%.1f kilómetros", km)
        }
    }

    private fun normalizar(s: String): String {
        val norm = Normalizer.normalize(s.lowercase(Locale.US), Normalizer.Form.NFD)
        return norm.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}
